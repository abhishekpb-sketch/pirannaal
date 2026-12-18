package app.pirannaal.notify

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.pirannaal.MainActivity
import app.pirannaal.PirannaalApp
import app.pirannaal.R
import app.pirannaal.domain.OccType
import app.pirannaal.domain.Occurrence
import app.pirannaal.io.Reach
import app.pirannaal.ui.Labels
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import app.pirannaal.domain.Lead
import app.pirannaal.domain.ReminderPlan
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Two alarms:
 * - the daily check at the reminder time: every occurrence that is today or one of the person's
 *   "days before" away gets a notification, then the next day's check is set;
 * - the night-before alarm, set only when someone has a "before midnight" reminder in the next two
 *   nights. It is an alarm clock (exact even in Doze, and the status bar shows it), because a midnight
 *   wish reminder that arrives an hour late is useless.
 */
object ReminderScheduler {

    private const val PREFS = "reminders"
    private const val KEY_LAST_RUN = "lastRunDate"
    private const val KEY_EVE_DONE = "eveDoneUpTo"
    const val ACTION_EVE = "app.pirannaal.REMIND_EVE"

    private val eveLock = Mutex()

    fun nextTrigger(context: Context, now: LocalDateTime = LocalDateTime.now()): LocalDateTime {
        val s = PirannaalApp.from(context).settings.value
        val today = now.toLocalDate().atStartOfDay().plusMinutes(s.remindAt.toLong())
        return if (today.isAfter(now)) today else today.plusDays(1)
    }

    fun schedule(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val at = nextTrigger(context).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val pi = pending(context)
        if (canExact(am)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        // If the phone was off or the alarm was missed today, catch up now.
        catchUpIfMissed(context)
        runAsync(context) { scheduleEve(context) }
    }

    private fun canExact(am: AlarmManager) = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()

    private fun pending(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, 1, Intent(context, ReminderReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun evePending(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, 2, Intent(context, ReminderReceiver::class.java).setAction(ACTION_EVE),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun catchUpIfMissed(context: Context) {
        val s = PirannaalApp.from(context).settings.value
        val now = LocalDateTime.now()
        val todayAt = now.toLocalDate().atStartOfDay().plusMinutes(s.remindAt.toLong())
        val last = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LAST_RUN, null)
        if (now.isAfter(todayAt) && last != null && last != now.toLocalDate().toString()) {
            runAsync(context) { deliver(context, now.toLocalDate()) }
        } else if (last == null) {
            // First install: don't notify for today retroactively; start from the next trigger.
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(KEY_LAST_RUN, if (now.isAfter(todayAt)) now.toLocalDate().toString() else now.toLocalDate().minusDays(1).toString())
                .apply()
        }
    }

    fun runAsync(context: Context, block: suspend () -> Unit) {
        CoroutineScope(Dispatchers.Default).launch { block() }
    }

    private fun wanted(o: Occurrence, s: app.pirannaal.data.Settings) =
        (o.type == OccType.DATE && s.remindDates) || (o.type == OccType.PIRANNAAL && s.remindPirannaals)

    /** Post the daily reminders for [today]. Safe to call more than once a day (it remembers the date). */
    suspend fun deliver(context: Context, today: LocalDate, force: Boolean = false) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!force && prefs.getString(KEY_LAST_RUN, null) == today.toString()) return
        prefs.edit().putString(KEY_LAST_RUN, today.toString()).apply()
        val app = PirannaalApp.from(context)
        val s = app.settings.value
        val events = app.db.events().active()
        val maxAhead = ReminderPlan.maxDaysAhead(events, s.remindLeads)
        if (maxAhead < 0) return
        val withDays = events.filter { e -> ReminderPlan.leadsFor(e, s.remindLeads).any { !Lead.isEve(it) } }
        val occ = app.occurrences().between(withDays, today, today.plusDays(maxAhead.toLong())).filter { wanted(it, s) }
        Notifier.post(context, ReminderPlan.dueOn(today, occ, s.remindLeads), today)
    }

    /**
     * Shows any night-before reminder that is due (or was missed tonight), then sets the alarm for the
     * next one in the coming two nights. The daily check and every app start call this again, so later
     * nights are armed in time.
     */
    suspend fun scheduleEve(context: Context, now: LocalDateTime = LocalDateTime.now()) = eveLock.withLock {
        val app = PirannaalApp.from(context)
        val s = app.settings.value
        val am = context.getSystemService(AlarmManager::class.java) ?: return@withLock
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val zone = ZoneId.systemDefault()
        val events = app.db.events().active().filter { e -> ReminderPlan.leadsFor(e, s.remindLeads).any(Lead::isEve) }
        val pi = evePending(context)
        // Everything up to now counts as handled from here on, so a reminder turned on at 10:30 PM for 10 PM
        // tonight is not shown "late". On the very first run nothing is shown retroactively either.
        val doneUpTo = prefs.getLong(KEY_EVE_DONE, 0L).takeIf { it > 0 }
            ?.let { java.time.Instant.ofEpochMilli(it).atZone(zone).toLocalDateTime() } ?: now
        prefs.edit().putLong(KEY_EVE_DONE, now.plusMinutes(1).atZone(zone).toInstant().toEpochMilli()).apply()
        if (events.isEmpty()) { am.cancel(pi); return@withLock }

        val today = now.toLocalDate()
        val occ = app.occurrences().between(events, today, today.plusDays(2)).filter { wanted(it, s) }
        val eves = ReminderPlan.eves(occ, s.remindLeads)
        for (e in ReminderPlan.evesDue(eves, now, doneUpTo)) {
            // Say how long is really left: a reminder shown late (phone was off) must not promise "1 hour".
            val left = ChronoUnit.MINUTES.between(now, e.occ.date.atStartOfDay()).toInt().coerceAtLeast(1)
            Notifier.post(context, listOf(e.occ), today, eveMinutes = left)
        }

        val next = ReminderPlan.nextEve(eves, now)
        if (next == null) { am.cancel(pi); return@withLock }
        val at = next.at.atZone(zone).toInstant().toEpochMilli()
        if (canExact(am)) {
            val show = PendingIntent.getActivity(
                context, 3, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            am.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        ReminderScheduler.runAsync(context) {
            if (intent.action == ReminderScheduler.ACTION_EVE) {
                try { ReminderScheduler.scheduleEve(context) } finally { pending.finish() }
            } else {
                try {
                    ReminderScheduler.deliver(context, LocalDate.now())
                } finally {
                    // Always re-arm, even if posting failed, or the daily chain stops.
                    ReminderScheduler.schedule(context)
                    pending.finish()
                }
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.schedule(context)
    }
}

object Notifier {
    const val CHANNEL_SOUND = "reminders"
    const val CHANNEL_SILENT = "reminders_silent"
    private const val GROUP = "app.pirannaal.REMINDERS"

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_SOUND, context.getString(R.string.channel_reminders), NotificationManager.IMPORTANCE_HIGH)
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_SILENT, context.getString(R.string.channel_reminders_silent), NotificationManager.IMPORTANCE_DEFAULT)
                .apply { setSound(null, null) }
        )
    }

    fun canPost(context: Context): Boolean =
        (Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()

    @android.annotation.SuppressLint("MissingPermission")
    fun post(context: Context, occ: List<Occurrence>, today: LocalDate, eveMinutes: Int? = null) {
        if (occ.isEmpty() || !canPost(context)) return
        val app = PirannaalApp.from(context)
        val channel = if (app.settings.value.notificationSound) CHANNEL_SOUND else CHANNEL_SILENT
        val nm = NotificationManagerCompat.from(context)
        val labels = Labels(context, app.settings.value)
        for (o in occ) {
            val days = ChronoUnit.DAYS.between(today, o.date).toInt()
            // Night before: "At midnight: Meera turns 25" / "In 1 hour · Saturday, 20 December 2026".
            val title = if (eveMinutes != null) "${labels.text(R.string.at_midnight)}: ${labels.title(o)}" else "${labels.whenShort(days)}: ${labels.title(o)}"
            val text = if (eveMinutes != null) "${labels.inTime(eveMinutes)} · ${labels.notificationText(o)}" else labels.notificationText(o)
            val open = PendingIntent.getActivity(
                context, o.key.hashCode(),
                Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_EVENT_ID, o.event.id)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val b = NotificationCompat.Builder(context, channel)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(o.event.color)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .setGroup(GROUP)
                .setCategory(NotificationCompat.CATEGORY_EVENT)
            // One tap from the reminder to wishing them.
            o.event.phone?.takeIf { it.isNotBlank() }?.let { phone ->
                Reach.whatsAppIntent(context, phone)?.let { wa ->
                    b.addAction(0, context.getString(R.string.whatsapp), PendingIntent.getActivity(context, o.key.hashCode() + 1, wa, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                }
                b.addAction(0, context.getString(R.string.call), PendingIntent.getActivity(context, o.key.hashCode() + 2, Reach.callIntent(phone), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            }
            val n = b.build()
            nm.notify(o.key.hashCode(), n)
        }
        if (occ.size > 1) {
            val summary = NotificationCompat.Builder(context, channel)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(context.getString(R.string.n_reminders, occ.size))
                .setGroup(GROUP)
                .setGroupSummary(true)
                .setAutoCancel(true)
                .build()
            nm.notify(0, summary)
        }
    }

    @android.annotation.SuppressLint("MissingPermission")
    fun test(context: Context) {
        if (!canPost(context)) return
        val app = PirannaalApp.from(context)
        val channel = if (app.settings.value.notificationSound) CHANNEL_SOUND else CHANNEL_SILENT
        val n = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.test_notification_title))
            .setContentText(context.getString(R.string.test_notification_text))
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(99, n)
    }
}

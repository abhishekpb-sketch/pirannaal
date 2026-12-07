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
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * One alarm a day at the reminder time. When it fires, every occurrence that is today or N days
 * away (N from the reminder settings) gets a notification, then the next day's alarm is set.
 */
object ReminderScheduler {

    private const val PREFS = "reminders"
    private const val KEY_LAST_RUN = "lastRunDate"

    fun nextTrigger(context: Context, now: LocalDateTime = LocalDateTime.now()): LocalDateTime {
        val s = PirannaalApp.from(context).settings.value
        val today = now.toLocalDate().atStartOfDay().plusMinutes(s.remindAt.toLong())
        return if (today.isAfter(now)) today else today.plusDays(1)
    }

    fun schedule(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val at = nextTrigger(context).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val pi = pending(context)
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        // If the phone was off or the alarm was missed today, catch up now.
        catchUpIfMissed(context)
    }

    private fun pending(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, 1, Intent(context, ReminderReceiver::class.java),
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

    /** Post notifications for [today]. Safe to call more than once a day (it remembers the date). */
    suspend fun deliver(context: Context, today: LocalDate, force: Boolean = false) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!force && prefs.getString(KEY_LAST_RUN, null) == today.toString()) return
        prefs.edit().putString(KEY_LAST_RUN, today.toString()).apply()
        val app = PirannaalApp.from(context)
        val s = app.settings.value
        if (s.remindDays.isEmpty()) return
        val events = app.db.events().active().filter { it.notify }
        val maxAhead = (s.remindDays.maxOrNull() ?: 0).toLong()
        val occ = app.occurrences().between(events, today, today.plusDays(maxAhead))
            .filter { (it.type == OccType.DATE && s.remindDates) || (it.type == OccType.PIRANNAAL && s.remindPirannaals) }
            .filter { ChronoUnit.DAYS.between(today, it.date).toInt() in s.remindDays }
        Notifier.post(context, occ, today)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        ReminderScheduler.runAsync(context) {
            try {
                ReminderScheduler.deliver(context, LocalDate.now())
            } finally {
                ReminderScheduler.schedule(context)
                pending.finish()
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
    fun post(context: Context, occ: List<Occurrence>, today: LocalDate) {
        if (occ.isEmpty() || !canPost(context)) return
        val app = PirannaalApp.from(context)
        val channel = if (app.settings.value.notificationSound) CHANNEL_SOUND else CHANNEL_SILENT
        val nm = NotificationManagerCompat.from(context)
        val labels = Labels(context, app.settings.value)
        for (o in occ) {
            val days = ChronoUnit.DAYS.between(today, o.date).toInt()
            val title = "${labels.whenShort(days)}: ${labels.title(o)}"
            val text = labels.notificationText(o)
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

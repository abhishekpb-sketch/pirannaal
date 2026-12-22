package app.pirannaal.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.core.graphics.ColorUtils
import app.pirannaal.MainActivity
import app.pirannaal.PirannaalApp
import app.pirannaal.R
import app.pirannaal.data.DarkMode
import app.pirannaal.data.Settings
import app.pirannaal.domain.OccType
import app.pirannaal.domain.Occurrence
import app.pirannaal.ui.Labels
import app.pirannaal.ui.SEP
import app.pirannaal.ui.theme.ThemeColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * The home screen widget: the next day on the lit plate, as the Calendar tab shows it (count, whose day, when),
 * and the few after it as rows. Tapping a day opens that person; anywhere else opens the app.
 *
 * It is redrawn when the data or settings change (PirannaalApp watches them), just after midnight (an alarm
 * that does not wake the phone, so the counts are right the next time the screen is on), at the daily reminder,
 * and when the clock or time zone changes.
 */
class UpcomingWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = Widgets.refresh(context, goAsync())

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) =
        Widgets.refresh(context, goAsync())

    override fun onDisabled(context: Context) = Widgets.cancelMidnight(context)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Widgets.ACTION_MIDNIGHT) Widgets.refresh(context, goAsync()) else super.onReceive(context, intent)
    }
}

object Widgets {
    const val ACTION_MIDNIGHT = "app.pirannaal.WIDGET_MIDNIGHT"
    private const val TAG = "Widgets"
    private val lock = Mutex()

    private fun component(context: Context) = ComponentName(context, UpcomingWidget::class.java)

    private fun ids(context: Context): IntArray =
        runCatching { AppWidgetManager.getInstance(context).getAppWidgetIds(component(context)) }.getOrNull() ?: IntArray(0)

    /** Redraws every placed widget from the current data. Returns at once when none is placed. */
    fun refresh(context: Context, pending: BroadcastReceiver.PendingResult? = null) {
        val app = context.applicationContext
        val ids = ids(app)
        if (ids.isEmpty()) { pending?.finish(); return }
        CoroutineScope(Dispatchers.Default).launch {
            try {
                lock.withLock {
                    val mgr = AppWidgetManager.getInstance(app)
                    val (s, today, list) = load(app)
                    for (id in ids) mgr.updateAppWidget(id, views(app, s, today, list, rows(app, mgr.getAppWidgetOptions(id))))
                    scheduleMidnight(app)
                }
            } catch (t: Throwable) {
                Log.w(TAG, "widget refresh failed", t)
            } finally {
                pending?.finish()
            }
        }
    }

    private suspend fun load(context: Context): Triple<Settings, LocalDate, List<Occurrence>> {
        val app = PirannaalApp.from(context)
        val s = app.settings.value
        val today = LocalDate.now()
        val events = app.db.events().active()
        val list = app.occurrences().between(events, today, today.plusYears(1).minusDays(1)).sortedBy { it.date }.take(4)
        return Triple(s, today, list)
    }

    /** Whether this launcher can add the widget from inside the app (Settings → Home screen widget). */
    fun canPin(context: Context): Boolean = AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported

    /** Asks the launcher to place the widget; its dialog shows the widget with the real days in it. */
    suspend fun requestPin(context: Context) {
        val app = context.applicationContext
        val (s, today, list) = load(app)
        val extras = Bundle().apply { putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW, views(app, s, today, list, 2)) }
        AppWidgetManager.getInstance(app).requestPinAppWidget(component(app), extras, null)
    }

    /**
     * How many rows fit under the plate: the plate needs about 104dp with the widget's padding, each row 36dp.
     * In portrait the widget is its minimum width by its maximum height.
     */
    private fun rows(context: Context, options: Bundle?): Int {
        val landscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val h = options?.getInt(if (landscape) AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT) ?: 0
        if (h <= 0) return 2
        return ((h - 104) / 36).coerceIn(0, 3)
    }

    private fun views(context: Context, s: Settings, today: LocalDate, list: List<Occurrence>, rows: Int): RemoteViews {
        val v = RemoteViews(context.packageName, R.layout.widget_upcoming)
        val labels = Labels(context, s)
        val res = context.resources
        val paint = Paint(context, s, v)
        paint.surfaces()

        val openApp = PendingIntent.getActivity(
            context, 900, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        v.setOnClickPendingIntent(R.id.w_root, openApp)

        val first = list.firstOrNull()
        if (first == null) {
            v.setViewVisibility(R.id.w_count_row, View.GONE)
            v.setTextViewText(R.id.w_title, context.getString(R.string.widget_empty_title))
            v.setTextViewText(R.id.w_date, context.getString(R.string.widget_empty_body))
            v.setOnClickPendingIntent(R.id.w_plate, openApp)
            for (r in ROWS) v.setViewVisibility(r.row, View.GONE)
            return v
        }

        // The plate reads as the Calendar tab's lit tile: today the number is the age when known ("25"), with
        // "Today" in the line under the name; otherwise it is the days to go ("3 days").
        val days = ChronoUnit.DAYS.between(today, first.date).toInt()
        val countToday = first.ordinal.takeIf { days == 0 && first.type == OccType.DATE }
        val word = days == 0 && countToday == null
        v.setViewVisibility(R.id.w_count_row, View.VISIBLE)
        v.setTextViewText(R.id.w_count, countToday?.toString() ?: if (word) labels.relative(0) else days.toString())
        v.setTextViewTextSize(R.id.w_count, TypedValue.COMPLEX_UNIT_SP, if (word) 30f else 40f)
        if (days > 0) {
            v.setViewVisibility(R.id.w_unit, View.VISIBLE)
            v.setTextViewText(R.id.w_unit, res.getQuantityString(R.plurals.days_unit, days))
        } else v.setViewVisibility(R.id.w_unit, View.GONE)
        val title = if (countToday != null) labels.title(first.copy(ordinal = null)) else labels.title(first)
        val detail = buildList {
            if (countToday != null) add(labels.relative(0))
            if (first.type == OccType.PIRANNAAL) add(labels.star(first.event.star!!))
            add(labels.dateNoYear(first.date))
        }.joinToString(SEP)
        v.setTextViewText(R.id.w_title, title)
        v.setTextViewText(R.id.w_date, detail)
        v.setContentDescription(R.id.w_plate, "${labels.relative(days)}: $title, ${labels.dateNoYear(first.date)}")
        v.setOnClickPendingIntent(R.id.w_plate, openPerson(context, first, 0))

        ROWS.forEachIndexed { i, r ->
            val o = list.getOrNull(i + 1)
            if (o == null || i >= rows) { v.setViewVisibility(r.row, View.GONE); return@forEachIndexed }
            val d = ChronoUnit.DAYS.between(today, o.date).toInt()
            v.setViewVisibility(r.row, View.VISIBLE)
            v.setTextViewText(r.title, labels.title(o))
            v.setTextViewText(r.whenText, if (d == 0) labels.relative(0) else "$d\u00A0${res.getQuantityString(R.plurals.days_unit, d)}")
            // Within a week the count takes the accent, as in the app's lists.
            paint.text(r.whenText, if (d in 0..7) paint.accent else paint.muted)
            v.setContentDescription(r.row, "${labels.relative(d)}: ${labels.title(o)}")
            v.setOnClickPendingIntent(r.row, openPerson(context, o, i + 1))
        }
        return v
    }

    private fun openPerson(context: Context, o: Occurrence, slot: Int): PendingIntent = PendingIntent.getActivity(
        context, 910 + slot,
        Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_EVENT_ID, o.event.id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private class Row(val row: Int, val title: Int, val whenText: Int)

    private val ROWS = listOf(
        Row(R.id.w_row1, R.id.w_row1_title, R.id.w_row1_when),
        Row(R.id.w_row2, R.id.w_row2_title, R.id.w_row2_when),
        Row(R.id.w_row3, R.id.w_row3_title, R.id.w_row3_when),
    )

    /**
     * The app's own colours on the widget: its colourway on the plate, and its day/night choice. "By system"
     * hands both colours to the launcher (Android 12+), which switches them with the phone; before that, and
     * for a fixed choice, the colours are set for the mode in force now.
     */
    private class Paint(context: Context, s: Settings, private val v: RemoteViews) {
        private val both = s.darkMode == DarkMode.SYSTEM && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        private val darkNow = when (s.darkMode) {
            DarkMode.DARK -> true
            DarkMode.LIGHT -> false
            DarkMode.SYSTEM -> (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        }
        private val plate = s.themeColor.takeIf { it in ThemeColors } ?: ThemeColors.first()

        class Tone(val light: Int, val dark: Int)

        val ground = Tone(0xFFFFFFFF.toInt(), 0xFF000000.toInt())
        val ink = Tone(0xFF1C1C1E.toInt(), 0xFFF5F5F7.toInt())
        val muted = Tone(0xFF6E6E73.toInt(), 0xFF8E8E93.toInt())
        // On black the colourway is lifted for text, as in the app.
        val accent = Tone(plate, ColorUtils.blendARGB(plate, 0xFFFFFFFF.toInt(), 0.5f))
        private val onPlate = Tone(0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())
        private val onPlateMuted = Tone(0xD1FFFFFF.toInt(), 0xC7FFFFFF.toInt())

        fun surfaces() {
            tint(R.id.w_bg, ground)
            tint(R.id.w_plate_bg, Tone(plate, plate))
            for (id in intArrayOf(R.id.w_count, R.id.w_unit, R.id.w_title)) text(id, onPlate)
            text(R.id.w_date, onPlateMuted)
            for (r in ROWS) { text(r.title, ink); text(r.whenText, muted) }
        }

        fun text(id: Int, c: Tone) = set(id, "setTextColor", c)

        private fun tint(id: Int, c: Tone) = set(id, "setColorFilter", c)

        private fun set(id: Int, method: String, c: Tone) {
            if (both && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) v.setColorInt(id, method, c.light, c.dark)
            else v.setInt(id, method, if (darkNow) c.dark else c.light)
        }
    }

    /** Just after midnight, without waking the phone: delivered then, or as soon as the screen is next on. */
    private fun scheduleMidnight(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val at = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).plusSeconds(30).toInstant().toEpochMilli()
        am.setWindow(AlarmManager.RTC, at, 10 * 60_000L, midnightIntent(context))
    }

    fun cancelMidnight(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(midnightIntent(context))
    }

    private fun midnightIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, 4, Intent(context, UpcomingWidget::class.java).setAction(ACTION_MIDNIGHT),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

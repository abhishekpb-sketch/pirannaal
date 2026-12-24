package app.pirannaal.ui

import android.content.Context
import app.pirannaal.R
import app.pirannaal.astro.AltReason
import app.pirannaal.astro.Choice
import app.pirannaal.astro.DayReason
import app.pirannaal.astro.Malayalam
import app.pirannaal.astro.MalayalamDate
import app.pirannaal.astro.Pirannaal
import app.pirannaal.astro.StarRule
import app.pirannaal.astro.SunCalc
import app.pirannaal.data.Event
import app.pirannaal.data.EventKind
import app.pirannaal.data.NameStyle
import app.pirannaal.data.Settings
import app.pirannaal.domain.OccType
import app.pirannaal.domain.Occurrence
import app.pirannaal.domain.ordinalEn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** All user-facing wording built from data, in the app's language. */
/** Joins parts of a line. The space before the dot never breaks, so a wrapped line never starts with "·". */
const val SEP = "\u00A0· "

class Labels(private val ctx: Context, private val s: Settings) {
    /** Whether the Malayalam calendar (dates, stars, pirannaals) is switched on. */
    val malayalam: Boolean get() = s.malayalam

    val locale: Locale = ctx.resources.configuration.locales[0]
    private val isMl = locale.language == "ml"
    private val zone: ZoneId = s.place.zone

    private fun str(id: Int, vararg args: Any) = ctx.getString(id, *args)
    fun text(id: Int, vararg args: Any): String = ctx.getString(id, *args)

    fun star(i: Int): String {
        val n = Malayalam.stars[i]
        return when {
            isMl -> n.ml
            s.nameStyle == NameStyle.MALAYALAM -> n.ml
            s.nameStyle == NameStyle.BOTH -> "${n.en} (${n.ml})"
            else -> n.en
        }
    }

    fun month(i: Int): String {
        val n = Malayalam.months[i]
        return when {
            isMl -> n.ml
            s.nameStyle == NameStyle.MALAYALAM -> n.ml
            s.nameStyle == NameStyle.BOTH -> "${n.en} (${n.ml})"
            else -> n.en
        }
    }

    /** Keeps a value on one line: spaces inside it become no-break spaces. */
    private fun String.nb() = replace(' ', ' ')

    fun ordinal(n: Int) = if (isMl) "$n-ാം" else ordinalEn(n)

    fun kind(e: Event): String = when (e.eventKind) {
        EventKind.BIRTHDAY -> str(R.string.kind_birthday)
        EventKind.ANNIVERSARY -> str(R.string.kind_anniversary)
        EventKind.OTHER -> e.label.ifBlank { str(R.string.kind_other) }
    }

    fun title(o: Occurrence): String {
        val e = o.event
        val n = e.name.trim()
        val ord = o.ordinal
        return when (e.eventKind) {
            EventKind.BIRTHDAY -> when (o.type) {
                OccType.DATE -> if (ord != null) str(R.string.title_turns, n, ord) else str(R.string.title_birthday, n)
                OccType.PIRANNAAL -> if (ord != null) str(R.string.title_pirannaal_n, n, ordinal(ord)) else str(R.string.title_pirannaal, n)
            }
            EventKind.ANNIVERSARY -> when (o.type) {
                OccType.DATE -> if (ord != null) str(R.string.title_anniv_n, n, ordinal(ord)) else str(R.string.title_anniv, n)
                OccType.PIRANNAAL -> str(R.string.title_naal, n)
            }
            EventKind.OTHER -> when (o.type) {
                OccType.DATE -> if (ord != null) str(R.string.title_other_n, n, kind(e), ord) else str(R.string.title_other, n, kind(e))
                OccType.PIRANNAAL -> str(R.string.title_naal, n)
            }
        }
    }

    fun starInMonth(star: Int, month: Int) = str(R.string.star_in_month, star(star), month(month))

    fun malDate(md: MalayalamDate) = str(R.string.mal_date, month(md.month), md.day, md.meYear)

    fun malDate(p: Pirannaal) = str(R.string.mal_date, month(p.month.month), p.malayalamDay, p.month.meYear)

    // ---------------------------------------------------------------- dates and times

    // Parsing a pattern is slow next to formatting with it, and lists format hundreds of dates while scrolling.
    private val formatters = HashMap<String, DateTimeFormatter>()
    private fun fmt(p: String): DateTimeFormatter = synchronized(formatters) { formatters.getOrPut(p) { DateTimeFormatter.ofPattern(p, locale) } }
    fun dateFull(d: LocalDate): String = d.format(fmt("EEEE, d MMMM yyyy"))
    fun dateMedium(d: LocalDate): String = d.format(fmt("EEE, d MMM yyyy"))
    fun dateNoYear(d: LocalDate): String = d.format(fmt("EEEE, d MMM"))
    fun dateShortNoYear(d: LocalDate): String = d.format(fmt("EEE, d MMM"))
    fun dayMonth(d: LocalDate): String = d.format(fmt("d MMMM"))
    fun dayMonthShort(d: LocalDate): String = d.format(fmt("d MMM"))
    fun monthName(m: Int): String = LocalDate.of(2000, m, 1).format(fmt("MMMM"))
    fun monthShort(m: Int): String = LocalDate.of(2000, m, 1).format(fmt("MMM"))

    fun time(epochSec: Long): String = Instant.ofEpochSecond(epochSec).atZone(zone).format(fmt("h:mm\u00A0a"))
    fun weekdayTime(epochSec: Long): String = Instant.ofEpochSecond(epochSec).atZone(zone).format(fmt("EEE h:mm\u00A0a"))
    fun localDate(epochSec: Long): LocalDate = Instant.ofEpochSecond(epochSec).atZone(zone).toLocalDate()
    fun dayTime(epochSec: Long): String = Instant.ofEpochSecond(epochSec).atZone(zone).format(fmt("EEE d MMM, h:mm\u00A0a"))

    fun duration(sec: Long): String {
        val m = (kotlin.math.abs(sec) + 30) / 60
        return if (m >= 60) str(R.string.duration_hm, m / 60, m % 60) else str(R.string.duration_m, m)
    }

    /** Minutes after midnight as a clock time, e.g. 9:00 AM. */
    fun clock(minuteOfDay: Int): String = java.time.LocalTime.of(minuteOfDay / 60 % 24, minuteOfDay % 60).format(fmt("h:mm\u00A0a"))

    // ---------------------------------------------------------------- reminders

    /** One reminder choice: "1 week before", "1 hour before midnight". */
    fun lead(l: Int): String = when (l) {
        0 -> str(R.string.on_the_day)
        1 -> str(R.string.one_day_before)
        2 -> str(R.string.two_days_before)
        7 -> str(R.string.one_week_before)
        14 -> str(R.string.two_weeks_before)
        app.pirannaal.domain.Lead.EVE_1H -> str(R.string.eve_1h)
        app.pirannaal.domain.Lead.EVE_2H -> str(R.string.eve_2h)
        else -> l.toString()
    }

    fun leads(set: Set<Int>): String =
        if (set.isEmpty()) str(R.string.reminders_off) else app.pirannaal.domain.Lead.ordered(set).joinToString(SEP) { lead(it) }

    /** A person's reminders and where they come from: "Same as everyone: On the day" / "Own reminders: 1 week before". */
    fun personLeads(notify: Boolean, stored: String?, everyone: Set<Int>): String = when {
        !notify -> str(R.string.reminders_off_person)
        app.pirannaal.domain.ReminderPlan.followsEveryone(notify, stored) -> str(R.string.same_as_everyone_is, leads(everyone))
        else -> str(R.string.own_reminders_are, leads(app.pirannaal.domain.Lead.decode(stored).orEmpty()))
    }

    /** "In 1 hour" / "In 25 minutes": how long until midnight when a night-before reminder is shown. */
    fun inTime(minutes: Int): String =
        if (minutes >= 50) ((minutes + 30) / 60).coerceAtLeast(1).let { h -> ctx.resources.getQuantityString(R.plurals.in_hours, h, h) }
        else ctx.resources.getQuantityString(R.plurals.in_minutes, minutes, minutes)

    fun whenShort(days: Int): String = when (days) {
        0 -> str(R.string.today)
        1 -> str(R.string.tomorrow)
        else -> ctx.resources.getQuantityString(R.plurals.in_days, days, days)
    }

    fun relative(days: Int): String = when {
        days == 0 -> str(R.string.today)
        days == 1 -> str(R.string.tomorrow)
        days == -1 -> str(R.string.yesterday)
        days < 0 -> ctx.resources.getQuantityString(R.plurals.days_ago, -days, -days)
        else -> ctx.resources.getQuantityString(R.plurals.in_days_lower, days, days)
    }

    /** Detail lines of a compact row; each line is a list of values that may share the line. */
    fun subtitleParts(o: Occurrence): List<List<String>> = when (o.type) {
        OccType.DATE -> listOf(listOf(dateNoYear(o.date)))
        // Malayalam month and day without the Kollam year (the calendar header carries it).
        OccType.PIRANNAAL -> listOf(
            listOf(star(o.event.star!!), o.pirannaal?.let { "${month(it.month.month)} ${it.malayalamDay}" } ?: month(o.event.malMonth!!)),
            listOf(dateNoYear(o.date)),
        )
    }

    fun subtitle(o: Occurrence): String = when (o.type) {
        OccType.DATE -> dateNoYear(o.date)
        // Compact row: Malayalam month and day without the Kollam year (the calendar header carries it).
        OccType.PIRANNAAL -> "${star(o.event.star!!).nb()} · ${(o.pirannaal?.let { "${month(it.month.month)} ${it.malayalamDay}" } ?: month(o.event.malMonth!!)).nb()}\n${dateNoYear(o.date)}"
    }

    fun notificationText(o: Occurrence): String {
        val base = when (o.type) {
            OccType.DATE -> dateFull(o.date)
            OccType.PIRANNAAL -> "${starInMonth(o.event.star!!, o.event.malMonth!!)} · ${o.pirannaal?.let { malDate(it) } ?: ""} · ${dateFull(o.date)}"
        }
        return if (o.pirannaal?.isCloseCall == true) "$base\n${str(R.string.close_call_short)}" else base
    }

    fun sunriseMode(m: SunCalc.Mode) = when (m) {
        SunCalc.Mode.TRADITIONAL -> str(R.string.sunrise_traditional_short)
        SunCalc.Mode.APPARENT -> str(R.string.sunrise_apparent_short)
    }

    // ---------------------------------------------------------------- explanation

    data class Line(val text: String, val warning: Boolean = false)

    private fun required(p: Pirannaal, sec: Long) = when (p.rules.star) {
        StarRule.SIX_NAZHIKA -> str(R.string.ex_required_six)
        StarRule.TENTH_OF_STAR -> str(R.string.ex_required_tenth, duration(sec))
    }

    /** Step-by-step reasoning, the way an elder would check the panchangam. */
    fun explain(p: Pirannaal): List<Line> {
        val out = ArrayList<Line>()
        val ms = p.month
        val starName = star(p.star)
        out += Line(str(R.string.ex_month, month(ms.month), ms.meYear, dateMedium(ms.firstDay), dateMedium(ms.lastDay)))
        out += Line(
            if (ms.firstDay == ms.sankrantiDay) str(R.string.ex_month_start_same, Malayalam.months[ms.month].alt, dayTime(ms.sankranti))
            else str(R.string.ex_month_start_next, Malayalam.months[ms.month].alt, dayTime(ms.sankranti))
        )
        for (o in p.occurrences) {
            out += Line(str(R.string.ex_star_span, starName, dayTime(o.span.start), dayTime(o.span.end), duration(o.span.durationSec)))
        }
        val c = p.chosen
        val req = required(p, c.requiredSec)
        out += Line(
            when (c.reason) {
                DayReason.AT_SUNRISE -> str(R.string.ex_at_sunrise, dateNoYear(c.day), time(c.decidingSunrise!!), starName, duration(c.afterSunriseSec!!), req)
                DayReason.ENDS_SOON_PREVIOUS_DAY -> str(R.string.ex_ends_soon, dateNoYear(c.day.plusDays(1)), time(c.decidingSunrise!!), starName, duration(c.afterSunriseSec!!), req, dateNoYear(c.day))
                DayReason.BETWEEN_SUNRISES -> str(R.string.ex_between, starName, dateNoYear(c.day))
                DayReason.TWO_SUNRISES_SECOND -> str(R.string.ex_two_second, starName, duration(c.afterSunriseSec!!), dateNoYear(c.day), req)
                DayReason.TWO_SUNRISES_FIRST -> str(R.string.ex_two_first, starName, duration(c.afterSunriseSec!!), req, dateNoYear(c.day))
            }
        )
        if (p.occurrences.size == 2) {
            val a = dateNoYear(p.occurrences[0].day)
            val b = dateNoYear(p.occurrences[1].day)
            out += Line(
                when (p.choice) {
                    Choice.SECOND_OF_TWO -> str(R.string.ex_twice_second, starName, a, b)
                    Choice.FIRST_OF_TWO_SANKRANTI -> str(R.string.ex_twice_first_sankranti, starName, a, b, dayTime(ms.nextSankranti))
                    Choice.FIRST_OF_TWO_BY_SETTING -> str(R.string.ex_twice_setting_first, starName, a, b)
                    Choice.SECOND_OF_TWO_BY_SETTING -> str(R.string.ex_twice_setting_second, starName, a, b)
                    Choice.ONLY -> ""
                }
            )
        }
        for (alt in p.alternatives) {
            val d = dateNoYear(alt.date)
            out += Line(
                when (alt.reason) {
                    AltReason.CLOSE_MARGIN -> str(R.string.alt_close, duration(c.marginSec ?: 0), d)
                    AltReason.OTHER_STAR_RULE -> if (p.rules.star == StarRule.SIX_NAZHIKA) str(R.string.alt_rule_tenth, d) else str(R.string.alt_rule_six, d)
                    AltReason.OTHER_SUNRISE -> if (p.rules.sunrise == SunCalc.Mode.TRADITIONAL) str(R.string.alt_sunrise_apparent, d) else str(R.string.alt_sunrise_traditional, d)
                    AltReason.SANKRANTI_CLOSE -> str(R.string.alt_sankranti, d)
                },
                warning = true,
            )
        }
        out += Line(str(R.string.ex_place, s.place.name, sunriseMode(p.rules.sunrise)))
        return out
    }
}

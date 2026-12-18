package app.pirannaal.astro

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/** Where the sunrise is taken. Kerala practice: the place where the pirannaal is celebrated. */
data class Place(val name: String, val lat: Double, val lon: Double, val zoneId: String) {
    val zone: ZoneId get() = ZoneId.of(zoneId)
}

enum class StarRule {
    /** Star must last 6 nazhika (2 h 24 min) after sunrise — Kalakaumudi, Neram, Uthara, most panchangams. */
    SIX_NAZHIKA,
    /** Star must last one-tenth of its own length after sunrise (6 of its 60 nazhika) — Manorama's wording. */
    TENTH_OF_STAR,
}

enum class TwiceRule {
    /** Kerala rule: take the second, unless the next month's sankranti touches it (then the first). */
    SECOND_UNLESS_SANKRANTI,
    ALWAYS_FIRST,
    ALWAYS_SECOND,
}

data class Rules(
    val sunrise: SunCalc.Mode = SunCalc.Mode.TRADITIONAL,
    val star: StarRule = StarRule.SIX_NAZHIKA,
    val twice: TwiceRule = TwiceRule.SECOND_UNLESS_SANKRANTI,
)

/** One Malayalam month as observed at a place. Days are local civil dates, inclusive. */
data class MonthSpan(
    val meYear: Int,
    val month: Int,
    val sankranti: Long,
    val sankrantiDay: LocalDate,
    /** sunrise + 3/5 of daytime on the sankranti day: a sankranti before this starts the month that day. */
    val cutoff: Long,
    val firstDay: LocalDate,
    val lastDay: LocalDate,
    val nextSankranti: Long,
) {
    val length: Int get() = (lastDay.toEpochDay() - firstDay.toEpochDay() + 1).toInt()
    operator fun contains(d: LocalDate) = !d.isBefore(firstDay) && !d.isAfter(lastDay)
    fun dayNumber(d: LocalDate) = (d.toEpochDay() - firstDay.toEpochDay() + 1).toInt()
}

data class MalayalamDate(val meYear: Int, val month: Int, val day: Int)

enum class DayReason {
    /** The star is running at sunrise and lasts long enough after it. */
    AT_SUNRISE,
    /** The star begins and ends between two sunrises: kept on the day it began. */
    BETWEEN_SUNRISES,
    /** The star is at sunrise but ends too soon after it, so the day before is kept. */
    ENDS_SOON_PREVIOUS_DAY,
    /** The star covers two sunrises and lasts long enough after the second: second day kept. */
    TWO_SUNRISES_SECOND,
    /** The star covers two sunrises but ends too soon after the second: first day kept. */
    TWO_SUNRISES_FIRST,
}

/** Which calendar day "owns" one occurrence of a star, and why. */
data class Ownership(
    val span: StarSpan,
    val day: LocalDate,
    val reason: DayReason,
    /** The last sunrise inside the star (the one the 6-nazhika test is made against), if any. */
    val decidingSunrise: Long?,
    /** How long the star runs after [decidingSunrise], in seconds. */
    val afterSunriseSec: Long?,
    val requiredSec: Long,
) {
    val marginSec: Long? get() = afterSunriseSec?.let { it - requiredSec }
}

enum class Choice { ONLY, SECOND_OF_TWO, FIRST_OF_TWO_SANKRANTI, FIRST_OF_TWO_BY_SETTING, SECOND_OF_TWO_BY_SETTING }

enum class AltReason { CLOSE_MARGIN, OTHER_STAR_RULE, OTHER_SUNRISE, SANKRANTI_CLOSE }

data class Alternative(val date: LocalDate, val reason: AltReason)

data class Pirannaal(
    val date: LocalDate,
    val star: Int,
    val month: MonthSpan,
    val chosen: Ownership,
    /** Every occurrence of the star whose day falls in this month (1 or 2), in order. */
    val occurrences: List<Ownership>,
    val choice: Choice,
    val rules: Rules,
    /** Dates that a panchangam using a slightly different convention might print instead. */
    val alternatives: List<Alternative>,
) {
    val isCloseCall: Boolean get() = alternatives.isNotEmpty()
    val malayalamDay: Int get() = month.dayNumber(date)
}

/**
 * Computes pirannaal (Malayalam star birthday) dates the way Kerala panchangams do:
 *
 *  1. Malayalam month: begins on the day of the sankranti if the sankranti happens before 3/5 of
 *     that day's daytime has passed; otherwise on the next day.
 *  2. The birth star's day in that month: the day whose sunrise the star is running at, provided it
 *     lasts 6 nazhika (2 h 24 m) after sunrise; otherwise the day before (the day it began).
 *  3. If the star comes twice in the month, the second is taken, unless the next month's sankranti
 *     falls inside that second star — then the first.
 *
 * Sources: Malayala Manorama, Kalakaumudi, Neram, Uthara masapanchangam (Kollam).
 */
class PirannaalEngine(private val tables: EphemerisTables, val place: Place) {

    private val zone = place.zone
    private val sunriseCache = ConcurrentHashMap<Long, Long>()
    private val monthCache = ConcurrentHashMap<String, MonthSpan>()

    fun sunrise(d: LocalDate, mode: SunCalc.Mode): Long =
        sunriseCache.getOrPut(d.toEpochDay() * 2 + mode.ordinal) {
            SunCalc.sunrise(d, place.lat, place.lon, zone, mode)
        }

    fun sunset(d: LocalDate, mode: SunCalc.Mode): Long =
        SunCalc.sunset(d, place.lat, place.lon, zone, mode)

    fun localDate(epochSec: Long): LocalDate = Instant.ofEpochSecond(epochSec).atZone(zone).toLocalDate()

    // ---------------------------------------------------------------- Malayalam months

    private fun monthStartDay(sankranti: Long, mode: SunCalc.Mode): Pair<LocalDate, Long> {
        val d = localDate(sankranti)
        val sr = sunrise(d, mode)
        val ss = sunset(d, mode)
        val cutoff = sr + (ss - sr) * 3 / 5
        return Pair(if (sankranti < cutoff) d else d.plusDays(1), cutoff)
    }

    private fun spanFromSankranti(s: Sankranti, mode: SunCalc.Mode): MonthSpan {
        val month = Malayalam.monthOfSign(s.sign)
        val (first, cutoff) = monthStartDay(s.time, mode)
        val next = tables.following(s)
        val (nextFirst, _) = monthStartDay(next.time, mode)
        val gYear = localDate(s.time).year
        val meYear = if (month <= 4) gYear - 824 else gYear - 825
        return MonthSpan(meYear, month, s.time, localDate(s.time), cutoff, first, nextFirst.minusDays(1), next.time)
    }

    /** Malayalam month [month] (0 = Chingam) of Kollam-era year [meYear]. */
    fun monthSpan(meYear: Int, month: Int, mode: SunCalc.Mode = SunCalc.Mode.TRADITIONAL): MonthSpan =
        monthCache.getOrPut("$meYear/$month/${mode.ordinal}") {
            val sign = Malayalam.signOfMonth(month)
            val gYear = if (month <= 4) meYear + 824 else meYear + 825
            val gMonth = (sign + 3) % 12 + 1
            val t0 = LocalDate.of(gYear, gMonth, 1).atStartOfDay(ZoneId.of("UTC")).toEpochSecond()
            spanFromSankranti(tables.nextSankranti(sign, t0), mode)
        }

    /** The Malayalam month that civil date [d] belongs to. */
    fun monthSpanContaining(d: LocalDate, mode: SunCalc.Mode = SunCalc.Mode.TRADITIONAL): MonthSpan {
        val noon = d.atTime(12, 0).atZone(zone).toEpochSecond()
        var s = tables.sankrantiAtOrBefore(noon)
        var span = spanFromSankranti(s, mode)
        if (d.isBefore(span.firstDay)) {
            s = tables.sankrantiAtOrBefore(s.time - 1)
            span = spanFromSankranti(s, mode)
        } else if (d.isAfter(span.lastDay)) {
            span = spanFromSankranti(tables.following(s), mode)
        }
        return span
    }

    /**
     * The Malayalam month someone born on civil date [d] was born in. The Malayalam day starts at
     * sunrise, so the hours before it still belong to the previous date: on the day a month begins, a
     * birth before sunrise falls in the old month. Without the birth time [at] that day gives two
     * months (the old one first); every other day, and any day with the time known, gives one.
     */
    fun birthMonths(d: LocalDate, mode: SunCalc.Mode = SunCalc.Mode.TRADITIONAL, at: Long? = null): List<Int> {
        val early = monthSpanContaining(d.minusDays(1), mode).month
        val late = monthSpanContaining(d, mode).month
        return when {
            early == late -> listOf(late)
            at != null -> listOf(if (at < sunrise(d, mode)) early else late)
            else -> listOf(early, late)
        }
    }

    fun malayalamDate(d: LocalDate, mode: SunCalc.Mode = SunCalc.Mode.TRADITIONAL): MalayalamDate {
        val s = monthSpanContaining(d, mode)
        return MalayalamDate(s.meYear, s.month, s.dayNumber(d))
    }

    // ---------------------------------------------------------------- stars and days

    /** The star running at sunrise on [d], and every star that runs during that civil day. */
    fun starsOnDay(d: LocalDate): List<StarSpan> {
        val a = d.atStartOfDay(zone).toEpochSecond()
        val b = d.plusDays(1).atStartOfDay(zone).toEpochSecond()
        return tables.spansBetween(a, b)
    }

    fun starAt(epochSec: Long): StarSpan = tables.occurrenceAt(epochSec)

    fun starAtSunrise(d: LocalDate, mode: SunCalc.Mode = SunCalc.Mode.TRADITIONAL): StarSpan =
        tables.occurrenceAt(sunrise(d, mode))

    /** Decide which day one occurrence of a star belongs to. */
    fun ownership(span: StarSpan, rules: Rules): Ownership {
        val required = when (rules.star) {
            StarRule.SIX_NAZHIKA -> SIX_NAZHIKA_SEC
            StarRule.TENTH_OF_STAR -> span.durationSec / 10
        }
        val dStart = localDate(span.start)
        val dEnd = localDate(span.end)
        val sunriseDays = ArrayList<LocalDate>(2)
        var d = dStart.minusDays(1)
        while (!d.isAfter(dEnd.plusDays(1))) {
            if (sunrise(d, rules.sunrise) in span) sunriseDays += d
            d = d.plusDays(1)
        }
        if (sunriseDays.isEmpty()) {
            val day = if (sunrise(dStart, rules.sunrise) <= span.start) dStart else dStart.minusDays(1)
            return Ownership(span, day, DayReason.BETWEEN_SUNRISES, null, null, required)
        }
        val last = sunriseDays.last()
        val sr = sunrise(last, rules.sunrise)
        val after = span.end - sr
        val two = sunriseDays.size >= 2
        return if (after >= required) {
            Ownership(span, last, if (two) DayReason.TWO_SUNRISES_SECOND else DayReason.AT_SUNRISE, sr, after, required)
        } else {
            Ownership(span, last.minusDays(1), if (two) DayReason.TWO_SUNRISES_FIRST else DayReason.ENDS_SOON_PREVIOUS_DAY, sr, after, required)
        }
    }

    // ---------------------------------------------------------------- pirannaal

    private data class Core(val month: MonthSpan, val occ: List<Ownership>, val chosen: Ownership, val choice: Choice)

    private fun core(meYear: Int, month: Int, star: Int, rules: Rules): Core? {
        val ms = monthSpan(meYear, month, rules.sunrise)
        val from = sunrise(ms.firstDay, rules.sunrise) - 3 * DAY
        val to = sunrise(ms.lastDay.plusDays(1), rules.sunrise) + 3 * DAY
        val occ = tables.spansBetween(from, to)
            .filter { it.star == star }
            .map { ownership(it, rules) }
            .filter { it.day in ms }
            .sortedBy { it.day }
        if (occ.isEmpty()) return null
        if (occ.size == 1) return Core(ms, occ, occ[0], Choice.ONLY)
        val first = occ.first()
        val second = occ.last()
        return when (rules.twice) {
            TwiceRule.ALWAYS_FIRST -> Core(ms, occ, first, Choice.FIRST_OF_TWO_BY_SETTING)
            TwiceRule.ALWAYS_SECOND -> Core(ms, occ, second, Choice.SECOND_OF_TWO_BY_SETTING)
            TwiceRule.SECOND_UNLESS_SANKRANTI ->
                if (ms.nextSankranti >= second.span.start && ms.nextSankranti <= second.span.end)
                    Core(ms, occ, first, Choice.FIRST_OF_TWO_SANKRANTI)
                else Core(ms, occ, second, Choice.SECOND_OF_TWO)
        }
    }

    /** The pirannaal for [star] in Malayalam month [month] of Kollam year [meYear]; null if out of range. */
    fun pirannaal(meYear: Int, month: Int, star: Int, rules: Rules = Rules()): Pirannaal? {
        val c = try { core(meYear, month, star, rules) } catch (_: OutOfRangeException) { null } ?: return null

        val alts = LinkedHashMap<LocalDate, AltReason>()
        // 1) Other common conventions (1/10-of-star rule, visible-sunrise definition).
        for (mode in SunCalc.Mode.entries) for (sr in StarRule.entries) {
            if (mode == rules.sunrise && sr == rules.star) continue
            val other = try { core(meYear, month, star, rules.copy(sunrise = mode, star = sr)) } catch (_: OutOfRangeException) { null }
            val od = other?.chosen?.day ?: continue
            if (od != c.chosen.day && od !in alts) {
                alts[od] = if (sr != rules.star) AltReason.OTHER_STAR_RULE else AltReason.OTHER_SUNRISE
            }
        }
        // 2) A margin of a few minutes is within the differences between panchangams.
        val margin = c.chosen.marginSec
        if (margin != null && abs(margin) < CLOSE_CALL_SEC) {
            val other = if (margin >= 0) c.chosen.day.minusDays(1) else c.chosen.day.plusDays(1)
            if (other in c.month && other !in alts) alts[other] = AltReason.CLOSE_MARGIN
        }
        // 3) The sankranti test of a star that comes twice is close.
        if (c.occ.size == 2 && rules.twice == TwiceRule.SECOND_UNLESS_SANKRANTI) {
            val s = c.occ.last().span
            val near = minOf(abs(c.month.nextSankranti - s.start), abs(c.month.nextSankranti - s.end))
            if (near < CLOSE_CALL_SEC) {
                val other = if (c.chosen == c.occ.first()) c.occ.last().day else c.occ.first().day
                if (other !in alts) alts[other] = AltReason.SANKRANTI_CLOSE
            }
        }
        return Pirannaal(
            date = c.chosen.day, star = star, month = c.month, chosen = c.chosen, occurrences = c.occ,
            choice = c.choice, rules = rules,
            alternatives = alts.entries.sortedBy { it.key }.map { Alternative(it.key, it.value) },
        )
    }

    /** Every pirannaal whose date falls in [from, to] (inclusive). */
    fun pirannaalsBetween(month: Int, star: Int, from: LocalDate, to: LocalDate, rules: Rules = Rules()): List<Pirannaal> {
        val out = ArrayList<Pirannaal>()
        for (me in (from.year - 826)..(to.year - 823)) {
            val p = pirannaal(me, month, star, rules) ?: continue
            if (!p.date.isBefore(from) && !p.date.isAfter(to)) out += p
        }
        return out
    }

    /** Kollam year in which a person born on [dob] in Malayalam month [month] was born. */
    fun birthMeYear(dob: LocalDate, month: Int, mode: SunCalc.Mode = SunCalc.Mode.TRADITIONAL): Int? = try {
        val ms = monthSpanContaining(dob, mode)
        if (ms.month == month) ms.meYear
        else listOf(ms.meYear - 1, ms.meYear, ms.meYear + 1).minByOrNull { y ->
            abs(monthSpan(y, month, mode).firstDay.toEpochDay() - dob.toEpochDay())
        }
    } catch (_: OutOfRangeException) { null }

    companion object {
        const val DAY = 86_400L
        const val SIX_NAZHIKA_SEC = 6 * 24 * 60L
        /** Margins under 10 minutes are flagged: panchangams differ by a few minutes in sunrise and star times. */
        const val CLOSE_CALL_SEC = 10 * 60L

        fun currentMeYear(today: LocalDate): Int =
            if (today.monthValue > 8 || (today.monthValue == 8 && today.dayOfMonth >= 17)) today.year - 824 else today.year - 825
    }
}

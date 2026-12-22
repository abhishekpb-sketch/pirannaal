package app.pirannaal.domain

import app.pirannaal.astro.PirannaalEngine
import app.pirannaal.astro.Pirannaal
import app.pirannaal.astro.Rules
import app.pirannaal.data.Event
import java.time.LocalDate
import java.time.MonthDay
import java.util.concurrent.ConcurrentHashMap

enum class OccType { DATE, PIRANNAAL }

/** One celebration of an event on a calendar day. */
data class Occurrence(
    val event: Event,
    val date: LocalDate,
    val type: OccType,
    /** How many years (birthday number, anniversary number), when the start year is known. */
    val ordinal: Int?,
    val pirannaal: Pirannaal? = null,
) {
    val key: String get() = "${event.id}-${type.name}-$date"
}

/**
 * Turns events into dated occurrences using the pirannaal engine and the chosen rules. With [pirannaals] off
 * (the Malayalam calendar switched off), only English dates are given: no list, reminder or export shows a
 * pirannaal, though the event keeps its month and star.
 */
class Occurrences(private val engine: PirannaalEngine, private val rules: Rules, private val pirannaals: Boolean = true) {

    private val birthMe = ConcurrentHashMap<String, Int>()
    private val pirannaalCache = ConcurrentHashMap<String, List<Pirannaal>>()

    /** English-date occurrence in a given year (29 Feb is kept on 28 Feb in other years). */
    fun dateIn(e: Event, year: Int): LocalDate? {
        val d = e.day ?: return null
        val m = e.month ?: return null
        return if (m == 2 && d == 29 && !java.time.Year.isLeap(year.toLong())) LocalDate.of(year, 2, 28)
        else runCatching { LocalDate.of(year, m, d) }.getOrNull()
    }

    private fun pirannaals(e: Event, from: LocalDate, to: LocalDate): List<Pirannaal> {
        val star = e.star ?: return emptyList()
        val month = e.malMonth ?: return emptyList()
        val key = "$star/$month/$from/$to"
        return pirannaalCache.getOrPut(key) { engine.pirannaalsBetween(month, star, from, to, rules) }
    }

    fun birthMeYear(e: Event): Int? {
        val dob = e.fullDate ?: return null
        val month = e.malMonth ?: return null
        val key = "$dob/$month"
        birthMe[key]?.let { return it }
        return engine.birthMeYear(dob, month, rules.sunrise)?.also { birthMe[key] = it }
    }

    fun between(events: List<Event>, from: LocalDate, to: LocalDate, includeOff: Boolean = false): List<Occurrence> {
        val out = ArrayList<Occurrence>()
        for (e in events) {
            if (e.hasDate && (e.trackDate || includeOff)) {
                for (y in from.year..to.year) {
                    val d = dateIn(e, y) ?: continue
                    if (d.isBefore(from) || d.isAfter(to)) continue
                    val ord = e.year?.let { y - it }?.takeIf { it > 0 }
                    out += Occurrence(e, d, OccType.DATE, ord)
                }
            }
            if (pirannaals && e.hasPirannaal && (e.trackPirannaal || includeOff)) {
                val bm = birthMeYear(e)
                for (p in pirannaals(e, from, to)) {
                    val ord = bm?.let { p.month.meYear - it }?.takeIf { it > 0 }
                    out += Occurrence(e, p.date, OccType.PIRANNAAL, ord, p)
                }
            }
        }
        out.sortWith(compareBy<Occurrence> { it.date }.thenBy { it.event.name.lowercase() })
        return out
    }

    /** The next occurrence of each kind on or after [from], looking up to ~13 months ahead. */
    fun next(e: Event, from: LocalDate, includeOff: Boolean = true): List<Occurrence> =
        between(listOf(e), from, from.plusDays(400), includeOff)
            .groupBy { it.type }.values.map { it.first() }.sortedBy { it.date }

    /** Upcoming occurrences over the next [years] years (both kinds), for the details screen. */
    fun upcoming(e: Event, from: LocalDate, years: Int): List<Occurrence> =
        between(listOf(e), from, from.plusYears(years.toLong()), includeOff = true)
}

object Zodiac {
    data class Sign(val name: String, val symbol: String)

    private val signs = listOf(
        MonthDay.of(1, 20) to Sign("Aquarius", "♒"), MonthDay.of(2, 19) to Sign("Pisces", "♓"),
        MonthDay.of(3, 21) to Sign("Aries", "♈"), MonthDay.of(4, 20) to Sign("Taurus", "♉"),
        MonthDay.of(5, 21) to Sign("Gemini", "♊"), MonthDay.of(6, 21) to Sign("Cancer", "♋"),
        MonthDay.of(7, 23) to Sign("Leo", "♌"), MonthDay.of(8, 23) to Sign("Virgo", "♍"),
        MonthDay.of(9, 23) to Sign("Libra", "♎"), MonthDay.of(10, 23) to Sign("Scorpio", "♏"),
        MonthDay.of(11, 22) to Sign("Sagittarius", "♐"), MonthDay.of(12, 22) to Sign("Capricorn", "♑"),
    )

    fun western(month: Int, day: Int): Sign {
        val md = MonthDay.of(month, day)
        var result = signs.last().second // Capricorn wraps around the new year
        for ((start, sign) in signs) if (!md.isBefore(start)) result = sign
        return result
    }

    private val animals = listOf(
        "Rat" to "🐀", "Ox" to "🐂", "Tiger" to "🐅", "Rabbit" to "🐇", "Dragon" to "🐉", "Snake" to "🐍",
        "Horse" to "🐎", "Goat" to "🐐", "Monkey" to "🐒", "Rooster" to "🐓", "Dog" to "🐕", "Pig" to "🐖",
    )

    /**
     * Chinese zodiac animal (1900 = Rat). The year is taken to turn at Lichun, the start of spring
     * (4 February), as in Chinese almanacs; people born before it get the previous year's animal.
     */
    fun chinese(year: Int, month: Int, day: Int): Sign {
        val y = if (month == 1 || (month == 2 && day < 4)) year - 1 else year
        val (n, s) = animals[Math.floorMod(y - 1900, 12)]
        return Sign(n, s)
    }
}

fun ordinalEn(n: Int): String {
    val suffix = if (n % 100 in 11..13) "th" else when (n % 10) { 1 -> "st"; 2 -> "nd"; 3 -> "rd"; else -> "th" }
    return "$n$suffix"
}

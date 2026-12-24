package app.pirannaal.domain

import app.pirannaal.data.Event
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/**
 * When to be reminded of a date, as one number:
 * - 0 or more: that many days before, at the reminder time (0 = on the day). A week or two ahead
 *   leaves time to order a gift.
 * - negative: that many minutes before midnight on the evening before, for people you wish at 12.
 */
object Lead {
    const val ON_DAY = 0
    const val EVE_1H = -60
    const val EVE_2H = -120

    /** Offered in this order everywhere (nearest first). */
    val DAYS = listOf(0, 1, 2, 7, 14)
    val EVES = listOf(EVE_1H, EVE_2H)
    val ALL = DAYS + EVES

    fun isEve(lead: Int) = lead < 0

    /** Stored form: "0,7,-60". The empty string is a valid choice (no reminders). */
    fun encode(leads: Set<Int>): String = ALL.filter { it in leads }.joinToString(",")

    /** Null when nothing is stored (follow the default). Unknown numbers are dropped. */
    fun decode(stored: String?): Set<Int>? = stored?.split(',')?.mapNotNull { it.trim().toIntOrNull() }?.let(::normalize)

    /**
     * Keeps only offered choices. 3 and 30 days were offered in 1.1.0 and are no longer: they become the
     * nearest remaining ones (2 days, 2 weeks), so nobody silently loses a reminder.
     */
    fun normalize(leads: Iterable<Int>): Set<Int> =
        leads.map { when (it) { 3 -> 2; 30 -> 14; else -> it } }.filter { it in ALL }.toSet()

    /** In display order. */
    fun ordered(leads: Set<Int>): List<Int> = ALL.filter { it in leads }
}

/** Which reminders go off when. Pure logic, so it can be tested without a phone. */
object ReminderPlan {

    /**
     * Whether this person goes by the setting for everyone. Reminders of their own count as their own even when
     * they happen to match it today, so changing the setting for everyone later never changes them.
     */
    fun followsEveryone(notify: Boolean, stored: String?): Boolean = notify && stored == null

    /** What to keep for a person given [own] reminders; null puts them back on the setting for everyone. */
    fun storedFor(own: Set<Int>?): String? = own?.takeIf { it.isNotEmpty() }?.let(Lead::encode)

    /** Their own choice of nothing at all is what "off for this person" means. */
    fun notifyFor(own: Set<Int>?): Boolean = own == null || own.isNotEmpty()

    /** The leads that apply to one person: none if their reminders are off, else their own or the default. */
    fun leadsFor(e: Event, default: Set<Int>): Set<Int> =
        if (!e.notify) emptySet() else Lead.decode(e.reminders) ?: default

    /** The furthest days-ahead lead anyone uses, or -1 if nobody has a day reminder. */
    fun maxDaysAhead(events: List<Event>, default: Set<Int>): Int =
        events.maxOfOrNull { e -> leadsFor(e, default).filterNot(Lead::isEve).maxOrNull() ?: -1 } ?: -1

    /** Occurrences to announce at the reminder time on [today]: those exactly one of the person's leads away. */
    fun dueOn(today: LocalDate, occ: List<Occurrence>, default: Set<Int>): List<Occurrence> =
        occ.filter { o ->
            val days = ChronoUnit.DAYS.between(today, o.date).toInt()
            days >= 0 && days in leadsFor(o.event, default)
        }

    /** A night-before reminder: at [at] (local time), [minutes] before the day of [occ] begins. */
    data class Eve(val at: LocalDateTime, val occ: Occurrence, val minutes: Int)

    /** Every night-before reminder for these occurrences, earliest first. */
    fun eves(occ: List<Occurrence>, default: Set<Int>): List<Eve> =
        occ.flatMap { o ->
            leadsFor(o.event, default).filter(Lead::isEve).map { lead ->
                Eve(o.date.atStartOfDay().plusMinutes(lead.toLong()), o, -lead)
            }
        }.sortedBy { it.at }

    /**
     * Night-before reminders to show now: due by [now] (with a minute's grace for the alarm), not shown
     * before (after [doneUpTo]), and the day itself not yet begun. One per occurrence: the latest.
     */
    fun evesDue(eves: List<Eve>, now: LocalDateTime, doneUpTo: LocalDateTime): List<Eve> =
        eves.filter { !it.at.isAfter(now.plusMinutes(1)) && it.at.isAfter(doneUpTo) && now.isBefore(it.occ.date.atStartOfDay()) }
            .groupBy { it.occ.key }.values.map { group -> group.maxBy { it.at } }

    /** The next night-before reminder still to come after [now]. */
    fun nextEve(eves: List<Eve>, now: LocalDateTime): Eve? = eves.firstOrNull { it.at.isAfter(now.plusMinutes(1)) }
}

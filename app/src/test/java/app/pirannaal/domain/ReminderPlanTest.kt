package app.pirannaal.domain

import app.pirannaal.data.Event
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class ReminderPlanTest {

    private val default = setOf(0, 1)
    private fun person(id: Long, reminders: String? = null, notify: Boolean = true) =
        Event(id = id, name = "P$id", day = 20, month = 12, color = 0, reminders = reminders, notify = notify)
    private fun on(e: Event, d: LocalDate) = Occurrence(e, d, OccType.DATE, null)

    @Test fun storedFormRoundTrips() {
        assertEquals("0,7,14,-60,-120", Lead.encode(setOf(-120, 14, 0, -60, 7)))
        assertEquals(setOf(0, 7, 14, -60, -120), Lead.decode("0,7,14,-60,-120"))
        assertNull(Lead.decode(null))
        // Empty is a real choice (no reminders), unlike null (follow the default).
        assertEquals(emptySet<Int>(), Lead.decode(""))
        // Unknown numbers from a future or hand-edited backup are ignored.
        assertEquals(setOf(7), Lead.decode("7, 5, x"))
        // 3 and 30 days (offered in 1.1.0) move to the nearest remaining choices instead of vanishing.
        assertEquals(setOf(0, 2, 14), Lead.decode("0,3,30"))
        assertEquals(setOf(1, 2), Lead.normalize(listOf(1, 3)))
    }

    @Test fun personFollowsDefaultUntilTheyHaveTheirOwn() {
        assertEquals(default, ReminderPlan.leadsFor(person(1), default))
        assertEquals(setOf(14), ReminderPlan.leadsFor(person(1, "14"), default))
        assertEquals(emptySet<Int>(), ReminderPlan.leadsFor(person(1, "14", notify = false), default))
    }

    @Test fun changingTheSettingForEveryoneMovesOnlyThoseWhoFollowIt() {
        fun saved(id: Long, own: Set<Int>?) = person(id, ReminderPlan.storedFor(own), ReminderPlan.notifyFor(own))
        val follower = saved(1, null)
        val matching = saved(2, default)      // chose for themselves what everyone happens to have
        val ownWeek = saved(3, setOf(7))
        val off = saved(4, emptySet())
        assertEquals(listOf(true, false, false, false), listOf(follower, matching, ownWeek, off).map { ReminderPlan.followsEveryone(it.notify, it.reminders) })

        val changed = setOf(0, 1, 7)
        assertEquals(changed, ReminderPlan.leadsFor(follower, changed))
        assertEquals(default, ReminderPlan.leadsFor(matching, changed))
        assertEquals(setOf(7), ReminderPlan.leadsFor(ownWeek, changed))
        assertEquals(emptySet<Int>(), ReminderPlan.leadsFor(off, changed))

        // A week ahead, only the follower and the person with their own week are announced.
        val day = LocalDate.of(2026, 12, 20)
        val occ = listOf(follower, matching, ownWeek, off).map { on(it, day) }
        assertEquals(listOf(1L, 3L), ReminderPlan.dueOn(day.minusDays(7), occ, changed).map { it.event.id })
        // Turning everyone's reminders off leaves the people with their own alone.
        assertEquals(listOf(2L), ReminderPlan.dueOn(day, occ, emptySet()).map { it.event.id })
        // Back to the setting for everyone.
        assertEquals(changed, ReminderPlan.leadsFor(saved(3, null), changed))
    }

    @Test fun importedPeopleFollowTheDefault() {
        // Imports never set reminders of their own, so they get whatever Settings says (on the day and the
        // day before, unless changed). Screenshot and contact imports build the same Event(name, date) shape.
        val imported = app.pirannaal.io.DataIO.fromCsv("name,date\nAsha,2000-03-04\nRavi,1995-11-16")
        assertEquals(2, imported.size)
        for (e in imported) assertEquals(default, ReminderPlan.leadsFor(e, default))
        val fromShot = Event(name = "From a screenshot", day = 16, month = 11, color = 0)
        assertEquals(default, ReminderPlan.leadsFor(fromShot, default))
    }

    @Test fun dailyCheckUsesEachPersonsDays() {
        val today = LocalDate.of(2026, 12, 6)
        val gift = person(1, "0,14")          // wants two weeks to get a gift
        val usual = person(2)                  // default: on the day and the day before
        val occ = listOf(
            on(gift, LocalDate.of(2026, 12, 20)),  // 14 days away
            on(usual, LocalDate.of(2026, 12, 20)), // 14 days away: not for this one
            on(usual, LocalDate.of(2026, 12, 7)),  // tomorrow
            on(gift, LocalDate.of(2026, 12, 7)),   // tomorrow: not for this one
        )
        val due = ReminderPlan.dueOn(today, occ, default)
        assertEquals(listOf(1L to LocalDate.of(2026, 12, 20), 2L to LocalDate.of(2026, 12, 7)), due.map { it.event.id to it.date })
        assertEquals(14, ReminderPlan.maxDaysAhead(listOf(gift, usual), default))
        assertEquals(-1, ReminderPlan.maxDaysAhead(listOf(person(3, "-60")), default))
    }

    @Test fun midnightRemindersComeTheNightBefore() {
        val e = person(1, "0,-60,-120")
        val eves = ReminderPlan.eves(listOf(on(e, LocalDate.of(2026, 12, 20))), default)
        assertEquals(
            listOf(LocalDateTime.of(2026, 12, 19, 22, 0) to 120, LocalDateTime.of(2026, 12, 19, 23, 0) to 60),
            eves.map { it.at to it.minutes },
        )
        // The 10 PM alarm shows the 2-hour reminder only; the 11 PM one is next.
        val at10 = LocalDateTime.of(2026, 12, 19, 22, 0, 2)
        val due10 = ReminderPlan.evesDue(eves, at10, at10.minusHours(3))
        assertEquals(listOf(120), due10.map { it.minutes })
        assertEquals(LocalDateTime.of(2026, 12, 19, 23, 0), ReminderPlan.nextEve(eves, at10)?.at)
        // After 10 PM was shown, opening the app at 10:30 shows nothing again.
        assertTrue(ReminderPlan.evesDue(eves, at10.plusMinutes(30), at10.plusMinutes(1)).isEmpty())
    }

    @Test fun missedMidnightReminderIsShownLateButNeverAfterMidnight() {
        val e = person(1, "-60,-120")
        val eves = ReminderPlan.eves(listOf(on(e, LocalDate.of(2026, 12, 20))), default)
        val lastRun = LocalDateTime.of(2026, 12, 19, 21, 0)
        // Phone was off at 10 and 11; switched on at 11:20: one reminder (the latest), not two.
        val late = ReminderPlan.evesDue(eves, LocalDateTime.of(2026, 12, 19, 23, 20), lastRun)
        assertEquals(listOf(60), late.map { it.minutes })
        // Switched on after midnight: the day has begun; the on-the-day reminder takes over.
        assertTrue(ReminderPlan.evesDue(eves, LocalDateTime.of(2026, 12, 20, 0, 5), lastRun).isEmpty())
        assertNull(ReminderPlan.nextEve(eves, LocalDateTime.of(2026, 12, 20, 0, 5)))
    }

    @Test fun peopleWithoutMidnightRemindersSetNoAlarm() {
        val eves = ReminderPlan.eves(listOf(on(person(1), LocalDate.of(2026, 12, 20))), default)
        assertTrue(eves.isEmpty())
        // ...unless the default includes one.
        assertEquals(1, ReminderPlan.eves(listOf(on(person(1), LocalDate.of(2026, 12, 20))), setOf(0, -60)).size)
    }
}

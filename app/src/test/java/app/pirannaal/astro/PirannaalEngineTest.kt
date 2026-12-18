package app.pirannaal.astro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Checks the engine against published Kerala panchangam data:
 *  - Uthara masapanchangam (calculated for Kollam), Vrischikam and Dhanu 1202 (Nov 2026 – Jan 2027):
 *    star end times, sunrise times and the "pirannaal" listed for every day.
 *  - Kerala Tourism's list of Malayalam month start dates for 2024.
 */
class PirannaalEngineTest {

    companion object {
        lateinit var tables: EphemerisTables
        val kollam = Place("Kollam", 8.8932, 76.6141, "Asia/Kolkata")
        val tvm = Place("Thiruvananthapuram", 8.5241, 76.9366, "Asia/Kolkata")
        lateinit var engine: PirannaalEngine
        val IST: ZoneId = ZoneId.of("Asia/Kolkata")

        @BeforeClass @JvmStatic
        fun load() {
            val dir = File("src/main/assets")
            tables = EphemerisTables(File(dir, "nakshatra.bin").inputStream(), File(dir, "sankranti.bin").inputStream())
            engine = PirannaalEngine(tables, kollam)
        }

        fun ist(s: String): Long = java.time.LocalDateTime.parse(s).atZone(IST).toEpochSecond()
        fun star(name: String) = Malayalam.stars.indexOfFirst { it.en == name }.also { require(it >= 0) { name } }
        fun month(name: String) = Malayalam.months.indexOfFirst { it.en == name }
    }

    @Test fun starEndTimesMatchUthara() {
        // Uthara prints star end times to the second; the JPL tables agree within ~20 s.
        val cases = listOf(
            "Avittam" to "2026-11-18T04:34:37", "Chathayam" to "2026-11-19T06:10:21",
            "Pooruruttathi" to "2026-11-20T06:56:31", "Makam" to "2026-12-01T09:00:39",
            "Pooram" to "2026-12-02T08:55:05", "Thiruvonam" to "2026-12-14T09:12:09",
            "Pooradam" to "2027-01-08T09:12:48", "Uthrattathi" to "2027-01-14T23:18:43",
        )
        for ((name, end) in cases) {
            val t = ist(end)
            val span = tables.occurrenceAt(t - 3600)
            assertEquals(name, star(name), span.star)
            assertTrue("$name end off by ${span.end - t}s", abs(span.end - t) <= 30)
        }
    }

    @Test fun birthMonthIsCertainExceptBeforeSunriseOnTheFirstDay() {
        val mode = SunCalc.Mode.TRADITIONAL
        // 9 May 2000: Medam either way; Punartham until about 9:47, then Pooyam (the time decides).
        val d = LocalDate.of(2000, 5, 9)
        assertEquals(listOf(month("Medam")), engine.birthMonths(d, mode))
        val stars = engine.starsOnDay(d)
        assertEquals(listOf(star("Punartham"), star("Pooyam")), stars.map { it.star })
        assertTrue("Punartham ends ${Instant.ofEpochSecond(stars[0].end)}", abs(stars[0].end - ist("2000-05-09T09:47:00")) < 120)

        // The day Edavam 2000 begins: before sunrise it is still the last day of Medam.
        val first = engine.monthSpanContaining(LocalDate.of(2000, 5, 20), mode).firstDay
        val rise = engine.sunrise(first, mode)
        assertEquals(listOf(month("Medam"), month("Edavam")), engine.birthMonths(first, mode))
        assertEquals(listOf(month("Medam")), engine.birthMonths(first, mode, at = rise - 60))
        assertEquals(listOf(month("Edavam")), engine.birthMonths(first, mode, at = rise + 60))
        // The day after, Edavam whatever the time.
        assertEquals(listOf(month("Edavam")), engine.birthMonths(first.plusDays(1), mode))
    }

    @Test fun traditionalSunriseMatchesUthara() {
        val cases = listOf(
            "2026-11-17" to "06:20:36", "2026-12-02" to "06:27:05", "2026-12-14" to "06:33:14",
            "2027-01-08" to "06:44:32", "2027-01-14" to "06:46:16",
        )
        for ((d, hms) in cases) {
            val got = engine.sunrise(LocalDate.parse(d), SunCalc.Mode.TRADITIONAL)
            val want = ist("${d}T$hms")
            assertTrue("sunrise $d off by ${got - want}s", abs(got - want) <= 30)
        }
        // The visible (apparent) sunrise is ~3.5 minutes earlier at Kerala's latitude.
        val app = engine.sunrise(LocalDate.parse("2026-11-17"), SunCalc.Mode.APPARENT)
        val diff = ist("2026-11-17T06:20:36") - app
        assertTrue("apparent diff $diff", diff in 180..260)
    }

    @Test fun monthStarts() {
        val v = engine.monthSpan(1202, month("Vrischikam"))
        assertEquals(LocalDate.of(2026, 11, 17), v.firstDay)
        assertEquals(LocalDate.of(2026, 12, 15), v.lastDay)
        val d = engine.monthSpan(1202, month("Dhanu"))
        assertEquals(LocalDate.of(2026, 12, 16), d.firstDay)
        assertEquals(LocalDate.of(2027, 1, 14), d.lastDay)
        assertEquals(LocalDate.of(2026, 10, 18), engine.monthSpan(1202, month("Thulam")).firstDay)
        // 2027: Sun enters Simha at 2:16 PM on 17 Aug, in the 4th fifth of the day -> Chingam 1 = 18 Aug.
        assertEquals(LocalDate.of(2027, 8, 18), engine.monthSpan(1203, month("Chingam")).firstDay)
        // Kerala Tourism, 2024 (ME 1200)
        val t = PirannaalEngine(tables, tvm)
        assertEquals(LocalDate.of(2024, 8, 17), t.monthSpan(1200, month("Chingam")).firstDay)
        assertEquals(LocalDate.of(2024, 9, 16), t.monthSpan(1200, month("Chingam")).lastDay)
        assertEquals(LocalDate.of(2024, 9, 17), t.monthSpan(1200, month("Kanni")).firstDay)
        assertEquals(LocalDate.of(2024, 10, 17), t.monthSpan(1200, month("Thulam")).firstDay)
        assertEquals(LocalDate.of(2024, 11, 15), t.monthSpan(1200, month("Thulam")).lastDay)
        // Malayalam date of a day
        assertEquals(MalayalamDate(1202, month("Vrischikam"), 21), engine.malayalamDate(LocalDate.of(2026, 12, 7)))
        assertEquals(MalayalamDate(1202, month("Dhanu"), 30), engine.malayalamDate(LocalDate.of(2027, 1, 14)))
    }

    private val uthara = mapOf(
        "Vrischikam" to listOf(
            "Avittam" to "2026-12-15", "Chathayam" to "2026-11-18", "Pooruruttathi" to "2026-11-19",
            "Uthrattathi" to "2026-11-20", "Revathi" to "2026-11-21", "Ashwathi" to "2026-11-22",
            "Bharani" to "2026-11-23", "Karthika" to "2026-11-24", "Rohini" to "2026-11-25",
            "Makayiram" to "2026-11-26", "Thiruvathira" to "2026-11-27", "Punartham" to "2026-11-28",
            "Pooyam" to "2026-11-29", "Ayilyam" to "2026-11-30", "Makam" to "2026-12-01",
            "Pooram" to "2026-12-01", "Uthram" to "2026-12-03", "Atham" to "2026-12-04",
            "Chithira" to "2026-12-05", "Chothi" to "2026-12-06", "Vishakham" to "2026-12-07",
            "Anizham" to "2026-12-08", "Thrikketta" to "2026-12-09", "Moolam" to "2026-12-10",
            "Pooradam" to "2026-12-11", "Uthradam" to "2026-12-12", "Thiruvonam" to "2026-12-14",
        ),
        "Dhanu" to listOf(
            "Chathayam" to "2027-01-12", "Pooruruttathi" to "2027-01-13", "Uthrattathi" to "2026-12-18",
            "Revathi" to "2026-12-19", "Ashwathi" to "2026-12-20", "Bharani" to "2026-12-21",
            "Karthika" to "2026-12-22", "Rohini" to "2026-12-22", "Makayiram" to "2026-12-23",
            "Thiruvathira" to "2026-12-24", "Punartham" to "2026-12-25", "Pooyam" to "2026-12-26",
            "Ayilyam" to "2026-12-27", "Makam" to "2026-12-28", "Pooram" to "2026-12-29",
            "Uthram" to "2026-12-30", "Atham" to "2026-12-31", "Chithira" to "2027-01-01",
            "Chothi" to "2027-01-02", "Vishakham" to "2027-01-03", "Anizham" to "2027-01-04",
            "Thrikketta" to "2027-01-05", "Moolam" to "2027-01-06", "Pooradam" to "2027-01-07",
            "Uthradam" to "2027-01-09", "Thiruvonam" to "2027-01-10", "Avittam" to "2027-01-11",
        ),
    )

    @Test fun pirannaalMatchesUtharaOrIsFlagged() {
        var exact = 0
        var flagged = 0
        val report = StringBuilder()
        for ((m, list) in uthara) for ((s, want) in list) {
            val p = engine.pirannaal(1202, month(m), star(s))!!
            val w = LocalDate.parse(want)
            if (p.date == w) exact++
            else {
                // A disagreement is only acceptable when the app itself warns that panchangams differ.
                assertTrue("$m $s: got ${p.date}, Uthara $w, not flagged", p.alternatives.any { it.date == w })
                flagged++
                report.append("  $m $s: app ${p.date}, Uthara $w, margin ${p.chosen.marginSec}s, alts ${p.alternatives}\n")
            }
        }
        println("Uthara agreement: $exact exact, $flagged flagged close calls of ${exact + flagged}\n$report")
        assertEquals(54, exact + flagged)
        assertTrue(exact >= 52)
    }

    @Test fun twiceInMonthRules() {
        // Avittam comes on Vrischikam 1 and 29: the second is kept.
        val a = engine.pirannaal(1202, month("Vrischikam"), star("Avittam"))!!
        assertEquals(2, a.occurrences.size)
        assertEquals(Choice.SECOND_OF_TWO, a.choice)
        assertEquals(29, a.malayalamDay)
        // Uthrattathi on Dhanu 3 and Dhanu 30; Makara sankranti falls inside the second -> first is kept.
        val u = engine.pirannaal(1202, month("Dhanu"), star("Uthrattathi"))!!
        assertEquals(Choice.FIRST_OF_TWO_SANKRANTI, u.choice)
        assertEquals(LocalDate.of(2026, 12, 18), u.date)
        // A star that never sees a sunrise is kept on the day it began (Rohini, 22 Dec 2026).
        val r = engine.pirannaal(1202, month("Dhanu"), star("Rohini"))!!
        assertEquals(DayReason.ENDS_SOON_PREVIOUS_DAY, r.chosen.reason)
    }

    @Test fun everyStarHasAPirannaalEveryMonthFor250Years() {
        var count = 0
        for (me in 1076..1323) for (m in 0..11) for (s in 0..26) {
            val p = engine.pirannaal(me, m, s) ?: continue
            assertTrue(p.date in p.month)
            count++
        }
        println("computed $count pirannaals")
        assertTrue(count > 248 * 12 * 27 - 100)
    }

    @Test fun suggestions() {
        val stars = engine.starsOnDay(LocalDate.of(2026, 12, 2)).map { Malayalam.stars[it.star].en }
        assertEquals(listOf("Pooram", "Uthram"), stars)
        assertEquals(1202, engine.birthMeYear(LocalDate.of(2026, 12, 2), month("Vrischikam")))
        assertEquals(1202, engine.birthMeYear(LocalDate.of(2027, 1, 2), month("Dhanu")))
    }

    private fun abs(x: Long) = if (x < 0) -x else x

    @Suppress("unused")
    private fun show(t: Long) = Instant.ofEpochSecond(t).atZone(IST).toLocalDateTime()
}

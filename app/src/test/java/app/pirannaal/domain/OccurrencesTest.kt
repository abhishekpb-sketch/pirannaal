package app.pirannaal.domain

import app.pirannaal.astro.EphemerisTables
import app.pirannaal.astro.Malayalam
import app.pirannaal.astro.PirannaalEngine
import app.pirannaal.astro.Place
import app.pirannaal.astro.Rules
import app.pirannaal.data.Event
import app.pirannaal.data.EventKind
import app.pirannaal.io.DataIO
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

class OccurrencesTest {

    private val engine by lazy {
        val dir = File("src/main/assets")
        PirannaalEngine(
            EphemerisTables(File(dir, "nakshatra.bin").inputStream(), File(dir, "sankranti.bin").inputStream()),
            Place("Kollam", 8.8932, 76.6141, "Asia/Kolkata"),
        )
    }
    private val occ by lazy { Occurrences(engine, Rules()) }
    private fun star(n: String) = Malayalam.stars.indexOfFirst { it.en == n }
    private fun month(n: String) = Malayalam.months.indexOfFirst { it.en == n }

    @Test fun birthdayAgesAndLeapDay() {
        val e = Event(id = 1, name = "Leap", day = 29, month = 2, year = 2000, color = 0)
        assertEquals(LocalDate.of(2027, 2, 28), occ.dateIn(e, 2027))
        assertEquals(LocalDate.of(2028, 2, 29), occ.dateIn(e, 2028))
        val list = occ.between(listOf(e), LocalDate.of(2026, 12, 7), LocalDate.of(2028, 12, 31))
        assertEquals(listOf(27, 28), list.map { it.ordinal })
    }

    @Test fun malayalamOffShowsOnlyEnglishDates() {
        // With the Malayalam calendar switched off, an event keeps its star and month but only its English date
        // is shown, reminded or exported.
        val e = Event(
            id = 3, name = "Both", day = 2, month = 12, year = 1996, trackDate = true,
            star = star("Pooram"), malMonth = month("Vrischikam"), trackPirannaal = true, color = 0,
        )
        val from = LocalDate.of(2026, 11, 1); val to = LocalDate.of(2027, 10, 31)
        val on = occ.between(listOf(e), from, to)
        assertTrue(on.any { it.type == OccType.PIRANNAAL })
        val off = Occurrences(engine, Rules(), pirannaals = false)
        assertEquals(listOf(OccType.DATE), off.between(listOf(e), from, to).map { it.type })
        assertEquals(listOf(OccType.DATE), off.upcoming(e, from, 5).map { it.type }.distinct())
    }

    @Test fun pirannaalOccurrenceAndOrdinal() {
        // Born 2 Dec 1996 under Pooram in Vrischikam; the 2026 pirannaal is in Vrischikam 1202.
        val e = Event(
            id = 2, name = "Test", day = 2, month = 12, year = 1996, trackDate = true,
            star = star("Pooram"), malMonth = month("Vrischikam"), trackPirannaal = true, color = 0,
        )
        val list = occ.between(listOf(e), LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 31))
        val p = list.single { it.type == OccType.PIRANNAAL }
        assertEquals(LocalDate.of(2026, 12, 2), p.date)
        assertEquals(30, p.ordinal) // ME 1172 -> 1202
        val d = list.single { it.type == OccType.DATE }
        assertEquals(30, d.ordinal)
    }

    @Test fun pirannaalOnlyWithoutEnglishDate() {
        val e = Event(id = 3, name = "Ammooma", star = star("Thiruvathira"), malMonth = month("Dhanu"), trackPirannaal = true, color = 0)
        val list = occ.between(listOf(e), LocalDate.of(2026, 12, 7), LocalDate.of(2028, 1, 31))
        assertEquals(listOf(LocalDate.of(2026, 12, 24)), list.filter { it.date.year == 2026 }.map { it.date })
        assertTrue(list.all { it.ordinal == null })
        assertEquals(2, list.size) // Dhanu 1202 and Dhanu 1203
    }

    @Test fun zodiac() {
        assertEquals("Capricorn", Zodiac.western(1, 5).name)
        assertEquals("Sagittarius", Zodiac.western(12, 7).name)
        assertEquals("Aquarius", Zodiac.western(1, 20).name)
        assertEquals("Horse", Zodiac.chinese(2026, 6, 1).name)
        assertEquals("Snake", Zodiac.chinese(2026, 1, 20).name)
        assertEquals("31st", ordinalEn(31)); assertEquals("12th", ordinalEn(12)); assertEquals("22nd", ordinalEn(22))
    }

    @Test fun dates() {
        assertEquals(Triple(27, 2, 1990), DataIO.parseDate("1990-02-27"))
        assertEquals(Triple(27, 2, null), DataIO.parseDate("--02-27"))
        assertEquals(Triple(7, 12, 2026), DataIO.parseDate("07/12/2026"))
        assertEquals(Triple(29, 2, null), DataIO.parseDate("--0229"))
        assertNull(DataIO.parseDate("31/02/2026"))
        assertNull(DataIO.parseDate("hello"))
    }

    @Test fun csvRoundTrip() {
        val events = listOf(
            Event(name = "Ajmal, K", kind = EventKind.BIRTHDAY.name, day = 27, month = 2, year = 1996, color = 0, notes = "Likes \"payasam\""),
            Event(name = "Ammooma", star = star("Pooram"), malMonth = month("Vrischikam"), trackPirannaal = true, color = 0),
        )
        val back = DataIO.fromCsv(DataIO.toCsv(events))
        assertEquals(2, back.size)
        assertEquals("Ajmal, K", back[0].name)
        assertEquals(1996, back[0].year)
        assertEquals("Likes \"payasam\"", back[0].notes)
        assertEquals(star("Pooram"), back[1].star)
        assertEquals(month("Vrischikam"), back[1].malMonth)
        assertTrue(back[1].trackPirannaal)
        // A simple two-column sheet also works, including Malayalam star names.
        val simple = DataIO.fromCsv("Name,Date,Star,Malayalam month\nMeera,1990-05-09,മകം,Edavam\n")
        assertEquals(star("Makam"), simple[0].star)
        assertEquals(month("Edavam"), simple[0].malMonth)
    }
}

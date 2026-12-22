package app.pirannaal.io

import app.pirannaal.data.EventKind
import app.pirannaal.io.ShotImport.Found
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ShotImportTest {
    private val anchor = LocalDate.of(2026, 12, 22)

    @Test fun readsTheBirthdaysList() {
        val lines = listOf(
            "Next", "12:41",
            "Nikhil 's 1st birthday", "on Wednesday, Feb 17", "57",
            "Rahul' 1st birthday", "on Friday, Dec 10",
            "Achan Amma wedding anniversary 's 1st", "birthday", "on Thursday, May 20",
            "kiran's 1st birthday", "on Thursday, Nov 25",
        )
        assertEquals(
            listOf(
                Found("Nikhil", 2, 17, EventKind.BIRTHDAY),
                Found("Rahul", 12, 10, EventKind.BIRTHDAY),
                Found("Achan Amma", 5, 20, EventKind.ANNIVERSARY),
                Found("kiran", 11, 25, EventKind.BIRTHDAY),
            ),
            ShotImport.parse(lines, anchor),
        )
    }

    @Test fun rejoinsAWrappedName() {
        val lines = listOf("Christopher Johnson's 1st", "birthday", "on Friday, Mar 5")
        assertEquals(listOf(Found("Christopher Johnson", 3, 5, EventKind.BIRTHDAY)), ShotImport.parse(lines, anchor))
    }

    @Test fun readsOtherDateShapesAndOcrSlips() {
        val lines = listOf(
            "Chris’s lst birthday", "27 February",
            "Meera birthday on Sept 3rd",
            "Anu's birthday", "on Thursday, Feb 29",
        )
        assertEquals(
            listOf(
                Found("Chris", 2, 27, EventKind.BIRTHDAY),
                Found("Meera", 9, 3, EventKind.BIRTHDAY),
                Found("Anu", 2, 29, EventKind.BIRTHDAY),
            ),
            ShotImport.parse(lines, anchor),
        )
    }

    @Test fun relativeDaysCountFromTheScreenshotDay() {
        val lines = listOf("Ravi's birthday", "Today", "Sana's birthday", "in 10 days")
        assertEquals(
            listOf(Found("Ravi", 12, 22, EventKind.BIRTHDAY), Found("Sana", 1, 1, EventKind.BIRTHDAY)),
            ShotImport.parse(lines, anchor),
        )
    }

    @Test fun anExplicitDateWinsOverACountdown() {
        val lines = listOf("Ravi's birthday", "in 3 days", "on Monday, Jan 4")
        assertEquals(listOf(Found("Ravi", 1, 4, EventKind.BIRTHDAY)), ShotImport.parse(lines, anchor))
    }

    @Test fun skipsRowsWithoutADateAndJunk() {
        val lines = listOf("Birthdays", "Upcoming", "Ghost's birthday", "Settings", "Nila's birthday", "on Monday, Jan 31", "Feb 30")
        assertEquals(listOf(Found("Nila", 1, 31, EventKind.BIRTHDAY)), ShotImport.parse(lines, anchor))
    }

    @Test fun dedupesOverlappingScreenshots() {
        val a = ShotImport.parse(listOf("Rahul' 1st birthday", "on Friday, Dec 10"), anchor)
        val b = ShotImport.parse(listOf("rahul' 1st birthday", "on Friday, Dec 10", "kiran's 1st birthday", "on Thursday, Nov 25"), anchor)
        assertEquals(2, ShotImport.dedupe(a + b).size)
    }

    /** As the phone read a real screenshot: an avatar letter and a days count sit between a name and its wrap. */
    @Test fun aWrapJoinsTheLineAboveItNotTheAvatar() {
        val lines = listOf(
            ShotImport.Line("Amma Achan wedding anniversary 's 1st", 220, 384, 430),
            ShotImport.Line("A", 100, 410, 470),
            ShotImport.Line("249", 910, 410, 466),
            ShotImport.Line("birthday", 220, 442, 488),
            ShotImport.Line("days", 910, 472, 510),
            ShotImport.Line("on Sunday, Aug 29", 220, 500, 544),
        )
        assertEquals(listOf(Found("Amma Achan", 8, 29, EventKind.ANNIVERSARY)), ShotImport.parseLines(lines, anchor))
    }

    @Test fun aLoneOrdinalIsNotAName() {
        assertEquals(emptyList<Found>(), ShotImport.parse(listOf("1st birthday", "on Monday, Jan 4"), anchor))
    }
}

package app.pirannaal.io

import app.pirannaal.astro.Place
import app.pirannaal.astro.Rules
import app.pirannaal.astro.StarRule
import app.pirannaal.astro.SunCalc
import app.pirannaal.astro.TwiceRule
import app.pirannaal.data.DarkMode
import app.pirannaal.data.DatePickerStyle
import app.pirannaal.data.Event
import app.pirannaal.data.NameStyle
import app.pirannaal.data.Settings
import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.time.DayOfWeek

class BackupTest {

    /** Every setting away from its default. */
    private val changed = Settings(
        malayalam = false, weekStart = DayOfWeek.MONDAY, notificationSound = false, showZodiac = true, showChineseZodiac = true,
        datePicker = DatePickerStyle.TYPING, themeColor = 0xFF1F7A5C.toInt(), dynamicColor = true, darkMode = DarkMode.LIGHT,
        nameStyle = NameStyle.BOTH, showDeleted = true, place = Place("My location (9.59, 76.52)", 9.591623, 76.522187, "Asia/Kolkata"),
        placeTipDismissed = true, rules = Rules(SunCalc.Mode.entries.last(), StarRule.entries.last(), TwiceRule.entries.last()),
        remindLeads = setOf(0, 1, 7, -60), remindAt = 7 * 60 + 30, remindDates = false, remindPirannaals = false,
        alarmOnDay = true, calendarId = 12,
    )
    private val photo = ByteArray(5000) { (it * 31).toByte() }
    private val people = listOf(
        Event(id = 4, name = "Asha \"Chechi\"", day = 29, month = 2, year = 1996, color = 0, notes = "Line one\nline two", phone = "+91 98470 00000", createdAt = 0, updatedAt = 0),
        Event(id = 9, name = "അമ്മൂമ്മ", star = 5, malMonth = 4, trackPirannaal = true, trackDate = false, color = 0, reminders = "0,7", createdAt = 0, updatedAt = 0),
        Event(id = 11, name = "Ravi", day = 1, month = 5, color = 0, notify = false, deletedAt = 1_700_000_000_000, createdAt = 0, updatedAt = 0),
    )

    private fun file(settings: JSONObject?, list: List<Event> = people) =
        ByteArrayOutputStream().also { out -> DataIO.writeBackup(out, list, settings) { id -> photo.takeIf { id == 9L } } }.toString("UTF-8")

    @Test fun everythingComesBack() {
        val b = DataIO.readBackup(file(DataIO.settingsToJson(changed, "ml")))
        // Ids belong to the phone they were made on; the rest of each person is the same.
        assertEquals(people.map { it.copy(id = 0) }, b.people.map { it.event.copy(createdAt = 0, updatedAt = 0) })
        assertEquals(listOf(false, true, false), b.people.map { it.photo != null })
        assertArrayEquals(photo, b.people[1].photoBytes())
        assertEquals("ml", b.settings!!.getString("language"))
        // On a new phone: every setting but the calendar to sync to, which stays the phone's own.
        assertEquals(changed.copy(calendarId = -1), DataIO.settingsFromJson(b.settings, Settings()))
    }

    /** If this fails, a setting was added without being put in the backup file (or in [changed] here). */
    @Test fun noSettingIsForgotten() {
        val fields = Settings::class.java.declaredFields.filter { !java.lang.reflect.Modifier.isStatic(it.modifiers) }.onEach { it.isAccessible = true }
        val restored = DataIO.settingsFromJson(DataIO.settingsToJson(changed, ""), Settings())
        for (f in fields) if (f.name != "calendarId") {
            assertNotEquals("${f.name} is still the default in this test", f.get(Settings()), f.get(changed))
            assertEquals("${f.name} was not restored", f.get(changed), f.get(restored))
        }
    }

    @Test fun filesWithoutSettingsOrPhotosStillRead() {
        val old = """{"app":"pirannaal","format":1,"exportedAt":"2026-12-20T10:00:00Z","events":[{"name":"Meera","kind":"BIRTHDAY","day":22,"month":12,"color":"#FFC2456B"}]}"""
        val b = DataIO.readBackup(old)
        assertNull(b.settings)
        assertEquals("Meera", b.people.single().event.name)
        assertNull(b.people.single().photoBytes())
        // A shared file, and one with nobody in it.
        assertFalse("settings" in file(null))
        assertEquals(0, DataIO.readBackup(file(DataIO.settingsToJson(changed, ""), emptyList())).people.size)
    }

    @Test fun badValuesLeaveThePhonesOwn() {
        fun from(json: String) = DataIO.settingsFromJson(JSONObject(json), changed)
        assertEquals(changed, from("{}"))
        assertEquals(changed, from("""{"darkMode":"PURPLE","weekStart":3,"remindAt":5000,"malayalam":"maybe","starRule":null}"""))
        // A place that can't be real would break every sunrise, so it is not taken.
        for (p in listOf("""{"name":"X","lat":9.9,"lon":76.2,"zone":"Asia/Nowhere"}""", """{"name":"X","lat":200,"lon":76.2,"zone":"Asia/Kolkata"}""", """{"name":"X","zone":"Asia/Kolkata"}"""))
            assertEquals(changed.place, from("""{"place":$p}""").place)
        // No reminders for anyone is a real choice; numbers not on offer are dropped.
        assertEquals(emptySet<Int>(), from("""{"remindLeads":[]}""").remindLeads)
        assertEquals(setOf(0, 14), from("""{"remindLeads":[0,14,99,"x"]}""").remindLeads)
        assertNull(DataIO.Person(people[0], "not base64 !").photoBytes())
    }
}

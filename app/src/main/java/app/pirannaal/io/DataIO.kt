package app.pirannaal.io

import android.content.ContentProviderOperation
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.CalendarContract
import android.provider.ContactsContract
import app.pirannaal.astro.Malayalam
import app.pirannaal.astro.Place
import app.pirannaal.astro.Rules
import app.pirannaal.data.Event
import app.pirannaal.data.EventKind
import app.pirannaal.data.Settings
import app.pirannaal.domain.Lead
import app.pirannaal.domain.OccType
import app.pirannaal.domain.Occurrence
import app.pirannaal.domain.Occurrences
import app.pirannaal.ui.Labels
import app.pirannaal.ui.theme.PersonColors
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStream
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Base64

/** Backup, CSV, calendar (.ics) files, contacts import and phone-calendar sync. */
object DataIO {

    // ---------------------------------------------------------------- JSON backup

    /** Someone read from a file, with their photo (a JPEG in Base64, as it stands in the file) if it has one. */
    class Person(val event: Event, val photo: String? = null) {
        fun photoBytes(): ByteArray? = photo?.let { runCatching { Base64.getDecoder().decode(it) }.getOrNull() }
    }

    /** What a backup file holds. [settings] is null in files from before 1.6.1 and in shared ones. */
    class Backup(val people: List<Person>, val settings: JSONObject?)

    /**
     * Written one person at a time, so the photos are never all in memory together. Still format 1: versions
     * before 1.6.1 read the people as they always did and ignore the photos and settings.
     */
    fun writeBackup(out: OutputStream, events: List<Event>, settings: JSONObject?, photo: (Long) -> ByteArray?) {
        val w = out.bufferedWriter()
        w.write("{\n\"app\": \"pirannaal\",\n\"format\": 1,\n\"exportedAt\": \"${java.time.Instant.now()}\",\n")
        if (settings != null) w.write("\"settings\": ${settings.toString(2)},\n")
        w.write("\"events\": [")
        events.forEachIndexed { i, e ->
            val o = personToJson(e)
            photo(e.id)?.let { o.put("photo", Base64.getEncoder().encodeToString(it)) }
            w.write(if (i == 0) "\n" else ",\n")
            w.write(o.toString(2))
        }
        w.write("\n]\n}\n")
        w.flush()
    }

    fun readBackup(text: String): Backup {
        val root = JSONObject(text)
        val arr = root.getJSONArray("events")
        val people = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Person(personFromJson(o, i), o.optString("photo", "").ifBlank { null })
        }
        return Backup(people, root.optJSONObject("settings"))
    }

    /**
     * The settings, for a backup file. The calendar chosen for syncing is left out: it is a number that means a
     * different calendar, or none, on another phone.
     */
    fun settingsToJson(s: Settings, language: String): JSONObject = JSONObject().apply {
        put("language", language)
        put("malayalam", s.malayalam)
        put("weekStart", s.weekStart.name)
        put("notificationSound", s.notificationSound)
        put("showZodiac", s.showZodiac)
        put("showChineseZodiac", s.showChineseZodiac)
        put("datePicker", s.datePicker.name)
        put("themeColor", s.themeColor)
        put("dynamicColor", s.dynamicColor)
        put("darkMode", s.darkMode.name)
        put("nameStyle", s.nameStyle.name)
        put("showDeleted", s.showDeleted)
        put("place", JSONObject().put("name", s.place.name).put("lat", s.place.lat).put("lon", s.place.lon).put("zone", s.place.zoneId))
        put("placeTipDismissed", s.placeTipDismissed)
        put("sunrise", s.rules.sunrise.name)
        put("starRule", s.rules.star.name)
        put("twiceRule", s.rules.twice.name)
        put("remindLeads", JSONArray(Lead.ordered(s.remindLeads)))
        put("remindAt", s.remindAt)
        put("remindDates", s.remindDates)
        put("remindPirannaals", s.remindPirannaals)
        put("alarmOnDay", s.alarmOnDay)
    }

    /** [now] with the settings of a backup file in place of its own. Anything missing or not understood stays as it is. */
    fun settingsFromJson(o: JSONObject, now: Settings): Settings = now.copy(
        malayalam = o.optBoolean("malayalam", now.malayalam),
        weekStart = o.optEnum("weekStart", now.weekStart),
        notificationSound = o.optBoolean("notificationSound", now.notificationSound),
        showZodiac = o.optBoolean("showZodiac", now.showZodiac),
        showChineseZodiac = o.optBoolean("showChineseZodiac", now.showChineseZodiac),
        datePicker = o.optEnum("datePicker", now.datePicker),
        themeColor = o.optInt("themeColor", now.themeColor),
        dynamicColor = o.optBoolean("dynamicColor", now.dynamicColor),
        darkMode = o.optEnum("darkMode", now.darkMode),
        nameStyle = o.optEnum("nameStyle", now.nameStyle),
        showDeleted = o.optBoolean("showDeleted", now.showDeleted),
        place = o.optJSONObject("place")?.let(::placeFromJson) ?: now.place,
        placeTipDismissed = o.optBoolean("placeTipDismissed", now.placeTipDismissed),
        rules = Rules(
            sunrise = o.optEnum("sunrise", now.rules.sunrise),
            star = o.optEnum("starRule", now.rules.star),
            twice = o.optEnum("twiceRule", now.rules.twice),
        ),
        remindLeads = o.optJSONArray("remindLeads")?.let { a -> Lead.normalize((0 until a.length()).map { a.optInt(it, Int.MIN_VALUE) }) } ?: now.remindLeads,
        remindAt = o.optInt("remindAt", now.remindAt).takeIf { it in 0 until 24 * 60 } ?: now.remindAt,
        remindDates = o.optBoolean("remindDates", now.remindDates),
        remindPirannaals = o.optBoolean("remindPirannaals", now.remindPirannaals),
        alarmOnDay = o.optBoolean("alarmOnDay", now.alarmOnDay),
    )

    /** Null unless it is a place the app could have saved: every sunrise and pirannaal is worked out from it. */
    private fun placeFromJson(o: JSONObject): Place? {
        val p = Place(o.optString("name", ""), o.optDouble("lat"), o.optDouble("lon"), o.optString("zone", ""))
        return p.takeIf { it.name.isNotBlank() && it.lat in -90.0..90.0 && it.lon in -180.0..180.0 && runCatching { ZoneId.of(it.zoneId) }.isSuccess }
    }

    private inline fun <reified E : Enum<E>> JSONObject.optEnum(k: String, now: E): E =
        runCatching { enumValueOf<E>(optString(k, "")) }.getOrDefault(now)

    private fun personToJson(e: Event) = JSONObject().apply {
        put("name", e.name); put("kind", e.kind); put("label", e.label)
        e.day?.let { put("day", it) }; e.month?.let { put("month", it) }; e.year?.let { put("year", it) }
        put("trackDate", e.trackDate)
        e.star?.let { put("star", it); put("starName", Malayalam.stars[it].en) }
        e.malMonth?.let { put("malMonth", it); put("malMonthName", Malayalam.months[it].en) }
        put("trackPirannaal", e.trackPirannaal)
        put("color", String.format("#%08X", e.color))
        put("notes", e.notes); put("notify", e.notify)
        e.phone?.let { put("phone", it) }
        e.reminders?.let { put("reminders", it) }
        e.deletedAt?.let { put("deletedAt", it) }
    }

    private fun personFromJson(o: JSONObject, i: Int) = Event(
        name = o.getString("name"),
        kind = o.optString("kind", EventKind.BIRTHDAY.name),
        label = o.optString("label", ""),
        day = o.optIntOrNull("day"), month = o.optIntOrNull("month"), year = o.optIntOrNull("year"),
        trackDate = o.optBoolean("trackDate", true),
        star = o.optIntOrNull("star"), malMonth = o.optIntOrNull("malMonth"),
        trackPirannaal = o.optBoolean("trackPirannaal", false),
        color = parseColor(o.optString("color", "")) ?: PersonColors[i % PersonColors.size],
        notes = o.optString("notes", ""),
        notify = o.optBoolean("notify", true),
        phone = o.optString("phone", "").ifBlank { null },
        reminders = if (o.has("reminders") && !o.isNull("reminders")) o.getString("reminders") else null,
        deletedAt = if (o.has("deletedAt")) o.getLong("deletedAt") else null,
    )

    private fun JSONObject.optIntOrNull(k: String): Int? = if (has(k) && !isNull(k)) optInt(k) else null

    private fun parseColor(s: String): Int? = runCatching { android.graphics.Color.parseColor(s) }.getOrNull()

    // ---------------------------------------------------------------- CSV

    private val csvHeader = listOf("name", "type", "label", "date", "star", "malayalam_month", "remind_date", "remind_pirannaal", "notes")

    fun toCsv(events: List<Event>): String {
        val sb = StringBuilder(csvHeader.joinToString(",")).append("\r\n")
        for (e in events) {
            val date = when {
                e.day == null || e.month == null -> ""
                e.year != null -> "%04d-%02d-%02d".format(e.year, e.month, e.day)
                else -> "--%02d-%02d".format(e.month, e.day)
            }
            val row = listOf(
                e.name, e.kind.lowercase(), e.label, date,
                e.star?.let { Malayalam.stars[it].en } ?: "", e.malMonth?.let { Malayalam.months[it].en } ?: "",
                e.trackDate.toString(), e.trackPirannaal.toString(), e.notes,
            )
            sb.append(row.joinToString(",") { csvEscape(it) }).append("\r\n")
        }
        return sb.toString()
    }

    private fun csvEscape(s: String) = if (s.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + s.replace("\"", "\"\"") + "\"" else s

    private fun parseCsvLine(line: String): List<String> {
        val out = ArrayList<String>()
        val cur = StringBuilder()
        var q = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                q && c == '"' && i + 1 < line.length && line[i + 1] == '"' -> { cur.append('"'); i++ }
                c == '"' -> q = !q
                !q && c == ',' -> { out += cur.toString(); cur.clear() }
                else -> cur.append(c)
            }
            i++
        }
        out += cur.toString()
        return out
    }

    /** Reads this app's CSV, or any CSV with at least "name" and "date" columns. */
    fun fromCsv(text: String): List<Event> {
        val lines = text.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()
        val header = parseCsvLine(lines[0]).map { it.trim().lowercase() }
        fun idx(vararg names: String) = names.firstNotNullOfOrNull { n -> header.indexOf(n).takeIf { it >= 0 } }
        val iName = idx("name", "full name") ?: 0
        val iType = idx("type", "kind")
        val iLabel = idx("label")
        val iDate = idx("date", "birthday", "date of birth", "dob") ?: 1
        val iStar = idx("star", "nakshatra", "naal", "nakshatram")
        val iMon = idx("malayalam_month", "malayalam month", "month (malayalam)")
        val iRd = idx("remind_date")
        val iRp = idx("remind_pirannaal")
        val iNotes = idx("notes")
        return lines.drop(1).mapIndexedNotNull { n, line ->
            val f = parseCsvLine(line)
            fun at(i: Int?) = i?.let { f.getOrNull(it)?.trim() }.orEmpty()
            val name = at(iName).ifBlank { return@mapIndexedNotNull null }
            val (d, m, y) = parseDate(at(iDate)) ?: Triple(null, null, null)
            val star = lookup(at(iStar), Malayalam.stars)
            val mon = lookup(at(iMon), Malayalam.months)
            if (d == null && (star == null || mon == null)) return@mapIndexedNotNull null
            Event(
                name = name,
                kind = at(iType).uppercase().takeIf { t -> EventKind.entries.any { it.name == t } } ?: EventKind.BIRTHDAY.name,
                label = at(iLabel),
                day = d, month = m, year = y,
                trackDate = at(iRd).ifBlank { "true" }.toBoolean() && d != null,
                star = star, malMonth = mon,
                trackPirannaal = star != null && mon != null && at(iRp).ifBlank { "true" }.toBoolean(),
                color = PersonColors[n % PersonColors.size],
                notes = at(iNotes),
            )
        }
    }

    private fun lookup(s: String, names: List<Malayalam.Name>): Int? {
        if (s.isBlank()) return null
        s.toIntOrNull()?.let { if (it in names.indices) return it }
        val k = s.trim().lowercase()
        return names.indexOfFirst { it.en.lowercase() == k || it.ml == s.trim() || it.alt.lowercase() == k }.takeIf { it >= 0 }
    }

    /** yyyy-MM-dd, --MM-dd, yyyyMMdd, dd/MM/yyyy, dd-MM-yyyy, dd.MM.yyyy. */
    fun parseDate(s: String): Triple<Int, Int, Int?>? {
        val t = s.trim()
        Regex("""^(\d{4})-(\d{1,2})-(\d{1,2})""").find(t)?.let { return valid(it.groupValues[3], it.groupValues[2], it.groupValues[1]) }
        Regex("""^--(\d{1,2})-?(\d{1,2})$""").find(t)?.let { return valid(it.groupValues[2], it.groupValues[1], null) }
        Regex("""^(\d{4})(\d{2})(\d{2})$""").find(t)?.let { return valid(it.groupValues[3], it.groupValues[2], it.groupValues[1]) }
        Regex("""^(\d{1,2})[/.\-](\d{1,2})[/.\-](\d{4})$""").find(t)?.let { return valid(it.groupValues[1], it.groupValues[2], it.groupValues[3]) }
        Regex("""^(\d{1,2})[/.\-](\d{1,2})$""").find(t)?.let { return valid(it.groupValues[1], it.groupValues[2], null) }
        return null
    }

    private fun valid(d: String, m: String, y: String?): Triple<Int, Int, Int?>? {
        val dd = d.toInt(); val mm = m.toInt(); val yy = y?.toInt()?.takeIf { it in 1800..2200 }
        if (mm !in 1..12 || dd !in 1..31) return null
        if (runCatching { LocalDate.of(yy ?: 2000, mm, dd) }.isFailure) return null
        return Triple(dd, mm, yy)
    }

    // ---------------------------------------------------------------- iCalendar

    fun toIcs(events: List<Event>, occ: Occurrences, labels: Labels, from: LocalDate, years: Int): String {
        val sb = StringBuilder()
        fun line(s: String) = sb.append(foldIcs(s)).append("\r\n")
        line("BEGIN:VCALENDAR"); line("VERSION:2.0"); line("PRODID:-//Pirannaal//EN"); line("CALSCALE:GREGORIAN")
        line("X-WR-CALNAME:Pirannaal")
        val stamp = java.time.Instant.now().atZone(ZoneOffset.UTC).format(DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'"))
        val dfmt = DateTimeFormatter.BASIC_ISO_DATE
        for (e in events) {
            if (e.datesOn) {
                val first = occ.dateIn(e, e.year ?: from.year) ?: continue
                val o = Occurrence(e, first, OccType.DATE, null)
                line("BEGIN:VEVENT"); line("UID:pirannaal-${e.id}-date@app.pirannaal"); line("DTSTAMP:$stamp")
                line("DTSTART;VALUE=DATE:${first.format(dfmt)}"); line("DTEND;VALUE=DATE:${first.plusDays(1).format(dfmt)}")
                line("RRULE:FREQ=YEARLY"); line("SUMMARY:${icsText(labels.title(o))}")
                if (e.notes.isNotBlank()) line("DESCRIPTION:${icsText(e.notes)}")
                line("TRANSP:TRANSPARENT"); line("END:VEVENT")
            }
        }
        val pir = occ.between(events.filter { it.pirannaalOn }, from, from.plusYears(years.toLong()))
            .filter { it.type == OccType.PIRANNAAL }
        for (o in pir) {
            line("BEGIN:VEVENT"); line("UID:pirannaal-${o.event.id}-star-${o.date}@app.pirannaal"); line("DTSTAMP:$stamp")
            line("DTSTART;VALUE=DATE:${o.date.format(dfmt)}"); line("DTEND;VALUE=DATE:${o.date.plusDays(1).format(dfmt)}")
            line("SUMMARY:${icsText(labels.title(o) + " · " + labels.star(o.event.star!!))}")
            line("DESCRIPTION:${icsText(labels.notificationText(o))}")
            line("TRANSP:TRANSPARENT"); line("END:VEVENT")
        }
        line("END:VCALENDAR")
        return sb.toString()
    }

    private fun icsText(s: String) = s.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\n", "\\n")

    private fun foldIcs(s: String): String {
        val bytes = s.toByteArray(Charsets.UTF_8)
        if (bytes.size <= 74) return s
        val sb = StringBuilder()
        var count = 0
        for (ch in s) {
            val n = ch.toString().toByteArray(Charsets.UTF_8).size
            if (count + n > 74) { sb.append("\r\n "); count = 1 }
            sb.append(ch); count += n
        }
        return sb.toString()
    }

    // ---------------------------------------------------------------- contacts

    data class ContactDate(val key: String, val name: String, val day: Int, val month: Int, val year: Int?, val kind: EventKind, val phone: String? = null)

    fun readContacts(context: Context): List<ContactDate> {
        val out = ArrayList<ContactDate>()
        val proj = arrayOf(
            ContactsContract.Data.LOOKUP_KEY,
            ContactsContract.Data.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Event.START_DATE,
            ContactsContract.CommonDataKinds.Event.TYPE,
        )
        val sel = "${ContactsContract.Data.MIMETYPE} = ?"
        val args = arrayOf(ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE)
        context.contentResolver.query(ContactsContract.Data.CONTENT_URI, proj, sel, args, ContactsContract.Data.DISPLAY_NAME)?.use { c ->
            while (c.moveToNext()) {
                val key = c.getString(0) ?: continue
                val name = c.getString(1) ?: continue
                val date = parseDate(c.getString(2) ?: continue) ?: continue
                val kind = when (c.getInt(3)) {
                    ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY -> EventKind.BIRTHDAY
                    ContactsContract.CommonDataKinds.Event.TYPE_ANNIVERSARY -> EventKind.ANNIVERSARY
                    else -> EventKind.OTHER
                }
                out += ContactDate("$key/${kind.name}", name, date.first, date.second, date.third, kind)
            }
        }
        // First phone number of each contact (mobile preferred), for WhatsApp / call buttons.
        val phones = HashMap<String, String>()
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.Data.LOOKUP_KEY, ContactsContract.CommonDataKinds.Phone.NUMBER, ContactsContract.CommonDataKinds.Phone.TYPE),
            null, null, null,
        )?.use { c ->
            while (c.moveToNext()) {
                val key = c.getString(0) ?: continue
                val num = c.getString(1) ?: continue
                val mobile = c.getInt(2) == ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
                if (key !in phones || mobile) phones[key] = num
            }
        }
        for (i in out.indices) out[i] = out[i].copy(phone = phones[out[i].key.substringBeforeLast('/')])
        return out.distinctBy { it.key }
    }

    // ---------------------------------------------------------------- phone calendar

    data class PhoneCalendar(val id: Long, val name: String, val account: String, val color: Int)

    fun calendars(context: Context): List<PhoneCalendar> {
        val proj = arrayOf(
            CalendarContract.Calendars._ID, CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME, CalendarContract.Calendars.CALENDAR_COLOR,
            CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,
        )
        val out = ArrayList<PhoneCalendar>()
        context.contentResolver.query(CalendarContract.Calendars.CONTENT_URI, proj, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                if (c.getInt(4) < CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR) continue
                out += PhoneCalendar(c.getLong(0), c.getString(1) ?: "?", c.getString(2) ?: "", c.getInt(3))
            }
        }
        return out
    }

    private const val SYNC_PREFS = "calendar_sync"

    fun syncedCount(context: Context) = context.getSharedPreferences(SYNC_PREFS, 0).getStringSet("ids", emptySet())!!.size
    fun lastSync(context: Context): Long = context.getSharedPreferences(SYNC_PREFS, 0).getLong("at", 0)

    /** Removes everything this app added to the phone's calendar. Returns the number removed. */
    fun removeFromCalendar(context: Context): Int {
        val prefs = context.getSharedPreferences(SYNC_PREFS, 0)
        val ids = prefs.getStringSet("ids", emptySet())!!.mapNotNull { it.toLongOrNull() }
        var n = 0
        for (chunk in ids.chunked(200)) {
            val ops = ArrayList(chunk.map {
                ContentProviderOperation.newDelete(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, it)).build()
            })
            n += context.contentResolver.applyBatch(CalendarContract.AUTHORITY, ops).count { (it.count ?: 0) > 0 }
        }
        prefs.edit().putStringSet("ids", emptySet()).apply()
        return n
    }

    /** Replaces this app's events in [calendarId] with the next [years] years of occurrences. */
    fun syncToCalendar(context: Context, calendarId: Long, occurrences: List<Occurrence>, labels: Labels): Int {
        removeFromCalendar(context)
        val ids = HashSet<String>()
        for (chunk in occurrences.chunked(200)) {
            val ops = ArrayList(chunk.map { o ->
                val start = o.date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
                val title = when (o.type) {
                    OccType.DATE -> "🎂 " + labels.title(o)
                    OccType.PIRANNAAL -> "🪔 " + labels.title(o) + " · " + labels.star(o.event.star!!)
                }
                ContentProviderOperation.newInsert(CalendarContract.Events.CONTENT_URI)
                    .withValue(CalendarContract.Events.CALENDAR_ID, calendarId)
                    .withValue(CalendarContract.Events.TITLE, title)
                    .withValue(CalendarContract.Events.DESCRIPTION, labels.notificationText(o) + "\n\n(Added by Pirannaal)")
                    .withValue(CalendarContract.Events.DTSTART, start)
                    .withValue(CalendarContract.Events.DTEND, start + 86_400_000L)
                    .withValue(CalendarContract.Events.ALL_DAY, 1)
                    .withValue(CalendarContract.Events.EVENT_TIMEZONE, "UTC")
                    .withValue(CalendarContract.Events.AVAILABILITY, CalendarContract.Events.AVAILABILITY_FREE)
                    .build()
            })
            val res = context.contentResolver.applyBatch(CalendarContract.AUTHORITY, ops)
            res.mapNotNull { it.uri?.let { u: Uri -> ContentUris.parseId(u).toString() } }.forEach { ids += it }
        }
        context.getSharedPreferences(SYNC_PREFS, 0).edit()
            .putStringSet("ids", ids).putLong("at", System.currentTimeMillis()).apply()
        return ids.size
    }

    // ---------------------------------------------------------------- sharing and printing

    fun shareText(occ: List<Occurrence>, labels: Labels): String {
        val sb = StringBuilder()
        var lastMonth = ""
        for (o in occ) {
            val m = o.date.format(DateTimeFormatter.ofPattern("MMMM yyyy", labels.locale))
            if (m != lastMonth) { if (sb.isNotEmpty()) sb.append('\n'); sb.append(m).append('\n'); lastMonth = m }
            sb.append("• ").append(labels.dayMonthShort(o.date)).append(" — ").append(labels.title(o))
            if (o.type == OccType.PIRANNAAL) sb.append(" (").append(labels.star(o.event.star!!)).append(")")
            sb.append('\n')
        }
        return sb.toString().trim()
    }

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    /** A printable page: the year calendar with initials, then the list of the year's dates. */
    fun printHtml(year: Int, byDate: Map<LocalDate, List<Occurrence>>, labels: Labels, weekStart: java.time.DayOfWeek, title: String): String {
        val sb = StringBuilder()
        sb.append("""<html><head><meta charset="utf-8"><style>
            body{font-family:sans-serif;margin:16px;color:#222} h1{font-size:22px;margin:0 0 12px}
            .grid{display:grid;grid-template-columns:repeat(3,1fr);gap:14px}
            table{border-collapse:collapse;width:100%;font-size:10px} th{color:#888;font-weight:normal}
            td{text-align:center;height:20px} .m{font-weight:bold;font-size:13px;margin-bottom:4px}
            .b{display:inline-block;width:17px;height:17px;line-height:17px;border-radius:50%;color:#fff;font-weight:bold}
            .p{border-radius:4px}
            .list{margin-top:18px;font-size:11px;columns:2} .list div{break-inside:avoid;padding:2px 0}
            .t{color:#888} @page{margin:12mm}
            </style></head><body>""")
        sb.append("<h1>").append(esc(title)).append(' ').append(year).append("</h1><div class='grid'>")
        val days = (0..6).map { weekStart.plus(it.toLong()) }
        for (m in 1..12) {
            sb.append("<div><div class='m'>").append(esc(labels.monthName(m))).append("</div><table><tr>")
            for (d in days) sb.append("<th>").append(esc(d.getDisplayName(java.time.format.TextStyle.SHORT, labels.locale).take(2))).append("</th>")
            sb.append("</tr><tr>")
            val first = LocalDate.of(year, m, 1)
            val lead = Math.floorMod(first.dayOfWeek.value - weekStart.value, 7)
            repeat(lead) { sb.append("<td></td>") }
            var col = lead
            for (day in 1..first.lengthOfMonth()) {
                val date = LocalDate.of(year, m, day)
                val o = byDate[date]?.firstOrNull()
                if (o == null) sb.append("<td>").append(day).append("</td>")
                else {
                    val c = String.format("#%06X", 0xFFFFFF and o.event.color)
                    val cls = if (o.type == OccType.PIRANNAAL) "b p" else "b"
                    sb.append("<td><span class='$cls' style='background:$c'>").append(esc(o.event.initial)).append("</span></td>")
                }
                col++
                if (col % 7 == 0 && day < first.lengthOfMonth()) sb.append("</tr><tr>")
            }
            sb.append("</tr></table></div>")
        }
        sb.append("</div><div class='list'>")
        for ((date, list) in byDate.toSortedMap()) for (o in list) {
            sb.append("<div><b>").append(esc(labels.dayMonthShort(date))).append("</b> ").append(esc(labels.title(o)))
            if (o.type == OccType.PIRANNAAL) sb.append(" <span class='t'>· ").append(esc(labels.star(o.event.star!!))).append("</span>")
            sb.append("</div>")
        }
        sb.append("</div></body></html>")
        return sb.toString()
    }
}

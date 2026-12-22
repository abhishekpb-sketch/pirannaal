package app.pirannaal.io

import app.pirannaal.data.EventKind
import java.time.LocalDate
import java.time.MonthDay
import kotlin.math.abs

/**
 * Reads birthdays out of the text of screenshots of another birthday app's list, such as
 * "Nikhil's 1st birthday" over "on Wednesday, Feb 17". Those lists carry no year, so none is
 * read. Pure, so it is unit-tested; [ShotReader] does the on-device text recognition.
 */
object ShotImport {
    data class Found(val name: String, val month: Int, val day: Int, val kind: EventKind)

    /** One line of recognised text and where it sits on the screenshot, in pixels. */
    data class Line(val text: String, val left: Int, val top: Int, val bottom: Int)

    private const val APOS = "['’‘`´]"
    // OCR often reads the 1 of "1st" as l or I.
    private const val ORD = """[\dlIO]{1,3}\s*(?:st|nd|rd|th)"""
    private const val MON =
        "(jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|june?|july?|aug(?:ust)?|sep(?:t(?:ember)?)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)"
    private val IC = RegexOption.IGNORE_CASE

    /** "<name>'s 1st birthday": the name, then the word that says what it is. */
    private val nameLine = Regex("""^(.*?)\s*(?:$APOS\s*s?)?\s+(?:$ORD\s+)?(birthday|anniversary)\b""", IC)
    /** A line that is only the end of a wrapped name line: "1st birthday" or "birthday". */
    private val wrapped = Regex("""^(?:$ORD\s+)?(?:birthday|anniversary)\b""", IC)
    /** "on Saturday, Feb 27", "Feb 27", "27 February". */
    private val dateLine = Regex(
        """^(?:on\s+)?(?:[a-z]+\.?,?\s+)?(?:$MON\.?\s+(\d{1,2})(?:st|nd|rd|th)?|(\d{1,2})(?:st|nd|rd|th)?\s+(?:of\s+)?$MON\.?)\b""", IC,
    )
    private val todayLine = Regex("""^(today|tomorrow)\b""", IC)
    private val inDays = Regex("""\bin\s+(\d{1,3})\s+days?\b""", IC)
    private val anniversaryEnd = Regex("""\s*(?:wedding\s+)?anniversary$""", IC)
    private val weddingEnd = Regex("""\s+wedding$""", IC)
    private val ordinalOnly = Regex("""^$ORD$""", IC)

    /** Lines already in reading order, one under another (tests). */
    fun parse(raw: List<String>, anchor: LocalDate): List<Found> =
        parseLines(raw.mapIndexed { i, t -> Line(t, 0, i * 10, i * 10 + 8) }, anchor)

    /**
     * [raw] is one screenshot's text lines with their positions. [anchor] is the day the screenshot was
     * taken, for rows that say only "today" or "in 5 days".
     */
    fun parseLines(raw: List<Line>, anchor: LocalDate): List<Found> {
        // Rejoin a name that wrapped before "birthday" to the line right above it in the same column, not to
        // whatever comes before it in reading order (the avatar's initial, the days count on the right).
        val placed = mutableListOf<Line>()
        for (l in raw.filter { it.text.isNotBlank() }.sortedWith(compareBy({ it.top }, { it.left }))) {
            val t = l.text.trim()
            if (wrapped.containsMatchIn(t)) {
                val h = (l.bottom - l.top).coerceAtLeast(1)
                val k = placed.indexOfLast { p -> abs(p.left - l.left) <= h && p.bottom <= l.top + h / 2 && l.top - p.bottom <= h * 3 / 2 }
                if (k >= 0 && dateIn(placed[k].text) == null && relativeIn(placed[k].text, anchor) == null) {
                    placed[k] = placed[k].copy(text = placed[k].text + " " + t, bottom = l.bottom)
                    continue
                }
            }
            placed += l.copy(text = t)
        }
        val lines = placed.map { it.text }

        val out = mutableListOf<Found>()
        var i = 0
        while (i < lines.size) {
            val m = nameLine.find(lines[i])
            if (m == null) { i++; continue }
            // The date: later on the same line, or on the lines below it, up to the next name.
            var date = dateIn(lines[i].substring(m.range.last + 1).trim())
            var rel: MonthDay? = null
            var j = i + 1
            while (date == null && j < lines.size && nameLine.find(lines[j]) == null) {
                date = dateIn(lines[j])
                if (rel == null) rel = relativeIn(lines[j], anchor)
                j++
            }
            i = if (date != null && j == i + 1) i + 1 else j
            val md = date ?: rel ?: continue

            var name = m.groupValues[1].trim().trimEnd(',', '-', '–', '—', '·', ':').trim()
            var kind = if (m.groupValues[2].equals("anniversary", true)) EventKind.ANNIVERSARY else EventKind.BIRTHDAY
            if (anniversaryEnd.containsMatchIn(name)) { kind = EventKind.ANNIVERSARY; name = name.replace(anniversaryEnd, "") }
            if (kind == EventKind.ANNIVERSARY) name = name.replace(weddingEnd, "")
            name = name.trim()
            if (name.none { it.isLetter() } || name.length > 60 || ordinalOnly.matches(name)) continue
            out += Found(name, md.monthValue, md.dayOfMonth, kind)
        }
        return dedupe(out)
    }

    /** Overlapping screenshots show some people twice. */
    fun dedupe(found: List<Found>): List<Found> = found.distinctBy { "${it.name.lowercase()}|${it.month}|${it.day}" }

    private fun dateIn(line: String): MonthDay? {
        val m = dateLine.find(line) ?: return null
        val g = m.groupValues
        val (mon, day) = if (g[1].isNotEmpty()) g[1] to g[2] else g[4] to g[3]
        val month = monthOf(mon) ?: return null
        return runCatching { MonthDay.of(month, day.toInt()) }.getOrNull()
    }

    private fun relativeIn(line: String, anchor: LocalDate): MonthDay? {
        val d = todayLine.find(line)?.let { if (it.groupValues[1].equals("today", true)) 0L else 1L }
            ?: inDays.find(line)?.groupValues?.get(1)?.toLongOrNull()
            ?: return null
        return MonthDay.from(anchor.plusDays(d))
    }

    private fun monthOf(s: String): Int? = when (s.lowercase().take(3)) {
        "jan" -> 1; "feb" -> 2; "mar" -> 3; "apr" -> 4; "may" -> 5; "jun" -> 6
        "jul" -> 7; "aug" -> 8; "sep" -> 9; "oct" -> 10; "nov" -> 11; "dec" -> 12
        else -> null
    }
}

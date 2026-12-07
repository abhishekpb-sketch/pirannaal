package app.pirannaal.astro

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

/**
 * Every pirannaal day printed by the Uthara masapanchangam (calculated for Kollam) in 11 Malayalam
 * months between 2021 and 2027. The app must give the same date, or else flag the date as a close
 * call that names Uthara's date as the alternative.
 */
class UtharaArchiveTest {

    @Test fun matchesPublishedPanchangam() {
        val dir = File("src/main/assets")
        val engine = PirannaalEngine(
            EphemerisTables(File(dir, "nakshatra.bin").inputStream(), File(dir, "sankranti.bin").inputStream()),
            Place("Kollam", 8.8932, 76.6141, "Asia/Kolkata"),
        )
        val rows = javaClass.classLoader!!.getResource("uthara_pirannaal.csv")!!.readText()
            .lines().filter { it.isNotBlank() && !it.startsWith("#") }
        var exact = 0
        val flagged = ArrayList<String>()
        val wrong = ArrayList<String>()
        for (r in rows) {
            val (me, m, s, d) = r.split(",")
            val want = LocalDate.parse(d)
            val p = engine.pirannaal(me.toInt(), m.toInt(), s.toInt())!!
            val line = "${Malayalam.months[m.toInt()].en} $me ${Malayalam.stars[s.toInt()].en}: app ${p.date}, Uthara $want, " +
                "margin ${p.chosen.marginSec?.let { it / 60 }} min, ${p.chosen.reason}, ${p.choice}"
            when {
                p.date == want -> exact++
                p.alternatives.any { it.date == want } -> flagged += line
                else -> wrong += line
            }
        }
        println("Uthara archive: ${rows.size} days, $exact exact, ${flagged.size} flagged close calls, ${wrong.size} unexplained")
        flagged.forEach { println("  flagged  $it") }
        wrong.forEach { println("  WRONG    $it") }
        assertTrue("unexplained differences:\n" + wrong.joinToString("\n"), wrong.isEmpty())
    }
}

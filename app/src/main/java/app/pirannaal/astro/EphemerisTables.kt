package app.pirannaal.astro

import java.io.InputStream
import java.nio.ByteBuffer

/**
 * Nakshatra transitions and sankrantis precomputed from NASA JPL DE440 (see tools/ephemeris).
 * All instants are Unix epoch seconds (UTC). Lahiri ayanamsa, geocentric apparent positions.
 */
class EphemerisTables(nakshatraBin: InputStream, sankrantiBin: InputStream) {

    /** Instant at which transition k happens; the star that starts then is [nakAfter] (k). */
    private val nakTimes: LongArray
    private val nakFirst: Int
    private val sanTimes: LongArray
    private val sanFirstSign: Int

    init {
        // Read each file in one go and decode from memory (big-endian, as written by generate_tables.py):
        // far quicker at app start than ~90,000 small stream reads.
        nakshatraBin.use { stream ->
            val inp = ByteBuffer.wrap(stream.readBytes())
            require(inp.getInt() == MAGIC_NAK) { "bad nakshatra table" }
            val n = inp.getInt()
            nakFirst = inp.getInt()
            val times = LongArray(n)
            times[0] = inp.getLong()
            for (k in 1 until n) times[k] = times[k - 1] + inp.getInt()
            nakTimes = times
        }
        sankrantiBin.use { stream ->
            val inp = ByteBuffer.wrap(stream.readBytes())
            require(inp.getInt() == MAGIC_SAN) { "bad sankranti table" }
            val m = inp.getInt()
            sanFirstSign = inp.getInt()
            sanTimes = LongArray(m) { inp.getLong() }
        }
    }

    val firstInstant: Long get() = nakTimes.first()
    val lastInstant: Long get() = nakTimes.last()

    fun covers(epochSec: Long) = epochSec >= nakTimes.first() && epochSec < nakTimes.last()

    private fun nakAfter(k: Int) = Math.floorMod(nakFirst + k, 27)

    /** Index k of the last transition at or before t (or -1). */
    private fun lastTransitionAtOrBefore(t: Long): Int {
        var lo = 0
        var hi = nakTimes.size - 1
        if (t < nakTimes[0]) return -1
        while (lo < hi) {
            val mid = (lo + hi + 1) ushr 1
            if (nakTimes[mid] <= t) lo = mid else hi = mid - 1
        }
        return lo
    }

    /** The nakshatra running at instant t, with its start and end. */
    fun occurrenceAt(t: Long): StarSpan {
        val k = lastTransitionAtOrBefore(t)
        if (k < 0 || k >= nakTimes.size - 1) throw OutOfRangeException(t)
        return StarSpan(nakAfter(k), nakTimes[k], nakTimes[k + 1])
    }

    /** All nakshatra spans that overlap [from, to). */
    fun spansBetween(from: Long, to: Long): List<StarSpan> {
        var k = lastTransitionAtOrBefore(from)
        if (k < 0 || k >= nakTimes.size - 1) throw OutOfRangeException(from)
        val out = ArrayList<StarSpan>()
        while (k < nakTimes.size - 1 && nakTimes[k] < to) {
            out += StarSpan(nakAfter(k), nakTimes[k], nakTimes[k + 1])
            k++
        }
        if (k >= nakTimes.size - 1 && nakTimes.last() < to) throw OutOfRangeException(to)
        return out
    }

    /** First sankranti at or after t into sidereal sign [sign] (0 = Mesha … 11 = Meena). */
    fun nextSankranti(sign: Int, t: Long): Sankranti {
        var lo = 0
        var hi = sanTimes.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (sanTimes[mid] < t) lo = mid + 1 else hi = mid
        }
        var k = lo
        while (k < sanTimes.size) {
            if (Math.floorMod(sanFirstSign + k, 12) == sign) return Sankranti(sign, sanTimes[k])
            k++
        }
        throw OutOfRangeException(t)
    }

    /** Sankranti that most recently happened at or before t (the Sun's current sign began then). */
    fun sankrantiAtOrBefore(t: Long): Sankranti {
        var lo = 0
        var hi = sanTimes.size - 1
        if (t < sanTimes[0]) throw OutOfRangeException(t)
        while (lo < hi) {
            val mid = (lo + hi + 1) ushr 1
            if (sanTimes[mid] <= t) lo = mid else hi = mid - 1
        }
        return Sankranti(Math.floorMod(sanFirstSign + lo, 12), sanTimes[lo])
    }

    /** The sankranti right after the given one. */
    fun following(s: Sankranti): Sankranti = nextSankranti((s.sign + 1) % 12, s.time + 1)

    companion object {
        private const val MAGIC_NAK = 0x4E414B31 // "NAK1"
        private const val MAGIC_SAN = 0x53414E31 // "SAN1"
    }
}

/** One continuous stretch of a nakshatra: [start, end) in epoch seconds. */
data class StarSpan(val star: Int, val start: Long, val end: Long) {
    val durationSec: Long get() = end - start
    operator fun contains(t: Long) = t >= start && t < end
}

data class Sankranti(val sign: Int, val time: Long)

class OutOfRangeException(val epochSec: Long) :
    IllegalArgumentException("Date outside the supported range (1900–2149)")

package app.pirannaal.astro

import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Sunrise and sunset to a few seconds (Meeus, Astronomical Algorithms, ch. 15/25 with iteration).
 *
 * TRADITIONAL: the centre of the Sun on the true horizon, no refraction. This is what Kerala
 *   panchangams use (verified against the Uthara masapanchangam for Kollam, within ~10 s).
 * APPARENT: the upper edge of the Sun on the visible horizon, with standard refraction
 *   (what weather apps, timeanddate.com and Drik Panchang show) — about 3–4 minutes earlier.
 */
object SunCalc {

    enum class Mode(val altitudeDeg: Double) { TRADITIONAL(0.0), APPARENT(-0.8333) }

    private const val RAD = PI / 180.0

    /** Sunrise on the local civil date [date] at the given place, as epoch seconds. */
    fun sunrise(date: LocalDate, lat: Double, lon: Double, zone: ZoneId, mode: Mode): Long =
        event(date, lat, lon, zone, mode, rising = true)

    fun sunset(date: LocalDate, lat: Double, lon: Double, zone: ZoneId, mode: Mode): Long =
        event(date, lat, lon, zone, mode, rising = false)

    private fun event(date: LocalDate, lat: Double, lon: Double, zone: ZoneId, mode: Mode, rising: Boolean): Long {
        // Start from local apparent noon estimate: 12:00 local mean time at this longitude.
        val midnightUtc = date.atStartOfDay(zone).toEpochSecond()
        val noonLocal = date.atTime(12, 0).atZone(zone).toEpochSecond()
        var t = noonLocal.toDouble() + (if (rising) -6.0 else 6.0) * 3600.0
        val h0 = mode.altitudeDeg * RAD
        val phi = lat * RAD
        repeat(6) {
            val (ra, dec) = sunRaDec(t)
            val gmst = gmstDeg(t)
            // hour angle of the Sun now
            val ha = normalize180(gmst + lon - ra / RAD)
            val cosH0 = (sin(h0) - sin(phi) * sin(dec)) / (cos(phi) * cos(dec))
            if (cosH0 <= -1.0 || cosH0 >= 1.0) {
                // Polar day/night: fall back to 06:00 / 18:00 local time.
                return midnightUtc + if (rising) 6 * 3600 else 18 * 3600
            }
            val target = (if (rising) -1 else 1) * acos(cosH0) / RAD
            // The Sun's hour angle advances ~360° per day (sidereal rate minus the Sun's RA motion).
            val dtSec = (target - ha) / 360.0 * 86400.0
            t += normalizeDiff(dtSec)
        }
        return Math.round(t)
    }

    private fun normalizeDiff(dt: Double): Double {
        var d = dt
        while (d > 43200) d -= 86400
        while (d < -43200) d += 86400
        return d
    }

    private fun normalize180(x: Double): Double {
        var v = x % 360.0
        if (v > 180) v -= 360
        if (v < -180) v += 360
        return v
    }

    private fun julianDay(epochSec: Double) = epochSec / 86400.0 + 2440587.5

    /** Greenwich mean sidereal time in degrees (Meeus 12.4). */
    private fun gmstDeg(epochSec: Double): Double {
        val jd = julianDay(epochSec)
        val t = (jd - 2451545.0) / 36525.0
        val g = 280.46061837 + 360.98564736629 * (jd - 2451545.0) + 0.000387933 * t * t - t * t * t / 38710000.0
        return ((g % 360.0) + 360.0) % 360.0
    }

    /** Apparent right ascension and declination of the Sun (radians), Meeus ch. 25 (~0.01°). */
    private fun sunRaDec(epochSec: Double): Pair<Double, Double> {
        val jdTT = julianDay(epochSec) + deltaTSeconds(epochSec) / 86400.0
        val t = (jdTT - 2451545.0) / 36525.0
        val l0 = 280.46646 + 36000.76983 * t + 0.0003032 * t * t
        val m = (357.52911 + 35999.05029 * t - 0.0001537 * t * t) * RAD
        val c = (1.914602 - 0.004817 * t - 0.000014 * t * t) * sin(m) +
            (0.019993 - 0.000101 * t) * sin(2 * m) + 0.000289 * sin(3 * m)
        val trueLong = l0 + c
        val omega = (125.04 - 1934.136 * t) * RAD
        val lambda = (trueLong - 0.00569 - 0.00478 * sin(omega)) * RAD
        val eps0 = 23.0 + (26.0 + (21.448 - t * (46.815 + t * (0.00059 - t * 0.001813))) / 60.0) / 60.0
        val eps = (eps0 + 0.00256 * cos(omega)) * RAD
        val ra = atan2(cos(eps) * sin(lambda), cos(lambda))
        val dec = asin(sin(eps) * sin(lambda))
        return Pair(ra, dec)
    }

    /** ΔT (TT − UT) in seconds, Espenak & Meeus polynomials; only needs to be within a minute here. */
    private fun deltaTSeconds(epochSec: Double): Double {
        val y = 1970.0 + epochSec / (365.2425 * 86400.0)
        return when {
            y < 1920 -> { val u = y - 1900; -2.79 + 1.494119 * u - 0.0598939 * u * u + 0.0061966 * u * u * u - 0.000197 * u * u * u * u }
            y < 1941 -> { val u = y - 1920; 21.20 + 0.84493 * u - 0.076100 * u * u + 0.0020936 * u * u * u }
            y < 1961 -> { val u = y - 1950; 29.07 + 0.407 * u - u * u / 233 + u * u * u / 2547 }
            y < 1986 -> { val u = y - 1975; 45.45 + 1.067 * u - u * u / 260 - u * u * u / 718 }
            y < 2005 -> { val u = y - 2000; 63.86 + 0.3345 * u - 0.060374 * u * u + 0.0017275 * u * u * u + 0.000651814 * u * u * u * u + 0.00002373599 * u * u * u * u * u }
            y < 2050 -> { val u = y - 2000; 62.92 + 0.32217 * u + 0.005589 * u * u }
            y < 2150 -> -20 + 32 * ((y - 1820) / 100) * ((y - 1820) / 100) - 0.5628 * (2150 - y)
            else -> { val u = (y - 1820) / 100; -20 + 32 * u * u }
        }
    }
}

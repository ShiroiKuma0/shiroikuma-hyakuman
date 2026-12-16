package shiroikuma.hyakumanshunkan.seek

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Where the sun stood when a photo was taken, from its position and time alone — nothing is
 * looked up: the sun's height over the horizon, and whether it was rising or setting. The words
 * the search finds a photo by (sunrise, sunset, golden hour, dusk …) come from it ([Lookup]).
 * Close to a tenth of a degree, more than enough for that.
 */
object Sun {
    /** The sun at one moment: its height in degrees, and whether it had not yet passed its highest point that day. */
    class Light(val elevation: Double, val morning: Boolean)

    private fun rad(d: Double) = d * PI / 180
    private fun deg(r: Double) = r * 180 / PI
    private fun norm(d: Double, full: Double = 360.0) = ((d % full) + full) % full

    /** The sun at [utc] (milliseconds of real UTC) over [lat], [lon] in degrees. */
    fun at(utc: Long, lat: Double, lon: Double): Light {
        val n = utc / 86_400_000.0 + 2440587.5 - 2451545.0
        val mean = norm(280.460 + 0.9856474 * n)
        val anomaly = rad(norm(357.528 + 0.9856003 * n))
        val ecliptic = rad(mean + 1.915 * sin(anomaly) + 0.020 * sin(2 * anomaly))
        val tilt = rad(23.439 - 0.0000004 * n)
        val ascension = deg(atan2(cos(tilt) * sin(ecliptic), cos(ecliptic)))
        val declination = asin(sin(tilt) * sin(ecliptic))
        val sidereal = norm(18.697374558 + 24.06570982441908 * n, 24.0) * 15 + lon
        // The hour angle: below zero before the sun's highest point, above it after.
        val hour = norm(sidereal - ascension + 180) - 180
        val elevation = deg(asin(sin(rad(lat)) * sin(declination) + cos(rad(lat)) * cos(declination) * cos(rad(hour))))
        return Light(elevation, hour < 0)
    }

    /**
     * The real UTC of a photo taken at [wallClock] (the wall clock of the place, counted as if it
     * showed UTC) whose clock was [offsetMinutes] off UTC; where that is not known, the zone is
     * guessed from the longitude.
     */
    fun utcOf(wallClock: Long, offsetMinutes: Int?, lon: Double): Long =
        wallClock - (offsetMinutes ?: (Math.round(lon / 15.0) * 60).toInt()) * 60_000L
}

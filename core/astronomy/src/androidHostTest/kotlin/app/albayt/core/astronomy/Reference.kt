package app.albayt.core.astronomy

import app.albayt.core.model.Place
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.time.Instant

/**
 * The published tables the Moon pages are held to, as test resources: JPL Horizons (`horizons/`), the US Naval
 * Observatory (`usno/`), NASA's eclipse catalogues (`nasa/`) and the Yale Bright Star Catalogue (`yale/`). Each file
 * says at its top where it came from and how it was asked for.
 */
internal object Reference {

    /** The five places the Horizons tables were asked for: tropics, both mid-latitudes, and above the polar circle. */
    val SITES = mapOf(
        "MECCA" to Place(21.4225, 39.8262),
        "JAKARTA" to Place(-6.2088, 106.8456),
        "TROMSO" to Place(69.6492, 18.9553),
        "SYDNEY" to Place(-33.8688, 151.2093),
        "LONDON" to Place(51.5072, -0.1276),
    )

    val BODIES = listOf("Sun", "Moon")

    /** The US Naval Observatory's one place with both the sun's and the moon's rises and sets, for the year 2019. */
    val USNO_PLACE = Place(29.0, -81.0)

    /** A file's rows, each split at spaces; lines that begin with # are its notes. */
    fun rows(path: String): List<List<String>> = lines(path).map { it.trim().split(Regex("\\s+")) }

    /** A file's lines as they are, without its notes. */
    fun lines(path: String): List<String> =
        checkNotNull(javaClass.classLoader?.getResource(path)) { "missing $path" }.readText().lines()
            .filter { it.isNotBlank() && !it.startsWith("#") }

    /** The files give a time to the minute: 2026-12-23T09:00Z. */
    fun instant(minute: String): Instant = Instant.parse(minute.replace("Z", ":00Z"))

    fun minutesApart(a: Instant, b: Instant): Double = abs((a - b).inWholeMilliseconds) / MILLIS_PER_MINUTE

    fun minutesFrom(earlier: Instant, later: Instant): Double =
        (later - earlier).inWholeMilliseconds / MILLIS_PER_MINUTE

    /** The moment a [share] of the way from [a] to [b]. */
    fun between(a: Instant, b: Instant, share: Double): Instant =
        Instant.fromEpochMilliseconds(a.toEpochMilliseconds() + ((b - a).inWholeMilliseconds * share).toLong())

    /** The angle between two directions given as longitude and latitude on any sphere, in degrees (haversine). */
    fun separation(lon1: Double, lat1: Double, lon2: Double, lat2: Double): Double {
        val north = sin(Math.toRadians(lat2 - lat1) / 2)
        val east = sin(Math.toRadians(lon2 - lon1) / 2)
        val a = north * north + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * east * east
        return Math.toDegrees(2 * asin(sqrt(a)))
    }

    /** The difference of two angles, brought into −180..180. */
    fun angleBetween(a: Double, b: Double): Double = ((a - b + TURN + TURN / 2) % TURN + TURN) % TURN - TURN / 2

    /** One line of a table of where a body stands. */
    class Stand(val time: Instant, val azimuth: Double, val altitude: Double) {
        /** The angle across the sky to where we put the body, in degrees. */
        fun apartFrom(azimuth: Double, altitude: Double): Double =
            separation(azimuth, altitude, this.azimuth, this.altitude)
    }

    /**
     * Where the body stands at [at], between the two lines of [table] that bracket it: the straight line between
     * their directions, which over five minutes of sky leaves the true path by under 0.005°. Null outside the table.
     */
    fun standAt(table: List<Stand>, at: Instant): Stand? {
        val after = table.indexOfFirst { it.time >= at }
        return when {
            after < 0 -> null
            table[after].time == at -> table[after]
            after == 0 -> null
            else -> {
                val a = table[after - 1]
                val b = table[after]
                val share = (at - a.time).inWholeMilliseconds.toDouble() / (b.time - a.time).inWholeMilliseconds
                val va = direction(a.azimuth, a.altitude)
                val vb = direction(b.azimuth, b.altitude)
                val v = DoubleArray(va.size) { va[it] + (vb[it] - va[it]) * share }
                val length = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
                Stand(at, (Math.toDegrees(atan2(v[0], v[1])) + TURN) % TURN, Math.toDegrees(asin(v[2] / length)))
            }
        }
    }

    /** A direction in the sky as a vector of length one: east, north, up. */
    private fun direction(azimuth: Double, altitude: Double): DoubleArray {
        val az = Math.toRadians(azimuth)
        val alt = Math.toRadians(altitude)
        return doubleArrayOf(cos(alt) * sin(az), cos(alt) * cos(az), sin(alt))
    }

    /** A list cut into runs: a new run begins wherever [breaks] says two neighbours do not belong together. */
    fun <T> runs(list: List<T>, breaks: (T, T) -> Boolean): List<List<T>> {
        val result = mutableListOf(mutableListOf<T>())
        list.forEach { item ->
            val last = result.last().lastOrNull()
            if (last != null && breaks(last, item)) result += mutableListOf<T>()
            result.last() += item
        }
        return result.filter { it.isNotEmpty() }
    }

    /** The largest of what a test measures, kept to print and to hold to its tolerance. */
    class Worst {
        var value = 0.0
            private set

        fun take(vararg errors: Double) {
            value = maxOf(value, errors.maxOrNull() ?: 0.0)
        }

        override fun toString(): String = "%.3f".format(value)
    }

    /** The moon's half of a line of `horizons/geocentric.txt`. */
    class MoonLine(
        val group: String,
        val longitude: Double,
        val latitude: Double,
        val litPercent: Double,
        val distanceKm: Double,
        val rightAscension: Double,
        val declination: Double,
    )

    /** One line of `horizons/geocentric.txt`: the moon and the sun from the earth's centre, every three hours. */
    class Geocentric(val time: Instant, val moon: MoonLine, val sunGroup: String, val sunLongitude: Double) {
        /** The moon's elongation from the sun along the ecliptic, 0 to 360: the phase. */
        val elongation: Double get() = ((moon.longitude - sunLongitude) % TURN + TURN) % TURN
    }

    val geocentric: List<Geocentric> by lazy {
        rows("horizons/geocentric.txt").map { f ->
            val numbers = (2..7).map { f[it].toDouble() }
            val moon = MoonLine(f[1], numbers[0], numbers[1], numbers[2], numbers[3], numbers[4], numbers[5])
            Geocentric(instant(f[0]), moon, sunGroup = f[8], sunLongitude = f[9].toDouble())
        }
    }

    /**
     * Every moment in Horizons' table the moon's elongation reaches [angle] (0 new, 90 first quarter, 180 full, 270
     * last quarter), found on the straight line between the two lines that bracket it. Over three hours the
     * elongation grows by a degree and a half at a rate that changes by a thousandth, so the line is good to seconds.
     */
    fun phaseTimes(angle: Double): List<Instant> = geocentric.zipWithNext().mapNotNull { (a, b) ->
        val before = angleBetween(a.elongation, angle)
        val after = angleBetween(b.elongation, angle)
        val brackets = before <= 0 && after > 0 && after - before < JUMP
        if (brackets) between(a.time, b.time, -before / (after - before)) else null
    }

    /** Where Horizons' sun passes [longitude] along the ecliptic: 0 is March's equinox, 180 September's. */
    fun sunAt(longitude: Double): Instant = geocentric.zipWithNext().firstNotNullOf { (a, b) ->
        val before = angleBetween(a.sunLongitude, longitude)
        val after = angleBetween(b.sunLongitude, longitude)
        if (before > 0 || after <= 0) null else between(a.time, b.time, -before / (after - before))
    }

    const val MILLIS_PER_MINUTE = 60_000.0
    const val TURN = 360.0
    private const val JUMP = 10.0
}

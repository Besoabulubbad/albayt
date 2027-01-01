package app.albayt.core.astronomy

import app.albayt.core.model.Place
import app.albayt.core.model.SkyStar
import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.Vector
import io.github.cosinekitty.astronomy.illumination
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.cos
import kotlin.math.sin
import kotlin.time.Instant

/** The stars the eye can see around the moon, where they truly are (THIRD_PARTY.md: NASA's star map). */
interface StarsAroundMoon {
    /**
     * The stars and the planets within [REACH] degrees of the moon, for someone at [place] who faces it at [at], or
     * as they will stand at its next rise while it is down; with no place, with the sky's north up.
     */
    suspend fun around(place: Place?, at: Instant): List<SkyStar>

    companion object {
        const val REACH = 85.0
    }
}

class BundledStars(private val read: suspend (String) -> ByteArray) : StarsAroundMoon {

    /** A star's direction (length one), its brightness and its colour. */
    private class Star(val x: Double, val y: Double, val z: Double, val magnitude: Double, val warmth: Double)

    private val mutex = Mutex()
    private var stars: List<Star>? = null

    override suspend fun around(place: Place?, at: Instant): List<SkyStar> {
        val all = mutex.withLock { stars ?: load().also { stars = it } }
        val view = MoonView.from(place, at.toTime())
        // The view's own time, which is the next rise while the moon is down: the engine refuses to mix two times.
        val time = view.time
        return all.mapNotNull { star ->
            view.place(Vector(star.x, star.y, star.z, time), StarsAroundMoon.REACH)
                ?.let { (across, up) -> SkyStar(across, up, star.magnitude, star.warmth) }
        } + planets(view, time)
    }

    private fun planets(view: MoonView, time: Time): List<SkyStar> = PLANETS.mapNotNull { (planet, warmth) ->
        val towards = view.seen(planet)
        view.place(towards / towards.length(), StarsAroundMoon.REACH)
            ?.let { (across, up) -> SkyStar(across, up, illumination(planet, time).mag, warmth) }
    }

    private suspend fun load(): List<Star> = read(FILE).decodeToString().lineSequence()
        .filter { it.isNotBlank() && !it.startsWith("#") }
        .map { line ->
            val (ascension, declination) = line.split('\t').take(2).map(String::toDouble)
            val (magnitude, warmth) = line.split('\t').drop(2)
            val east = ascension * MoonView.RADIANS
            val north = declination * MoonView.RADIANS
            Star(
                x = cos(north) * cos(east),
                y = cos(north) * sin(east),
                z = sin(north),
                magnitude = magnitude.toDouble(),
                warmth = warmth.toInt() / WARMEST,
            )
        }.toList()

    private companion object {
        const val FILE = "files/stars.tsv"
        const val WARMEST = 9.0

        /** The five planets the eye sees, and how warm each looks: Mars is the orange one, Saturn and Jupiter pale. */
        val PLANETS = mapOf(
            Body.Mercury to 0.2,
            Body.Venus to 0.1,
            Body.Mars to 1.0,
            Body.Jupiter to 0.2,
            Body.Saturn to 0.4,
        )
    }
}

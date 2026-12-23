package app.albayt.core.data

import app.albayt.core.astronomy.Sky
import app.albayt.core.model.LunarNight
import app.albayt.core.model.MoonState
import app.albayt.core.model.Place
import kotlin.time.Instant

/**
 * The sky, computed on the device (ADR 0017), for the use cases: the moon everywhere at once, and the lunar night,
 * which depends on the place (a night starts at sunset). Nothing here uses the network.
 */
interface SkyRepository {
    fun moon(at: Instant): MoonState

    fun nextNewMoon(after: Instant): Instant

    /** «الليلة n» at [place], or null where the engine cannot place the month (polar nights). */
    fun lunarNight(place: Place, at: Instant): LunarNight?
}

internal class EngineSkyRepository(private val sky: Sky) : SkyRepository {
    override fun moon(at: Instant): MoonState = sky.moon(at)

    override fun nextNewMoon(after: Instant): Instant = sky.nextNewMoon(after)

    override fun lunarNight(place: Place, at: Instant): LunarNight? = sky.lunarNight(place, at)
}

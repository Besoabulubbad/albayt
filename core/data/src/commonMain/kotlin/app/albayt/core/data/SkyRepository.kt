package app.albayt.core.data

import app.albayt.core.astronomy.Sky
import app.albayt.core.model.LunarNight
import app.albayt.core.model.MoonStand
import app.albayt.core.model.MoonState
import app.albayt.core.model.Place
import app.albayt.core.model.SkyPath
import app.albayt.core.model.SkyPosition
import kotlin.time.Instant

/**
 * The sky, computed on the device (ADR 0017), for the use cases: the moon everywhere at once, and what depends on
 * the place: the lunar night (a night starts at sunset), where the moon stands, and its passage from rise to set.
 * Nothing here uses the network.
 */
interface SkyRepository {
    fun moon(at: Instant): MoonState

    fun nextNewMoon(after: Instant): Instant

    /** «الليلة n» at [place], or null where the engine cannot place the month (polar nights). */
    fun lunarNight(place: Place, at: Instant): LunarNight?

    /** Where the moon stands at [at], seen from [place]: its direction and its height. */
    fun moonPosition(place: Place, at: Instant): SkyPosition

    /**
     * How the moon leans for someone at [place], and where its light comes from; while it is down, as it will stand
     * when it next rises. With no place, as it stands when the sky's north is up.
     */
    fun moonStand(place: Place?, at: Instant): MoonStand

    /**
     * The passage the moon is on at [at], or the next one if it is down: its rise, its highest and its set. Near the
     * poles any of them can be missing, and where the moon does not come up within two days the path is empty.
     */
    fun moonPath(place: Place, at: Instant): SkyPath
}

internal class EngineSkyRepository(private val sky: Sky) : SkyRepository {
    override fun moon(at: Instant): MoonState = sky.moon(at)

    override fun nextNewMoon(after: Instant): Instant = sky.nextNewMoon(after)

    override fun lunarNight(place: Place, at: Instant): LunarNight? = sky.lunarNight(place, at)

    override fun moonPosition(place: Place, at: Instant): SkyPosition = sky.moonPosition(place, at)

    override fun moonStand(place: Place?, at: Instant): MoonStand = sky.moonStand(place, at)

    override fun moonPath(place: Place, at: Instant): SkyPath = sky.moonPath(place, at)
}

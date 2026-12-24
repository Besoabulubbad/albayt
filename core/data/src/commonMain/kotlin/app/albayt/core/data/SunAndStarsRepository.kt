package app.albayt.core.data

import app.albayt.core.astronomy.NotableMoments
import app.albayt.core.astronomy.SunAndStars
import app.albayt.core.model.NightRise
import app.albayt.core.model.Place
import app.albayt.core.model.Road
import app.albayt.core.model.SkyPath
import app.albayt.core.model.UpSpan
import kotlin.time.Instant

/**
 * The moon read against the sun and the stars, computed on the device (ADR 0017), for the use cases: the sun's
 * path beside the moon's, when each is up, how much later the moon rises each night, and the road the two travel
 * among the stars. Nothing here uses the network.
 */
interface SunAndStarsRepository {
    /** The passage the sun is on at [at], or the next one if it is down. */
    fun sunPath(place: Place, at: Instant): SkyPath

    /** The sun's path on the day of the summer solstice nearest [at], in the place's own half of the earth. */
    fun summerSunPath(place: Place, at: Instant): SkyPath

    /** The stretches of [from]..[until] through which the sun is above the horizon. */
    fun sunUp(place: Place, from: Instant, until: Instant): List<UpSpan>

    /** The stretches of [from]..[until] through which the moon is above the horizon. */
    fun moonUp(place: Place, from: Instant, until: Instant): List<UpSpan>

    /**
     * Seven nights around the night [at] falls in, that night third: each with its moonrise, how much later it came
     * than the one before, and how long after its sunset. Empty where nights cannot be counted.
     */
    fun nightRises(place: Place, at: Instant): List<NightRise>

    /** The full moon nearest an autumn equinox of the place's half of the earth, at or after [after]. */
    fun nextHarvestFullMoon(place: Place, after: Instant): Instant

    /** The road among the stars at [at], with the nearest bright star as seen from [place]. */
    fun road(place: Place, at: Instant): Road
}

internal class EngineSunAndStars(
    private val sky: SunAndStars,
    private val notable: NotableMoments,
) : SunAndStarsRepository {
    override fun sunPath(place: Place, at: Instant): SkyPath = sky.sunPath(place, at)

    override fun summerSunPath(place: Place, at: Instant): SkyPath = sky.summerSunPath(place, at)

    override fun sunUp(place: Place, from: Instant, until: Instant): List<UpSpan> = sky.sunUp(place, from, until)

    override fun moonUp(place: Place, from: Instant, until: Instant): List<UpSpan> = sky.moonUp(place, from, until)

    override fun nightRises(place: Place, at: Instant): List<NightRise> = sky.nightRises(place, at)

    override fun nextHarvestFullMoon(place: Place, after: Instant): Instant = notable.nextHarvestFullMoon(place, after)

    override fun road(place: Place, at: Instant): Road = sky.road(at, place)
}

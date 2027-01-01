package app.albayt.core.data

import app.albayt.core.astronomy.StarsAroundMoon
import app.albayt.core.model.Place
import app.albayt.core.model.SkyStar
import kotlin.time.Instant

/** The stars and the planets around the moon, for the use cases. Nothing here uses the network. */
interface StarsRepository {
    /** Those around the moon for someone at [place] who faces it, or with the sky's north up where there is none. */
    suspend fun aroundMoon(place: Place?, at: Instant): List<SkyStar>
}

internal class BundledStarsRepository(private val stars: StarsAroundMoon) : StarsRepository {
    override suspend fun aroundMoon(place: Place?, at: Instant): List<SkyStar> = stars.around(place, at)
}

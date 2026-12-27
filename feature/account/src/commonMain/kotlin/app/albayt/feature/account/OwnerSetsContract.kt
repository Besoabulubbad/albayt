package app.albayt.feature.account

import app.albayt.core.common.Problem
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.PartId

/**
 * How the last asking of the service went, for a page of what an owner sets (O6 to O8). What the phone last knew
 * stays on the page whatever this says: "offline, the app keeps the last answer it had" (ADR 0040).
 */
sealed interface Fetching {
    /** The service is being asked. */
    data object Under : Fetching

    /** It answered: what the page shows is what the service has. */
    data object Done : Fetching

    /** It could not be asked, by one of the nine causes: what the page shows, if anything, is what was last known. */
    data class Failed(val problem: Problem) : Fetching
}

/**
 * A part of the app that this version has a name for (O6, ADR 0040). The service may list others: a part this app
 * does not hold is not listed, since a switch for it would change nothing here (the map of stage 5, point 24).
 *
 * [here]: the part is in the app. «دراسة» is not yet (stage 3 of the plan): what an owner sets for it is kept by the
 * service and holds from the day it comes, and the pages say so. The day it is built, this word changes with it.
 */
enum class AppPart(val id: PartId, val here: Boolean) {
    Study(PartId("study"), here = false),
    ;

    companion object {
        fun of(id: PartId): AppPart? = entries.firstOrNull { it.id == id }
    }
}

/** What stands on a page of the last change of a part: on its way, not asked, or refused by the rules. */
sealed interface PartSaid {
    val part: AppPart

    data class Saving(override val part: AppPart) : PartSaid
    data class Failed(override val part: AppPart, val problem: Problem) : PartSaid
    data class Refused(override val part: AppPart, val why: HouseRefusal) : PartSaid
}

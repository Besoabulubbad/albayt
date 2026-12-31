package app.albayt.feature.moon

import app.albayt.core.domain.CrescentAhead
import app.albayt.core.domain.MomentsAhead
import app.albayt.core.domain.MoonRoad
import app.albayt.core.domain.MoonWithSun
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState
import kotlin.time.Instant

/**
 * The next crescent (design v10 H6). [crescent] is computed on the device and is null until that is done; where the
 * first night cannot be found ([unavailable]) the page holds its bar and the way back, and for a city where the sun
 * does not set these days ([noNights]) the one sentence that says so (round 4, point 10).
 * [remind] says whether «نبّهني ليلة الهلال» is on; null where this build cannot remind, and then it is not drawn.
 */
data class MoonCrescentUiState(
    val crescent: CrescentAhead? = null,
    val unavailable: Boolean = false,
    val noNights: Boolean = false,
    val remind: Boolean? = null,
) : UiState

/**
 * The moon's notable moments (design v10 H10). [moments] is computed on the device and is null until that is done;
 * [unavailable] without a city.
 * [bells] holds, for each row that can still be reminded of (by its key), when its reminder would be said; [rung]
 * holds the keys whose bell is on. Where this build cannot remind, [bells] is empty and no bell is drawn.
 */
data class MoonMomentsUiState(
    val moments: MomentsAhead? = null,
    val unavailable: Boolean = false,
    val bells: Map<String, Instant> = emptyMap(),
    val rung: Set<String> = emptySet(),
) : UiState

/**
 * The moon read against the sun (design v10 H8). [sun] is computed on the device and is null until that is done;
 * [unavailable] without a city, or where nights cannot be counted for it; the second of the two is [noNights], and
 * the page then says so in one sentence (round 4, point 10).
 */
data class MoonSunUiState(
    val sun: MoonWithSun? = null,
    val unavailable: Boolean = false,
    val noNights: Boolean = false,
) : UiState

/** Why the moon changes (design v10 H9). [road] is computed on the device and is null until that is done. */
data class MoonWhyUiState(val road: MoonRoad? = null, val unavailable: Boolean = false) : UiState

/** What a person can do on a moon page that only shows: go back. */
sealed interface MoonPageIntent : UiIntent {
    data object Back : MoonPageIntent
}

/** What a person can do on the next crescent's page. */
sealed interface MoonCrescentIntent : UiIntent {
    data object Back : MoonCrescentIntent

    /** «نبّهني ليلة الهلال», turned on or off: the same reminder as «ليلة الهلال» on the sheet «نبّهني». */
    data class Remind(val on: Boolean) : MoonCrescentIntent
}

/** What a person can do on the page of the notable moments. */
sealed interface MoonMomentsIntent : UiIntent {
    data object Back : MoonMomentsIntent

    /**
     * The bell of the moment [key], turned on or off. Turned on, [title] and [text] are what its reminder will
     * say: the row's own words.
     */
    data class Bell(val key: String, val on: Boolean, val title: String, val text: String) : MoonMomentsIntent
}

sealed interface MoonPageEffect : UiEffect {
    data object Back : MoonPageEffect
}

package app.albayt.feature.moon

import app.albayt.core.domain.MoonTonight
import app.albayt.core.model.City
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * The Moon page, tonight (design v10 H4) with its city sheet (H4b).
 *
 * - [moon] is computed on the device, and is null only until that is done: nothing is drawn before it. Its `sky` is
 *   null until a city is chosen; then everything that needs a place is replaced by the one row that opens the sheet.
 * - [cities] is the sheet «مدينتك» while it is open.
 */
data class MoonUiState(val moon: MoonTonight? = null, val cities: CitySheet? = null) : UiState

/**
 * The city sheet: what is typed, and the cities to choose from. Before anything is typed those are the largest of
 * the phone's own time zone; after, what the search found in the whole list.
 *
 * - [searching] is true from a change of [query] until its cities are here, so that "nothing found" is never said
 *   too early.
 * - [locating] is true while the phone finds its approximate place.
 * - [noLocation] is true once that failed or was refused: the row says so, and the list is still there.
 */
data class CitySheet(
    val query: String = "",
    val cities: List<City> = emptyList(),
    val searching: Boolean = true,
    val locating: Boolean = false,
    val noLocation: Boolean = false,
)

sealed interface MoonIntent : UiIntent {
    /** The page is on screen, or a minute has passed on it: the moon has moved, so it is read anew. */
    data object Shown : MoonIntent
    data object Back : MoonIntent
    data object OpenCities : MoonIntent
    data object CloseCities : MoonIntent
    data class Search(val query: String) : MoonIntent
    data class Choose(val city: City) : MoonIntent

    /** «استخدم موقعي التقريبي». */
    data object UseLocation : MoonIntent

    /** The phone's question about the approximate location was answered. */
    data class LocationAnswered(val allowed: Boolean) : MoonIntent
}

sealed interface MoonEffect : UiEffect {
    data object Back : MoonEffect

    /** Ask the phone for leave to read the approximate location; the answer comes back as an intent. */
    data object AskLocation : MoonEffect
}

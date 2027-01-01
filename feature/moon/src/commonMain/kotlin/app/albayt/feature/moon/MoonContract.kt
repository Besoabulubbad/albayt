package app.albayt.feature.moon

import app.albayt.core.domain.MoonDoors
import app.albayt.core.domain.MoonReminderKind
import app.albayt.core.domain.MoonTonight
import app.albayt.core.model.City
import app.albayt.core.model.SkyStar
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.navigation.MoonCrescentKey
import app.albayt.core.navigation.MoonMomentsKey
import app.albayt.core.navigation.MoonMonthKey
import app.albayt.core.navigation.MoonSunKey
import app.albayt.core.navigation.MoonWhyKey
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * The Moon page, tonight (design v10 H4) with its city sheet (H4b).
 *
 * - [moon] is computed on the device, and is null only until that is done: nothing is drawn before it. Its `sky` is
 *   null until a city is chosen; then everything that needs a place is replaced by the one row that opens the sheet.
 * - [cityGone] is true when the city the person had chosen is no longer in the list: that row then says so.
 * - [cities] is the sheet «مدينتك» while it is open.
 * - [doors] is what the doors to the moon's other pages say, once it is computed for the city; a door whose page
 *   has nothing for the city is not shown.
 * - [stars] are the stars around the moon; empty until they are read, and where they cannot be: the page is whole
 *   without them.
 */
data class MoonUiState(
    val moon: MoonTonight? = null,
    val cities: CitySheet? = null,
    val doors: MoonDoors? = null,
    val reminding: RemindingState? = null,
    val cityGone: Boolean = false,
    val stars: List<SkyStar> = emptyList(),
) : UiState

/**
 * The moon's reminders on tonight's page (H4c); null where this build cannot remind, and then no bell is drawn.
 * [kinds] are the ones turned on; [open] while the sheet «نبّهني» is.
 */
data class RemindingState(val kinds: Set<MoonReminderKind> = emptySet(), val open: Boolean = false)

/**
 * The city sheet: what is typed, and the cities to choose from. Before anything is typed those are the largest of
 * the phone's own time zone; after, what the search found in the whole list.
 *
 * - [searching] is true from a change of [query] until its cities are here, so that "nothing found" is never said
 *   too early.
 * - [locating] is true while the phone finds its approximate place.
 * - [trouble] is why that brought no place: the row says which, and the list is still there.
 * - [unread] is true when the bundled list itself could not be read: the sheet says so in the list's place.
 */
data class CitySheet(
    val query: String = "",
    val cities: List<City> = emptyList(),
    val searching: Boolean = true,
    val locating: Boolean = false,
    val trouble: LocationTrouble? = null,
    val unread: Boolean = false,
)

/** Why the phone's place could not be used: each has its own words, and its own way on. */
enum class LocationTrouble {
    /** The person does not let the app read it: the phone's settings are the way. */
    NotAllowed,

    /** The phone's location is turned off for every app. */
    TurnedOff,

    /** The phone has no place to give now. */
    NoPlace,
}

/** The doors on tonight's page, in the order the board draws them, each with the page it opens. */
enum class MoonDoor(val key: AppNavKey) {
    WithSun(MoonSunKey),
    Month(MoonMonthKey),
    Crescent(MoonCrescentKey),
    Why(MoonWhyKey),
    Moments(MoonMomentsKey),
}

sealed interface MoonIntent : UiIntent {
    /** The page is on screen again: everything on it is read anew. */
    data object Shown : MoonIntent

    /** A minute has passed on the page: the moon has moved, so what is said of this moment is read anew. */
    data object Tick : MoonIntent
    data object Back : MoonIntent

    /** A door to one of the moon's other pages. */
    data class Open(val door: MoonDoor) : MoonIntent

    /** «دلّني»: where the moon is now, with the compass. */
    data object Guide : MoonIntent

    /** The sheet «نبّهني» and its three switches. */
    sealed interface Reminding : MoonIntent
    data object OpenReminders : Reminding
    data object CloseReminders : Reminding
    data class Remind(val kind: MoonReminderKind, val on: Boolean) : Reminding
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

    /** Open [key] on top of the page. */
    data class Open(val key: AppNavKey) : MoonEffect

    /** Ask the phone for leave to read the approximate location; the answer comes back as an intent. */
    data object AskLocation : MoonEffect
}

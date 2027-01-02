package app.albayt.feature.dhikr

import app.albayt.core.model.Reciter
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * ذِكر (design v10 W2c): the top bar and the two cards. [radio] is what the radio's card shows: it plays in place.
 * [announcement] is the line an owner wrote for everyone (O8), while it is on: null while there is none, in a build
 * with no service, and on a phone nobody is signed in on, which asks the service nothing (ADR 0057). The card of the
 * daily reading shows the reading's own state ([DailyUiState]), which this page does not hold.
 */
data class DhikrUiState(
    val radio: RadioAir = RadioAir.Stopped,
    val announcement: String? = null,
    /** The station the card plays, by its reciter. */
    val station: Reciter = Reciter.Default,
) : UiState

sealed interface DhikrIntent : UiIntent {
    data object Back : DhikrIntent

    /** A press on the dial: it starts the radio, or stops it while it plays or is on its way (W2c). */
    data object PlayRadio : DhikrIntent

    /** A press on the rest of the radio's card: it opens the radio's own page (R1). */
    data object OpenRadio : DhikrIntent

    /** A press on the card «تلاوة اليوم»: it opens the daily reading's page. */
    data object OpenDaily : DhikrIntent
}

sealed interface DhikrEffect : UiEffect {
    data object Back : DhikrEffect

    /** Open the radio's own page (R1) on top of this one. */
    data object OpenRadio : DhikrEffect

    /** Open the daily reading's page on top of this one. */
    data object OpenDaily : DhikrEffect
}

package app.albayt.feature.dhikr

import app.albayt.core.model.SleepTimer
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * «إذاعة القرآن» (design v10 R1): the dial, what is on air and what comes after it, and the page's rows.
 *
 * - [air] is what the head shows.
 * - [sleepTimer] is the radio's own «مؤقت النوم» as it is kept; null until it is read, and the row is not drawn till
 *   then. [sleepMinutesLeft] is the time left on a timer that counts, in whole minutes with the one under way
 *   counted; zero while the ayah on air is heard out; null while none counts.
 * - [choosingTimer] while the timer's choices are open in their sheet.
 */
data class RadioUiState(
    val air: RadioAir = RadioAir.Stopped,
    val sleepTimer: SleepTimer? = null,
    val sleepMinutesLeft: Int? = null,
    val choosingTimer: Boolean = false,
) : UiState

sealed interface RadioIntent : UiIntent {
    data object Back : RadioIntent

    /** A press on the dial: it starts the radio, or stops it while it plays or is on its way. */
    data object Dial : RadioIntent

    /** «أعد المحاولة», under the words that say the radio could not be had. */
    data object Retry : RadioIntent

    /** The row «مؤقت النوم» opens its choices ([open]), or they are closed with nothing chosen. */
    data class TimerChoices(val open: Boolean) : RadioIntent

    /** One of the timer's choices was pressed. */
    data class ChooseTimer(val timer: SleepTimer) : RadioIntent

    /** «افتح السورة التي تُتلى». */
    data object OpenSurah : RadioIntent
}

sealed interface RadioEffect : UiEffect {
    data object Back : RadioEffect

    /** Open the Mushaf at [verseKey] («18:10»), the ayah on air, on top of this page. */
    data class OpenMushaf(val verseKey: String) : RadioEffect
}

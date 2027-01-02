package app.albayt.feature.dhikr

import app.albayt.core.domain.StationNow
import app.albayt.core.model.Reciter
import app.albayt.core.model.SleepTimer
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * «إذاعة القرآن» (design v10 R1) and the sheet of its settings (R3): the dial, what is on air and what comes after
 * it, the page's rows, and what the person chose for the radio.
 *
 * - [air] is what the head shows.
 * - [sleepTimer] is the radio's own «مؤقت النوم» as it is kept, and [autoplay] is «شغّلها عند فتح ذِكر». Both are
 *   null until they are read, together: the timer's row is not drawn till then, and the sheet does not open.
 * - [sleepMinutesLeft] is the time left on a timer that counts, in whole minutes with the one under way counted;
 *   zero while the ayah on air is heard out; null while none counts.
 * - [station] is the station that is heard, by its reciter. [stations] is what each is on now, in the order they are
 *   offered, while the sheet of the stations (R2) is open ([stationsOpen]); it is empty until they are read.
 * - [settingsOpen] while «إعدادات الإذاعة» is open over the page.
 */
data class RadioUiState(
    val air: RadioAir = RadioAir.Stopped,
    val sleepTimer: SleepTimer? = null,
    val sleepMinutesLeft: Int? = null,
    val autoplay: Boolean? = null,
    val settingsOpen: Boolean = false,
    val station: Reciter = Reciter.Default,
    val stations: List<StationNow> = emptyList(),
    val stationsOpen: Boolean = false,
) : UiState

sealed interface RadioIntent : UiIntent {
    data object Back : RadioIntent

    /** A press on the dial: it starts the radio, or stops it while it plays or is on its way. */
    data object Dial : RadioIntent

    /** «أعد المحاولة», under the words that say the radio could not be had. */
    data object Retry : RadioIntent

    /** The gear, or the row «مؤقت النوم», opens «إعدادات الإذاعة» ([open]); or the sheet is closed. */
    data class Settings(val open: Boolean) : RadioIntent

    /** The row «المحطة» opens the stations ([open]); or their sheet is closed. */
    data class Stations(val open: Boolean) : RadioIntent

    /** A station was pressed in the sheet: it is heard from now on, and the sheet closes. */
    data class ChooseStation(val station: Reciter) : RadioIntent

    /** One of the timer's four segments was pressed, in the sheet. */
    data class ChooseTimer(val timer: SleepTimer) : RadioIntent

    /** The switch «شغّلها عند فتح ذِكر» was turned [on] or off. */
    data class Autoplay(val on: Boolean) : RadioIntent

    /** «افتح السورة التي تُتلى». */
    data object OpenSurah : RadioIntent
}

sealed interface RadioEffect : UiEffect {
    data object Back : RadioEffect

    /** Open the Mushaf at [verseKey] («18:10»), the ayah on air, on top of this page. */
    data class OpenMushaf(val verseKey: String) : RadioEffect
}

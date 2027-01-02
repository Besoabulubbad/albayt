package app.albayt.feature.dhikr

import app.albayt.core.analytics.RadioFrom
import app.albayt.core.domain.Radio
import app.albayt.core.realtime.House
import app.albayt.core.ui.ScreenViewModel

/**
 * The ذِكر page (design v10 W2c). Its radio card plays in place: the dial starts the chosen station where it is
 * on air, and stops it. A radio has no pause: a press while it plays, or while its sound is on its way, stops it,
 * and the next press joins the present. A press on the rest of the card opens the radio's own page.
 *
 * **Opening the page** starts the radio by itself when «شغّلها عند فتح ذِكر» is on (the radio's settings, R3),
 * once for each time the page is opened: coming back to it from the radio's own page is not an opening. It starts
 * nothing over another sound, and nothing when the radio cannot be had; then the card stays as it was and says
 * nothing ([Radio.openedDhikr]).
 *
 * **The announcement line** (O8) is the seam's own state ([House]): it comes and goes by itself, as the phone last
 * heard it from the service, and is kept with no connection. The page asks for nothing of it.
 *
 * **The card «تلاوة اليوم»** opens the daily reading's page (ADR 0062). What it shows is the reading's own, from
 * its own ViewModel ([DailyViewModel]), as the live's part is the schedule's.
 *
 * A start from here, by the dial or by the page's opening, is counted as `radio_play` from `dhikr`, by the radio's
 * own side and only when a listening begins; its stop is counted there too. Nothing else is sent from this page.
 */
class DhikrViewModel(private val radio: Radio, house: House) :
    ScreenViewModel<DhikrUiState, DhikrIntent, DhikrEffect>(
        DhikrUiState(announcement = house.state.value.line),
    ) {

    init {
        launch { radio.air().collect { air -> setState { copy(radio = air) } } }
        launch { radio.station.collect { station -> setState { copy(station = station) } } }
        launch { radio.openedDhikr() }
        launch { house.state.collect { state -> setState { copy(announcement = state.line) } } }
    }

    override fun handle(intent: DhikrIntent) = when (intent) {
        DhikrIntent.Back -> sendEffect(DhikrEffect.Back)
        DhikrIntent.PlayRadio -> if (radio.state.value.active) radio.stop() else radio.play(RadioFrom.Dhikr)
        DhikrIntent.OpenRadio -> sendEffect(DhikrEffect.OpenRadio)
        DhikrIntent.OpenDaily -> sendEffect(DhikrEffect.OpenDaily)
    }
}

package app.albayt.feature.dhikr

import androidx.lifecycle.viewModelScope
import app.albayt.core.analytics.RadioFrom
import app.albayt.core.domain.Radio
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.launch

/**
 * The ذِكر page (design v10 W2c). Its radio card plays in place: the dial starts the app's one station where it is
 * on air, and stops it. A radio has no pause: a press while it plays, or while its sound is on its way, stops it,
 * and the next press joins the present. A press on the rest of the card opens the radio's own page.
 *
 * A start from here is counted as `radio_play` from `dhikr`, by the radio's own side and only when a listening
 * begins; its stop is counted there too. Nothing else is sent from this page.
 */
class DhikrViewModel(private val radio: Radio) :
    ScreenViewModel<DhikrUiState, DhikrIntent, DhikrEffect>(DhikrUiState()) {

    init {
        viewModelScope.launch { radio.air().collect { air -> setState { copy(radio = air) } } }
    }

    override fun handle(intent: DhikrIntent) = when (intent) {
        DhikrIntent.Back -> sendEffect(DhikrEffect.Back)
        DhikrIntent.PlayRadio -> if (radio.state.value.active) radio.stop() else radio.play(RadioFrom.Dhikr)
        DhikrIntent.OpenRadio -> sendEffect(DhikrEffect.OpenRadio)
    }
}

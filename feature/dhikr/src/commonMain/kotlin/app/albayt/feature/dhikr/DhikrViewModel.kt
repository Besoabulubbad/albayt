package app.albayt.feature.dhikr

import app.albayt.core.ui.ScreenViewModel

/**
 * The ذِكر page before the radio can play. It holds no use case: where "now" comes from is not decided yet (the map
 * of stage 4, version 6), and until it is, a press on the radio's card or on its dial is answered with «قريبًا», as
 * a closed place of the main page answers. Nothing is counted for such a press: the tracking plan has no event for
 * it, and ذِكر is being built, not locked.
 */
class DhikrViewModel : ScreenViewModel<DhikrUiState, DhikrIntent, DhikrEffect>(DhikrUiState()) {

    override fun handle(intent: DhikrIntent) = when (intent) {
        DhikrIntent.Back -> sendEffect(DhikrEffect.Back)
        DhikrIntent.PlayRadio, DhikrIntent.OpenRadio -> setState { copy(soon = true) }
        DhikrIntent.SoonShown -> setState { copy(soon = false) }
    }
}

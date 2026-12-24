package app.albayt.feature.account

import androidx.lifecycle.viewModelScope
import app.albayt.core.domain.UsageCounting
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.launch

class WhatWeKeepViewModel(private val usage: UsageCounting) :
    ScreenViewModel<WhatWeKeepUiState, WhatWeKeepIntent, WhatWeKeepEffect>(WhatWeKeepUiState(usage.available)) {

    init {
        viewModelScope.launch { usage.on.collect { setState { copy(counting = it) } } }
    }

    override fun handle(intent: WhatWeKeepIntent) {
        when (intent) {
            WhatWeKeepIntent.Back -> sendEffect(WhatWeKeepEffect.Back)
            // Turning it off stops the counting at once and forgets what this phone sent before (ADR 0039).
            is WhatWeKeepIntent.Count -> viewModelScope.launch { usage.set(intent.on) }
        }
    }
}

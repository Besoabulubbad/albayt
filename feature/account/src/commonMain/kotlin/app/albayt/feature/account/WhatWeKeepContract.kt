package app.albayt.feature.account

import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * «ما نحفظه عنك» (design v10 A9). [counting] is the switch «ساعدنا بتحسين البيت»: null until it is read from the
 * device, and on until the person turns it off. [counts] is false in a build that counts nothing (a developer's
 * build, the iPhone app for now): the page then says nothing about counting, since nothing is counted.
 */
data class WhatWeKeepUiState(val counts: Boolean, val counting: Boolean? = null) : UiState

sealed interface WhatWeKeepIntent : UiIntent {
    data object Back : WhatWeKeepIntent

    /** The switch «ساعدنا بتحسين البيت». */
    data class Count(val on: Boolean) : WhatWeKeepIntent
}

sealed interface WhatWeKeepEffect : UiEffect {
    data object Back : WhatWeKeepEffect
}

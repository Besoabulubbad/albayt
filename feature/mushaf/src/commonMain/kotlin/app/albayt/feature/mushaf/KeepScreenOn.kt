package app.albayt.feature.mushaf

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.albayt.core.platform.ScreenAwake

/**
 * «أبقِ الشاشة مضيئة» (design v10 Q5): while [on], the phone's screen is held on for as long as the reader is the
 * screen in front, and no longer. It is let go the moment the reader leaves (Back, or another page opened over it),
 * the app goes to the background, or the switch is turned off; it is held again when the reader comes back to the
 * front.
 */
@Composable
internal fun KeepScreenOn(on: Boolean, awake: ScreenAwake) {
    if (!on) return
    LifecycleResumeEffect(awake) {
        awake.keep(true)
        onPauseOrDispose { awake.keep(false) }
    }
}

package app.albayt.core.designsystem.component

import androidx.compose.runtime.Immutable

/**
 * A step that moves the live's place by one ayah for everyone: [label] on its chip, and [said], what a screen reader
 * hears of it. One with nowhere to go ([onPress] is null) stands faded and says that it is off.
 */
@Immutable
class ToolStep(val label: String, val said: String, val onPress: (() -> Unit)?)

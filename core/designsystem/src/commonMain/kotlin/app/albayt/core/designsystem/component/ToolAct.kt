package app.albayt.core.designsystem.component

import androidx.compose.runtime.Immutable

/**
 * One press of whoever runs a live: [label] on its chip, and [said], what a screen reader hears of it. One that cannot
 * be pressed now ([onPress] is null: a step with nowhere to go) stands faded and says that it is off. A [danger] is
 * written in the danger's ink.
 */
@Immutable
class ToolAct(val label: String, val said: String, val onPress: (() -> Unit)?, val danger: Boolean = false)

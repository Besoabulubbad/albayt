package app.albayt.core.designsystem.widget

import app.albayt.core.designsystem.component.DialState

/**
 * What the widget of the radio says.
 *
 * @property station «علي جابر».
 * @property now what is on air, or why nothing is heard.
 * @property next what follows it.
 * @property dial what a press on the dial does, as a screen reader says it.
 * @property problem says why nothing is heard, in the place of [station] on the small one.
 */
@Suppress("LongParameterList") // one for each thing it says
class RadioWidgetSays(
    val title: String,
    val station: String,
    val now: String?,
    val next: String?,
    val dial: String,
    val onAir: String,
    val state: DialState,
    val problem: String? = null,
)

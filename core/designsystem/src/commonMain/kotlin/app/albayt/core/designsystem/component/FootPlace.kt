package app.albayt.core.designsystem.component

import app.albayt.core.designsystem.icon.AppIcon

/**
 * One of the places the reciter has in a break (S4 to S6): its icon and its words («الغرفة ٩»), and what a screen
 * reader hears beside them ([state]: how many are there, who waits). [waits] marks it with a dot of `accent`: something
 * there is his to answer.
 */
class FootPlace(val label: String, val icon: AppIcon, val state: String? = null, val waits: Boolean = false)

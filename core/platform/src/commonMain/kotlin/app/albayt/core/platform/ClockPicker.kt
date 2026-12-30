package app.albayt.core.platform

import androidx.compose.runtime.Composable

/**
 * The phone's own clock, on which a person chooses a time of day: [open] shows it at a minute of the day, and what
 * was chosen comes back as a minute of the day. A press outside it chooses nothing.
 */
class ClockPicker(val open: (minute: Int) -> Unit)

/**
 * Remembers the phone's [ClockPicker], which tells [onPicked] the minute of the day a person chose. Null on a phone
 * the app has no such clock for: there a screen offers its own way to set a time.
 */
@Composable
expect fun rememberClockPicker(onPicked: (minute: Int) -> Unit): ClockPicker?

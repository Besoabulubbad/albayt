package app.albayt.core.platform

import androidx.compose.runtime.Composable

/** The iPhone's wheel is not built yet: a screen sets its time by its own steppers. */
@Composable
actual fun rememberClockPicker(onPicked: (minute: Int) -> Unit): ClockPicker? = null

package app.albayt.core.platform

import androidx.compose.runtime.Composable

/** The iPhone app does not remind yet (STATUS.md, "Owed"). */
@Composable
actual fun ReminderOpened(onOpened: (channel: String) -> Unit) = Unit

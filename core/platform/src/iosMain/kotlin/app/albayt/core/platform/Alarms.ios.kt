package app.albayt.core.platform

import androidx.compose.runtime.Composable

/** The iPhone has no alarm of the app's yet (ADR 0062): nothing asks for this leave there. */
@Composable
actual fun rememberExactAlarmLeave(): ExactAlarmLeave = ExactAlarmLeave(given = true) { }

package app.albayt.core.platform

import androidx.compose.runtime.Composable

/**
 * Whether the app may show notifications, and asking for it from a screen. They are allowed on Android before 13
 * unless they were turned off; with `orSettings`, when the phone asks no more, the app's notification settings open.
 */
interface NotificationPermission : PhonePermission

/** Remembers the [NotificationPermission], kept up to date with the reader's answer. */
@Composable
expect fun rememberNotificationPermission(): NotificationPermission

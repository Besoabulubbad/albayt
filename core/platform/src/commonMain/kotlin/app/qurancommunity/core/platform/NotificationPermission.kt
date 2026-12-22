package app.qurancommunity.core.platform

import androidx.compose.runtime.Composable

/** Whether the app may show notifications, and asking for it from a screen. */
interface NotificationPermission {
    /** True while they are allowed. Android before 13 allows them unless they were turned off. */
    val allowed: Boolean

    /**
     * Asks the reader, as the system allows it (Android asks twice at most). With [orSettings], when the system asks no
     * more, the app's notification settings open.
     */
    fun request(orSettings: Boolean = false)
}

/** Remembers the [NotificationPermission], kept up to date with the reader's answer. */
@Composable
expect fun rememberNotificationPermission(): NotificationPermission

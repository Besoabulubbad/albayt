package app.qurancommunity.core.platform

import androidx.compose.runtime.Composable

/** iOS downloads only while the app is open (ADR 0034), so there is nothing to notify about yet. */
@Composable
actual fun rememberNotificationPermission(): NotificationPermission = NothingToAsk

private object NothingToAsk : NotificationPermission {
    override val allowed = true

    override fun request(orSettings: Boolean) = Unit
}

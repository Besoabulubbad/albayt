package app.albayt.core.platform

import androidx.compose.runtime.Composable

/**
 * The iPhone app has no voice of a live yet (docs/specs/realtime.md, "Where it is bound"), so nothing on it asks for
 * the microphone or for the local network. Its own questions come with that voice.
 */
@Composable
actual fun rememberMicrophonePermission(onAnswer: (allowed: Boolean) -> Unit): PhonePermission = NothingAsked

@Composable
actual fun rememberLocalNetworkPermission(onAnswer: (allowed: Boolean) -> Unit): PhonePermission = NothingAsked

private object NothingAsked : PhonePermission {
    override val allowed = false

    override fun request(orSettings: Boolean) = Unit
}

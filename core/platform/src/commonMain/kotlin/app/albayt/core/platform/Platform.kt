package app.albayt.core.platform

import org.koin.core.module.Module

/**
 * Opens the system share sheet with plain text. The app shares a verse as its full text then its reference, nothing
 * else (docs/specs/screens.md §6; DECISIONS #26).
 */
interface ShareSheet {
    fun shareText(text: String)
}

/**
 * Whether the user asked the system for less motion (Android: animations off; iOS: Reduce Motion). DESIGN §11: every
 * slide, transform and shared element becomes a cross-fade; highlights show and hide without fading.
 */
interface MotionSettings {
    val reduceMotion: Boolean
}

/**
 * Whether the connection in use spends mobile data, so the reader is asked about downloading the Mushaf's fonts on
 * it only when that is the case (ADR 0013); false without a connection. Wi-Fi behind a VPN does not. iOS answers
 * false until it is distributed (ADR 0010).
 */
interface NetworkInfo {
    fun metered(): Boolean
}

/**
 * The platform adapters, for Koin. Haptics and opening links are not here: Compose's `LocalHapticFeedback` and
 * `LocalUriHandler` already work on both platforms (a TikTok link opens the app when installed, else the browser).
 */
expect val platformModule: Module

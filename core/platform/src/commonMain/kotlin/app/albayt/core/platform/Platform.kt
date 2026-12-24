package app.albayt.core.platform

import kotlinx.coroutines.flow.Flow
import org.koin.core.module.Module

/**
 * Opens the system share sheet with plain text. The app shares a verse as its full text then its reference, nothing
 * else (docs/guides/copy-and-accessibility.md §1).
 */
interface ShareSheet {
    fun shareText(text: String)
}

/**
 * Whether the user asked the system for less motion (Android: animations off; iOS: Reduce Motion). Every duration is
 * then 0 and what pulses or turns is still (docs/guides/copy-and-accessibility.md §5).
 */
interface MotionSettings {
    val reduceMotion: Boolean
}

/**
 * Whether a screen reader is on (Android: TalkBack, by its touch exploration; iPhone: VoiceOver). What hides by itself
 * for the eye, as the reader's top bar does, stays for a person who cannot tap an empty place to bring it back (design
 * answers, B.6).
 */
interface ScreenReader {
    /** The answer now, and each new answer when the person turns the screen reader on or off. */
    val on: Flow<Boolean>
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

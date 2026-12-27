package app.albayt.core.platform

import androidx.compose.runtime.Composable

/**
 * Something the phone lets the app do only when its person says so, asked for from a screen. One shape for every
 * such thing: the notifications ([rememberNotificationPermission]), the microphone and the devices of the phone's
 * own network. The screen says first, in its own words, what it is for; the question itself is the phone's.
 */
interface PhonePermission {
    /** True while the phone lets the app do it, and on a phone that never asks its person such a thing. */
    val allowed: Boolean

    /**
     * After a "no": whether the phone would show its question once more. False where it asks no more, so that its
     * settings are the one way; and before it was ever asked, since a phone does not tell the two apart.
     */
    val asksAgain: Boolean get() = false

    /**
     * Opens the phone's own question, as the phone allows it (Android asks twice at most). With [orSettings], when
     * the phone asks no more, its settings for the app open.
     */
    fun request(orSettings: Boolean = false)
}

/**
 * The leave to use the phone's microphone, kept up to date with the person's answer. [onAnswer] is told what is so
 * after each time it was asked, whether or not the phone showed its question.
 */
@Composable
expect fun rememberMicrophonePermission(onAnswer: (allowed: Boolean) -> Unit = {}): PhonePermission

/**
 * The leave to reach devices on the phone's own network (the house's Wi-Fi, ADR 0059), kept up to date with the
 * person's answer. Android asks its person since 17; a phone before that answers "allowed" and shows nothing.
 * [onAnswer] is as for [rememberMicrophonePermission].
 */
@Composable
expect fun rememberLocalNetworkPermission(onAnswer: (allowed: Boolean) -> Unit = {}): PhonePermission

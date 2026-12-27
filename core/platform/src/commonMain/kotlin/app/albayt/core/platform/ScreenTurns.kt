package app.albayt.core.platform

import androidx.compose.runtime.Composable

/**
 * Whether the screen that is going now is being made again by the phone (it was turned on its side, or its text size
 * changed) and was not left by its person. Android ends a screen for both in the same way; the iPhone does not end one
 * for a turn. Asked at the moment a screen leaves the front.
 */
@Composable
expect fun rememberScreenIsMadeAgain(): () -> Boolean

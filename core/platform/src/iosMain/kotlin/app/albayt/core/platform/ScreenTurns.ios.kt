package app.albayt.core.platform

import androidx.compose.runtime.Composable

@Composable
actual fun rememberScreenIsMadeAgain(): () -> Boolean = { false }

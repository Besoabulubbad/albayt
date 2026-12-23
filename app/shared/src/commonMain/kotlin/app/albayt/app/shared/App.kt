package app.albayt.app.shared

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.AppTheme

/** The root composable for Android and iOS: the theme around the four-tab shell. */
@Composable
fun App(modifier: Modifier = Modifier) {
    AppTheme {
        AppScaffold(modifier)
    }
}

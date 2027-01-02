package app.albayt.core.designsystem.clip

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * A film of the phone's own, the file at [path], in the place it is given: while [playing] it plays with its sound
 * from where it was, and when it has ended or cannot play it says so ([onEnd]). Nothing is drawn of it before its
 * first picture, so whatever is under it shows until then.
 */
@Composable
expect fun Film(path: String, playing: Boolean, onEnd: () -> Unit, modifier: Modifier = Modifier)

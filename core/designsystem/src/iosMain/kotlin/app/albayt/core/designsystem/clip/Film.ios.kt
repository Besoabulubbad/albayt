package app.albayt.core.designsystem.clip

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** The iPhone makes no clips yet (docs/specs/screens/clip.md, "Where it is offered"), so there is no film to show. */
@Composable
actual fun Film(path: String, playing: Boolean, onEnd: () -> Unit, modifier: Modifier) = Unit

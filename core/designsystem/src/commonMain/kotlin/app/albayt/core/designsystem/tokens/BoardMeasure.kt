package app.albayt.core.designsystem.tokens

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Sizes the board draws that the token file does not name. The brief (§10) says where a size is read: `measure` in
 * `design/v10/tokens.json` first, which the build turns into [Measure]; then the styles of the board for what that
 * does not name. These are the second kind. They stay inside the design system: a screen composes components and
 * never sizes one.
 */
internal object BoardMeasure {
    /** `.hmoon`: the moon in the main page's head. */
    val headMoon: Dp = 36.dp

    /** U2: the most room the bar takes at the end of a line under the main page's head. */
    val lineBar: Dp = 56.dp

    /** `.lvl`: how tall a bar that says how far something is. */
    val levelBar: Dp = 8.dp

    /** U4: the tile of accent that carries the mark, and the mark on it. */
    val markTile: Dp = 72.dp
    val markOnTile: Dp = 56.dp
}

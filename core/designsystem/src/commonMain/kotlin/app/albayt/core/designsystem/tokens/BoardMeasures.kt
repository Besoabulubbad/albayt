package app.albayt.core.designsystem.tokens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * The measures of the components, read from the styles of the board (design/v10/board/index.html). The token file
 * names the shared values only; for a component's own sizes the brief (§10) sends us to the board. They stay inside
 * the design system: a screen composes components and never sizes one.
 */

/** The widths of a drawn line. */
internal object Border {
    /** Every outline and divider. */
    val hairline: Dp = 1.dp

    /** The outline of what is on now or chosen: the live row, a chosen option, a field in use. */
    val strong: Dp = 1.5.dp

    /** The ring around what the keyboard is on. */
    val focus: Dp = 2.dp
}

/** Corners the board draws that the token file does not name, by their radius. */
internal object Corner {
    val c2: Dp = 2.dp
    val c6: Dp = 6.dp
    val c8: Dp = 8.dp
    val c12: Dp = 12.dp
    val c13: Dp = 13.dp
    val c14: Dp = 14.dp
    val c16: Dp = 16.dp
    val c18: Dp = 18.dp
}

/** The moon as the board draws it, the same in both themes: its lit part and its dark part. */
internal object MoonColors {
    val lit: Color = Color(0xFFF1E9D2)
    val shadow: Color = Color(0xFF2B2A27)
}

/** The neutral band behind a selected ayah, as the board draws it on the light page and on the dark one. */
internal object PageBands {
    val selectionOnLight: Color = Color(0xFFE8E4D8)
    val selectionOnDark: Color = Color(0xFF2C2C30)
}

/** The sizes of the shared components. Each names the board's class it is read from. */
internal object Measure {
    /** `.top`: the top bar's least height. */
    val topBar: Dp = 56.dp

    /** `.ib`: the circle an icon button draws when it is pressed or focused. */
    val iconButton: Dp = 44.dp

    /** `.btn`, `.btn2`: a button's least height, and the space beside its words. */
    val button: Dp = 44.dp
    val buttonPadding: Dp = 18.dp

    /** `.field`: the space inside a field's ends. */
    val fieldPadding: Dp = 14.dp

    /** `.seg`: the space around the segments, inside the track. */
    val segmentInset: Dp = 3.dp

    /** `.chip`: a chip's least height. */
    val chip: Dp = 32.dp

    /** `.field`, `.input`: a field's least height. */
    val field: Dp = 48.dp

    /** `.row`: a row's least height. */
    val row: Dp = 48.dp

    /** `.acc`, `.mp`: a row or a bar with two lines of words. */
    val rowTall: Dp = 56.dp

    /** `.sw`: the switch and its thumb. */
    val switchWidth: Dp = 44.dp
    val switchHeight: Dp = 26.dp
    val switchThumb: Dp = 20.dp

    /** `.av`, `.av.s`: the circle of initials. */
    val avatar: Dp = 40.dp
    val avatarSmall: Dp = 32.dp

    /** `.grab`: a sheet's handle. */
    val grabWidth: Dp = 36.dp
    val grabHeight: Dp = 4.dp

    /** `.mp`, `.mpb`: the dock and its round button. */
    val dock: Dp = 56.dp
    val dockButton: Dp = 36.dp

    /** The small icons of a chip and of a row's end, 16 on the board. */
    val iconSmall: Dp = 16.dp

    /** The lock and the icons inside a line of the main page, 18 on the board. */
    val iconMedium: Dp = 18.dp

    /** `.dot`: the on-air dot. */
    val dot: Dp = 8.dp

    /** `.fbar span`: one button of the ayah bar, at its narrowest. */
    val barButton: Dp = 56.dp

    /** `.hmoon`: the moon in the main page's head. */
    val headMoon: Dp = 36.dp

    /** `.hsq`: the side of قُرآن's square on the main page. */
    val mainSquare: Dp = 164.dp

    /** `.hrow`: the least height of a place on the main page. */
    val mainRow: Dp = 72.dp

    /** U2: the most room the progress takes at the end of a line under the main page's head. */
    val lineProgress: Dp = 56.dp

    /** U4: the tile of accent that carries the mark, and the mark on it. */
    val markTile: Dp = 72.dp
    val markOnTile: Dp = 56.dp

    /** `.badge`: a count. */
    val badge: Dp = 20.dp

    /** A thin bar of progress. */
    val progress: Dp = 3.dp
}

/*
 * Words the board sets at 14, between `label` (13) and `body` (15). The token file has no role for them, so they are
 * drawn from the nearest role (docs/design-requests.md).
 */

/** `.btn`, `.btn2`, `.btnd`: a button's words. */
internal val AppTextStyles.button: TextStyle get() = label.copy(fontSize = COMPONENT_TEXT.sp)

/** `.field`, `.input`: what is typed, and the words that stand in for it. */
internal val AppTextStyles.field: TextStyle get() = body.copy(fontSize = COMPONENT_TEXT.sp)

/** `.chip`, `.seg`: `label`'s size without its weight; the chosen segment keeps the weight. */
internal val AppTextStyles.chip: TextStyle get() = label.copy(fontWeight = FontWeight.Normal)

private const val COMPONENT_TEXT = 14

package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isFinite
import app.albayt.core.designsystem.tokens.DarkPalette
import app.albayt.core.designsystem.tokens.Size

/**
 * How much of the screen stays empty on each side of the column a page is in ([PageColumn]); nothing where there is
 * no column. A sheet's scrim reads it, so that it dims the sides with the page.
 */
internal val LocalColumnSides = compositionLocalOf { 0.dp }

/**
 * How much of the screen lies above a page and is not the page's: the strip behind the phone's status bar, which
 * the app's shell keeps a page under. A sheet's scrim reads it, so that it dims that strip with the page. Nothing
 * where there is no such strip, as over a page that reaches the top of the screen itself.
 */
val LocalStripAbovePage = compositionLocalOf { 0.dp }

/**
 * The column every screen but the reader keeps to (design answers, "Sizes"; the board's Z1 and Z6): the phone
 * layout, in the middle, at most `size.columnMaxWidth` wide. The sides stay empty: they show the ground behind the
 * page, and under an always-dark page ([night]) they are dark with it. On a phone held upright the column is the
 * whole screen and this changes nothing.
 *
 * The app's shell puts each page and the dock in one; the reader is the exception and is given the whole width.
 */
@Composable
fun PageColumn(modifier: Modifier = Modifier, night: Boolean = false, content: @Composable () -> Unit) {
    val ground = if (night) Modifier.background(DarkPalette.bg) else Modifier
    BoxWithConstraints(modifier.fillMaxWidth().then(ground), contentAlignment = Alignment.TopCenter) {
        CompositionLocalProvider(LocalColumnSides provides columnSides(maxWidth)) {
            Box(Modifier.widthIn(max = Size.columnMaxWidth).fillMaxWidth()) { content() }
        }
    }
}

/** What is left on each side of the column in a room [width] wide. */
internal fun columnSides(width: Dp): Dp =
    if (width.isFinite && width > Size.columnMaxWidth) (width - Size.columnMaxWidth) / 2 else 0.dp

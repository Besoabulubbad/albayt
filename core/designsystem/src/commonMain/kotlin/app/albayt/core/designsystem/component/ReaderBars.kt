package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales
import app.albayt.core.designsystem.tokens.VerseSizes

/** The reader's top bar is this tall: a whole 48 target with the bar's padding above and below it. */
val ReaderTopBarHeight: Dp = Size.tapTarget + Space.s6 * 2

/** What the reader's top bar says aloud, from the caller's strings. [menu] names what the ⋮ opens. */
data class ReaderTopBarLabels(val back: String, val search: String, val menu: String? = null)

/**
 * The reader's top bar (the board's Q2 and `.rtop`), on the page's paper and in its ink, so the page reaches the top
 * of the screen: back at its start, search and the ⋮ at its end. Each is a whole 48 target around the board's circle
 * of 44, and the bar's padding is less by as much, so every icon stands where the board draws it.
 *
 * The ⋮ is drawn only when [onMenu] is given: a control that opens nothing is not drawn. The board's switch
 * «قراءة ، دراسة» stands in the middle; it joins with «دراسة».
 */
@Composable
fun ReaderTopBar(
    labels: ReaderTopBarLabels,
    onBack: () -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
    onMenu: (() -> Unit)? = null,
) {
    val page = AppTheme.page
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(page.paper)
            .padding(horizontal = Space.s8, vertical = Space.s6),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.s2),
    ) {
        IconButton(AppIcon.Back, labels.back, onBack, tint = page.ink, size = Size.iconLarge)
        Spacer(Modifier.weight(1f))
        IconButton(AppIcon.Search, labels.search, onSearch, tint = page.ink)
        if (onMenu != null && labels.menu != null) IconButton(AppIcon.Menu, labels.menu, onMenu, tint = page.ink)
    }
}

/**
 * The line over the page (the board's `.phd`): the surah open at the top of the page at its start, and the place
 * («الجزء ٢ ، الحزب ٣») at its end, in `caption` and the page's quiet colour. It belongs to the page, not to the
 * bars. The surah is a heading for a screen reader.
 *
 * [margin] is the page's own side margin, so the line stands in line with the verse; null where the line is inside that
 * margin already. Where the two do not fit on one
 * line (the narrowest phone at the largest text), the place goes under the surah, at the line's end; nothing is cut.
 */
@Composable
fun PageHeadLine(surah: String, place: String, modifier: Modifier = Modifier, margin: Dp? = Space.screenGutter) {
    val words = listOf(AppTheme.text.caption)
    BarWords(words, modifier.padding(horizontal = margin ?: 0.dp), above = Space.s4, below = Space.s2) {
        TwoEnds(start = surah, end = place, startModifier = Modifier.semantics { heading() })
    }
}

/**
 * The page bar under the page (the board's `.pgbar`): «الصفحة ٢٣» at its start and «من ٦٠٤» at its end, in `caption`
 * and the page's quiet colour. [margin] is the page's own side margin, as for [PageHeadLine].
 */
@Composable
fun PageBar(page: String, of: String, modifier: Modifier = Modifier, margin: Dp? = Space.screenGutter) {
    val words = listOf(AppTheme.text.caption)
    BarWords(words, modifier.padding(horizontal = margin ?: 0.dp), above = Space.s6, below = Space.s10) {
        TwoEnds(start = page, end = of)
    }
}

/**
 * What [PageHeadLine] and [PageBar] take of the screen's height together, each on one line, around a page that is
 * fitted to its height ([BarsOfAFittedPage]): at the text size in use, and no more than at 100%.
 */
@Composable
fun pageLinesHeight(): Dp {
    val density = LocalDensity.current
    val held = Density(density.density, minOf(density.fontScale, TextScales.min))
    // One line of text is as tall as its font, not as its line height, which is what lies between two lines.
    val line = rememberTextMeasurer().measure(" ", AppTheme.text.caption, density = held).size.height
    return with(density) { line.toDp() } * 2 + Space.s4 + Space.s2 + Space.s6 + Space.s10
}

/**
 * Two quiet runs of words on the page's paper, one at each end of a line. Where the two do not fit on one line, the
 * second goes under the first, still at its end, so neither is broken in its middle while it fits a line by itself.
 */
@Composable
private fun TwoEnds(start: String, end: String, startModifier: Modifier = Modifier) {
    val style = AppTheme.text.caption.copy(color = AppTheme.page.muted)
    Layout(
        content = {
            BasicText(start, style = style, modifier = startModifier)
            BasicText(end, style = style)
        },
        modifier = Modifier.fillMaxWidth(),
    ) { measurables, constraints ->
        val room = constraints.copy(minWidth = 0, minHeight = 0)
        val first = measurables[0].measure(room)
        val second = measurables[1].measure(room)
        val together = first.width + Space.s8.roundToPx() + second.width
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else together
        val oneLine = together <= width
        // One style and one line each: on a shared line the two stand on one baseline.
        val height = if (oneLine) maxOf(first.height, second.height) else first.height + second.height
        layout(width, height) {
            first.placeRelative(0, 0)
            second.placeRelative(width - second.width, if (oneLine) 0 else first.height)
        }
    }
}

/**
 * The band at the start of a surah: hairlines above and below, the [name] in `title`, the [details]
 * («٣٠ آية ، ترتيبها في المصحف ٦٧») in `meta`, then the [basmala] on its own line in the Quran font, not
 * numbered (none for at-Tawba; al-Fatiha numbers it as its first ayah, so the caller passes none). The basmala's words
 * come from the bundled text.
 */
@Composable
fun SurahBand(name: String, details: String, modifier: Modifier = Modifier, basmala: List<String>? = null) {
    val colors = AppTheme.colors
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = Space.screenGutter),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        Divider()
        BasicText(
            name,
            style = AppTheme.text.title.copy(color = colors.text, textAlign = TextAlign.Center),
            modifier = Modifier.semantics { heading() },
        )
        BasicText(details, style = AppTheme.text.meta.copy(color = colors.textMuted, textAlign = TextAlign.Center))
        Divider()
        if (basmala != null) {
            QuranText(
                AnnotatedString(basmala.joinToString(" ")),
                AppTheme.verse(VerseSizes.searchResult).copy(color = colors.text, textAlign = TextAlign.Center),
            )
        }
    }
}

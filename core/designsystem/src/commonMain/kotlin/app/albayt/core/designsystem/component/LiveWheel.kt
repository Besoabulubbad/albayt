package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Shares
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales
import app.albayt.core.designsystem.tokens.VerseSizes
import app.albayt.core.model.PageFont
import app.albayt.core.model.QuranWord

// A live as a listener sees it (design v10 L3a, L3d, L3h, L4a, L6, L6a, L6b): the bar over it, the fixed ayah of a
// break, and the shapes that stand while the phone is entering; its verse wheel is VerseWheel. Each shows what it is
// given and
// decides nothing: where the recitation is, whether a place is shown at all and what a press does are the screen's
// to pass on, and the service's behind it. Every verse here is drawn from the verse data in its page's own font.

/**
 * The bar over a live (the board's `.top` on the L frames): the way back, the live's [title] in `subhead` over one
 * [line] in `meta` («١٬٤٢٠ يستمعون», «جارٍ الدخول»), and the [pill] that says the live's state at its end. The title
 * takes two lines at most, then is cut.
 *
 * From large text (150%) the pill moves under the title, in from the start by the back button's room (Z7: "the
 * pill moves under the title").
 *
 * On a short screen the stage folds into the bar's second line (Z3): with [onLine] the title and its line are one
 * button that opens the stage, and a screen reader is told what a press does ([lineDoes]).
 */
@Composable
fun LiveTopBar(
    title: String,
    back: TopBarBack,
    modifier: Modifier = Modifier,
    line: String? = null,
    pill: (@Composable () -> Unit)? = null,
    onLine: (() -> Unit)? = null,
    lineDoes: String? = null,
) {
    val colors = AppTheme.colors
    val under = LocalDensity.current.fontScale >= TextScales.large
    Column(
        modifier
            .fillMaxWidth()
            .heightIn(min = Measure.topBar)
            .background(colors.bg)
            .padding(horizontal = Space.s4),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(AppIcon.Back, back.label, back.onClick)
            val press = if (onLine != null) {
                Modifier.tappable(RoundedCornerShape(Radius.inner), Role.Button, onLine, does = lineDoes)
            } else {
                Modifier
            }
            Column(
                Modifier.weight(1f).heightIn(min = Size.tapTarget).then(press).padding(horizontal = Space.s4),
                verticalArrangement = Arrangement.Center,
            ) {
                BasicText(
                    title,
                    style = AppTheme.text.subhead.copy(color = colors.text),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                if (line != null) BasicText(line, style = AppTheme.text.meta.copy(color = colors.textMuted))
            }
            if (pill != null && !under) Box(Modifier.padding(end = Space.s8)) { pill() }
        }
        if (pill != null && under) Box(Modifier.padding(start = PILL_UNDER, bottom = Space.s8)) { pill() }
    }
}

/**
 * The fixed ayah of a break (the board's `.vs`; L4a, L6b): a `surface` card of radius `card`, 10 above and below
 * and 14 at its sides. Its head is the ayah's chip ([place]) and one [note] in `meta` («اختارها القارئ», «آخر آية
 * تُليت»); under it the ayah, whole, at `verseSize.breakAyah`. It does not scroll and nothing in it is pressed.
 */
@Composable
fun FixedAyah(
    verse: WheelVerse,
    place: String,
    fonts: PageFontFamilies,
    modifier: Modifier = Modifier,
    note: String? = null,
) {
    val colors = AppTheme.colors
    val said = listOfNotNull(note, verse.spoken).joinToString(META_SEPARATOR)
    Column(
        modifier
            .fillMaxWidth()
            .padding(start = Space.screenGutter, end = Space.screenGutter, bottom = Space.s8)
            .background(colors.surface, RoundedCornerShape(Radius.card))
            .padding(horizontal = Space.s14, vertical = Space.s10)
            .clearAndSetSemantics { contentDescription = said },
        verticalArrangement = Arrangement.spacedBy(Space.s2),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s8), verticalAlignment = Alignment.CenterVertically) {
            VerseChip(place)
            if (note != null) BasicText(note, style = AppTheme.text.meta.copy(color = colors.textMuted))
        }
        PrintedVerse(
            words = verse.words,
            lit = emptySet(),
            page = verse.page,
            family = (verse.font as? PageFont.Exact)?.let(fonts::family),
            share = VerseSizes.breakAyah,
        )
    }
}

/**
 * Words where a part of a live is not there now (the board's L4d: «المحادثة مغلقة الآن», «يفتحها القارئ حين يشاء.»):
 * [title] in `label` over [text] in `meta`, in the middle of the room they are given. Plain words, with no mark.
 */
@Composable
fun LiveWords(title: String, modifier: Modifier = Modifier, text: String? = null) {
    val colors = AppTheme.colors
    Column(
        modifier.fillMaxWidth().padding(horizontal = Space.screenGutter, vertical = Space.s24),
        verticalArrangement = Arrangement.spacedBy(Space.s2, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(title, style = AppTheme.text.label.copy(color = colors.text, textAlign = TextAlign.Center))
        if (text != null) {
            BasicText(text, style = AppTheme.text.meta.copy(color = colors.textMuted, textAlign = TextAlign.Center))
        }
    }
}

/**
 * Grey blocks in the shapes of a live while the phone is entering it (the board's `.skl` on L6): one where the
 * stage's strip comes, and one that fills the room the wheel will take. They stand still and a screen reader is
 * given nothing of them. The caller shows them only once the wait has lasted ([rememberLoadingBlocksShown]).
 */
@Composable
fun LiveEnteringBlocks(modifier: Modifier = Modifier) {
    val block = AppTheme.colors.surface2
    val shape = RoundedCornerShape(Radius.bar)
    Column(
        modifier.fillMaxSize().padding(horizontal = Space.screenGutter).clearAndSetSemantics { },
        verticalArrangement = Arrangement.spacedBy(Space.s10),
    ) {
        Box(Modifier.fillMaxWidth().height(ENTERING_STRIP).background(block, shape))
        Box(Modifier.fillMaxWidth().weight(1f).background(block, shape))
    }
}

/**
 * The middle of a live's page, between its bars: what stands [above] the wheel, the [wheel] itself, and what stands
 * [below] it. The wheel takes all the room the other two leave ("the wheel grows with the height", Z6). Where that
 * is less than the least a wheel needs (a short screen at the largest text), the wheel keeps that least and the
 * whole middle scrolls, so nothing is ever out of reach.
 */
@Composable
fun LiveMiddle(
    above: @Composable () -> Unit,
    wheel: @Composable () -> Unit,
    below: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val room = constraints.maxHeight
        Layout(
            contents = listOf(above, wheel, below),
            modifier = Modifier.verticalScroll(rememberScrollState()),
        ) { (aboves, wheels, belows), limits ->
            val loose = Constraints(minWidth = limits.maxWidth, maxWidth = limits.maxWidth)
            val over = aboves.map { it.measure(loose) }
            val under = belows.map { it.measure(loose) }
            val taken = over.sumOf { it.height } + under.sumOf { it.height }
            val tall = (room - taken).coerceAtLeast(WHEEL_LEAST.roundToPx())
            val middle = wheels.map { it.measure(Constraints.fixed(limits.maxWidth, tall)) }
            layout(limits.maxWidth, taken + tall) {
                var y = 0
                (over + middle + under).forEach { placed ->
                    placed.placeRelative(0, y)
                    y += placed.height
                }
            }
        }
    }
}

/**
 * A room whose height does not follow what stands in it: as tall as the tallest of [tallest], which is measured and
 * neither drawn nor heard, with [content] in its middle. For a line that comes and goes beside a verse that is read:
 * the verse keeps its place.
 */
@Composable
fun SteadyRoom(tallest: @Composable () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val unseen: @Composable () -> Unit = {
        Layout(tallest, Modifier.clearAndSetSemantics { }) { all, limits ->
            val each = all.map { it.measure(limits.copy(minWidth = 0, minHeight = 0)) }
            layout(limits.maxWidth, each.maxOfOrNull { it.height } ?: 0) {}
        }
    }
    Layout(listOf(unseen, content), modifier.fillMaxWidth()) { (sizes, lines), limits ->
        val loose = limits.copy(minHeight = 0)
        val room = sizes.maxOfOrNull { it.measure(loose).height } ?: 0
        val shown = lines.map { it.measure(loose) }
        val height = maxOf(room, shown.sumOf { it.height })
        layout(limits.maxWidth, height) {
            var y = (height - shown.sumOf { it.height }) / 2
            shown.forEach { line ->
                line.placeRelative(0, y)
                y += line.height
            }
        }
    }
}

/** `.big .livepill`: under the title, the pill starts this far in, clear of the way back. */
private val PILL_UNDER: Dp = 52.dp

/** `.ia.p`, `.ia.nx`: an ayah beside the band shows two of its lines. */
private const val NEIGHBOUR_LINES = 2

/** L6: the block that stands for the stage's strip is this tall. */
private val ENTERING_STRIP: Dp = 58.dp

/** `.big .lvb.a`: the least a wheel is given, so that its band and its head are whole. */
private val WHEEL_LEAST: Dp = 240.dp

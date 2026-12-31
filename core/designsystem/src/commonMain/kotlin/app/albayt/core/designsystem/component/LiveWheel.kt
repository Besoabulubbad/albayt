package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.HorizontalAlignmentLine
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales
import app.albayt.core.designsystem.tokens.VerseSizes
import app.albayt.core.model.PageFont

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
 *
 * On a page it keeps 16 from the sides and 8 from what is under it; [inSheet], it takes the sheet's own and adds none.
 */
@Composable
fun FixedAyah(
    verse: WheelVerse,
    place: String,
    fonts: PageFontFamilies,
    modifier: Modifier = Modifier,
    note: String? = null,
    inSheet: Boolean = false,
) {
    val colors = AppTheme.colors
    val said = listOfNotNull(note, verse.spoken).joinToString(META_SEPARATOR)
    val around = if (inSheet) {
        Modifier
    } else {
        Modifier.padding(start = Space.screenGutter, end = Space.screenGutter, bottom = Space.s8)
    }
    Column(
        modifier
            .fillMaxWidth()
            .then(around)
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
 * The fixed ayah of a break while a person writes under it (the board's `.vs.cpt`; L4b, Z4): its [place] in a chip and
 * two lines of it beside, at 16. The board cuts it after the two; a verse is never cut here, so the whole of it is
 * there and a finger scrolls it, with the small arrow of the wheel's band while there is more below. A screen reader
 * hears it whole.
 */
@Composable
fun FixedAyahInTwoLines(verse: WheelVerse, place: String, fonts: PageFontFamilies, modifier: Modifier = Modifier) {
    // As the verse itself is set: the letter's size first, and then its lines. The phone enlarges a large text less.
    val line = with(LocalDensity.current) { AppTheme.verse(TWO_LINES).fontSize.toDp() * VerseSizes.lineHeight }
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = Space.screenGutter, end = Space.screenGutter, bottom = Space.s8)
            .background(AppTheme.colors.surface, RoundedCornerShape(Radius.option))
            .padding(horizontal = Space.s12, vertical = Space.s8)
            .clearAndSetSemantics { contentDescription = verse.spoken },
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        VerseChip(place)
        val scroll = rememberScrollState()
        Box(Modifier.weight(1f)) {
            Box(Modifier.heightIn(max = line * 2).verticalScroll(scroll)) {
                PrintedVerse(
                    words = verse.words,
                    lit = emptySet(),
                    page = verse.page,
                    family = (verse.font as? PageFont.Exact)?.let(fonts::family),
                    share = TWO_LINES,
                )
            }
            // Half of it is out of the lines, as on the wheel's band.
            if (scroll.canScrollForward) GoesOnMark(Modifier.align(Alignment.BottomCenter).offset(y = Space.s12))
        }
    }
}

/** `.vs.cpt .q`: 16 where the fixed ayah is 20. */
private const val TWO_LINES = VerseSizes.breakAyah * 0.8f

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
 * whole middle scrolls, so nothing is ever out of reach: it opens where the ayah's room is in sight ([VersesEnd]).
 * That least is the board's, or the wheel's own where its head and its foot are so tall that the board's would leave
 * no room for a verse. In a break, which has no wheel
 * ([holdsWheel] is false), what stands in its place keeps only the height it needs itself.
 */
@Composable
fun LiveMiddle(
    above: @Composable () -> Unit,
    wheel: @Composable () -> Unit,
    below: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    holdsWheel: Boolean = true,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val room = constraints.maxHeight
        val sight = remember { WheelSight() }
        sight.room = room
        val opensAt = remember { mutableIntStateOf(0) }
        val scroll = rememberScrollState()
        LaunchedEffect(opensAt.intValue) { scroll.scrollTo(opensAt.intValue) }
        Layout(
            contents = listOf(above, { CompositionLocalProvider(LocalWheelSight provides sight, wheel) }, below),
            modifier = Modifier.reachesUp(VOICE_RING).verticalScroll(scroll).padding(top = VOICE_RING),
        ) { (aboves, wheels, belows), limits ->
            val loose = Constraints(minWidth = limits.maxWidth, maxWidth = limits.maxWidth)
            val over = aboves.map { it.measure(loose) }
            val under = belows.map { it.measure(loose) }
            val taken = over.sumOf { it.height } + under.sumOf { it.height }
            val own = wheels.maxOfOrNull { it.minIntrinsicHeight(limits.maxWidth) } ?: 0
            // In a middle lower than the board's least that would only push the verses out of sight.
            val least = if (holdsWheel && room >= WHEEL_LEAST.roundToPx()) maxOf(WHEEL_LEAST.roundToPx(), own) else own
            val tall = (room - taken).coerceAtLeast(least)
            sight.fold = room - over.sumOf { it.height }
            val middle = wheels.map { it.measure(Constraints.fixed(limits.maxWidth, tall)) }
            // The verses' end comes into sight, but never at the cost of their beginning.
            val from = over.sumOf { it.height }
            val end = middle.maxOfOrNull { it[VersesEnd] }?.takeIf { it != AlignmentLine.Unspecified }
            val begin = middle.maxOfOrNull { it[VersesFrom] }?.takeIf { it != AlignmentLine.Unspecified }
            opensAt.intValue =
                if (end == null || begin == null) 0 else (from + end - room).coerceIn(0, from + begin)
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
 * What a page has in sight at once, in px: its middle's own height ([room]), and how much of the wheel's card before
 * anything is scrolled ([fold]). A finger on the verses moves them and not the page, so what they are given is never
 * taller than the first and never goes on under the second.
 */
@Stable
internal class WheelSight {
    var room by mutableIntStateOf(Int.MAX_VALUE)
    var fold by mutableIntStateOf(Int.MAX_VALUE)
}

internal val LocalWheelSight = staticCompositionLocalOf<WheelSight?> { null }

/** Where the room of the verses begins in the wheel's card, and where the part of it that is always there ends. */
internal val VersesFrom = HorizontalAlignmentLine(::minOf)
internal val VersesEnd = HorizontalAlignmentLine(::maxOf)

/** How far down a [SteadyRoom] what stands in it begins: over that it is empty now. */
internal val SaidFrom = HorizontalAlignmentLine(::minOf)

/**
 * A room whose height does not follow what stands in it: as tall as the tallest of [tallest], which is measured and
 * neither drawn nor heard, with [content] in its middle. For a line that comes and goes beside a verse that is read:
 * the verse keeps its place. Where in it the [content] begins is told by [SaidFrom]; it stands at the room's end
 * with [atEnd], so that what is free is one piece over it.
 */
@Composable
fun SteadyRoom(
    tallest: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    atEnd: Boolean = false,
    content: @Composable () -> Unit,
) {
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
        val free = height - shown.sumOf { it.height }
        val from = if (atEnd) free else free / 2
        layout(limits.maxWidth, height, mapOf(SaidFrom to if (shown.isEmpty()) height else from)) {
            var y = from
            shown.forEach { line ->
                line.placeRelative(0, y)
                y += line.height
            }
        }
    }
}

/**
 * Takes [by] more above itself and gives it no place: what scrolls is cut at its edges, and the voice's ring at the
 * top of a live's middle is drawn a little over them, on the bar's own ground.
 */
private fun Modifier.reachesUp(by: Dp): Modifier = layout { measurable, limits ->
    val more = by.roundToPx()
    val it = measurable.measure(limits.copy(maxHeight = limits.maxHeight + more))
    layout(it.width, (it.height - more).coerceAtLeast(0)) { it.place(0, -more) }
}

/** `.big .livepill`: under the title, the pill starts this far in, clear of the way back. */
private val PILL_UNDER: Dp = 52.dp

/** L6: the block that stands for the stage's strip is this tall. */
private val ENTERING_STRIP: Dp = 58.dp

/** `.big .lvb.a`: the least a wheel is given, so that its band and its head are whole. */
private val WHEEL_LEAST: Dp = 240.dp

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

// A live as a listener sees it (design v10 L3a, L3d, L3h, L4a, L6, L6a, L6b): the bar over it, the verse wheel, the
// fixed ayah of a break, and the shapes that stand while the phone is entering. Each shows what it is given and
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
 * A verse as the wheel and the fixed ayah draw it: the ayah's Mushaf [words], the last being its end mark, with the
 * [page] it is printed on and that page's [font]; and [spoken], what a screen reader hears of it: where it is, then
 * the verse's own words with their marks, never a font's codes.
 */
@Immutable
class WheelVerse(val words: List<QuranWord>, val page: Int, val font: PageFont, val spoken: String)

/** How the wheel stands to the recitation, as its head draws it. */
enum class WheelLook {
    /** The wheel rolls with the recitation: the four bars of a sound stand before the words (L3a). */
    Following,

    /** The person moved it to another ayah: the eye stands before the words (L3d). */
    Browsing,

    /** It holds where it was, or shows no place: a still grey dot stands before the words (L3h, L6a). */
    Held,
}

/**
 * The wheel's head (the board's `.lvh`): the ayah in the band as a chip ([place], «البقرة ١٥٢»), its [part] («الجزء
 * ٢»), and at the end the [state] in the wheel's own words («يتبع القارئ», «تتصفّح», «نتأكد من الموضع», «متوقف») with
 * the mark of its [look]. With no ayah in the band the chip and the part are not drawn.
 */
@Immutable
class WheelHead(val state: String, val look: WheelLook, val place: String? = null, val part: String? = null)

/** Where the reciter's ayah is while the person browses another: the ayah before the band, the one after, the far. */
enum class WheelSpot { Before, After, Far }

/**
 * What a screen reader is offered on the band, in the screen's words: to move it to the ayah after ([next]) and to
 * the one before ([previous]); and what a press on an ayah beside the band does ([pick]: «اختر هذه الآية»).
 */
@Immutable
class WheelWords(val next: String, val previous: String, val pick: String)

/**
 * The verse wheel (the board's `.lv`; L3a, L3d, L3h, L6a): one `surface` card of radius `card`.
 *
 * - **Its head** ([head]) says which ayah the band holds and how the wheel stands to the recitation.
 * - **The band** holds [current] at the wheel's large size (`verseSize.wheelCurrent`), on `bg` at radius `inner`.
 *   It is never cut: a verse taller than the room scrolls inside the band. While the person [browses] it has an
 *   `accentInk` outline (`.ia.c.usr`).
 * - **Around it,** at the smaller size (`verseSize.wheelNeighbour`) in `textMuted`: the last two lines of [before]
 *   over it, the first two of [after] under it, and under that [far], faded. They take the room the band leaves,
 *   and from large text (150%) the far one is not drawn.
 * - **[hereAt]:** the reciter's ayah keeps its mark, [here] («القارئ هنا») with the four bars, on `bg`.
 * - **[back]:** the dark pill over the wheel's foot («عُد مع القارئ ، الآية ١٥٢»).
 * - **[hint]:** the line of help at its foot, in `meta`.
 * - **With no [current],** [empty] stands in the band's place in `textMuted`: the wheel shows no verse it was not
 *   given.
 *
 * A press on an ayah beside the band chooses it ([onPick], with how many ayahs on it is: -1, 1 or 2), and a drag up
 * or down moves the band one ayah for each 48 it travels. Without [onPick] the wheel holds still.
 *
 * A screen reader hears each ayah as one thing, by [WheelVerse.spoken]; the band is offered the two moves by name
 * ([words]), and an ayah beside it is a button.
 */
// The four ayahs, their marks, and what a press does: each is one thing the board draws.
@Suppress("LongParameterList")
@Composable
fun VerseWheel(
    head: WheelHead,
    fonts: PageFontFamilies,
    modifier: Modifier = Modifier,
    before: WheelVerse? = null,
    current: WheelVerse? = null,
    after: WheelVerse? = null,
    far: WheelVerse? = null,
    empty: String? = null,
    hint: String? = null,
    here: String? = null,
    hereAt: WheelSpot? = null,
    back: LiveAct? = null,
    browses: Boolean = false,
    onPick: ((Int) -> Unit)? = null,
    words: WheelWords? = null,
) {
    val colors = AppTheme.colors
    val large = LocalDensity.current.fontScale >= TextScales.large
    val step = with(LocalDensity.current) { Size.tapTarget.toPx() }
    val pick = rememberUpdatedState(onPick)
    val travelled = remember { FloatArray(1) }
    val drag = rememberDraggableState { delta ->
        travelled[0] += delta
        // A drag up brings the next ayah into the band, as a list's does.
        while (travelled[0] <= -step) {
            travelled[0] += step
            pick.value?.invoke(1)
        }
        while (travelled[0] >= step) {
            travelled[0] -= step
            pick.value?.invoke(-1)
        }
    }
    Column(
        modifier
            .fillMaxWidth()
            .padding(start = Space.screenGutter, end = Space.screenGutter, bottom = Space.s8)
            .background(colors.surface, RoundedCornerShape(Radius.card))
            .draggable(drag, Orientation.Vertical, enabled = onPick != null, onDragStopped = { travelled[0] = 0f }),
    ) {
        WheelHeadRow(head)
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = Space.s10)) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                val press = WheelPress(onPick, words)
                if (before != null) {
                    Neighbour(before, -1, fonts, fromEnd = true, here.takeIf { hereAt == WheelSpot.Before }, press)
                }
                Band(current, fonts, empty, browses, press)
                if (after != null) {
                    Neighbour(after, 1, fonts, fromEnd = false, here.takeIf { hereAt == WheelSpot.After }, press)
                }
                if (far != null && !large) {
                    val mark = here.takeIf { hereAt == WheelSpot.Far }
                    Neighbour(far, 2, fonts, fromEnd = false, mark, press, Modifier.alpha(Shares.faded))
                }
            }
            if (back != null) BackPill(back, Modifier.align(Alignment.BottomCenter).padding(bottom = Space.s4))
        }
        if (hint != null) {
            BasicText(
                hint,
                style = AppTheme.text.meta.copy(color = colors.textMuted, textAlign = TextAlign.Center),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Space.s12, end = Space.s12, top = Space.s6, bottom = Space.s10),
            )
        } else {
            Spacer(Modifier.height(Space.s10))
        }
    }
}

@Composable
private fun WheelHeadRow(head: WheelHead) {
    val colors = AppTheme.colors
    val meta = AppTheme.text.meta.copy(color = colors.textMuted)
    // From large text the head takes two lines: where the band is, then how the wheel stands (Z7).
    val wraps = LocalDensity.current.fontScale >= TextScales.large
    val state: @Composable () -> Unit = {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Space.s6),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (head.look) {
                WheelLook.Following -> OnAirBars()
                WheelLook.Browsing ->
                    Icon(AppIcon.Watch, contentDescription = null, tint = colors.textMuted, size = Size.iconMini)
                WheelLook.Held -> Box(Modifier.size(Measure.dot).background(colors.line, CircleShape))
            }
            BasicText(head.state, style = meta)
        }
    }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = Space.s14, end = Space.s14, top = Space.s10, bottom = Space.s6)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(Space.s4),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s8), verticalAlignment = Alignment.CenterVertically) {
            if (head.place != null) VerseChip(head.place)
            if (head.part != null) BasicText(head.part, style = meta)
            Spacer(Modifier.weight(1f))
            if (!wraps) state()
        }
        if (wraps) state()
    }
}

/** The chip that names an ayah (the board's `.vchip`): `accentTint` at radius `pill`, its words in `meta`. */
@Composable
private fun VerseChip(text: String) {
    val colors = AppTheme.colors
    BasicText(
        text,
        style = AppTheme.text.meta.copy(color = colors.onAccentTint),
        maxLines = 1,
        modifier = Modifier
            .background(colors.accentTint, RoundedCornerShape(Radius.pill))
            .padding(horizontal = Space.s8, vertical = Space.s2),
    )
}

/** What a press on the wheel does, and how a screen reader is told of it. */
private class WheelPress(val onPick: ((Int) -> Unit)?, val words: WheelWords?)

/** The band: the ayah the wheel holds, whole, scrolling inside itself where it is taller than the room. */
@Composable
private fun Band(verse: WheelVerse?, fonts: PageFontFamilies, empty: String?, browses: Boolean, press: WheelPress) {
    val onPick = press.onPick
    val words = press.words
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.inner)
    val outline = if (browses) Modifier.border(Border.strong, colors.accentInk, shape) else Modifier
    val said = if (verse != null) {
        Modifier.clearAndSetSemantics {
            contentDescription = verse.spoken
            if (onPick != null && words != null) {
                customActions = listOf(
                    CustomAccessibilityAction(words.next) {
                        onPick(1)
                        true
                    },
                    CustomAccessibilityAction(words.previous) {
                        onPick(-1)
                        true
                    },
                )
            }
        }
    } else {
        Modifier
    }
    Box(
        Modifier
            .fillMaxWidth()
            .padding(vertical = Space.s6)
            .background(colors.bg, shape)
            .then(outline)
            .then(said)
            .padding(horizontal = Space.s10, vertical = Space.s8),
    ) {
        if (verse != null) {
            Box(Modifier.verticalScroll(rememberScrollState())) {
                PrintedVerse(
                    words = verse.words,
                    lit = emptySet(),
                    page = verse.page,
                    family = (verse.font as? PageFont.Exact)?.let(fonts::family),
                    share = VerseSizes.wheelCurrent,
                )
            }
        } else if (empty != null) {
            BasicText(
                empty,
                style = AppTheme.text.meta.copy(color = colors.textMuted, textAlign = TextAlign.Center),
                modifier = Modifier.fillMaxWidth().padding(vertical = Space.s16),
            )
        }
    }
}

/** An ayah beside the band: two of its lines, muted, with the reciter's mark over it where he is there. */
@Suppress("LongParameterList") // what it draws, which end it keeps, its mark and its press
@Composable
private fun ColumnScope.Neighbour(
    verse: WheelVerse,
    offset: Int,
    fonts: PageFontFamilies,
    fromEnd: Boolean,
    here: String?,
    does: WheelPress,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.inner)
    val onPick = does.onPick
    val press = if (onPick != null) {
        Modifier.tappable(shape, Role.Button, { onPick(offset) }, ringInside = true, does = does.words?.pick)
    } else {
        Modifier
    }
    val said = listOfNotNull(here, verse.spoken).joinToString(META_SEPARATOR)
    Layout(
        content = {
            PrintedVerse(
                words = verse.words,
                lit = emptySet(),
                page = verse.page,
                family = (verse.font as? PageFont.Exact)?.let(fonts::family),
                share = VerseSizes.wheelNeighbour,
                ink = colors.textMuted,
                lines = VerseLines(NEIGHBOUR_LINES, fromEnd),
            )
            if (here != null) HereMark(here)
        },
        modifier = modifier
            // It gives way to the band: it shows as many of its two lines as the room left to it holds, whole.
            .weight(1f, fill = false)
            .fillMaxWidth()
            .clipToBounds()
            .then(press)
            .clearAndSetSemantics { contentDescription = said }
            .padding(horizontal = Space.s8, vertical = Space.s4),
    ) { measurables, limits ->
        val loose = limits.copy(minWidth = 0, minHeight = 0)
        val mark = measurables.getOrNull(1)?.measure(loose)
        val room = if (limits.hasBoundedHeight) (limits.maxHeight - (mark?.height ?: 0)).coerceAtLeast(0) else null
        val lines = measurables.first().measure(loose.copy(maxHeight = room ?: Constraints.Infinity))
        // With no room for a line of the verse, nothing of it is drawn: its mark never stands alone.
        val shown = lines.height > 0
        layout(limits.maxWidth, if (shown) (mark?.height ?: 0) + lines.height else 0) {
            if (shown) {
                mark?.placeRelative(0, 0)
                lines.placeRelative(0, mark?.height ?: 0)
            }
        }
    }
}

/** «القارئ هنا» (the board's `.here`): the four bars and the words in `captionStrong`, in a pill of `bg`. */
@Composable
private fun HereMark(text: String) {
    val colors = AppTheme.colors
    Row(
        Modifier
            .padding(bottom = Space.s2)
            .background(colors.bg, RoundedCornerShape(Radius.pill))
            .padding(horizontal = Space.s8, vertical = Space.s2),
        horizontalArrangement = Arrangement.spacedBy(Space.s6),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OnAirBars()
        BasicText(text, style = AppTheme.text.captionStrong.copy(color = colors.text), maxLines = 1)
    }
}

/**
 * The pill that returns the wheel to the reciter (the board's `.backpill`): `text` behind words in `label` in `bg`,
 * the arrow before them. Its body is as the board draws it, inside a whole target to touch.
 */
@Composable
private fun BackPill(act: LiveAct, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.pill)
    TouchTarget(modifier.tappable(shape, Role.Button, act.onClick, ink = colors.bg)) {
        Row(
            Modifier.background(colors.text, shape).padding(horizontal = Space.s14, vertical = Space.s8),
            horizontalArrangement = Arrangement.spacedBy(Space.s6),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(AppIcon.Expand, contentDescription = null, tint = colors.bg, size = Size.iconSmall)
            BasicText(act.label, style = AppTheme.text.label.copy(color = colors.bg))
        }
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

/** `.big .livepill`: under the title, the pill starts this far in, clear of the way back. */
private val PILL_UNDER: Dp = 52.dp

/** `.ia.p`, `.ia.nx`: an ayah beside the band shows two of its lines. */
private const val NEIGHBOUR_LINES = 2

/** L6: the block that stands for the stage's strip is this tall. */
private val ENTERING_STRIP: Dp = 58.dp

/** `.big .lvb.a`: the least a wheel is given, so that its band and its head are whole. */
private val WHEEL_LEAST: Dp = 240.dp

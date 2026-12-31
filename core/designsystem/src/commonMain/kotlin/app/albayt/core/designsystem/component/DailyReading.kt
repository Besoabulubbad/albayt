package app.albayt.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.BoardMeasure
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The pages of a hizb as a row of marks (the board's `.drow`; W2c, T2): one for each page, [read] of them filled with
 * `accent`, the rest outlined in `line`, 8 high with 4 between them. They share the width they are given.
 *
 * It says nothing to a screen reader: the line beside it says the count in words.
 */
@Composable
fun PageMarks(read: Int, pages: Int, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Row(
        modifier.fillMaxWidth().clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(Space.s4),
    ) {
        repeat(pages.coerceAtLeast(0)) { index ->
            val filled = index < read
            Box(
                Modifier
                    .weight(1f)
                    .height(BoardMeasure.pageMark)
                    .then(
                        if (filled) {
                            Modifier.background(colors.accent, CircleShape)
                        } else {
                            Modifier.border(Border.hairline, colors.line, CircleShape)
                        },
                    ),
            )
        }
    }
}

/**
 * The hizb in hand as a ring of dots (the board's T1 and T3): one dot for each page, the first at the top and the
 * rest following round the way the words run, [read] of them filled with `accent` and the others outlined in
 * `line`. Inside the ring, [name] in `display` («الحزب ٣») over [progress] in `body` and the muted colour («٣ من ١٠
 * صفحات»).
 *
 * - The ring is 196 across whatever the text size: its words grow to 130% at most, so they stay inside it. The
 *   same count is in the page's own words under it.
 * - **A screen reader** hears the name and the count as the page's heading; the dots say nothing.
 * - While the Mushaf's parts are still read ([pages] of 0) the ring is its words alone, and nothing moves when the
 *   dots come.
 */
@Composable
fun HizbRing(name: String, progress: String, read: Int, pages: Int, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Box(
        modifier.size(BoardMeasure.hizbRing).semantics(mergeDescendants = true) { heading() },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val full = BoardMeasure.ringDot.toPx()
            val open = BoardMeasure.ringDotOpen.toPx()
            val line = BoardMeasure.ringDotLine.toPx()
            val reach = size.minDimension / 2 - full
            // The way the words run: to the left of the top in Arabic, to its right in English.
            val turn = if (layoutDirection == LayoutDirection.Rtl) -1 else 1
            repeat(pages.coerceAtLeast(0)) { index ->
                val angle = turn * 2 * PI * index / pages
                val at = Offset(center.x + reach * sin(angle).toFloat(), center.y - reach * cos(angle).toFloat())
                if (index < read) {
                    drawCircle(
                        colors.accent,
                        full,
                        at,
                    )
                } else {
                    drawCircle(colors.line, open, at, style = Stroke(line))
                }
            }
        }
        AtMost(TextScales.mid) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BasicText(name, style = AppTheme.text.display.copy(color = colors.text, textAlign = TextAlign.Center))
                BasicText(
                    progress,
                    style = AppTheme.text.body.copy(color = colors.textMuted, textAlign = TextAlign.Center),
                )
            }
        }
    }
}

/** Draws [content] with the words no larger than [scale] times their size, however large the person's text is. */
@Composable
private fun AtMost(scale: Float, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    if (density.fontScale <= scale) return content()
    CompositionLocalProvider(LocalDensity provides Density(density.density, scale), content = content)
}

/**
 * How far through the whole Quran the reading is (the board's `.pbar`; T1's «الختمة»): a `surface2` track 6 high
 * with a `text` fill from its start, never shorter than it is tall, so the first hizb is seen. Decorative: the words
 * over it say the number.
 */
@Composable
fun ReadingProgress(fraction: Float, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.pill)
    Box(
        modifier
            .fillMaxWidth()
            .height(Measure.progressBar)
            .background(colors.surface2, shape)
            .clearAndSetSemantics {},
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .widthIn(min = Measure.progressBar * 2)
                .height(Measure.progressBar)
                .background(colors.text, shape),
        )
    }
}

/** What the reading's top bar in the Mushaf says aloud, from the caller's strings. */
data class ReadingTopBarLabels(val back: String, val menu: String)

/**
 * The reading's top bar in the Mushaf (the board's T2), in the place of the reader's own and on the page's paper:
 * back at its start, in the middle [title] in `label` («تلاوة الصباح ، ٢ من ١٠») over the hizb's [PageMarks], no
 * wider than 150, and at its end the ⋮, which leads to the whole reader ([onMenu]).
 *
 * The title is said by itself when it changes, politely: a person who turns pages by ear hears which page of the
 * hizb they are on.
 */
@Composable
fun ReadingTopBar(
    title: String,
    read: Int,
    pages: Int,
    labels: ReadingTopBarLabels,
    onBack: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier,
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
        Column(
            Modifier.weight(1f).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.s4),
        ) {
            BasicText(
                title,
                style = AppTheme.text.label.copy(color = page.ink, textAlign = TextAlign.Center),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            PageMarks(read, pages, Modifier.widthIn(max = BoardMeasure.readingMarks))
        }
        IconButton(AppIcon.Menu, labels.menu, onMenu, tint = page.ink)
    }
}

/**
 * The reading's foot in the Mushaf (the board's `.dock2` in T2): a hairline of `lineSoft` over it, [title] in
 * `label` («الحزب ٣ ، بقي ٨ صفحات بعد هذه») over one [line] in `meta`, and at its end one outlined button, [action]
 * («توقّف هنا», «أتممت الحزب»). From large text (150%) the button stands under the words, as wide as the foot.
 *
 * The words are said by themselves when they change, politely: a person who turns pages by ear hears how much is
 * left without leaving the page.
 */
@Composable
fun ReadingDock(title: String, line: String, action: String, onAction: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val under = LocalDensity.current.fontScale >= TextScales.large
    Column(modifier.fillMaxWidth().background(colors.bg)) {
        Box(Modifier.fillMaxWidth().height(Border.hairline).background(colors.lineSoft))
        val words = @Composable { place: Modifier ->
            Column(place.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
                BasicText(title, style = AppTheme.text.label.copy(color = colors.text))
                BasicText(line, style = AppTheme.text.meta.copy(color = colors.textMuted))
            }
        }
        val sides = Modifier.padding(horizontal = Space.s14)
        val room = Modifier.padding(top = Space.s8, bottom = Space.s12)
        if (under) {
            Column(sides.then(room).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.s6)) {
                words(Modifier.fillMaxWidth())
                Button(action, onAction, Modifier.fillMaxWidth(), kind = ButtonKind.Secondary)
            }
        } else {
            Row(
                sides.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Space.s10),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Around a fitted page the foot is as tall as its button makes it, and larger words take of the
                // room over and under them ([BarWords]).
                BarWords(
                    words = listOf(AppTheme.text.label, AppTheme.text.meta),
                    modifier = Modifier.weight(1f),
                    above = Space.s8,
                    below = Space.s12,
                ) { words(Modifier) }
                Button(action, onAction, room, kind = ButtonKind.Secondary)
            }
        }
    }
}

/** Where the sun stands against the horizon on an alarm's page. */
enum class SunAt {
    /** «الفجر», before the light: the sun is under the horizon, an outline. */
    Under,

    /** «المساء», at its setting: half of it is over the horizon and full, half under it and an outline. */
    On,

    /** «الصباح», after its rising: the whole of it is over the horizon, full. */
    Over,
}

/**
 * The sun against the horizon, for an alarm's page (the board's T5): one hairline in `line` across the drawing, 24
 * in from each side, and a disc of 48 in `accent`. Under the line it is an outline of 1.5; over it, full; on it, the
 * upper half full and the lower half an outline. With no [at] (a time of the person's own, at any hour) the line
 * stands alone. No glow, no gradient, nothing that moves.
 *
 * It is not mirrored in right-to-left layouts, and says nothing to a screen reader: the words around it say whose
 * alarm it is.
 */
@Composable
fun SunHorizon(at: SunAt?, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Canvas(
        modifier
            .fillMaxWidth()
            .widthIn(max = Size.screenWidthBoard)
            .height(BoardMeasure.alarmSky)
            .clearAndSetSemantics {},
    ) {
        val radius = Measure.sunDisc.toPx() / 2
        val outline = Border.strong.toPx()
        val horizon = size.height / 2
        val inset = BoardMeasure.alarmHorizonInset.toPx()
        val away = BoardMeasure.alarmSunAway.toPx()
        val centre = Offset(
            size.width / 2,
            when (at) {
                SunAt.Under -> horizon + away
                SunAt.Over -> horizon - away
                SunAt.On, null -> horizon
            },
        )
        if (at != null) {
            // Over the horizon the sun is full; under it, its outline only.
            clipRect(0f, 0f, size.width, horizon) { drawCircle(colors.accent, radius, centre) }
            clipRect(0f, horizon, size.width, size.height) {
                drawCircle(colors.accent, radius - outline / 2, centre, style = Stroke(outline))
            }
        }
        drawLine(colors.line, Offset(inset, horizon), Offset(size.width - inset, horizon), Border.hairline.toPx())
    }
}

/**
 * What an alarm's page says (the board's T5).
 *
 * - [over] is whose page it is («تلاوة اليوم») and [name] the recitation's («الفجر»): two lines, so the alarm is
 *   never taken for a live that carries the recitation's name as its title.
 * - [clock] is the time as a clock shows it («٦:٠٨») and [half] which half of the day («ص»).
 * - [hizb] and [where] say what is read and from which page («الحزب ٣», «البقرة ، من الصفحة ٢٢»).
 * - [said] is all of that as one sentence, for a screen reader.
 * - [read], [later] and [notNow] are its three answers; with no [later] the page offers the other two.
 */
data class AlarmPageWords(
    val over: String,
    val name: String,
    val clock: String,
    val half: String,
    val hizb: String,
    val where: String,
    val said: String,
    val read: String,
    val later: String?,
    val notNow: String,
)

/**
 * An alarm's page, whole, as it shows over a locked screen (the board's T5; ADR 0062). The caller draws it in the
 * dark look always: it is the one page a person meets half asleep.
 *
 * Four things and no more: whose page it is with the recitation's name, the time in `clock`, the sun against the
 * horizon ([sun]; the line alone for a time that follows no sun), and the hizb with where it begins. At the foot the
 * three answers, each 56 high: the filled one reads now, across the page; under it, side by side, the two outlined
 * ones ring again later and say not now. From large text (150%) the lower two stand one over the other.
 *
 * - The clock grows to 130% at most; everything else follows the text size.
 * - Everything is centred in the column the app's pages keep; on a short or a wide screen the page scrolls and
 *   the answers stay reachable.
 * - **A screen reader** hears the page's words as its heading, once, and then the buttons.
 * - It draws no system bars and holds no sound: the caller owns the window and the ringing.
 */
@Composable
fun AlarmPage(
    words: AlarmPageWords,
    sun: SunAt?,
    onRead: () -> Unit,
    onLater: () -> Unit,
    onNotNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    BoxWithConstraints(modifier.fillMaxSize().background(colors.bg), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = Size.columnMaxWidth)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight),
            // The words stand in the middle of the room over the answers, as the board's two springs put them.
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(Space.s16))
            Column(
                Modifier.fillMaxWidth().clearAndSetSemantics {
                    contentDescription = words.said
                    heading()
                },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BasicText(words.over, style = AppTheme.text.meta.copy(color = colors.textMuted))
                BasicText(words.name, style = AppTheme.text.title.copy(color = colors.text))
                Row(Modifier.padding(top = Space.s4), verticalAlignment = Alignment.Bottom) {
                    AtMost(TextScales.mid) {
                        BasicText(words.clock, style = AppTheme.text.clock.copy(color = colors.text))
                    }
                    BasicText(
                        words.half,
                        style = AppTheme.text.subhead.copy(color = colors.text),
                        modifier = Modifier.padding(start = Space.s4, bottom = Space.s8),
                    )
                }
                SunHorizon(sun)
                BasicText(words.hizb, style = AppTheme.text.subhead.copy(color = colors.text))
                BasicText(
                    words.where,
                    style = AppTheme.text.meta.copy(color = colors.textMuted, textAlign = TextAlign.Center),
                    modifier = Modifier.padding(horizontal = Space.screenGutter),
                )
            }
            AlarmAnswers(words, onRead, onLater, onNotNow)
        }
    }
}

/** The answers at the foot of an alarm's page: 16 from the sides and from the foot, 8 between them. */
@Composable
private fun AlarmAnswers(words: AlarmPageWords, onRead: () -> Unit, onLater: () -> Unit, onNotNow: () -> Unit) {
    val stacked = LocalDensity.current.fontScale >= TextScales.large
    Column(
        Modifier.fillMaxWidth().padding(start = Space.screenGutter, end = Space.screenGutter, bottom = Space.s16),
        verticalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        Button(words.read, onRead, Modifier.fillMaxWidth(), tall = true)
        val later = words.later
        when {
            later == null -> Button(words.notNow, onNotNow, Modifier.fillMaxWidth(), ButtonKind.Secondary, tall = true)
            stacked -> {
                Button(later, onLater, Modifier.fillMaxWidth(), ButtonKind.Secondary, tall = true)
                Button(words.notNow, onNotNow, Modifier.fillMaxWidth(), ButtonKind.Secondary, tall = true)
            }
            else -> Row(horizontalArrangement = Arrangement.spacedBy(Space.s8)) {
                Button(later, onLater, Modifier.weight(1f), ButtonKind.Secondary, tall = true)
                Button(words.notNow, onNotNow, Modifier.weight(1f), ButtonKind.Secondary, tall = true)
            }
        }
    }
}

package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.BoardMeasure
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales
import app.albayt.core.localization.AppLanguage
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.SurahNameFont
import app.albayt.core.model.TextForm
import kotlinx.coroutines.delay
import androidx.compose.ui.geometry.Size as Extent

/**
 * The index's page (the board's Q1): its [head], the search [field] and the [tabs] stay in place, and the list of
 * [rows] scrolls under them. Only the rows on screen are built.
 *
 * On a short screen (under `size.shortHeightBelow` of height, a phone on its side) the three would leave the list
 * almost no room, so the head alone stays: the field leads the list and scrolls away with it, and the tabs stop
 * under the head (design answers, "Sizes": the pinned bar stays, what is under it gives way).
 *
 * [listState] is the place the list is scrolled to; a caller with several lists gives each its own, so each keeps
 * its place.
 */
@Composable
fun IndexPage(
    head: @Composable () -> Unit,
    field: @Composable () -> Unit,
    tabs: @Composable () -> Unit,
    listState: LazyListState,
    modifier: Modifier = Modifier,
    rows: LazyListScope.() -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val short = maxHeight < Size.shortHeightBelow
        Column {
            head()
            if (!short) {
                IndexField(field)
                tabs()
            }
            // Each list is its own, so a list keeps the place it was scrolled to while another one shows.
            key(listState) {
                LazyColumn(Modifier.fillMaxSize(), listState, contentPadding = PaddingValues(bottom = Space.s16)) {
                    if (short) {
                        item(key = "field", contentType = "field") { IndexField(field) }
                        stickyHeader(key = "tabs", contentType = "tabs") { tabs() }
                    }
                    rows()
                }
            }
        }
    }
}

/** The field in its place on Q1: 16 from the sides, 4 under the head and 10 over the tabs. */
@Composable
private fun IndexField(field: @Composable () -> Unit) {
    Box(Modifier.padding(start = Space.screenGutter, end = Space.screenGutter, top = Space.s4, bottom = Space.s10)) {
        field()
    }
}

/**
 * The index's tabs (the board's `.qtabs`): equal parts over a `lineSoft` hairline, their words in `field` and
 * `textMuted`. The chosen one is in `button` and `text`, with a line of `border.tab` in `text` under it. Each is at
 * least 48 high to touch, and all are as tall as the tallest.
 *
 * Where a tab's word is wider than its equal part (three tabs at large text on a narrow phone), that tab takes the
 * room its word needs and the others share the rest, as the board's own layout does: a word is never broken in two.
 * Only when the words of all the tabs together are wider than the screen do they wrap inside their parts.
 */
@Composable
fun IndexTabs(tabs: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Layout(
        content = {
            tabs.forEachIndexed { index, tab ->
                val chosen = index == selected
                Box(
                    modifier = Modifier
                        .heightIn(min = Size.tapTarget)
                        .semantics { this.selected = chosen }
                        .tappable(RoundedCornerShape(Radius.inner), Role.Tab, { onSelect(index) })
                        .then(if (chosen) Modifier.lineUnder(colors.text, Border.tab) else Modifier)
                        .padding(horizontal = Space.s4, vertical = Space.s10),
                    contentAlignment = Alignment.Center,
                ) {
                    val style = if (chosen) AppTheme.text.button else AppTheme.text.field
                    val color = if (chosen) colors.text else colors.textMuted
                    BasicText(tab, style = style.copy(color = color, textAlign = TextAlign.Center))
                }
            }
        },
        modifier = modifier
            .fillMaxWidth()
            // The tabs stop over the rows on a short screen, so they have a ground of their own.
            .background(colors.bg)
            .lineUnder(colors.lineSoft, Border.hairline)
            .selectableGroup(),
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        // What each tab needs to say its words on one line, its own sides included.
        val parts = tabParts(measurables.map { it.maxIntrinsicWidth(constraints.maxHeight) }, width)
        val height = measurables.indices.maxOf { measurables[it].minIntrinsicHeight(parts[it]) }
        val placed = measurables.mapIndexed { i, tab -> tab.measure(Constraints.fixed(parts[i], height)) }
        layout(width, height) {
            var from = 0
            placed.forEach { tab ->
                tab.placeRelative(from, 0)
                from += tab.width
            }
        }
    }
}

/**
 * How [width] is shared among tabs that each need [needs] for their words on one line.
 *
 * - Equal parts, where every tab's words fit an equal part.
 * - Otherwise a tab whose words are wider than an equal part takes what they need, and the others share what is
 *   left equally.
 * - Where the words do not fit the width at all, each takes its share of it by how much it needs.
 *
 * The parts always add up to [width].
 */
internal fun tabParts(needs: List<Int>, width: Int): List<Int> {
    if (needs.isEmpty()) return emptyList()
    val parts = IntArray(needs.size)
    if (needs.sum() > width) {
        var given = 0
        needs.forEachIndexed { i, need ->
            parts[i] = if (i == needs.lastIndex) width - given else width * need / needs.sum()
            given += parts[i]
        }
        return parts.toList()
    }
    var room = width
    val open = needs.indices.toMutableList()
    // Giving one tab its room makes the equal share of the others smaller, so it is looked at again until it holds.
    do {
        val wide = open.filter { needs[it] > room / open.size }
        wide.forEach { tab ->
            parts[tab] = needs[tab]
            room -= needs[tab]
        }
        open.removeAll(wide)
    } while (wide.isNotEmpty() && open.isNotEmpty())
    // What does not divide evenly goes to the first of them, a pixel each.
    open.forEachIndexed { n, tab -> parts[tab] = room / open.size + if (n < room % open.size) 1 else 0 }
    // Tabs that each took what they needed may leave some room: the last takes it, so the line reaches the side.
    if (open.isEmpty()) parts[parts.lastIndex] += room
    return parts.toList()
}

/**
 * The band where a juz starts (the board's `.jh`): a `surface` strip over a `lineSoft` hairline, 20 from the sides,
 * with the juz's [title] at the start and its first [page] at the end, both in `chip` and `textMuted`. It is a
 * heading for screen readers, which hear the page as [pageSpoken] («الصفحة ٢٢»).
 *
 * Over its own quarters (Q1b, the board's `.jb`) it is the [head] of what follows: taller, its title in `body` and
 * `text`, its page in `body` and `textMuted`.
 */
@Composable
fun JuzBand(
    title: String,
    page: String,
    pageSpoken: String,
    modifier: Modifier = Modifier,
    head: Boolean = false,
) {
    val colors = AppTheme.colors
    val quiet = (if (head) AppTheme.text.body else AppTheme.text.chip).copy(color = colors.textMuted)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .lineUnder(colors.lineSoft, Border.hairline)
            .padding(horizontal = Space.s20, vertical = if (head) Space.s12 else Space.s8)
            .semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.spacedBy(Space.s14),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(title, style = if (head) quiet.copy(color = colors.text) else quiet, modifier = Modifier.weight(1f))
        BasicText(page, style = quiet, modifier = Modifier.spokenAs(pageSpoken))
    }
}

/** A surah's name as the Mushaf writes it: the [surah]'s number, and the surah-name font as a [family]. */
class SurahCalligraphy(val surah: Int, val family: FontFamily)

/**
 * A row of the index (the board's `.srow`): flat on `bg` over a `lineSoft` hairline, at least 64 high, 20 from the
 * sides and 14 between its parts.
 *
 * - The [number] stands in a circle of 34 with a `lineSoft` outline, in `label`. A screen reader is not given it:
 *   the name says which surah it is.
 * - The [title] is the surah's name. With its [calligraphy] it is drawn as the Mushaf writes it, in the font of the
 *   reader's surah band; until that font is on the device it is drawn in the app's own font. A screen reader is
 *   given the name's letters either way, never the font's code.
 * - The [details] are under it in `meta` («٧ آيات»), and the first [page] is at the end in `meta`, heard as
 *   [pageSpoken] («الصفحة ١»).
 *
 * The whole row is one button. Nothing in it is cut: at large text the name wraps and the row grows.
 */
@Composable
fun IndexRow(
    number: String,
    title: String,
    details: String,
    page: String,
    pageSpoken: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    calligraphy: SurahCalligraphy? = null,
) {
    val colors = AppTheme.colors
    IndexRowFrame(modifier.tappable(RectangleShape, Role.Button, onClick, ringInside = true)) {
        Box(
            Modifier
                .defaultMinSize(BoardMeasure.indexNumber, BoardMeasure.indexNumber)
                .border(Border.hairline, colors.lineSoft, CircleShape)
                .padding(horizontal = Space.s4)
                .clearAndSetSemantics { },
            contentAlignment = Alignment.Center,
        ) {
            BasicText(number, style = AppTheme.text.label.copy(color = colors.text, textAlign = TextAlign.Center))
        }
        Column(Modifier.weight(1f)) {
            IndexName(title, calligraphy)
            BasicText(details, style = AppTheme.text.meta.copy(color = colors.textMuted))
        }
        BasicText(
            page,
            style = AppTheme.text.meta.copy(color = colors.textMuted),
            modifier = Modifier.spokenAs(pageSpoken),
        )
    }
}

/**
 * A row of a quarter of a hizb (the board's Q1b): the pie that says which [part] of its hizb begins here, where it
 * begins ([title], «الأنفال ، الآية ٤١») in `body`, and its first [page] at the end in `meta`.
 *
 * The pie is a drawing, so a screen reader is given its words in its place ([partSpoken], «ربع الحزب ١٩»), then
 * where the quarter begins, then the page as [pageSpoken]. The whole row is one button.
 */
@Composable
fun QuarterRow(
    part: Int,
    hizb: String,
    partSpoken: String,
    title: String,
    page: String,
    pageSpoken: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    IndexRowFrame(modifier.tappable(RectangleShape, Role.Button, onClick, ringInside = true)) {
        HizbPie(part, hizb, Modifier.spokenAs(partSpoken))
        BasicText(title, style = AppTheme.text.body.copy(color = colors.text), modifier = Modifier.weight(1f))
        BasicText(
            page,
            style = AppTheme.text.meta.copy(color = colors.textMuted),
            modifier = Modifier.spokenAs(pageSpoken),
        )
    }
}

/**
 * A hizb among the sixty (T8): its [number] in an outlined circle, [title], where it begins, and its [page]. The hizb
 * in hand has its circle filled with the accent, and the tag [here] after its title; the others have none.
 */
@Composable
fun HizbRow(
    number: String,
    numberSpoken: String,
    title: String,
    page: String,
    pageSpoken: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    here: String? = null,
) {
    val colors = AppTheme.colors
    IndexRowFrame(modifier.tappable(RectangleShape, Role.Button, onClick, ringInside = true)) {
        HizbCircle(number, inHand = here != null, Modifier.spokenAs(numberSpoken))
        FlowRow(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(Space.s6),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(title, style = AppTheme.text.label.copy(color = colors.text))
            if (here != null) Tag(here)
        }
        BasicText(
            page,
            style = AppTheme.text.meta.copy(color = colors.textMuted),
            modifier = Modifier.spokenAs(pageSpoken),
        )
    }
}

/** The number is part of a drawing, so it follows the text size as far as 130%, as on a quarter's pie. */
@Composable
private fun HizbCircle(number: String, inHand: Boolean, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val edge = if (inHand) colors.accent else colors.line
    Box(
        modifier
            .size(Measure.hizbCircle)
            .background(if (inHand) colors.accent else Color.Transparent, CircleShape)
            .border(Border.hairline, edge, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        val held = (TextScales.mid / LocalDensity.current.fontScale).coerceAtMost(1f)
        val style = AppTheme.text.chip
        val ink = if (inHand) colors.onAccent else colors.text
        BasicText(number, style = style.copy(color = ink, fontSize = style.fontSize * held), maxLines = 1)
    }
}

/**
 * The pie of a quarter (Q1b; drawn for the app, design/v10/ICONS.md), 40 across. Where a hizb starts ([part] 0) it is
 * a whole `accent` circle with the [hizb]'s number on it in `label` and `onAccent`. For its quarter, its half and
 * its three quarters it is an `accentTint` circle with an `accent` outline, filled with `accent` clockwise from the
 * top as far as the hizb has gone.
 *
 * The number is part of a drawing, so it follows the text size as far as 130% (design answers, "Sizes").
 */
@Composable
private fun HizbPie(part: Int, hizb: String, modifier: Modifier = Modifier) {
    require(part in 0 until QUARTERS) { "A hizb has $QUARTERS quarters, not a part $part" }
    val colors = AppTheme.colors
    Box(
        modifier = modifier.size(BoardMeasure.hizbPie).drawBehind {
            val line = Border.hairline.toPx()
            // The circle stands a hairline inside its box, as the board draws it (a radius of 19 in a box of 40).
            val radius = size.minDimension / 2 - line
            if (part == 0) {
                drawCircle(colors.accent, radius)
            } else {
                drawCircle(colors.accentTint, radius)
                drawArc(
                    color = colors.accent,
                    startAngle = TOP,
                    sweepAngle = FULL_TURN / QUARTERS * part,
                    useCenter = true,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Extent(radius + radius, radius + radius),
                )
                drawCircle(colors.accent, radius, style = Stroke(line))
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        if (part == 0) {
            val held = (TextScales.mid / LocalDensity.current.fontScale).coerceAtMost(1f)
            val style = AppTheme.text.label
            BasicText(hizb, style = style.copy(color = colors.onAccent, fontSize = style.fontSize * held), maxLines = 1)
        }
    }
}

/** The frame every row of the index shares: its least height, its sides, the gap between its parts and its line. */
@Composable
private fun IndexRowFrame(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = BoardMeasure.indexRow)
            .lineUnder(AppTheme.colors.lineSoft, Border.hairline)
            .padding(horizontal = Space.s20, vertical = Space.s10),
        horizontalArrangement = Arrangement.spacedBy(Space.s14),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/**
 * The name of a row (the board's `.sname`), on the line the board gives it (21 at 1.5). In calligraphy the name
 * fills that line: the font's own line is as tall as its letters' box, and its names are shapes of several letters
 * over each other, which read at that size. Until the font is here the name is in `title`, on the same line, so
 * nothing moves when the font comes.
 *
 * A surah's name follows the form the person chose for Quran text outside the page (ADR 0050): in calligraphy only
 * in «رسم المصحف»; in the two text forms, in ordinary letters, in `title`. In English the name is in Latin letters,
 * and in ordinary ones. A screen reader hears the same name.
 */
@Composable
private fun IndexName(title: String, calligraphy: SurahCalligraphy?) {
    val color = AppTheme.colors.text
    val line = BoardMeasure.indexName * BoardMeasure.INDEX_NAME_LINE
    val arabic = LocalAppLanguage.current == AppLanguage.Arabic
    if (calligraphy == null || AppTheme.textForm != TextForm.Printed || !arabic) {
        BasicText(title, style = AppTheme.text.title.copy(color = color, lineHeight = line))
    } else {
        // The font's code draws the name and holds nothing to read, so the name's letters are given in its place.
        BasicText(
            SurahNameFont.glyph(calligraphy.surah),
            style = TextStyle(fontFamily = calligraphy.family, fontSize = line, lineHeight = line, color = color),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.spokenAs(title).shrunkToFit(),
        )
    }
}

/**
 * Draws what is wider than its room smaller, whole, from its start. A name in calligraphy is one shape: it cannot
 * wrap, and it is never cut.
 */
private fun Modifier.shrunkToFit(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity))
    val room = constraints.maxWidth
    if (placeable.width <= room) {
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    } else {
        val scale = room.toFloat() / placeable.width
        layout(room, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                scaleX = scale
                scaleY = scale
                transformOrigin = StartMiddle
            }
        }
    }
}

/**
 * Grey blocks in the shape of an [IndexRow] (design answers §24): a `surface2` circle where the number comes, a
 * block for the name and one for its details, and one for the page. They stand still.
 */
@Composable
fun IndexRowBlocks(modifier: Modifier = Modifier) {
    IndexRowFrame(modifier.clearAndSetSemantics { }) {
        Box(Modifier.size(BoardMeasure.indexNumber).background(AppTheme.colors.surface2, CircleShape))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.s12)) {
            Block(Modifier.fillMaxWidth(NAME_BLOCK))
            Block(Modifier.fillMaxWidth(DETAILS_BLOCK))
        }
        Block(Modifier.width(Space.s20))
    }
}

/** Grey blocks in the shape of a [JuzBand]: the band's own strip, with a block where its words come. */
@Composable
fun JuzBandBlocks(modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .lineUnder(colors.lineSoft, Border.hairline)
            .padding(horizontal = Space.s20, vertical = Space.s8)
            .clearAndSetSemantics { },
    ) {
        Block(Modifier.fillMaxWidth(DETAILS_BLOCK))
    }
}

/** One grey block (the board's `.sk`): a `surface2` pill, 14 high. */
@Composable
private fun Block(modifier: Modifier = Modifier) {
    Box(modifier.height(BoardMeasure.block).background(AppTheme.colors.surface2, RoundedCornerShape(Radius.pill)))
}

/**
 * Whether the grey blocks of a loading state are shown yet (design answers §24): only once [loading] has lasted
 * 400 ms, so that what is ready at once never flashes them.
 */
@Composable
fun rememberLoadingBlocksShown(loading: Boolean): Boolean {
    var waited by remember { mutableStateOf(false) }
    LaunchedEffect(loading) {
        waited = false
        if (loading) {
            delay(LOADING_BLOCKS_AFTER_MS)
            waited = true
        }
    }
    return loading && waited
}

/** A line of [width] in [color] along the bottom edge, inside the component: a row's or a band's divider. */
private fun Modifier.lineUnder(color: Color, width: Dp): Modifier = drawBehind {
    val line = width.toPx()
    drawRect(color, topLeft = Offset(0f, size.height - line), size = Extent(size.width, line))
}

/** Gives a screen reader [words] in place of what is drawn. */
private fun Modifier.spokenAs(words: String): Modifier = clearAndSetSemantics { text = AnnotatedString(words) }

/** A hizb's four quarters, and the angles a pie is drawn with: a whole turn, begun at the top. */
private const val QUARTERS = 4
private const val FULL_TURN = 360f
private const val TOP = -90f

/** Where a name drawn smaller keeps its place: at its start, in the middle of its line. */
private val StartMiddle = TransformOrigin(pivotFractionX = 0f, pivotFractionY = 0.5f)

/** The parts of a row's width its grey blocks take: a name's, and its details'. */
private const val NAME_BLOCK = 0.45f
private const val DETAILS_BLOCK = 0.25f

/** Design answers §24: a loading state shows its grey blocks only after this long. */
private const val LOADING_BLOCKS_AFTER_MS = 400L

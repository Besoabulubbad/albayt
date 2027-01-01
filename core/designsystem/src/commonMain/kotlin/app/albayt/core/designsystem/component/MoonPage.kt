package app.albayt.core.designsystem.component

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.BoardMeasure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales

/**
 * The room above a page that belongs to the phone's status bar, for a page that reaches the top of the screen
 * (the app's shell sets it; no page reads the phone's insets itself). Zero for every other page, which the shell
 * already keeps under that bar.
 */
val LocalRoomAbovePage = compositionLocalOf { 0.dp }

/** The moon a [MoonPageFrame] draws: how much of it is lit, whether it grows, how it leans, and the stars around it. */
data class PageMoon(
    val lit: Float,
    val waxing: Boolean,
    val turn: MoonTurn? = null,
    val stars: List<PageStar> = emptyList(),
)

/**
 * The frame of the moon's own page (owner, 24 December 2026: "can't we make it overlay the top bar … literally go
 * over it"): the [bar] at the top, the [body] under it, and the page's [moon], which is not cut by the bar. The body
 * scrolls by [scroll] and keeps the moon's place with a [MoonHead] whose `moonInFrame` is true; the frame draws the
 * moon there and moves it with the scroll, over everything else. So as the page is pushed up the moon passes whole
 * over the bar, while every other part of the page still ends at the bar. The moon is in the middle and the bar's
 * buttons are at its ends, beyond the moon's edge on every width the app supports, so no button is covered; the
 * title is, for the moment the moon passes it. The moon takes no touches: what is under it is pressed as before.
 *
 * Behind everything are the moon's stars ([MoonStars]), from the top of the screen and from its sides to the words
 * under the moon. They move with the moon, as one sky.
 *
 * The frame reaches the top of the screen: its bar stands under the status bar ([LocalRoomAbovePage]), and the moon
 * goes on behind that bar and out of the screen inside the frame's own bounds. So when the page fades out for
 * another, the moon fades with it, whole, and is not cut where the page used to end.
 */
@Composable
fun MoonPageFrame(
    scroll: ScrollState,
    moon: PageMoon?,
    bar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    body: @Composable () -> Unit,
) {
    val drawn: @Composable () -> Unit = {
        if (moon != null) MoonPhase(moon.lit, moon.waxing, BoardMeasure.pageMoon, turn = moon.turn)
    }
    val roomAbove = LocalRoomAbovePage.current
    val sides = LocalColumnSides.current
    val sky: @Composable () -> Unit = {
        if (moon != null && moon.stars.isNotEmpty()) MoonStars(moon.stars, moon.lit, under = SkyUnderMoon)
    }
    val words = remember { WordsOverStars() }
    val parts = listOf(sky, drawn, bar, body).map { part ->
        @Composable { CompositionLocalProvider(LocalWordsOverStars provides words, content = part) }
    }
    Layout(contents = parts, modifier = modifier) { measured, constraints ->
        val (skies, moons) = measured
        val (bars, bodies) = measured.drop(2)
        val above = roomAbove.roundToPx()
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val barPlaced = bars.map { it.measure(loose) }
        val barBottom = above + (barPlaced.maxOfOrNull { it.height } ?: 0)
        val under = constraints.copy(minHeight = 0, maxHeight = (constraints.maxHeight - barBottom).coerceAtLeast(0))
        val bodyPlaced = bodies.map { it.measure(under) }
        val moonPlaced = moons.map { it.measure(loose) }
        val room = MoonRoom.roundToPx()
        // The page may be a column in a wider screen; the sky is not.
        val beside = sides.roundToPx()
        val skyFoot = barBottom + room + (BoardMeasure.pageMoon + SkyUnderMoon).roundToPx()
        val skyPlaced = skies.map { it.measure(Constraints.fixed(constraints.maxWidth + 2 * beside, skyFoot)) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            skyPlaced.forEach { sky -> sky.placeWithLayer(-beside, -scroll.value) }
            barPlaced.forEach { it.place(0, above) }
            bodyPlaced.forEach { it.place(0, barBottom) }
            // Placed last, so drawn over the bar; where it stands follows the scroll without composing again.
            moonPlaced.forEach { it.place((constraints.maxWidth - it.width) / 2, barBottom + room - scroll.value) }
        }
    }
}

/** The room over the page's moon, which its light reaches into. */
private val MoonRoom = Space.s40

/** How far the stars go on under the moon, fading, to end about where the cards begin. */
private val SkyUnderMoon = Space.s40 + Space.s32

/**
 * The moon at the head of its page (the board's H4): the moon at its phase, 150 across, with its light; 10 under it
 * the [title] in `title`, and one [line] in `meta`. Centred, 10 below. Above it is the room its light reaches into
 * (40, where the board, which draws no light, has 4), so that the light is whole and is not cut by the bar over the
 * page. The title is a heading for screen readers; the drawing says nothing, since the words say the phase.
 */
@Composable
fun MoonHead(
    lit: Float,
    waxing: Boolean,
    title: String,
    modifier: Modifier = Modifier,
    line: String? = null,
    moonInFrame: Boolean = false,
) {
    val colors = AppTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = Space.screenGutter, end = Space.screenGutter, top = MoonRoom, bottom = Space.s10),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // In a [MoonPageFrame] the frame draws the moon, so that the bar does not cut it; the head keeps its place.
        if (moonInFrame) {
            Spacer(Modifier.size(BoardMeasure.pageMoon))
        } else {
            MoonPhase(lit, waxing, BoardMeasure.pageMoon)
        }
        BasicText(
            title,
            style = AppTheme.text.title.copy(color = colors.text, textAlign = TextAlign.Center),
            modifier = Modifier.padding(top = Space.s10).clearOfStars().semantics { heading() },
        )
        if (line != null) {
            BasicText(
                line,
                style = AppTheme.text.meta.copy(color = colors.textMuted, textAlign = TextAlign.Center),
                modifier = Modifier.clearOfStars(),
            )
        }
    }
}

/**
 * One fact with its icon (the board's `.card.r`, «القمر الآن» on H4): a card with an icon of 20 in `text`, the
 * [title] in `label` and a [line] under it in `meta`, 10 apart. It keeps 16 from the screen's sides. A screen reader
 * hears the two as one. With an [action] it ends in that chip («دلّني»), a button of its own; from large text the
 * chip lies under the words, so that neither is squeezed.
 */
@Composable
fun FactCard(
    icon: AppIcon,
    title: String,
    modifier: Modifier = Modifier,
    line: String? = null,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    val colors = AppTheme.colors
    val under = action != null && LocalDensity.current.fontScale >= TextScales.large
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Space.screenGutter)
            .background(colors.surface, RoundedCornerShape(Radius.card))
            .padding(Space.cardPadding),
        verticalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s10), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(Space.s10),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, contentDescription = null, tint = colors.text, size = Size.icon)
                Column(Modifier.weight(1f)) {
                    BasicText(title, style = AppTheme.text.label.copy(color = colors.text))
                    if (line != null) BasicText(line, style = AppTheme.text.meta.copy(color = colors.textMuted))
                }
            }
            if (action != null && !under) Chip(action, selected = true, onClick = onAction, action = true)
        }
        if (action != null && under) Chip(action, selected = true, onClick = onAction, action = true)
    }
}

/**
 * One of the facts of a [FactColumns]: its [name] and its [note] in `caption`, its [value] in `label`. [says] is
 * what a screen reader hears for the whole fact where its value is a mark and not a word (a dash for a time that
 * does not come today); null where the fact is heard as it is written.
 */
data class Fact(val name: String, val value: String, val note: String? = null, val says: String? = null)

/**
 * Facts side by side in one card (the board's card of three on H4: rises, highest, sets): equal columns, 4 apart,
 * each with its name in `caption`, its value in `label` and a note in `caption`, centred. It keeps 16 from the
 * screen's sides. From large text (150%) the facts lie under each other, each with its name at the start and its
 * value at the end, so that no word is cut. A screen reader hears each fact as one.
 */
@Composable
fun FactColumns(facts: List<Fact>, modifier: Modifier = Modifier) {
    val card = modifier
        .fillMaxWidth()
        .padding(horizontal = Space.screenGutter)
        .background(AppTheme.colors.surface, RoundedCornerShape(Radius.card))
        .padding(Space.cardPadding)
    if (LocalDensity.current.fontScale >= TextScales.large) {
        Column(card, verticalArrangement = Arrangement.spacedBy(Space.cardGap)) {
            facts.forEach { fact -> FactRow(fact) }
        }
    } else {
        Row(card, horizontalArrangement = Arrangement.spacedBy(Space.s4)) {
            facts.forEach { fact -> FactColumn(fact, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun FactColumn(fact: Fact, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val quiet = AppTheme.text.caption.copy(color = colors.textMuted, textAlign = TextAlign.Center)
    Column(
        modifier.heardAs(fact),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(fact.name, style = quiet)
        BasicText(fact.value, style = AppTheme.text.label.copy(color = colors.text, textAlign = TextAlign.Center))
        if (fact.note != null) BasicText(fact.note, style = quiet)
    }
}

@Composable
private fun FactRow(fact: Fact) {
    val colors = AppTheme.colors
    val quiet = AppTheme.text.caption.copy(color = colors.textMuted)
    Row(
        Modifier.fillMaxWidth().heardAs(fact),
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(fact.name, style = quiet, modifier = Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            BasicText(fact.value, style = AppTheme.text.label.copy(color = colors.text, textAlign = TextAlign.End))
            if (fact.note != null) BasicText(fact.note, style = quiet.copy(textAlign = TextAlign.End))
        }
    }
}

/** A fact is heard as one: as it is written, or as [Fact.says] where its value is a mark. */
private fun Modifier.heardAs(fact: Fact): Modifier = if (fact.says != null) {
    clearAndSetSemantics { contentDescription = fact.says }
} else {
    semantics(mergeDescendants = true) {}
}

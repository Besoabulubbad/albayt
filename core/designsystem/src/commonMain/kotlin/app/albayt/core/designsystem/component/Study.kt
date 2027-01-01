package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Shares
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales
import app.albayt.core.designsystem.tokens.VerseSizes
import app.albayt.core.model.PageFont
import app.albayt.core.model.QuranWord

/**
 * An ayah of the pages of «دراسة» (Q8, C5), always in its printed shape: one ayah in front of the person is not a
 * list to look through (ADR 0050). [spoken] is the verse's own words, as a screen reader says them, and [name] what
 * it says before them: where the ayah is.
 */
@Immutable
data class StudyAyah(val verse: ResultVerse.Printed, val name: String, val spoken: String)

/**
 * The chip «السياق» ([label]) and what it does: while ayahs stand around the place the chip is filled and [line] says
 * how many, and a press turns to the next of its three ways.
 */
@Immutable
data class AroundChoice(val label: String, val shown: Boolean, val line: String?, val onClick: () -> Unit)

/**
 * The card an ayah is studied in (the board's `.card` in Q8 and C5): `surface`, radius `card`, 16 from the sides and
 * 12 inside. The [ayah] whole, at the page's own letter (`verseSize.studyAyah`), with its matches lit; with [place],
 * the line that says where it is under it (C5); with [around], the chip «السياق» at the card's end (Q8).
 *
 * [before] and [after] are the ayahs around it, inside the card (Q8), each whole and faded to `share.faded`.
 */
@Composable
fun StudyCard(
    ayah: StudyAyah,
    fonts: PageFontFamilies,
    modifier: Modifier = Modifier,
    before: List<StudyAyah> = emptyList(),
    after: List<StudyAyah> = emptyList(),
    place: String? = null,
    around: AroundChoice? = null,
) {
    val colors = AppTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Space.screenGutter)
            .background(colors.surface, RoundedCornerShape(Radius.card))
            .padding(Space.s12),
    ) {
        before.forEach { FadedAyah(it, fonts) }
        DrawnAyah(ayah, fonts, VerseSizes.studyAyah)
        if (place != null) {
            BasicText(
                place,
                style = AppTheme.text.meta.copy(color = colors.textMuted),
                // The verse says where it is before its words.
                modifier = Modifier.clearAndSetSemantics { },
            )
        }
        after.forEach { FadedAyah(it, fonts) }
        if (around != null) AroundLine(around, atTheEnd = true)
    }
}

/** An ayah around the one in hand: whole, at the size of a result of the search, faded to `share.faded`. */
@Composable
fun FadedAyah(ayah: StudyAyah, fonts: PageFontFamilies, modifier: Modifier = Modifier) =
    DrawnAyah(ayah, fonts, VerseSizes.searchResult, modifier.alpha(Shares.faded))

@Composable
private fun DrawnAyah(ayah: StudyAyah, fonts: PageFontFamilies, share: Float, modifier: Modifier = Modifier) {
    val said = spokenVerse(listOf(ayah.name), listOf(ayah.spoken))
    val verse = ayah.verse
    PrintedVerse(
        words = verse.words,
        lit = verse.lit,
        page = verse.page,
        family = (verse.font as? PageFont.Exact)?.let { fonts.family(it) },
        modifier = modifier.semantics { contentDescription = said },
        share = share,
    )
}

/**
 * The chip «السياق» with the line that says what it shows: at the line's start with the line after it (C5), or
 * [atTheEnd] of a card with the line before it (Q8).
 */
@Composable
fun AroundLine(around: AroundChoice, modifier: Modifier = Modifier, atTheEnd: Boolean = false) {
    val line = @Composable {
        if (around.line != null) {
            BasicText(
                around.line,
                style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
                modifier = Modifier.clearAndSetSemantics { },
            )
        }
    }
    FlowRow(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Space.s8, if (atTheEnd) Alignment.End else Alignment.Start),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        if (atTheEnd) line()
        Chip(
            text = around.label,
            selected = around.shown,
            onClick = around.onClick,
            height = Measure.chip,
            icon = AppIcon.Around,
            action = true,
            said = heardTogether(listOfNotNull(around.label, around.line)),
        )
        if (!atTheEnd) line()
    }
}

/**
 * A word of an ayah (Q8's `.row`): the word as its page prints it, at `verseSize.studyWord`; under it in `meta` its
 * root and how many places that has ([about]); and the chevron of a row that opens. A screen reader hears the word's
 * own letters and then [about].
 */
@Composable
fun StudyWordRow(
    word: QuranWord,
    page: Int,
    font: PageFont,
    fonts: PageFontFamilies,
    about: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val said = heardTogether(listOf(word.text, about))
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = Measure.row)
            .tappable(RectangleShape, Role.Button, onClick, ringInside = true)
            .clearAndSetSemanticsOfARow(said)
            .padding(horizontal = Space.rowPaddingH, vertical = Space.rowPaddingV),
        horizontalArrangement = Arrangement.spacedBy(Space.rowPartsGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            PrintedVerse(
                words = listOf(word),
                lit = emptySet(),
                page = page,
                family = (font as? PageFont.Exact)?.let { fonts.family(it) },
                share = VerseSizes.studyWord,
            )
            BasicText(about, style = AppTheme.text.meta.copy(color = colors.textMuted))
        }
        Icon(AppIcon.Forward, contentDescription = null, tint = colors.textMuted, size = Size.iconMedium)
    }
}

/** The whole row is one thing to a screen reader, which hears [said]. */
private fun Modifier.clearAndSetSemanticsOfARow(said: String) =
    semantics(mergeDescendants = true) { contentDescription = said }

/**
 * The line over a word's places (the board's `.srh` in C1): how many there are ([count]), a heading, and at its end
 * the chip of the surahs, whose sheet goes to one of them. Like [ResultsLine], with the hairline under it.
 */
@Composable
fun PlacesLine(count: String, modifier: Modifier = Modifier, surahs: ChipChoice? = null) {
    val colors = AppTheme.colors
    FlowRow(
        modifier = modifier.fillMaxWidth().lineUnder(colors.lineSoft).padding(horizontal = Space.screenGutter),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            count,
            style = AppTheme.text.label.copy(color = colors.text),
            modifier = Modifier.padding(top = Space.s4, bottom = Space.s8).semantics { heading() },
        )
        if (surahs != null) {
            Chip(surahs.label, surahs.selected, surahs.onClick, trailing = AppIcon.Expand, action = true)
        }
    }
}

/**
 * «تابع من حيث توقفت» (the board's card in Q9): `accentTint`, radius `card`, 12 inside, 16 from the sides. [label] in
 * `meta` over [place] in `subhead`, both in `onAccentTint`, and the page's main button at its end. From large text the
 * button stands under the words, as wide as they are.
 */
@Composable
fun GoOnCard(label: String, place: String, action: String, onGoOn: () -> Unit, modifier: Modifier = Modifier) {
    val ink = AppTheme.colors.onAccentTint
    val words = @Composable { room: Modifier ->
        Column(room.semantics(mergeDescendants = true) { }) {
            BasicText(label, style = AppTheme.text.meta.copy(color = ink))
            BasicText(place, style = AppTheme.text.subhead.copy(color = ink))
        }
    }
    val card = modifier
        .fillMaxWidth()
        .padding(horizontal = Space.screenGutter)
        .background(AppTheme.colors.accentTint, RoundedCornerShape(Radius.card))
        .padding(Space.cardPadding)
    if (LocalDensity.current.fontScale >= TextScales.large) {
        Column(card, verticalArrangement = Arrangement.spacedBy(Space.s8)) {
            words(Modifier.fillMaxWidth())
            Button(action, onGoOn, Modifier.fillMaxWidth())
        }
    } else {
        Row(card, Arrangement.spacedBy(Space.s12), Alignment.CenterVertically) {
            words(Modifier.weight(1f))
            Button(action, onGoOn)
        }
    }
}

/** One button of a page's foot ([FootButtons]). [said] is what a screen reader hears where [text] says too little. */
@Immutable
data class FootButton(
    val text: String,
    val onClick: () -> Unit,
    val icon: AppIcon? = null,
    val trailing: AppIcon? = null,
    val primary: Boolean = false,
    val enabled: Boolean = true,
    val said: String? = null,
)

/**
 * The buttons at the foot of a page of «دراسة» (Q8, C1, C5): side by side, 8 apart, each as wide as the next, 16 from
 * the sides. Where the words of one no longer stand on a line in its share of the width, as with large text, they
 * stand one over another, each as wide as the page.
 */
@Composable
fun FootButtons(buttons: List<FootButton>, modifier: Modifier = Modifier) {
    Layout(
        content = { buttons.forEach { FootButtonDrawn(it) } },
        modifier = modifier
            .fillMaxWidth()
            .background(AppTheme.colors.bg)
            .padding(horizontal = Space.screenGutter, vertical = Space.s8),
    ) { drawn, limits ->
        val gap = Space.s8.roundToPx()
        val width = limits.maxWidth
        val share = (width - gap * (drawn.size - 1)) / drawn.size
        val beside = drawn.all { it.maxIntrinsicWidth(Constraints.Infinity) <= share }
        val each = if (beside) share else width
        val placed = drawn.map { it.measure(Constraints(minWidth = each, maxWidth = each)) }
        val tall = if (beside) placed.maxOf { it.height } else placed.sumOf { it.height }
        layout(width, limits.constrainHeight(tall)) {
            var at = 0
            placed.forEach {
                if (beside) it.placeRelative(at, 0) else it.placeRelative(0, at)
                at += if (beside) each + gap else it.height
            }
        }
    }
}

@Composable
private fun FootButtonDrawn(button: FootButton) = Button(
    text = button.text,
    onClick = button.onClick,
    kind = if (button.primary) ButtonKind.Primary else ButtonKind.Secondary,
    icon = button.icon,
    enabled = button.enabled,
    said = button.said,
    trailing = button.trailing,
)

/**
 * A [card] that stays in sight over what scrolls under it (Q8 on a phone upright), as long as it takes no more than
 * half of the height. A taller one (an ayah of many lines) is the first thing of the list instead and scrolls with
 * it, so that there is always a list to see. [list] is given the card to put first, or null where it stands over it.
 */
@Composable
fun CardOverAList(
    card: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    list: @Composable (first: (@Composable () -> Unit)?) -> Unit,
) {
    SubcomposeLayout(modifier) { limits ->
        val loose = limits.copy(minHeight = 0, maxHeight = Constraints.Infinity)
        val over = subcompose(CardSlot.Over) { Box { card() } }.map { it.measure(loose) }
        val tall = over.sumOf { it.height }
        val stays = tall <= limits.maxHeight / 2
        val slot = if (stays) CardSlot.Under else CardSlot.Whole
        val under = subcompose(slot) { Box { list(card.takeUnless { stays }) } }
        val room = limits.maxHeight - if (stays) tall else 0
        val rest = under.map { it.measure(limits.copy(minHeight = room, maxHeight = room)) }
        layout(limits.maxWidth, limits.maxHeight) {
            rest.forEach { it.placeRelative(0, limits.maxHeight - room) }
            if (stays) over.forEach { it.placeRelative(0, 0) }
        }
    }
}

private enum class CardSlot { Over, Under, Whole }

/**
 * A page that a finger turns to the place [onLater] or [onEarlier], as the Mushaf's pages are turned: in Arabic the
 * later one comes from the left, so the finger moves right.
 */
@Composable
fun Modifier.turnedByAFinger(onEarlier: () -> Unit, onLater: () -> Unit): Modifier {
    val earlier by rememberUpdatedState(onEarlier)
    val later by rememberUpdatedState(onLater)
    val direction = LocalLayoutDirection.current
    return pointerInput(direction) {
        val far = Size.tapTarget.toPx()
        val toLater = if (direction == LayoutDirection.Rtl) 1 else -1
        var moved = 0f
        detectHorizontalDragGestures(
            onDragStart = { moved = 0f },
            onDragEnd = {
                when {
                    moved * toLater >= far -> later()
                    moved * toLater <= -far -> earlier()
                }
            },
        ) { _, by -> moved += by }
    }
}

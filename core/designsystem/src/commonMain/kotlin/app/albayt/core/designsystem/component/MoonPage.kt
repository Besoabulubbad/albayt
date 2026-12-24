package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.BoardMeasure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales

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
    southernSky: Boolean = false,
) {
    val colors = AppTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = Space.screenGutter, end = Space.screenGutter, top = Space.s40, bottom = Space.s10),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MoonPhase(lit, waxing, BoardMeasure.pageMoon, southernSky = southernSky)
        BasicText(
            title,
            style = AppTheme.text.title.copy(color = colors.text, textAlign = TextAlign.Center),
            modifier = Modifier.padding(top = Space.s10).semantics { heading() },
        )
        if (line != null) {
            BasicText(line, style = AppTheme.text.meta.copy(color = colors.textMuted, textAlign = TextAlign.Center))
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
            if (action != null && !under) Chip(action, selected = true, onClick = onAction)
        }
        if (action != null && under) Chip(action, selected = true, onClick = onAction)
    }
}

/** One of the facts of a [FactColumns]: its [name] and its [note] in `caption`, its [value] in `label`. */
data class Fact(val name: String, val value: String, val note: String? = null)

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
        modifier.semantics(mergeDescendants = true) {},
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
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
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

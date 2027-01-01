package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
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
 * One of the person's studies as a card shows it: its [name], one line of [details] («كلمتان ، ١٢ آية»), the [day] it
 * was last worked on, and its tap.
 */
data class CollectionCardWords(val name: String, val details: String, val day: String, val onClick: () -> Unit)

/**
 * One of the person's collections on the shelf (the board's `.gcard` in Q1c): a `surface` fill, radius `card`, 12
 * inside, at least 118 high. The collection's icon stands at its top in `textMuted`; at its foot are its name in
 * `subhead`, its details in `meta` and under them the day. The icon is the one a collection has wherever it is
 * listed (`layers`, design/v10/ICONS.md).
 *
 * The whole card is one button, heard as its name, its details and the day. A long name wraps and the card grows:
 * nothing is cut.
 */
@Composable
fun CollectionCard(collection: CollectionCardWords, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.card)
    Column(
        modifier = modifier
            .heightIn(min = COLLECTION_CARD)
            .background(colors.surface, shape)
            .tappable(shape, Role.Button, collection.onClick)
            .padding(Space.cardPadding),
    ) {
        Icon(AppIcon.Collection, contentDescription = null, tint = colors.textMuted, size = Size.icon)
        Spacer(Modifier.weight(1f))
        BasicText(
            collection.name,
            style = AppTheme.text.subhead.copy(color = colors.text),
            modifier = Modifier.padding(top = Space.s8),
        )
        BasicText(collection.details, style = AppTheme.text.meta.copy(color = colors.textMuted))
        BasicText(collection.day, style = AppTheme.text.meta.copy(color = colors.textMuted))
    }
}

/**
 * A line of the shelf's grid of collections (the board's `.grid2` in Q1c): two cards side by side, 8 apart and 16
 * from the screen's sides, both as tall as the taller one; from large text (150%) one over the other ([CardPair]).
 * The last of an odd number ([second] null) keeps its own half of the line, and the whole width from large text.
 */
@Composable
fun CollectionCardLine(first: CollectionCardWords, second: CollectionCardWords?, modifier: Modifier = Modifier) {
    if (second == null && LocalDensity.current.fontScale >= TextScales.large) {
        Box(modifier.fillMaxWidth().padding(horizontal = Space.screenGutter), propagateMinConstraints = true) {
            CollectionCard(first)
        }
    } else {
        CardPair(
            first = { CollectionCard(first) },
            second = { if (second != null) CollectionCard(second) },
            modifier = modifier,
        )
    }
}

/**
 * Grey blocks in the shape of the shelf (design answers §24): a heading and two cards, then a heading and three
 * rows. They stand still, and a screen reader is given nothing of them.
 */
@Composable
fun ShelfBlocks(modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val card = Modifier.height(COLLECTION_CARD).background(colors.surface, RoundedCornerShape(Radius.card))
    Column(modifier.fillMaxWidth().clearAndSetSemantics { }) {
        HeadingBlock()
        CardPair(first = { Box(card) }, second = { Box(card) })
        HeadingBlock()
        repeat(BLOCK_ROWS) { index ->
            RowListPart(first = index == 0, last = index == BLOCK_ROWS - 1) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = Space.s12, vertical = Space.s10),
                    verticalArrangement = Arrangement.spacedBy(Space.s8),
                ) {
                    Block(Modifier.fillMaxWidth(TITLE_BLOCK))
                    Block(Modifier.fillMaxWidth(DETAILS_BLOCK))
                }
            }
        }
    }
}

/**
 * Grey blocks in the shape of a list's verses (design answers §24; the rows of [ResultRow]): for each, two lines
 * where the verse comes and a short one where its place is said, over the row's hairline. They stand still.
 */
@Composable
fun VerseRowBlocks(modifier: Modifier = Modifier, rows: Int = BLOCK_ROWS) {
    Column(modifier.fillMaxWidth().clearAndSetSemantics { }) {
        repeat(rows) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .lineUnder(AppTheme.colors.lineSoft)
                    .padding(horizontal = Space.screenGutter, vertical = Space.s14),
                verticalArrangement = Arrangement.spacedBy(Space.s12),
            ) {
                Block(Modifier.fillMaxWidth())
                Block(Modifier.fillMaxWidth(VERSE_END_BLOCK))
                Block(Modifier.fillMaxWidth(DETAILS_BLOCK))
            }
        }
    }
}

/** A heading's block, in the room a section's heading has (the board's `.sec`). */
@Composable
private fun HeadingBlock() {
    Block(
        Modifier
            .padding(start = Space.s20, end = Space.s20, top = Space.s14, bottom = Space.s12)
            .fillMaxWidth(DETAILS_BLOCK),
    )
}

/** One grey block (the board's `.sk`): a `surface2` pill, 14 high. */
@Composable
private fun Block(modifier: Modifier = Modifier) {
    Box(modifier.height(BoardMeasure.block).background(AppTheme.colors.surface2, RoundedCornerShape(Radius.pill)))
}

/** `.gcard` as Q1c draws it for a collection: at least this tall. */
private val COLLECTION_CARD: Dp = 118.dp

/** How many grey rows stand for a list that is on its way. */
private const val BLOCK_ROWS = 3

/** The parts of a row's width its grey blocks take: a title's, its details', and a verse's last line. */
private const val TITLE_BLOCK = 0.45f
private const val DETAILS_BLOCK = 0.3f
private const val VERSE_END_BLOCK = 0.7f

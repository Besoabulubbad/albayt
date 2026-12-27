package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.BoardMeasure
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales

/**
 * A person as a row of a list (the board's `.acc` in O3 and O3b, and the rows of people in M5): the circle at 32,
 * then the name they chose in `label` with the role's tag beside it and [lines] under it in `meta`, and a
 * [trailing] part at the end. It is what the lists of people share; what one list alone needs (M5's two buttons)
 * comes with that list. It shows what it is given: which lines a person may see of another is the service's to
 * decide.
 *
 * - **[latin]:** one more line, in Latin letters (O3's sign-in email), set left to right and kept at the start side.
 * - **[voice]:** how the person's voice stands, on their circle ([PersonCircle]): the ring while they are heard, as in
 *   M5's «على المنصة», living with their voice where its loudness is given.
 * - **[account]:** a row of the list of accounts (`.acc`): at least 56 high, 8 above and below, 10 between its
 *   parts. Otherwise it is a list's row (`.row`): at least 48 high, 10 above and below, 12 between its parts. 12 at
 *   the sides in both.
 * - **A row's one button** ([RowTrailing.Button]) goes under the words from large text (150%), as in every row.
 * - **A screen reader** hears the row as one: the name, the role, then each line. The circle says nothing more.
 *   With [onClick] the row is a button.
 *
 * Rows of one list are split by the caller's [Divider], inside a [RowList].
 */
@Composable
fun PersonRow(
    name: String,
    modifier: Modifier = Modifier,
    picture: Int? = null,
    role: PersonRole? = null,
    lines: List<String> = emptyList(),
    latin: String? = null,
    voice: PersonVoice = PersonVoice.Still,
    account: Boolean = false,
    trailing: RowTrailing = RowTrailing.None,
    onClick: (() -> Unit)? = null,
) {
    val click = if (onClick != null) {
        Modifier.tappable(RectangleShape, Role.Button, onClick, ringInside = true)
    } else {
        Modifier
    }
    val under = trailing is RowTrailing.Button && LocalDensity.current.fontScale >= TextScales.large
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (account) BoardMeasure.accountRow else Measure.row)
            .semantics(mergeDescendants = true) {}
            .then(click)
            .padding(horizontal = Space.rowPaddingH, vertical = if (account) Space.s8 else Space.rowPaddingV),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.End,
    ) {
        Row(
            // `.acc` keeps 10 between its parts; a list's row keeps 12.
            horizontalArrangement = Arrangement.spacedBy(if (account) Space.s10 else Space.rowPartsGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PersonCircle(name, picture = picture, size = PersonCircleSize.Small, voice = voice)
            Column(Modifier.weight(1f)) {
                NameAndTag(name, role)
                lines.forEach { MetaLine(it) }
                if (latin != null) LatinLine(latin)
            }
            if (!under) RowEnd(trailing)
        }
        if (under) RowEnd(trailing)
    }
}

/**
 * Grey blocks in the shape of the accounts' rows (design answers §24; the board's `.acc`), for a list of people that
 * is on its way: for each row a `surface2` circle where the person's comes, a block for the name and one for the
 * line under it, in the list's own surface and corners. They stand still, and a screen reader is given nothing of
 * them. The caller shows them only once the wait has lasted ([rememberLoadingBlocksShown]).
 */
@Composable
fun PersonRowBlocks(modifier: Modifier = Modifier, rows: Int = PERSON_BLOCK_ROWS) {
    Column(modifier.fillMaxWidth().clearAndSetSemantics { }) {
        repeat(rows) { index ->
            RowListPart(first = index == 0, last = index == rows - 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = BoardMeasure.accountRow)
                        .padding(horizontal = Space.rowPaddingH, vertical = Space.s8),
                    horizontalArrangement = Arrangement.spacedBy(Space.s10),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(Measure.avatarSmall).background(AppTheme.colors.surface2, CircleShape))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
                        LoadingBlock(Modifier.fillMaxWidth(PERSON_NAME_BLOCK))
                        LoadingBlock(Modifier.fillMaxWidth(PERSON_LINE_BLOCK))
                    }
                }
            }
        }
    }
}

/** One grey block of a person's loading state (the board's `.sk`): a `surface2` pill, 14 high. */
@Composable
internal fun LoadingBlock(modifier: Modifier = Modifier) {
    Box(modifier.height(BoardMeasure.block).background(AppTheme.colors.surface2, RoundedCornerShape(Radius.pill)))
}

/** How many rows stand for a list that is on its way: enough to say "a list", fewer than a screen. */
private const val PERSON_BLOCK_ROWS = 5

/** How much of the row's width the block of a name takes, and the block of the line under it. */
internal const val PERSON_NAME_BLOCK = 0.4f
internal const val PERSON_LINE_BLOCK = 0.6f

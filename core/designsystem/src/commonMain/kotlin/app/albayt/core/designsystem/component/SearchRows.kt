package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales

/**
 * The line over a flat list of the search (the board's `.srh`): its words in `label` at the start, 16 from the
 * screen's sides, 4 above them and 8 under, and `lineSoft` under the line from side to side. The words are a heading
 * for screen readers.
 *
 * At its end, what the list can do as a whole («امسح»), in `label` and `textMuted`, ending where the rows' own ×
 * ends. The line is then as tall as that word's whole 48 target, so the target is not shared with the first row
 * under it; where the two do not fit side by side (large text), the action goes under the words.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchHead(title: String, modifier: Modifier = Modifier, action: TextLink? = null) {
    val colors = AppTheme.colors
    FlowRow(
        modifier = modifier.fillMaxWidth().lineUnder(colors.lineSoft).padding(horizontal = Space.screenGutter),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        // The line's 4 above and 8 under are each word's own, so the two sit level whatever the line's height.
        val above = Modifier.padding(top = Space.s4, bottom = Space.s8)
        BasicText(
            title,
            style = AppTheme.text.label.copy(color = colors.text),
            modifier = above.semantics { heading() },
        )
        if (action != null) {
            // The word ends where the rows' × ends, 16 from the side; its target reaches inwards from there.
            Box(
                modifier = Modifier
                    .sizeIn(minWidth = Size.tapTarget, minHeight = Size.tapTarget)
                    .tappable(RoundedCornerShape(Radius.pill), Role.Button, action.onClick),
                contentAlignment = Alignment.CenterEnd,
            ) {
                BasicText(action.label, style = AppTheme.text.label.copy(color = colors.textMuted), modifier = above)
            }
        }
    }
}

/**
 * The first line under the search's field (the board's `.srh` in Q6, Q6c and E2): what the search found, once
 * ([count]: «٥٧ موضعًا في ٥٦ آية»), in `label` at the start, and at the end the chip that opens the advanced search.
 * 16 from the screen's sides, `lineSoft` under the line from side to side. The count is a heading for screen
 * readers; before anything is found there is none, and the chip keeps its place.
 *
 * The line is as tall as the chip's whole 48 target, so the target is not shared with the row under it. Where the
 * two do not fit side by side (large text), the chip goes under the count.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResultsLine(count: String?, advanced: ChipChoice, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    FlowRow(
        modifier = modifier.fillMaxWidth().lineUnder(colors.lineSoft).padding(horizontal = Space.screenGutter),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            count.orEmpty(),
            style = AppTheme.text.label.copy(color = colors.text),
            modifier = Modifier.padding(top = Space.s4, bottom = Space.s8).semantics { if (count != null) heading() },
        )
        Chip(advanced.label, advanced.selected, advanced.onClick, icon = AppIcon.SearchOptions, action = true)
    }
}

/**
 * The line that closes a list of results (the board's Q6): its words in `caption` and `textMuted`, in the middle,
 * 10 above and under («تتابع النتائج بترتيب المصحف»).
 */
@Composable
fun ResultsEnd(text: String, modifier: Modifier = Modifier) {
    BasicText(
        text,
        style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted, textAlign = TextAlign.Center),
        modifier = modifier.fillMaxWidth().padding(horizontal = Space.s20, vertical = Space.s10),
    )
}

/**
 * A slim row that opens a place of the Mushaf (the board's `.srq` in Q6 and Q6b): `book-open` in `text`, the words
 * in `label` («افتح الرحمن ٥٢»), where that is in `meta` («الآية ٥٢ من ٧٨»), and the chevron of a row that opens
 * something. From large text (150%) the [meta] goes under the words, in line with them.
 */
@Composable
fun OpenPlaceRow(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, meta: String? = null) {
    val colors = AppTheme.colors
    SlimRow(
        text = text,
        onClick = onClick,
        modifier = modifier,
        meta = meta,
        leading = { Icon(AppIcon.Quran, contentDescription = null, tint = colors.text, size = Size.iconMedium) },
        end = { Icon(AppIcon.Forward, contentDescription = null, tint = colors.textMuted, size = Size.iconSmall) },
    )
}

/**
 * The slim row «ادرس هذه الكلمة» over the results (the board's `.srq` in Q6): as [OpenPlaceRow], with the icon of a
 * word and, at its end, what the typed word is studied as («رَّحْمَٰن ، الجذر ر ح م»).
 */
@Composable
fun StudyWordLine(text: String, word: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    SlimRow(
        text = text,
        onClick = onClick,
        modifier = modifier,
        meta = word,
        leading = { Icon(AppIcon.Word, contentDescription = null, tint = colors.text, size = Size.iconMedium) },
        end = { Icon(AppIcon.Forward, contentDescription = null, tint = colors.textMuted, size = Size.iconSmall) },
    )
}

/**
 * A recent search (the board's `.srq` in Q6c): the clock and × in `textMuted`, the words in `label`. The row
 * searches for its words again. × takes this one search out of the list: it is drawn 14 wide at the row's end, as
 * on the board, inside its own whole 48 target, and a screen reader hears [removeLabel].
 */
@Composable
fun RecentSearchRow(
    text: String,
    onClick: () -> Unit,
    removeLabel: String,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    SlimRow(
        text = text,
        onClick = onClick,
        modifier = modifier,
        meta = null,
        leading = { Icon(AppIcon.Pending, contentDescription = null, tint = colors.textMuted, size = Size.iconSmall) },
        end = {
            IconButton(
                icon = AppIcon.Close,
                label = removeLabel,
                onClick = onRemove,
                modifier = Modifier.takingRoom(Size.iconMini),
                tint = colors.textMuted,
                size = Size.iconMini,
            )
        },
    )
}

/**
 * The slim row itself (the board's `.srq`): at least 48 tall, 16 from the screen's sides and 10 between its parts,
 * `lineSoft` under it from side to side. It has no fill and no corner: its wash runs from side to side.
 *
 * Its words wrap, and are never cut. The board's row has nothing above and under its words, which are one line
 * there; a row that words make taller than 48 keeps 6 above and under them, so they do not touch its line. One
 * line of words is 48 at every text size, as on the board.
 */
@Composable
private fun SlimRow(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    meta: String?,
    leading: @Composable () -> Unit,
    end: @Composable () -> Unit,
) {
    val colors = AppTheme.colors
    val under = meta != null && LocalDensity.current.fontScale >= TextScales.large
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Measure.row)
            .tappable(RectangleShape, Role.Button, onClick, ringInside = true)
            .lineUnder(colors.lineSoft)
            .padding(horizontal = Space.screenGutter, vertical = Space.s6),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Space.s10),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading()
            BasicText(text, style = AppTheme.text.label.copy(color = colors.text), modifier = Modifier.weight(1f))
            if (meta != null && !under) BasicText(meta, style = AppTheme.text.meta.copy(color = colors.textMuted))
            end()
        }
        if (meta != null && under) {
            BasicText(
                meta,
                style = AppTheme.text.meta.copy(color = colors.textMuted),
                // Under the words, not under the icon: the icon's width and the gap after it.
                modifier = Modifier.padding(start = Size.iconMedium + Space.s10),
            )
        }
    }
}

/**
 * `lineSoft` along the bottom, inside the component's own height, as the board's rows have it (a `border-bottom` in
 * a border box): the content keeps clear of the line.
 */
internal fun Modifier.lineUnder(color: Color): Modifier = this
    .drawBehind {
        val line = Border.hairline.toPx()
        drawRect(color, topLeft = Offset(0f, size.height - line), size = size.copy(height = line))
    }
    .padding(bottom = Border.hairline)

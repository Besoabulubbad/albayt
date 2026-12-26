package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.person.Picture
import app.albayt.core.designsystem.tokens.BoardMeasure
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales

/** Something a press on a part of the head does, with the words that say so. */
@Immutable
class HeadAct(val label: String, val onClick: () -> Unit)

/**
 * The head of an account's page (the board's `.r12`: the person's own in A1 and A1b, another person's in O4 and
 * O4c): the circle at 52, the name the person chose in `title` with the role's tag beside it, and up to three lines
 * under it. It shows what it is given: who may see a full name or an email is the service's to decide, and the
 * screen's to pass on or not.
 *
 * - **[line]**, in `meta`: since when (A1: «في البيت منذ مارس ٢٠٢٦», which holds for anyone, where the board writes
 *   «عضوة منذ …»), or the full name (O4).
 * - **[latin]**, in `meta`: the sign-in email (O4, for an owner), set left to right and kept at the start side; a
 *   long one breaks where it must.
 * - **[number]**, in `caption`: the account's number («رقم الحساب …»). With [copy] it ends in the copy mark and the
 *   line is a button, 48 high to touch, that a screen reader hears as the number and what a press does
 *   ([HeadAct.label], «انسخ»).
 * - **[picture]:** a press on the circle opens the pictures (A1c). The circle then says [HeadAct.label] («صورتك»).
 *   Without it the circle is a drawing, and the name beside it says who.
 * - **[edit]:** the chip at the end («عدّل»). From large text (150%) it goes under the words, at the end, as a
 *   row's button does (design answers, sizes).
 *
 * 16 from the screen's sides and 4 above; 14 below with the chip (A1) and 12 without (O4), as the board draws each.
 */
@Composable
fun AccountHead(
    name: String,
    modifier: Modifier = Modifier,
    pictureNumber: Int? = null,
    role: PersonRole? = null,
    line: String? = null,
    latin: String? = null,
    number: String? = null,
    copy: HeadAct? = null,
    picture: HeadAct? = null,
    edit: HeadAct? = null,
) {
    val under = edit != null && LocalDensity.current.fontScale >= TextScales.large
    Column(
        modifier = modifier.fillMaxWidth().padding(
            start = Space.screenGutter,
            end = Space.screenGutter,
            top = Space.s4,
            bottom = if (edit != null) Space.s14 else Space.s12,
        ),
        horizontalAlignment = Alignment.End,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s12), verticalAlignment = Alignment.CenterVertically) {
            HeadCircle(name, pictureNumber, picture)
            Column(Modifier.weight(1f)) {
                Column(Modifier.semantics(mergeDescendants = true) {}) {
                    NameAndTag(name, role, title = true)
                    if (line != null) MetaLine(line)
                    if (latin != null) LatinLine(latin)
                    if (number != null && copy == null) CaptionLine(number)
                }
                if (number != null && copy != null) NumberToCopy(number, copy)
            }
            if (edit != null && !under) Chip(edit.label, selected = false, onClick = edit.onClick, action = true)
        }
        if (edit != null && under) Chip(edit.label, selected = false, onClick = edit.onClick, action = true)
    }
}

/**
 * Grey blocks in the shape of another person's head (design answers §24; O4), for a person's page that is on its
 * way: a `surface2` circle of 52, a block for the name and two for the lines under it, in the head's own room. They
 * stand still, and a screen reader is given nothing of them.
 */
@Composable
fun AccountHeadBlocks(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = Space.screenGutter, end = Space.screenGutter, top = Space.s4, bottom = Space.s12)
            .clearAndSetSemantics { },
        horizontalArrangement = Arrangement.spacedBy(Space.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(Measure.avatarLarge).background(AppTheme.colors.surface2, CircleShape))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
            LoadingBlock(Modifier.fillMaxWidth(PERSON_NAME_BLOCK))
            LoadingBlock(Modifier.fillMaxWidth(PERSON_LINE_BLOCK))
            LoadingBlock(Modifier.fillMaxWidth(PERSON_NAME_BLOCK))
        }
    }
}

/** The head's circle at 52: a button that opens the pictures when it is given something to do, a drawing otherwise. */
@Composable
private fun HeadCircle(name: String, number: Int?, act: HeadAct?) {
    // The letter is never read out: the name beside the circle says who.
    val circle: @Composable () -> Unit = {
        Box(Modifier.clearAndSetSemantics { }) {
            Circle(firstLetter(name), Picture.of(number), Measure.avatarLarge, letterOf52())
        }
    }
    if (act == null) {
        circle()
    } else {
        TouchTarget(
            modifier = Modifier
                .semantics { contentDescription = act.label }
                .tappable(CircleShape, Role.Button, act.onClick),
            content = circle,
        )
    }
}

/**
 * A person's name with their role's tag after it, 6 apart: in `title` at the head of a page, in `label` in a row.
 * A name too long to leave the tag its room keeps the whole width, and the tag goes under it, at the start: a name
 * is never squeezed by its tag.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NameAndTag(name: String, role: PersonRole?, title: Boolean = false) {
    val style = if (title) AppTheme.text.title else AppTheme.text.label
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Space.s6),
        verticalArrangement = Arrangement.spacedBy(Space.s2),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(name, style = style.copy(color = AppTheme.colors.text))
        if (role != null) RoleTag(role)
    }
}

/** A line under a name, in `meta`. */
@Composable
internal fun MetaLine(text: String) {
    BasicText(text, style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted))
}

@Composable
private fun CaptionLine(text: String) {
    BasicText(text, style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted))
}

/**
 * A line in Latin letters under a name (the board's `.em`: a sign-in email), in `meta`: set left to right whatever
 * the app's direction, and kept at the start side, where the lines around it begin.
 */
@Composable
internal fun LatinLine(text: String) {
    // Left to right, a line's end is its right: the start side of an Arabic page.
    val atStart = if (LocalLayoutDirection.current == LayoutDirection.Rtl) TextAlign.End else TextAlign.Start
    BasicText(
        text = text,
        style = AppTheme.text.meta.copy(
            color = AppTheme.colors.textMuted,
            textDirection = TextDirection.Ltr,
            textAlign = atStart,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * A1's «رقم الحساب …» with the copy mark after it: one button. It is 48 high to touch and takes only its line's
 * height: the rest of its target lies over the line above it and the room under the head.
 */
@Composable
private fun NumberToCopy(number: String, copy: HeadAct) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .padding(top = Space.s2)
            .layout { measurable, constraints ->
                val line = measurable.minIntrinsicHeight(constraints.maxWidth)
                // 48 to touch, or as much of it as there is room to measure in.
                val least = Size.tapTarget.roundToPx().coerceAtMost(constraints.maxHeight)
                val target = measurable.measure(constraints.copy(minHeight = least))
                layout(target.width, line) { target.place(0, (line - target.height) / 2) }
            }
            .tappable(RoundedCornerShape(Radius.small), Role.Button, copy.onClick, does = copy.label),
        horizontalArrangement = Arrangement.spacedBy(Space.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            number,
            style = AppTheme.text.caption.copy(color = colors.textMuted),
            modifier = Modifier.weight(1f, fill = false),
        )
        Icon(AppIcon.Copy, contentDescription = null, tint = colors.textMuted, size = BoardMeasure.copyMark)
    }
}

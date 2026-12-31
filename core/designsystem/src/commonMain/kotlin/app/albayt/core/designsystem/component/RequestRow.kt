package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.person.Picture
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Shares
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales

/**
 * A person who asks to join the stage of a live, with the two answers (design v10 S5 and M5): the circle at 32, the
 * name they chose in `label` over one [line] in `meta` (how long they have waited), and at the row's end [decline] as
 * an outlined chip and [accept] as a filled one.
 *
 * - **From 130% of the text size** the two buttons go under the words, at the row's end (Z8: a row with two buttons
 *   moves them sooner than a row with one).
 * - **A screen reader** hears the person and how long they have waited as one, and then each answer with whose it is.
 * - **[more]:** others wait beside this one, as [line] then says («منذ ٤ دقائق ، وطلبان آخران»). The words are the way
 *   to all of them, with a mark that they open.
 *
 * The reciter's room and the moderator's list are the same rows. They are split by the caller's [Divider], inside a
 * [RowList]. It shows what it is given: who may answer, and when, is the service's to say.
 */
@Composable
fun RequestRow(
    name: String,
    line: String,
    decline: RequestAnswer,
    accept: RequestAnswer,
    modifier: Modifier = Modifier,
    picture: Int? = null,
    more: LiveAct? = null,
) {
    val opens = if (more == null) {
        Modifier.semantics(mergeDescendants = true) {}
    } else {
        Modifier.tappable(RoundedCornerShape(Radius.small), Role.Button, more.onClick)
            .semantics { onClick(more.label, action = null) }
    }
    AnsweredRow(
        person = {
            Box(Modifier.clearAndSetSemantics { }) {
                Circle(firstLetter(name), Picture.of(picture), Measure.avatarSmall, letterOf32())
            }
            Column(Modifier.weight(1f)) {
                NameAndTag(name, role = null)
                MetaLine(line)
            }
            if (more != null) {
                val ink = AppTheme.colors.textMuted
                Icon(AppIcon.Expand, contentDescription = null, tint = ink, size = Size.iconSmall)
            }
        },
        modifier = modifier,
        opens = opens,
    ) {
        Answer(decline, filled = false)
        Answer(accept, filled = true)
    }
}

/**
 * A person on the stage, as whoever runs the live has them (design v10 M5): the circle at 32 that lives with their
 * [voice], the name with their [role]'s tag, one [line] in `meta` (how their microphone is), and at the row's end what
 * one press does about them: [mute] and [takeDown], in outlined chips. The words themselves are [open], the way to all
 * that may be done. Nothing is done about the reciter, nor about oneself: such a row has no chip and is not pressed.
 *
 * In everything else it is [RequestRow], under which it stands.
 */
@Composable
fun StageRow(
    name: String,
    line: String,
    modifier: Modifier = Modifier,
    picture: Int? = null,
    role: PersonRole? = null,
    voice: PersonVoice = PersonVoice.Still,
    mute: RequestAnswer? = null,
    takeDown: RequestAnswer? = null,
    open: LiveAct? = null,
) = AnsweredRow(
    person = {
        Box(Modifier.clearAndSetSemantics { }) {
            PersonCircle(name, picture = picture, size = PersonCircleSize.Small, voice = voice)
        }
        Column(Modifier.weight(1f)) {
            NameAndTag(name, role)
            MetaLine(line)
        }
    },
    modifier = modifier,
    opens = if (open == null) {
        Modifier.semantics(mergeDescendants = true) {}
    } else {
        Modifier.tappable(RoundedCornerShape(Radius.small), Role.Button, open.onClick)
            .semantics { onClick(open.label, action = null) }
    },
) {
    mute?.let { Answer(it, filled = false) }
    takeDown?.let { Answer(it, filled = false) }
}

/** A [person], pressed or only read by [opens]; beside them, or from 130% of the text size under them, [answers]. */
@Composable
private fun AnsweredRow(
    person: @Composable RowScope.() -> Unit,
    modifier: Modifier,
    opens: Modifier,
    answers: @Composable () -> Unit,
) {
    val under = LocalDensity.current.fontScale >= TextScales.mid
    val chips = @Composable { Row(horizontalArrangement = Arrangement.spacedBy(Space.s6)) { answers() } }
    Column(
        modifier
            .fillMaxWidth()
            .heightIn(min = Measure.row)
            .padding(horizontal = Space.rowPaddingH, vertical = Space.rowPaddingV),
        horizontalAlignment = Alignment.End,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Space.s10),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1f).heightIn(min = Size.tapTarget).then(opens),
                horizontalArrangement = Arrangement.spacedBy(Space.s10),
                verticalAlignment = Alignment.CenterVertically,
                content = person,
            )
            if (!under) chips()
        }
        if (under) chips()
    }
}

@Composable
private fun Answer(answer: RequestAnswer, filled: Boolean) {
    val press = answer.onClick
    if (press != null) {
        Chip(
            answer.label,
            selected = filled,
            onClick = press,
            Measure.chip,
            icon = answer.icon,
            action = true,
            said = answer.said,
        )
    } else {
        // Its look and nothing of its press: the whole of it is one thing that says that it is off.
        Box(
            Modifier.alpha(Shares.faded).clearAndSetSemantics {
                contentDescription = answer.said
                role = Role.Button
                disabled()
            },
        ) { Chip(answer.label, selected = filled, onClick = {}, icon = answer.icon, action = true) }
    }
}

package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.person.Picture
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Shares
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
) {
    val under = LocalDensity.current.fontScale >= TextScales.mid
    val answers = @Composable {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s6)) {
            Answer(decline, filled = false)
            Answer(accept, filled = true)
        }
    }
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
                Modifier.weight(1f).semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(Space.s10),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.clearAndSetSemantics { }) {
                    Circle(firstLetter(name), Picture.of(picture), Measure.avatarSmall, letterOf32())
                }
                Column(Modifier.weight(1f)) {
                    NameAndTag(name, role = null)
                    MetaLine(line)
                }
            }
            if (!under) answers()
        }
        if (under) answers()
    }
}

@Composable
private fun Answer(answer: RequestAnswer, filled: Boolean) {
    val press = answer.onClick
    if (press != null) {
        Chip(answer.label, selected = filled, onClick = press, Measure.chip, action = true, said = answer.said)
    } else {
        // Its look and nothing of its press: the whole of it is one thing that says that it is off.
        Box(
            Modifier.alpha(Shares.faded).clearAndSetSemantics {
                contentDescription = answer.said
                role = Role.Button
                disabled()
            },
        ) { Chip(answer.label, selected = filled, onClick = {}, action = true) }
    }
}

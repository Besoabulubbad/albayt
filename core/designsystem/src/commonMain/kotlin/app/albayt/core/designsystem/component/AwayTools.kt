package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space

/**
 * What a moderator has over the foot of a live while its reciter is away (design v10 M8): a switch for everyone, [title]
 * with [toggle], as a row of one; and beside it what [end]s the live, a chip in the danger's colour. Where the two have
 * no room beside each other, [end] goes under the switch, at the end.
 *
 * [longest] is the longest that [title] comes to say: by it the room is judged, so that turning the switch never moves
 * it from under the finger.
 */
@Composable
fun AwayTools(
    title: String,
    longest: String,
    toggle: RowTrailing.Toggle,
    end: ToolAct,
    modifier: Modifier = Modifier,
) = FirstThatFits(
    forms = 2,
    modifier.fillMaxWidth().padding(horizontal = Space.screenGutter),
) { nth, atItsWidest ->
    val switch = @Composable { room: Modifier ->
        RowList(room, inSheet = true) { ListRow(if (atItsWidest) longest else title, trailing = toggle) }
    }
    val ends = @Composable { ToolChip(end, icon = AppIcon.Stop, tight = false, danger = true) }
    if (nth == 0) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s8), verticalAlignment = Alignment.CenterVertically) {
            switch(Modifier.weight(1f))
            ends()
        }
    } else {
        Column(horizontalAlignment = Alignment.End) {
            switch(Modifier)
            ends()
        }
    }
}

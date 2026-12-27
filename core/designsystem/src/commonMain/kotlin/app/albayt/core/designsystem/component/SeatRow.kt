package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import app.albayt.core.designsystem.tokens.Shares
import app.albayt.core.designsystem.tokens.Space

/**
 * The bottom row of a live for a person on its stage (L4c), in the place of the hand's ([LiveBottomRow]) and as tall:
 * their own [microphone] at the start, as the reciter has his (one quiet line that fills with the voice and is pressed;
 * the owner, 27 December 2026), and at the end [leave], an outlined chip («غادر المنصة»).
 *
 * The board draws the microphone as a yellow round button beside the chat's field and the chip in the stage's strip.
 * Here the two stand together, as the answers have them ("a small text button «غادر المنصة» beside the microphone"):
 * the strip's first place goes to whoever speaks, and the way down does not move with it.
 *
 * Where the two do not fit beside each other (large text on a narrow phone) the chip goes under the line, at the start.
 * Off ([enabled] is false), it stands faded and says so: they are on their way down, or the phone is cut off.
 */
@Composable
fun SeatRow(microphone: OwnMicrophone, leave: LiveAct, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val frame = modifier.fillMaxWidth().liveBottomRow()
    val line = @Composable {
        MicrophoneLine(
            look = microphone.look,
            level = microphone.level,
            label = microphone.label,
            words = microphone.said,
            onClick = microphone.onPress,
            room = microphone.room,
            still = LocalReducedMotion.current,
        )
    }
    val down = @Composable {
        if (enabled) {
            Chip(leave.label, selected = false, onClick = leave.onClick, action = true)
        } else {
            Box(
                Modifier.alpha(Shares.faded).clearAndSetSemantics {
                    contentDescription = leave.label
                    role = Role.Button
                    disabled()
                },
            ) { Chip(leave.label, selected = false, onClick = {}, action = true) }
        }
    }
    Layout(listOf(line, down), frame) { (lines, downs), limits ->
        val loose = limits.copy(minWidth = 0, minHeight = 0)
        val chip = downs.single().measure(loose)
        val gap = Space.s8.roundToPx()
        val beside = lines.single().maxIntrinsicWidth(limits.maxHeight) + gap + chip.width <= limits.maxWidth
        val said = lines.single().measure(loose)
        val height = if (beside) maxOf(said.height, chip.height) else said.height + chip.height
        layout(limits.maxWidth, height) {
            if (beside) {
                said.placeRelative(0, (height - said.height) / 2)
                chip.placeRelative(limits.maxWidth - chip.width, (height - chip.height) / 2)
            } else {
                said.placeRelative(0, 0)
                chip.placeRelative(0, said.height)
            }
        }
    }
}

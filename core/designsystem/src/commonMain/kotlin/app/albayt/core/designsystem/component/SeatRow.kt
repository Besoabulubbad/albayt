package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import app.albayt.core.designsystem.tokens.Shares
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales

/**
 * The bottom row of a live for a person on its stage (L4c), in the place of the hand's ([LiveBottomRow]) and as tall:
 * their own [microphone] at the start, as the reciter has his (one quiet line that fills with the voice and is pressed;
 * the owner, 27 December 2026), and at the end [leave], an outlined chip («غادر المنصة»).
 *
 * The board draws the microphone as a yellow round button beside the chat's field and the chip in the stage's strip.
 * Here the two stand together, as the answers have them ("a small text button «غادر المنصة» beside the microphone"):
 * the strip's first place goes to whoever speaks, and the way down does not move with it.
 *
 * From large text (150%) the chip goes under the line, at the start. Off ([enabled] is false), it stands faded and
 * says so: they are on their way down, or the phone is cut off.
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
    if (LocalDensity.current.fontScale >= TextScales.large) {
        Column(frame, verticalArrangement = Arrangement.spacedBy(Space.s2)) {
            line()
            down()
        }
    } else {
        Row(
            frame,
            horizontalArrangement = Arrangement.spacedBy(Space.s8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) { line() }
            down()
        }
    }
}

package app.albayt.core.designsystem.component

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Shares
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space

/**
 * The row of whoever runs a live, under its wheel (the board's `.mbar`; M1), in chips that go to a second line where
 * they do not fit in one: at its end [back] and [on].
 *
 * The board has two more before them, each with what it opens: how the place is followed (M3), and the messages that
 * were reported (M7).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolRow(back: ToolStep, on: ToolStep, modifier: Modifier = Modifier) = FlowRow(
    modifier.fillMaxWidth().padding(horizontal = Space.screenGutter),
    horizontalArrangement = Arrangement.spacedBy(Space.s4, Alignment.End),
) {
    StepChip(back, before = true)
    StepChip(on, before = false)
}

/**
 * The two of a [ToolRow] by themselves, for a line that holds more than them: each a chip, or without [inWords] its
 * arrow alone in a circle as tall as the chip. A screen reader hears the same of both.
 */
@Composable
fun ToolSteps(back: ToolStep, on: ToolStep, inWords: Boolean, modifier: Modifier = Modifier) = Row(
    modifier,
    // The arrows are in circles smaller than what is pressed: the room between them is there already.
    horizontalArrangement = if (inWords) Arrangement.spacedBy(Space.s4) else Arrangement.Start,
    verticalAlignment = Alignment.CenterVertically,
) {
    if (inWords) {
        StepChip(back, before = true)
        StepChip(on, before = false)
    } else {
        StepMark(back, AppIcon.Collapse)
        StepMark(on, AppIcon.Expand)
    }
}

@Composable
private fun StepChip(step: ToolStep, before: Boolean) = MaybeOff(step) { press ->
    Chip(
        step.label,
        selected = false,
        onClick = press,
        Measure.chip,
        icon = AppIcon.Collapse.takeIf { before },
        trailing = AppIcon.Expand.takeIf { !before },
        action = true,
        said = step.said,
    )
}

@Composable
private fun StepMark(step: ToolStep, icon: AppIcon) = MaybeOff(step) { press ->
    val colors = AppTheme.colors
    TouchTarget(
        Modifier.semantics { contentDescription = step.said }
            .tappable(CircleShape, Role.Button, press, ink = colors.text),
    ) {
        Box(
            Modifier.size(Measure.chip).border(Border.hairline, colors.line, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, contentDescription = null, tint = colors.text, size = Size.iconMini) }
    }
}

/** A step's [look], pressed; or off: the same look, faded, and one thing that says that it is off. */
@Composable
private fun MaybeOff(step: ToolStep, look: @Composable (press: () -> Unit) -> Unit) {
    val press = step.onPress ?: return Box(
        Modifier.alpha(Shares.faded).clearAndSetSemantics {
            contentDescription = step.said
            role = Role.Button
            disabled()
        },
    ) { look {} }
    look(press)
}

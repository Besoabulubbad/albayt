package app.albayt.core.designsystem.component

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
 * The row of whoever runs a live, under its wheel (the board's `.mbar`; M1), in chips: at its start [goTo], the way to
 * an ayah by its name, and at its end the flag with how many [reports] wait, only while there are any, and then [back]
 * and [on].
 *
 * Where the four have no room beside each other, the two steps go under the other two. That is measured with the flag
 * in it whether it is there or not, so that its coming moves nothing under a finger.
 */
@Composable
fun ToolRow(
    goTo: ToolAct,
    back: ToolAct,
    on: ToolAct,
    modifier: Modifier = Modifier,
    reports: ToolAct? = null,
) = FirstThatFits(forms = 2, modifier.fillMaxWidth().padding(horizontal = Space.s10)) { nth, atItsWidest ->
    val flag = @Composable { if (atItsWidest) ToolFlagAtItsWidest() else reports?.let { ToolFlag(it) } }
    if (nth == 0) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s4)) {
            ToolChip(goTo)
            Spacer(Modifier.weight(1f))
            flag()
            StepChip(back, before = true)
            StepChip(on, before = false)
        }
    } else {
        Column {
            ChipLine {
                ToolChip(goTo)
                Spacer(Modifier.weight(1f))
                flag()
            }
            ChipLine {
                StepChip(back, before = true)
                StepChip(on, before = false)
            }
        }
    }
}

/** The flag of a [ToolRow] by itself, at the end of a row of its own: in a break no other of its tools is there. */
@Composable
fun ReportsRow(reports: ToolAct, modifier: Modifier = Modifier) = Row(
    modifier.fillMaxWidth().padding(horizontal = Space.s10),
    horizontalArrangement = Arrangement.End,
) { ToolFlag(reports) }

/**
 * The [goTo] of a [ToolRow] by itself, for a line that holds more than it: a chip, or without [inWords] a glass alone
 * in a circle as tall as the chip. A screen reader hears the same of both.
 */
@Composable
fun ToolGoTo(goTo: ToolAct, inWords: Boolean) = if (inWords) ToolChip(goTo) else ToolMark(goTo, AppIcon.Search)

/** The flag of a [ToolRow] by itself, for a line that holds more than it. */
@Composable
fun ToolFlag(reports: ToolAct) = ToolChip(reports, icon = AppIcon.Report)

/** The room the flag takes at its widest, for the measure of a line in which it comes and goes. It is never shown. */
@Composable
fun ToolFlagAtItsWidest() = ToolFlag(ToolAct(TWO_DIGITS, TWO_DIGITS, onPress = {}))

/**
 * The two steps of a [ToolRow] by themselves, for a line that holds more than them: each a chip, or without [inWords]
 * its arrow alone in a circle as tall as the chip. A screen reader hears the same of both.
 */
@Composable
fun ToolSteps(back: ToolAct, on: ToolAct, inWords: Boolean, modifier: Modifier = Modifier) = Row(
    modifier,
    // The arrows are in circles smaller than what is pressed: the room between them is there already.
    horizontalArrangement = if (inWords) Arrangement.spacedBy(Space.s4) else Arrangement.Start,
    verticalAlignment = Alignment.CenterVertically,
) {
    if (inWords) {
        StepChip(back, before = true)
        StepChip(on, before = false)
    } else {
        ToolMark(back, AppIcon.Collapse)
        ToolMark(on, AppIcon.Expand)
    }
}

/** Chips from the row's end, on to another line where one line does not hold them. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipLine(chips: @Composable FlowRowScope.() -> Unit) = FlowRow(
    Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(Space.s4, Alignment.End),
    content = chips,
)

@Composable
private fun StepChip(step: ToolAct, before: Boolean) = ToolChip(
    step,
    icon = AppIcon.Collapse.takeIf { before },
    trailing = AppIcon.Expand.takeIf { !before },
)

/** An act as its chip: [tight] where several stand in one line, and in the danger's colour where it is a [danger]. */
@Composable
internal fun ToolChip(
    act: ToolAct,
    icon: AppIcon? = null,
    trailing: AppIcon? = null,
    tight: Boolean = true,
    danger: Boolean = act.danger,
) = MaybeOff(act) { press ->
    Chip(
        act.label,
        selected = false,
        onClick = press,
        Measure.chip,
        icon = icon,
        trailing = trailing,
        action = true,
        said = act.said,
        tight = tight,
        danger = danger,
    )
}

@Composable
private fun ToolMark(act: ToolAct, icon: AppIcon) = MaybeOff(act) { press ->
    val colors = AppTheme.colors
    TouchTarget(
        Modifier.semantics { contentDescription = act.said }
            .tappable(CircleShape, Role.Button, press, ink = colors.text),
    ) {
        Box(
            Modifier.size(Measure.chip).border(Border.hairline, colors.line, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, contentDescription = null, tint = colors.text, size = Size.iconMini) }
    }
}

/** An act's [look], pressed; or off: the same look, faded, and one thing that says that it is off. */
@Composable
private fun MaybeOff(act: ToolAct, look: @Composable (press: () -> Unit) -> Unit) {
    val press = act.onPress ?: return Box(
        Modifier.alpha(Shares.faded).clearAndSetSemantics {
            contentDescription = act.said
            role = Role.Button
            disabled()
        },
    ) { look {} }
    look(press)
}

/** The flag's room is kept for as many reports as this. */
private const val TWO_DIGITS = "٩٩"

package app.albayt.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Durations
import app.albayt.core.designsystem.tokens.Easings
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius

/**
 * A switch (the board's `.sw`): 44 × 26. Off: a `lineSoft` track and a `bg` thumb with a `line` outline. On: an
 * `accent` track, and the thumb's outline turns `accent`. [label] is what it turns on, spoken with its state
 * ([onLabel] / [offLabel], from the caller's strings).
 */
@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    onLabel: String,
    offLabel: String,
    modifier: Modifier = Modifier,
) {
    TouchTarget(
        modifier
            .semantics {
                contentDescription = label
                stateDescription = if (checked) onLabel else offLabel
            }
            .tappable(RoundedCornerShape(Radius.pill), Role.Switch, { onCheckedChange(!checked) }),
    ) {
        SwitchTrack(checked)
    }
}

/** The drawing of a [Switch], for a row that is itself the switch. */
@Composable
internal fun SwitchTrack(checked: Boolean) {
    val colors = AppTheme.colors
    val motion = tween<Color>(Durations.fast, easing = Easings.standard)
    val track by animateColorAsState(if (checked) colors.accent else colors.lineSoft, motion)
    val outline by animateColorAsState(if (checked) colors.accent else colors.line, motion)
    val inset = (Measure.switchHeight - Measure.switchThumb) / 2
    val offset by animateDpAsState(
        if (checked) Measure.switchWidth - Measure.switchThumb - inset - inset else 0.dp,
        tween(Durations.fast, easing = Easings.standard),
    )
    Box(
        modifier = Modifier
            .size(Measure.switchWidth, Measure.switchHeight)
            .background(track, RoundedCornerShape(Radius.pill))
            .padding(inset),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .padding(start = offset)
                .size(Measure.switchThumb)
                .background(colors.bg, CircleShape)
                .border(Border.hairline, outline, CircleShape),
        )
    }
}

package app.qurancommunity.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import app.qurancommunity.core.designsystem.AppTheme
import app.qurancommunity.core.designsystem.tokens.Durations
import app.qurancommunity.core.designsystem.tokens.Easings
import app.qurancommunity.core.designsystem.tokens.Radius
import app.qurancommunity.core.designsystem.tokens.Size
import app.qurancommunity.core.designsystem.tokens.Space

/**
 * A switch (design v8 §6): `switchW × switchH`; off `lineStrong`, on `accent`; the knob is `surface`. [label] is what
 * it turns on, spoken with its state ([onLabel] / [offLabel], from the caller's strings).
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
    val track by animateColorAsState(
        if (checked) colors.accent else colors.lineStrong,
        tween(Durations.fast, easing = Easings.standard),
    )
    val knobSize = Size.switchH - Space.s4 - Space.s4
    val offset by animateDpAsState(
        if (checked) Size.switchW - knobSize - Space.s4 - Space.s4 else Space.s0,
        tween(Durations.fast, easing = Easings.standard),
    )
    Box(
        modifier = Modifier
            .size(Size.switchW, Size.switchH)
            .background(track, RoundedCornerShape(Radius.pill))
            .padding(Space.s4),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.padding(start = offset).size(knobSize).background(colors.surface, CircleShape))
    }
}

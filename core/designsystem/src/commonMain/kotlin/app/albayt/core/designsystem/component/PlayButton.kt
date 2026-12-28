package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Size

/** What the round play button says aloud, from the caller's strings. [loading] is its state while no sound comes. */
internal data class PlayLabels(val play: String, val pause: String, val loading: String)

/** How the round play button is drawn: the circle's [fill] and its icon's [ink]. */
internal data class PlayColors(val fill: Color, val ink: Color)

/**
 * The round button that plays or pauses, in the player bar and in the dock (the board's `.pc.on` and `.mp`): a disc
 * of [diameter] (40 in the player bar, 36 in the dock) inside a touch target of 48. Its icon is what a press does,
 * so it is the pause while the wish is to play; or [ends], the square of a sound that is stopped and has no pause.
 *
 * While the sound is being fetched ([loading]) a ring turns around the circle, a gap away from it, and a screen
 * reader hears [PlayLabels.loading] as the button's state (owner, 2026-12-23; the board does not draw this state
 * yet, design request 4 of round 4). With [still] (reduced motion) the ring does not turn.
 */
@Composable
internal fun PlayButton(
    playing: Boolean,
    loading: Boolean,
    labels: PlayLabels,
    colors: PlayColors,
    onClick: () -> Unit,
    still: Boolean = false,
    diameter: Dp = Measure.dockButton,
    ends: AppIcon = AppIcon.Pause,
) {
    val pause = playing || loading
    TouchTarget(
        Modifier
            .semantics { if (loading) stateDescription = labels.loading }
            .tappable(CircleShape, Role.Button, onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (loading) {
                // The ring's own line, and the same again as the gap between it and the circle.
                TurningRing(still = still, diameter = diameter + Border.ring * RING_PARTS, line = Border.ring)
            }
            Box(Modifier.size(diameter).background(colors.fill, CircleShape), Alignment.Center) {
                Icon(
                    if (pause) ends else AppIcon.Play,
                    if (pause) labels.pause else labels.play,
                    colors.ink,
                    Size.iconMedium,
                )
            }
        }
    }
}

/** A gap and a line on each side of the circle. */
private const val RING_PARTS = 4

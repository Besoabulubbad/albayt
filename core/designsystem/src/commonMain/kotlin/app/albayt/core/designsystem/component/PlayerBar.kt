package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.BoardMeasure
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Elevations
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space

/** The player's repeat cycle: off → the ayah → the surah. */
enum class RepeatMode { Off, Ayah, Surah }

/**
 * What the player bar says aloud, from the caller's strings. [loading] is the play button's state while no sound
 * comes; [stop] is the × that stops the recitation and closes the bar.
 */
data class PlayerBarLabels(
    val play: String,
    val pause: String,
    val loading: String,
    val previous: String,
    val next: String,
    val repeat: String,
    val repeatOff: String,
    val repeatAyah: String,
    val repeatSurah: String,
    val speed: String,
    val stop: String,
)

/**
 * What the player bar shows. [title] is what is playing («البقرة ١٥٢») and [reciter] who recites it; [speed] is the
 * formatted speed («١×»). [loading] while the sound is being fetched: from the tap until the first sound.
 */
data class PlayerBarState(
    val title: String,
    val reciter: String,
    val playing: Boolean,
    val repeat: RepeatMode,
    val speed: String,
    val loading: Boolean = false,
)

/** What the player bar's six controls do. */
data class PlayerBarActions(
    val onPlayPause: () -> Unit,
    val onPrevious: () -> Unit,
    val onNext: () -> Unit,
    val onRepeat: () -> Unit,
    val onSpeed: () -> Unit,
    val onStop: () -> Unit,
)

/**
 * The player bar (the board's Q4 and `.plb`): on `bg` with a `line` outline, radius `bar`, and the second shadow
 * since it floats. A caption says what is playing, the title in `label` and the reciter in `caption`. Under it are
 * six controls, each a whole 48 target, spread over the bar's width: repeat, previous, play or pause (a disc of
 * `accent`, the one thing happening now), next, the speed, and × to stop and close. Media icons never mirror.
 *
 * From `playerOneRowFrom` of width (a tablet, a phone on its side) the caption sits beside the controls on one row
 * (Z2). On the narrowest phone the six targets fit exactly, which is why the caption has its own line (Z10).
 *
 * - Repeat is `textMuted` when off and `text` when on; the ayah and the surah differ by their icon, and the state
 *   is spoken, so it never rests on colour.
 * - The speed's text follows the text size only as far as its target holds it, so the six targets always fit.
 * - While the sound is being fetched a ring turns around the play button ([PlayButton]); with [reducedMotion] it is
 *   still.
 * - A tap on the bar between its controls is the bar's: it does not reach the page under it, where a tap on the
 *   paper hides or shows the reader's top bar ([BarGround]).
 */
@Composable
fun PlayerBar(
    state: PlayerBarState,
    actions: PlayerBarActions,
    labels: PlayerBarLabels,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.bar)
    val controls: @Composable RowScope.() -> Unit = { Controls(state, actions, labels, reducedMotion) }
    BoxWithConstraints(
        modifier
            .padding(start = Space.s10, end = Space.s10, bottom = Space.s2)
            .fillMaxWidth()
            .elevated(Elevations.level2, shape)
            .background(colors.bg, shape)
            .border(Border.hairline, colors.line, shape)
            .takingTaps(),
    ) {
        if (maxWidth >= Size.playerOneRowFrom) {
            Row(
                Modifier.padding(horizontal = Space.s6, vertical = Space.s4),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f).padding(horizontal = Space.s12)) {
                    Title(state.title)
                    Reciter(state.reciter)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Space.s2), content = controls)
            }
        } else {
            Column(Modifier.padding(start = Space.s4, end = Space.s4, top = Space.s6, bottom = Space.s2)) {
                Row(
                    Modifier.padding(horizontal = Space.s12).heightIn(min = BoardMeasure.playerCaption),
                    horizontalArrangement = Arrangement.spacedBy(Space.s8),
                ) {
                    Title(state.title, Modifier.alignByBaseline().weight(1f, fill = false))
                    Reciter(state.reciter, Modifier.alignByBaseline())
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, content = controls)
            }
        }
    }
}

@Composable
private fun Title(title: String, modifier: Modifier = Modifier) {
    BasicText(
        title,
        style = AppTheme.text.label.copy(color = AppTheme.colors.text),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
private fun Reciter(reciter: String, modifier: Modifier = Modifier) {
    BasicText(
        reciter,
        style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/** The six controls, in the board's order. */
@Composable
private fun Controls(
    state: PlayerBarState,
    actions: PlayerBarActions,
    labels: PlayerBarLabels,
    reducedMotion: Boolean,
) {
    val colors = AppTheme.colors
    val (repeatIcon, repeatTint, repeatState) = when (state.repeat) {
        RepeatMode.Off -> Triple(AppIcon.Repeat, colors.textMuted, labels.repeatOff)
        RepeatMode.Ayah -> Triple(AppIcon.RepeatOne, colors.text, labels.repeatAyah)
        RepeatMode.Surah -> Triple(AppIcon.Repeat, colors.text, labels.repeatSurah)
    }
    IconButton(
        repeatIcon,
        labels.repeat,
        actions.onRepeat,
        tint = repeatTint,
        modifier = Modifier.semantics { stateDescription = repeatState },
    )
    IconButton(AppIcon.Previous, labels.previous, actions.onPrevious)
    PlayButton(
        playing = state.playing,
        loading = state.loading,
        labels = PlayLabels(labels.play, labels.pause, labels.loading),
        colors = PlayColors(colors.accent, colors.onAccent),
        onClick = actions.onPlayPause,
        still = reducedMotion,
        diameter = Measure.playDisc,
    )
    IconButton(AppIcon.Next, labels.next, actions.onNext)
    Speed(state.speed, labels.speed, actions.onSpeed)
    IconButton(AppIcon.Close, labels.stop, actions.onStop)
}

/**
 * The speed («١×», «١٫٢٥×») as a control of its own. Its text follows the text size only as far as the 48 target
 * holds it with a little room at each side: past that it is drawn as large as fits, so six targets fit the
 * narrowest phone at every text size.
 */
@Composable
private fun Speed(speed: String, label: String, onClick: () -> Unit) {
    val style = AppTheme.text.label
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val fitted = remember(speed, style, density) {
        val width = measurer.measure(speed, style, maxLines = 1).size.width
        val room = with(density) { (Size.tapTarget - Space.s4 * 2).toPx() }
        if (width <= room) style else style.copy(fontSize = style.fontSize * (room / width))
    }
    TouchTarget(Modifier.tappable(RoundedCornerShape(Radius.pill), Role.Button, onClick)) {
        BasicText(
            speed,
            style = fitted.copy(color = AppTheme.colors.text),
            maxLines = 1,
            modifier = Modifier.semantics { stateDescription = label },
        )
    }
}

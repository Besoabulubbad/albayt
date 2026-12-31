package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Elevations
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Space

/**
 * The dock's own frame (the board's `.mp`), the same for whichever sound it holds: 10 from the page's sides, 8 above
 * and 10 below, at least 56 high, on `bg` with a `line` outline, radius 16, with the second shadow since it floats.
 */
@Composable
internal fun DockFrame(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.option)
    Row(
        modifier = modifier
            .padding(start = Space.s10, end = Space.s10, top = Space.s8, bottom = Space.s10)
            .fillMaxWidth()
            .heightIn(min = Measure.dock)
            .elevated(Elevations.level2, shape)
            .background(colors.bg, shape)
            .border(Border.hairline, colors.line, shape)
            .padding(horizontal = Space.s4),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/**
 * What the radio's dock says aloud, from the caller's strings: [stop] is what its one button does («أوقف الإذاعة»),
 * and [loading] is that button's state while no sound comes.
 */
data class OnAirDockLabels(val stop: String, val loading: String)

/**
 * The dock while the radio plays (design answers, "One dock, one sound": "the station, the surah on air, «على
 * الهواء», and stop"; the board draws no frame for it): the same slot and the same frame as the recitation's [Dock],
 * for a sound that has no pause and no place of its own.
 *
 * - **The words** are at its start: [title], the station, in `label`, over [line] in `meta` («على الهواء ، الآن:
 *   سورة الكهف»), each on one line and cut with «…». While it is [onAir] the on-air dot stands before the line, as
 *   on the radio's own page (R1) and in the board's dock of a live (W2e). A tap on the words opens the radio.
 * - **Stop is at its end,** where the recitation's dock has close: what ends the sound and takes the dock away is
 *   at the dock's end in both. It is the round button of the dock (`text` with a `bg` glyph, 36 inside a target of
 *   48) with the two bars, the glyph the board draws wherever the radio plays, or with [stopIcon], the square that it
 *   draws for a live (W2e). It is the dock's only control: neither has a pause. A screen reader hears
 *   [OnAirDockLabels.stop].
 * - **While the sound is fetched** ([loading]) a ring turns around the button, and a screen reader hears
 *   [OnAirDockLabels.loading] as its state; the caller's [line] says so in words, and no dot is drawn.
 *
 * With [reducedMotion] the dot does not pulse and the ring does not turn.
 */
@Composable
fun OnAirDock(
    title: String,
    line: String,
    labels: OnAirDockLabels,
    onOpen: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
    onAir: Boolean = true,
    loading: Boolean = false,
    reducedMotion: Boolean = false,
    stopIcon: AppIcon = AppIcon.Pause,
) {
    val colors = AppTheme.colors
    DockFrame(modifier) {
        BarWords(
            words = listOf(AppTheme.text.label, AppTheme.text.meta),
            modifier = Modifier
                .weight(1f)
                .tappable(RoundedCornerShape(Radius.inner), Role.Button, onOpen)
                // The words begin 16 from the dock's edge, where the round button of the other dock begins.
                .padding(start = Space.s12, end = Space.s6),
            above = Space.s8,
            below = Space.s8,
        ) {
            Column {
                BasicText(
                    title,
                    style = AppTheme.text.label.copy(color = colors.text),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Space.s6),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onAir && !loading) OnAirDot(still = reducedMotion)
                    BasicText(
                        line,
                        style = AppTheme.text.meta.copy(color = colors.textMuted),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        // The two bars, always: the button stops, also while the sound is on its way.
        PlayButton(
            playing = true,
            loading = loading,
            labels = PlayLabels(play = labels.stop, pause = labels.stop, loading = labels.loading),
            colors = PlayColors(colors.text, colors.bg),
            onClick = onStop,
            still = reducedMotion,
            ends = stopIcon,
        )
    }
}

package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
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
 * comes; [close] is the small × in the bar's corner, which stops the recitation and closes the bar; [reciter] is what
 * a press on the caption does («غيّر القارئ»).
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
    val close: String,
    val reciter: String,
)

/**
 * What the player bar shows. [title] is what is playing («البقرة ١٥٢») and [reciter] who recites it; [speed] is the
 * formatted speed («١×»). [loading] while the sound is being fetched: from the tap until the first sound.
 *
 * [problem] is why the sound failed, as a sentence. It stands in the reciter's place, under the title, for as long
 * as the bar stays (the design's answers of 30 December 2026, "A failure in the dock and in the player bar").
 */
data class PlayerBarState(
    val title: String,
    val reciter: String,
    val playing: Boolean,
    val repeat: RepeatMode,
    val speed: String,
    val loading: Boolean = false,
    val problem: String? = null,
)

/**
 * What the player bar's five controls do, its close, which stops the recitation and closes the bar, and its caption,
 * where the reciter is chosen ([onReciter]).
 */
data class PlayerBarActions(
    val onPlayPause: () -> Unit,
    val onPrevious: () -> Unit,
    val onNext: () -> Unit,
    val onRepeat: () -> Unit,
    val onSpeed: () -> Unit,
    val onClose: () -> Unit,
    val onReciter: () -> Unit,
)

/**
 * The player bar (the board's `.plb`, as ADR 0051 changed Q4): on `bg` with a `line` outline, radius `bar`, and the
 * second shadow since it floats. A caption says what is playing, the title in `label` and the reciter in `caption`.
 * Under it are five controls, each a whole 48 target, spread over the bar's width with play in the middle: repeat,
 * previous, play or pause (a disc of `accent`, the one thing happening now), next, the speed. Media icons never
 * mirror.
 *
 * Close is not one of them: it stops the recitation and closes the bar, so it sits apart, at the end of the
 * caption's line, in the bar's corner ([ClosePlayer]). Its drawing is small; its target is a whole 48 that shares
 * its room with no other, which is why the caption's line is 48 tall. The caption ends before it: a long title
 * closes in an ellipsis and never runs under it, and a screen reader still hears the title whole.
 *
 * The caption is a button too, as tall as that line: it names the reciter with a small arrow down after the name, and
 * a press opens the choice of another (the owner, 2 January 2027: "an easy way to change it in Quran when trying to
 * play"). While a sound that failed says why there, the caption is words alone.
 *
 * From `playerOneRowFrom` of width (a tablet, a phone on its side) the caption sits beside the controls on one row
 * (Z2), and close is the last thing on that row.
 *
 * - Repeat is `textMuted` when off and `text` when on; the ayah and the surah differ by their icon, and the state
 *   is spoken, so it never rests on colour.
 * - The speed's text follows the text size only as far as its target holds it, so the five targets keep their room.
 * - While the sound is being fetched a ring turns around the play button ([PlayButton]); with [reducedMotion] it is
 *   still.
 * - A tap on the bar between its controls is the bar's: it does not reach the page under it, where a tap on the
 *   paper hides or shows the reader's top bar ([BarGround]).
 * - A sound that failed says why under the title, in the reciter's place ([PlayerBarState.problem]): the sentence
 *   whole, on as many lines as it needs, said by itself to a screen reader when it comes. Play then tries again.
 *   Around a page fitted to its height the caption keeps the room close's target gives it ([BarWords]).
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
                if (state.problem != null) {
                    Column(Modifier.weight(1f).padding(horizontal = Space.s12)) {
                        Title(state.title)
                        Problem(state.problem)
                    }
                } else {
                    Box(
                        Modifier.weight(1f).choosesReciter(actions, labels).padding(horizontal = Space.s12),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Column {
                            Title(state.title)
                            Reciter(state.reciter)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Space.s2)) {
                    controls()
                    ClosePlayer(labels.close, actions.onClose)
                }
            }
        } else {
            Column(Modifier.padding(start = Space.s4, end = Space.s4, bottom = Space.s2)) {
                // The caption's line is as tall as close's target, and the caption has what close leaves of it.
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (state.problem != null) {
                        Failed(
                            state.title,
                            state.problem,
                            Modifier.weight(1f).padding(start = Space.s12, end = Space.s8),
                        )
                    } else {
                        Box(
                            Modifier
                                .weight(1f)
                                .choosesReciter(actions, labels)
                                .padding(start = Space.s12, end = Space.s8),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            TitleAndReciter(state)
                        }
                    }
                    ClosePlayer(labels.close, actions.onClose)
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

/**
 * The title and the reciter on one line. What is heard comes before who is heard: where the two do not fit, a long name
 * ends in an ellipsis before the title loses more than what is over its own share ([TITLE_SHARE]) of the line.
 */
@Composable
private fun TitleAndReciter(state: PlayerBarState) {
    Layout(
        content = {
            Title(state.title)
            Reciter(state.reciter)
        },
    ) { (title, reciter), constraints ->
        val line = constraints.maxWidth - Space.s8.roundToPx()
        val name = reciter.maxIntrinsicWidth(constraints.maxHeight)
        val own = maxOf(line - name, (line * TITLE_SHARE).toInt())
        val first = title.measure(Constraints(maxWidth = own.coerceAtLeast(0)))
        val second = reciter.measure(Constraints(maxWidth = (line - first.width).coerceAtLeast(0)))
        val base = maxOf(first[FirstBaseline], second[FirstBaseline])
        val under = maxOf(first.height - first[FirstBaseline], second.height - second[FirstBaseline])
        layout(first.width + Space.s8.roundToPx() + second.width, base + under) {
            first.placeRelative(0, base - first[FirstBaseline])
            second.placeRelative(first.width + Space.s8.roundToPx(), base - second[FirstBaseline])
        }
    }
}

/** The part of the caption's line that is the title's, however long the reciter's name is. */
private const val TITLE_SHARE = 0.6f

/** The reciter's name, and the small arrow down that says another can be chosen. */
@Composable
private fun Reciter(reciter: String, modifier: Modifier = Modifier) {
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(Space.s2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            reciter,
            style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Icon(AppIcon.Expand, contentDescription = null, tint = AppTheme.colors.textMuted, size = Size.iconSmall)
    }
}

/** The caption as the button that opens the choice of the reciter: a whole target tall. */
@Composable
private fun Modifier.choosesReciter(actions: PlayerBarActions, labels: PlayerBarLabels): Modifier = this
    .heightIn(min = Size.tapTarget)
    .semantics { onClick(label = labels.reciter, action = null) }
    .tappable(RoundedCornerShape(Radius.pill), Role.Button, actions.onReciter)

/** Why the sound failed, in the reciter's style: whole, and said by itself to a screen reader when it comes. */
@Composable
private fun Problem(problem: String) {
    BasicText(
        problem,
        style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted),
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/**
 * The caption of a sound that failed, where the caption has a line of its own: the title, and under it why. The two
 * stand in the room close's target gives the line, which they keep at a larger text around a fitted page.
 */
@Composable
private fun Failed(title: String, problem: String, modifier: Modifier = Modifier) {
    BarWords(
        words = listOf(AppTheme.text.label, AppTheme.text.caption),
        modifier = modifier,
        above = Space.s4,
        below = Space.s6,
    ) {
        Column {
            Title(title)
            Problem(problem)
        }
    }
}

/** The five controls of the recitation, in the board's order: play or pause is the middle one. */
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
}

/**
 * Close, in the player bar's corner and at the dock's end (ADR 0051): it stops the sound and takes the player away.
 * It is not a control of the recitation, so it is drawn apart from them and quieter: the × at the small size, in
 * `textMuted`, inside a whole 48 target. [label] is what a screen reader hears («أغلق المشغّل»).
 */
@Composable
internal fun ClosePlayer(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(AppIcon.Close, label, onClick, modifier, tint = AppTheme.colors.textMuted, size = Size.iconSmall)
}

/**
 * The speed («١×», «١٫٢٥×») as a control of its own. Its text follows the text size only as far as the 48 target
 * holds it with a little room at each side: past that it is drawn as large as fits, so it never takes the room of
 * the control beside it.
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

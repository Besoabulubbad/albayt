package app.albayt.core.designsystem.clip

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.IconButton
import app.albayt.core.designsystem.component.LevelBar
import app.albayt.core.designsystem.component.focusRing
import app.albayt.core.designsystem.component.onAShortScreen
import app.albayt.core.designsystem.component.tappable
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.BoardMeasure
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Shares
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.model.ClipDesign
import app.albayt.core.model.ClipShape

/** What a screen reader hears of a clip's picture: [what] it is, and what a press does. */
data class ClipPictureWords(val what: String, val play: String, val pause: String)

/**
 * The clip itself (the board's V2, V4, V5) as it is at [moment], in the shape it will have: 356 high where it is tall,
 * and as wide as the page lets it where it is not; lower on a phone on its side. A press plays it or stops it; while
 * it plays nothing is on it.
 *
 * - With no [onPress] it is only looked at, and is [dim] (V4: the clip is being made).
 * - [film], where there is one, is drawn in the same place over the picture.
 */
@Composable
fun ClipPicture(
    stage: ClipStage?,
    shape: ClipShape,
    moment: () -> Long,
    words: ClipPictureWords,
    playing: Boolean,
    onPress: (() -> Unit)?,
    modifier: Modifier = Modifier,
    dim: Boolean = false,
    film: (@Composable (Modifier) -> Unit)? = null,
) = BoxWithConstraints(
    modifier.fillMaxWidth().padding(horizontal = Space.screenGutter),
    contentAlignment = Alignment.Center,
) {
    val corner = RoundedCornerShape(Radius.card)
    val ratio = (stage?.shape ?: shape).let { it.width.toFloat() / it.height }
    val width =
        minOf(maxWidth, (if (onAShortScreen()) BoardMeasure.clipHeightOnShort else BoardMeasure.clipHeight) * ratio)
    val press = if (onPress == null) {
        Modifier
    } else {
        Modifier.tappable(
            shape = corner,
            role = Role.Button,
            onClick = onPress,
            does = if (playing) words.pause else words.play,
        )
    }
    Box(
        Modifier
            .size(width, width / ratio)
            .alpha(if (dim) BoardMeasure.clipWaits else 1f)
            .semantics(mergeDescendants = true) {
                contentDescription = words.what
            }
            .clip(corner)
            .background(AppTheme.colors.surface)
            .border(Border.hairline, AppTheme.colors.lineSoft, corner)
            .then(press),
        contentAlignment = Alignment.Center,
    ) {
        if (stage != null) Canvas(Modifier.fillMaxSize()) { with(stage) { drawClip(moment()) } }
        film?.invoke(Modifier.fillMaxSize())
        if (onPress != null && !playing) Press(stage?.look?.takeIf { it.ground == AppTheme.colors.accent })
    }
}

/**
 * The round button in the middle of a picture that stands. On «مصباح», whose ground is the button's own gold, it is as
 * the word that is lit there ([onGold]): dark, with a gold sign.
 */
@Composable
private fun Press(onGold: ClipLook?) {
    val ground = onGold?.band ?: AppTheme.colors.accent
    Box(Modifier.size(BoardMeasure.clipPlay).background(ground, CircleShape), Alignment.Center) {
        Icon(AppIcon.Play, contentDescription = null, onGold?.lit ?: AppTheme.colors.onAccent, Size.icon)
    }
}

/**
 * The strip of designs (V2): the clip in each, small, with its [name] under it. The [chosen] one has the outline of
 * what is chosen, a little away from it. Where six do not stand side by side they go on to another line.
 */
@Composable
fun ClipDesigns(
    studio: ClipStudio?,
    choice: ClipChoice,
    name: @Composable (ClipDesign) -> String,
    onChoose: (ClipDesign) -> Unit,
    modifier: Modifier = Modifier,
) = FlowRow(
    modifier.fillMaxWidth().selectableGroup().padding(horizontal = Space.screenGutter),
    horizontalArrangement = Arrangement.spacedBy(Space.s6, Alignment.CenterHorizontally),
    verticalArrangement = Arrangement.spacedBy(Space.s12),
) {
    ClipDesign.entries.forEach { design ->
        // As the short-video places show it, whatever the clip's own shape: the strip is for the design alone.
        val stage by rememberClipStage(studio, choice.copy(design = design, shape = ClipShape.Tall))
        Design(stage, name(design), design == choice.design) { onChoose(design) }
    }
}

@Composable
private fun Design(stage: ClipStage?, name: String, chosen: Boolean, onChoose: () -> Unit) {
    val colors = AppTheme.colors
    val corner = RoundedCornerShape(Radius.inner)
    val wide: Dp = BoardMeasure.clipDesign
    Column(
        Modifier
            .semantics(mergeDescendants = true) { selected = chosen }
            .tappable(corner, Role.RadioButton, onChoose),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.s4),
    ) {
        Canvas(
            Modifier
                .size(wide, wide * ClipShape.Tall.height / ClipShape.Tall.width)
                .clearAndSetSemantics {}
                .then(if (chosen) Modifier.focusRing(corner, colors.text, width = Border.strong) else Modifier)
                .clip(corner)
                .background(colors.surface)
                .border(Border.hairline, colors.lineSoft, corner),
        ) { stage?.run { drawClip(posterMs) } }
        BasicText(
            name,
            Modifier.widthIn(min = wide),
            style = AppTheme.text.caption.copy(color = colors.textMuted, textAlign = TextAlign.Center),
        )
    }
}

/** How far the making of a clip is (V4), 0 to 1: a bar on its own line. */
@Composable
fun ClipProgress(fraction: Float, modifier: Modifier = Modifier) =
    LevelBar(fraction, modifier.fillMaxWidth().padding(horizontal = Space.s40, vertical = Space.s12))

/** A step to one side of a [StepRow]: what a screen reader hears of it, and what it does; null where there is none. */
class RowStep(val label: String, val onPress: (() -> Unit)?)

/**
 * A row whose [value] is moved one at a time (the ayahs of a clip): its [title] in `label`, then the step back, the
 * value and the step on. A step there is not stands faded.
 */
@Composable
fun StepRow(title: String, value: String, back: RowStep, on: RowStep, modifier: Modifier = Modifier) = Row(
    modifier.fillMaxWidth().heightIn(min = Measure.row).padding(start = Space.rowPaddingH, end = Space.s4),
    verticalAlignment = Alignment.CenterVertically,
) {
    BasicText(title, Modifier.weight(1f), style = AppTheme.text.label.copy(color = AppTheme.colors.text))
    Step(AppIcon.Remove, back)
    BasicText(
        value,
        Modifier.widthIn(min = Size.tapTarget).semantics { liveRegion = LiveRegionMode.Polite },
        style = AppTheme.text.label.copy(color = AppTheme.colors.text, textAlign = TextAlign.Center),
    )
    Step(AppIcon.Add, on)
}

@Composable
private fun Step(icon: AppIcon, step: RowStep) {
    val press = step.onPress
    if (press != null) {
        IconButton(icon, step.label, press)
    } else {
        Box(Modifier.size(Size.tapTarget).clearAndSetSemantics {}, Alignment.Center) {
            Icon(icon, contentDescription = null, AppTheme.colors.textMuted, Size.icon, Modifier.alpha(Shares.faded))
        }
    }
}

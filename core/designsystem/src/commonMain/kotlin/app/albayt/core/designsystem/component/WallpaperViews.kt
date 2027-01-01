package app.albayt.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Elevations
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales
import app.albayt.core.designsystem.wallpaper.Wallpaper
import app.albayt.core.designsystem.wallpaper.WallpaperPainter
import kotlinx.coroutines.withContext

/**
 * The room under a page that belongs to the phone's own bar, for a page that is drawn behind it ([WallpaperPage]; the
 * app's shell sets it, and no page reads the phone's insets itself).
 */
val LocalRoomBelowPage = compositionLocalOf { 0.dp }

/**
 * [wallpaper] in the size it is given: its ground at once, and what is drawn on it as soon as it is painted, which is
 * never on the thread the screen is drawn by ([LocalFrameDrawing]).
 */
@Composable
fun WallpaperPicture(wallpaper: Wallpaper, modifier: Modifier = Modifier) {
    val drawing = LocalFrameDrawing.current
    var size by remember { mutableStateOf(IntSize.Zero) }
    val picture by produceState<ImageBitmap?>(null, wallpaper, size) {
        if (size.width > 0 && size.height > 0) value = withContext(drawing) { painted(wallpaper, size) }
    }
    Canvas(modifier.background(wallpaper.ground.colour).onSizeChanged { size = it }) {
        picture?.let { drawImage(it) }
    }
}

private fun painted(wallpaper: Wallpaper, size: IntSize): ImageBitmap {
    val painter = WallpaperPainter(wallpaper, size.width, size.height)
    val row = IntArray(size.width)
    val all = IntArray(size.width * size.height)
    repeat(size.height) { y ->
        painter.row(y, row)
        row.copyInto(all, y * size.width)
    }
    return pictureOf(all, size.width)
}

/**
 * The shelf of wallpapers (the board's P1): three abreast, each the wallpaper itself, small, with its [name] under it.
 * The one that is the phone's own now ([chosen]) has the outline of what is chosen, a little away from it. A press
 * opens it whole.
 */
@Composable
fun WallpaperShelf(
    wallpapers: List<Wallpaper>,
    chosen: Wallpaper?,
    name: @Composable (Wallpaper) -> String,
    onOpen: (Wallpaper) -> Unit,
    modifier: Modifier = Modifier,
) = Column(
    modifier.fillMaxWidth().padding(horizontal = Space.screenGutter, vertical = Space.s4),
    verticalArrangement = Arrangement.spacedBy(Space.s12),
) {
    wallpapers.chunked(ABREAST).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s8)) {
            row.forEach { Tile(it, name(it), it == chosen, { onOpen(it) }, Modifier.weight(1f)) }
            // A last row that is not full keeps its tiles' width.
            repeat(ABREAST - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun Tile(wallpaper: Wallpaper, name: String, chosen: Boolean, onOpen: () -> Unit, modifier: Modifier) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.inner)
    Column(
        modifier
            .semantics(mergeDescendants = true) { selected = chosen }
            .tappable(shape, Role.Button, onOpen),
        verticalArrangement = Arrangement.spacedBy(Space.s4),
    ) {
        WallpaperPicture(
            wallpaper,
            Modifier
                .fillMaxWidth()
                .aspectRatio(TILE)
                .then(if (chosen) Modifier.focusRing(shape, colors.text, width = Border.strong) else Modifier)
                .clip(shape)
                .border(Border.hairline, colors.lineSoft, shape),
        )
        BasicText(
            name,
            Modifier.fillMaxWidth(),
            style = AppTheme.text.caption.copy(color = colors.textMuted, textAlign = TextAlign.Center),
        )
    }
}

/** What the page of one wallpaper says at its foot: its [name], what it goes with ([line]), and the one button. */
class WallpaperFoot(
    val name: String,
    val line: String?,
    val button: String,
    val enabled: Boolean,
    val onPress: () -> Unit,
)

/**
 * One wallpaper whole (the board's P2), as the phone's own screen will be: it fills the screen, behind the phone's
 * bars too, and on it stand the app's [widgets], the way back and the [foot].
 *
 * - **A press on the picture** leaves the wallpaper alone on the screen ([bare]), and another brings the rest back.
 * - **The widgets stand under the way back,** so that the one covers no part of the other, and never under the foot.
 * - **What came of a press** ([said]) stands over the foot and hides nothing of it, and is there with the wallpaper
 *   alone too.
 * - [covered] says that a sheet stands over the page: the phone's bar under it then has the sheet's ground.
 */
@Composable
fun WallpaperPage(
    wallpaper: Wallpaper,
    bare: Boolean,
    onPress: () -> Unit,
    pressSays: String,
    back: TopBarBack,
    foot: WallpaperFoot,
    modifier: Modifier = Modifier,
    covered: Boolean = false,
    said: (@Composable () -> Unit)? = null,
    widgets: @Composable (Modifier) -> Unit,
) = Box(modifier.fillMaxSize()) {
    val below = LocalRoomBelowPage.current
    WallpaperPicture(wallpaper, Modifier.fillMaxSize().reaching(below))
    Box(
        Modifier.fillMaxSize().semantics { contentDescription = foot.name }.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClickLabel = pressSays,
            role = Role.Button,
            onClick = onPress,
        ),
    )
    if (covered) {
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().under(below).background(AppTheme.colors.bg))
    }
    Column(Modifier.fillMaxSize().padding(top = LocalRoomAbovePage.current)) {
        if (!bare) RoundBack(back)
        val room = Modifier.weight(1f).fillMaxWidth().padding(horizontal = Space.screenGutter)
        if (bare) Spacer(room) else widgets(room)
        if (said != null) Box(Modifier.padding(horizontal = Space.s10).padding(bottom = Space.s10)) { said() }
        if (!bare) Foot(foot)
    }
}

/** The way back, which stands on a picture: on a disc of the page's ground, so that it is seen over any. */
@Composable
private fun RoundBack(back: TopBarBack) = Box(Modifier.padding(horizontal = Space.s8, vertical = Space.s4)) {
    Box(
        Modifier
            .background(AppTheme.colors.bg, CircleShape)
            .border(Border.hairline, AppTheme.colors.lineSoft, CircleShape),
    ) {
        IconButton(AppIcon.Back, back.label, back.onClick)
    }
}

/** The board's `.wpb`. From large text (150%) the button goes under the words. */
@Composable
private fun Foot(foot: WallpaperFoot) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.bar)
    val bar = Modifier
        .padding(start = Space.s10, end = Space.s10, bottom = Space.s10)
        .fillMaxWidth()
        .elevated(Elevations.level2, shape)
        .background(colors.bg, shape)
        .border(Border.hairline, colors.line, shape)
        .padding(horizontal = Space.s12, vertical = Space.s10)
    val words: @Composable (Modifier) -> Unit = { place ->
        Column(place) {
            BasicText(foot.name, style = AppTheme.text.label.copy(color = colors.text))
            if (foot.line != null) {
                BasicText(foot.line, style = AppTheme.text.meta.copy(color = colors.textMuted))
            }
        }
    }
    if (LocalDensity.current.fontScale >= TextScales.large) {
        Column(bar, verticalArrangement = Arrangement.spacedBy(Space.s8)) {
            words(Modifier.fillMaxWidth())
            Button(foot.button, foot.onPress, Modifier.fillMaxWidth(), enabled = foot.enabled)
        }
    } else {
        Row(
            bar,
            horizontalArrangement = Arrangement.spacedBy(Space.s12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            words(Modifier.weight(1f))
            Button(foot.button, foot.onPress, enabled = foot.enabled)
        }
    }
}

/** Taller than the page by [below], and out of it at the foot. */
private fun Modifier.reaching(below: Dp) = layout { measurable, constraints ->
    val height = constraints.maxHeight + below.roundToPx()
    val picture = measurable.measure(Constraints.fixed(constraints.maxWidth, height))
    layout(constraints.maxWidth, constraints.maxHeight) { picture.place(0, 0) }
}

/** As tall as [below], and just under the page. */
private fun Modifier.under(below: Dp) = layout { measurable, constraints ->
    val strip = measurable.measure(Constraints.fixed(constraints.maxWidth, below.roundToPx()))
    layout(strip.width, 0) { strip.place(0, 0) }
}

private const val ABREAST = 3

/** A tile's shape, width by height. */
private const val TILE = 9f / 20f

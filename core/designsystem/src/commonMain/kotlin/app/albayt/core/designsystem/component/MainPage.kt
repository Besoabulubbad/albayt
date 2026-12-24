package app.albayt.core.designsystem.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.resources.Res
import app.albayt.core.designsystem.resources.brand_mark
import app.albayt.core.designsystem.tokens.BoardMeasure
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Durations
import app.albayt.core.designsystem.tokens.Elevations
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales
import org.jetbrains.compose.resources.painterResource
import androidx.compose.animation.core.RepeatMode as Pulse

/** The moon in the head of the main page: tonight's phase, what it says aloud, and where a tap goes. */
data class HeadMoon(
    val lit: Float,
    val waxing: Boolean,
    val label: String,
    val onClick: () -> Unit,
    /** South of the equator the moon is seen turned round. */
    val southernSky: Boolean = false,
)

/** The way to the account in the head of the main page. */
sealed interface HeadAccount {
    val onClick: () -> Unit

    /** Signed in: the person's initials in a circle. [label] is what it says aloud («حسابي»). */
    data class Initials(val initials: String, val label: String, override val onClick: () -> Unit) : HeadAccount

    /** A visitor: «دخول». */
    data class SignIn(val label: String, override val onClick: () -> Unit) : HeadAccount
}

/**
 * The head of the main page (the board's H1): the moon at tonight's phase, the app's name in `title` with one line
 * under it in `meta` (the night of the month), and the way to the account at the end. Until the [moon] is known its
 * place is kept by an empty circle, so nothing moves when it arrives.
 */
@Composable
fun MainHead(
    title: String,
    moon: HeadMoon?,
    account: HeadAccount,
    modifier: Modifier = Modifier,
    line: String? = null,
) {
    val colors = AppTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Measure.topBar)
            .padding(start = Space.s16, end = Space.s16, top = Space.s12, bottom = Space.s6),
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (moon != null) {
            TouchTarget(
                Modifier
                    .semantics { contentDescription = moon.label }
                    .tappable(CircleShape, Role.Button, moon.onClick),
            ) {
                MoonPhase(moon.lit, moon.waxing, BoardMeasure.headMoon, southernSky = moon.southernSky)
            }
        } else {
            TouchTarget {
                Box(Modifier.size(BoardMeasure.headMoon).border(Border.hairline, colors.lineSoft, CircleShape))
            }
        }
        Column(Modifier.weight(1f)) {
            BasicText(
                title,
                style = AppTheme.text.title.copy(color = colors.text),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            if (line != null) BasicText(line, style = AppTheme.text.meta.copy(color = colors.textMuted))
        }
        when (account) {
            is HeadAccount.Initials -> TouchTarget(
                Modifier
                    .clearAndSetSemantics { contentDescription = account.label }
                    .tappable(CircleShape, Role.Button, account.onClick),
            ) {
                Box(
                    Modifier.size(Measure.avatar).border(Border.hairline, colors.line, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(account.initials, style = AppTheme.text.button.copy(color = colors.text), maxLines = 1)
                }
            }
            is HeadAccount.SignIn ->
                Chip(account.label, selected = false, onClick = account.onClick, icon = AppIcon.Person, action = true)
        }
    }
}

/** What a place on the main page shows at its end. */
sealed interface PlaceMark {
    data object None : PlaceMark

    /** Closed for now: a lock. [label] is what a screen reader adds («مقفل»). */
    data class Locked(val label: String) : PlaceMark

    /** A live is on: «مباشر» with the on-air dot, and a stronger outline around the row. */
    data class OnAir(val label: String) : PlaceMark
}

/** A place on the main page: its name, its icon, what a tap does, and what it shows at its end. */
data class MainPlace(
    val name: String,
    val icon: AppIcon,
    val onClick: () -> Unit,
    val mark: PlaceMark = PlaceMark.None,
)

/**
 * The main page's layout (the board's H1; Z1 on a short screen): the [head], the one [line] under it when something
 * wants the place, then [first] (قُرآن) as the one square over the [others] as rows. It scrolls when it is taller
 * than its room.
 *
 * On a short screen (under `size.shortHeightBelow` of height, a phone on its side) the square stands beside the
 * rows, so the first screen is whole; nothing else is rearranged (design answers, "Sizes"). That needs width too:
 * the rows beside the square are never narrower than a phone of `size.minWidth` is wide, so a short and narrow room
 * (a small split window) keeps the upright layout and scrolls (docs/design-requests.md, "Decided, not asked").
 */
@Composable
fun MainPage(
    head: @Composable () -> Unit,
    first: MainPlace,
    others: List<MainPlace>,
    modifier: Modifier = Modifier,
    line: @Composable () -> Unit = {},
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val beside = besideTheRows(maxWidth, maxHeight)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = Space.s16),
            // Z1 leaves 6 under the head where H1 leaves 12.
            verticalArrangement = Arrangement.spacedBy(if (beside) Space.s6 else Space.s12),
        ) {
            head()
            line()
            if (beside) {
                PlacesSideBySide(first, others)
            } else {
                MainSquare(first.name, first.icon, first.onClick)
                others.forEach { MainRow(it.name, it.icon, it.onClick, mark = it.mark) }
            }
        }
    }
}

/** Whether a room of [width] by [height] puts the square beside the rows (the board's Z1). */
internal fun besideTheRows(width: Dp, height: Dp): Boolean =
    height < Size.shortHeightBelow && width >= Size.minWidth + Space.s12 + BoardMeasure.mainSquareBeside

/**
 * Z1: the square at the start, as tall as the rows beside it, 12 from them; the rows share the height, 10 apart.
 * The square keeps its shape at every text size here, since it grows with the rows.
 */
@Composable
private fun PlacesSideBySide(first: MainPlace, others: List<MainPlace>) {
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(horizontal = Space.s16),
        horizontalArrangement = Arrangement.spacedBy(Space.s12),
    ) {
        val beside = Modifier.width(BoardMeasure.mainSquareBeside).fillMaxHeight()
        PlaceSquare(first.name, first.icon, first.onClick, beside)
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(Space.s10)) {
            others.forEach { PlaceRow(it.name, it.icon, it.onClick, Modifier.weight(1f), it.mark) }
        }
    }
}

/**
 * قُرآن on the main page (the board's `.hsq`): one centred square, 164 wide, `surface` with a `lineSoft` outline,
 * radius `mainSquare`; its icon in a circle over its name in `title`. At 200% text it lies down as a row like the
 * others, so its name is never cut.
 */
@Composable
fun MainSquare(name: String, icon: AppIcon, onClick: () -> Unit, modifier: Modifier = Modifier) {
    if (LocalDensity.current.fontScale >= LARGE_TEXT) {
        MainRow(name, icon, onClick, modifier)
        return
    }
    Box(modifier.fillMaxWidth().padding(top = Space.s8, bottom = Space.s6), contentAlignment = Alignment.Center) {
        PlaceSquare(name, icon, onClick, Modifier.size(Measure.mainSquare))
    }
}

/** The square itself, at the size its caller gives it. */
@Composable
private fun PlaceSquare(name: String, icon: AppIcon, onClick: () -> Unit, modifier: Modifier) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.mainSquare)
    Column(
        modifier = modifier
            .background(colors.surface, shape)
            .border(Border.hairline, colors.lineSoft, shape)
            .tappable(shape, Role.Button, onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.s12, Alignment.CenterVertically),
    ) {
        PlaceIcon(icon)
        BasicText(name, style = AppTheme.text.title.copy(color = colors.text, textAlign = TextAlign.Center))
    }
}

/**
 * A place on the main page (the board's `.hrow`): at least 72 high, `surface` with a `lineSoft` outline, radius
 * `mainRow`; its icon in a circle, its name in `title`, and its [mark] at the end. Locked, its name is `textMuted`.
 * On air, the outline is `accentInk` at 1.5.
 */
@Composable
fun MainRow(
    name: String,
    icon: AppIcon,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    mark: PlaceMark = PlaceMark.None,
) = PlaceRow(name, icon, onClick, modifier.fillMaxWidth().padding(horizontal = Space.s16), mark)

/** The row itself, without the screen's sides around it. */
@Composable
private fun PlaceRow(name: String, icon: AppIcon, onClick: () -> Unit, modifier: Modifier, mark: PlaceMark) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.mainRow)
    val onAir = mark is PlaceMark.OnAir
    val state = when (mark) {
        PlaceMark.None -> Modifier
        is PlaceMark.Locked -> Modifier.semantics { stateDescription = mark.label }
        is PlaceMark.OnAir -> Modifier.semantics { stateDescription = mark.label }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Measure.mainRow)
            .background(colors.surface, shape)
            .border(
                width = if (onAir) Border.strong else Border.hairline,
                color = if (onAir) colors.accentInk else colors.lineSoft,
                shape = shape,
            )
            .then(state)
            .tappable(shape, Role.Button, onClick)
            .padding(horizontal = Space.s12, vertical = Space.s10),
        horizontalArrangement = Arrangement.spacedBy(Space.s14),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlaceIcon(icon)
        BasicText(
            name,
            style = AppTheme.text.title.copy(color = if (mark is PlaceMark.Locked) colors.textMuted else colors.text),
            modifier = Modifier.weight(1f),
        )
        when (mark) {
            PlaceMark.None -> Unit
            is PlaceMark.Locked -> Icon(AppIcon.Locked, contentDescription = null, colors.textMuted, Size.iconMedium)
            is PlaceMark.OnAir -> OnAirPill(mark.label)
        }
    }
}

/** The icon of a place in its circle (the board's `.hic`): 48, `bg` with a `lineSoft` outline, the icon at 22. */
@Composable
private fun PlaceIcon(icon: AppIcon) {
    val colors = AppTheme.colors
    Box(
        Modifier
            .size(Size.tapTarget)
            .background(colors.bg, CircleShape)
            .border(Border.hairline, colors.lineSoft, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = colors.text, size = Size.iconLarge)
    }
}

/** The text size from which the square lies down as a row (the board's 200% frames). */
private const val LARGE_TEXT = 1.75f

/**
 * «مباشر» with the on-air dot (the board's `.livepill`): a `lineSoft` outline, the dot in `accent`, the word in
 * `meta` at weight 500. The dot pulses once every 1.6 s; with [still] (reduced motion) it is a still dot.
 */
@Composable
fun OnAirPill(label: String, modifier: Modifier = Modifier, still: Boolean = false) {
    val colors = AppTheme.colors
    val alpha = if (still) {
        1f
    } else {
        val pulse = rememberInfiniteTransition()
        val value by pulse.animateFloat(
            initialValue = 1f,
            targetValue = PULSE_LOW,
            animationSpec = infiniteRepeatable(
                animation = tween(Durations.onAirPulse / 2, easing = LinearEasing),
                repeatMode = Pulse.Reverse,
            ),
        )
        value
    }
    Row(
        modifier = modifier
            .border(Border.hairline, colors.lineSoft, RoundedCornerShape(Radius.pill))
            .padding(horizontal = Space.s10, vertical = Space.s2),
        horizontalArrangement = Arrangement.spacedBy(Space.s6),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(Measure.dot).alpha(alpha).background(colors.accent, CircleShape))
        BasicText(
            text = label,
            style = AppTheme.text.meta.copy(color = colors.text, fontWeight = FontWeight.Medium),
            maxLines = 1,
        )
    }
}

/** How faint the on-air dot gets at the low point of its pulse (the board's `@keyframes pl`). */
private const val PULSE_LOW = 0.3f

/** What the dock says aloud, from the caller's strings. [loading] is the play button's state while no sound comes. */
data class DockLabels(val play: String, val pause: String, val next: String, val loading: String)

/**
 * The dock (the board's Q4b, `.mp`): the one slot at the bottom of every screen for whichever sound is playing. At
 * least 56 high, on `bg` with a `line` outline, radius 16, with the second shadow since it floats. A round button to
 * play or pause (`text` with a `bg` icon), [title] in `label` over [line] in `meta`, and the next ayah. A tap on the
 * words opens the place that is playing.
 *
 * While the sound is being fetched ([loading]) a ring turns around the play button ([PlayButton]); with
 * [reducedMotion] it is still.
 */
@Composable
fun Dock(
    title: String,
    playing: Boolean,
    labels: DockLabels,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    line: String? = null,
    loading: Boolean = false,
    reducedMotion: Boolean = false,
) {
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
    ) {
        PlayButton(
            playing = playing,
            loading = loading,
            labels = PlayLabels(labels.play, labels.pause, labels.loading),
            colors = PlayColors(colors.text, colors.bg),
            onClick = onPlayPause,
            still = reducedMotion,
        )
        Column(
            Modifier
                .weight(1f)
                .tappable(RoundedCornerShape(Radius.inner), Role.Button, onOpen)
                .padding(horizontal = Space.s6, vertical = Space.s8),
        ) {
            BasicText(
                title,
                style = AppTheme.text.label.copy(color = colors.text),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (line != null) {
                BasicText(
                    line,
                    style = AppTheme.text.meta.copy(color = colors.textMuted),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        IconButton(AppIcon.Next, labels.next, onNext)
    }
}

/** The one action of a [HeadLine]: a filled chip («حدّث», «ثبّت», «أعد المحاولة», «تمّ»). */
data class LineAction(val label: String, val onClick: () -> Unit)

/**
 * A line under the main page's head (the board's `.hline`: U1, U2, U5, H1e): a `surface` fill, radius `bar`. An
 * icon, [title] in `label` over [text] in `meta`, and at the end either its one [action] or, while something is on
 * its way, how far it is ([progress], 0 to 1), or, while something is under way that has no measure ([working]), a
 * turning ring, which is [still] with reduced motion. It never covers anything and never blocks the page.
 *
 * [note] is a few more words under all of it, across the line's whole width, in `meta`: what a version brings.
 *
 * From large text (150%) the action moves under the words, at the line's end, so the words keep the line's width
 * (design answers, sizes).
 */
@Composable
fun HeadLine(
    title: String,
    icon: AppIcon,
    modifier: Modifier = Modifier,
    text: String? = null,
    action: LineAction? = null,
    progress: Float? = null,
    working: Boolean = false,
    still: Boolean = false,
    note: String? = null,
) {
    val colors = AppTheme.colors
    val under = action != null && LocalDensity.current.fontScale >= TextScales.large
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = Space.s16, end = Space.s16, top = Space.s8)
            .background(colors.surface, RoundedCornerShape(Radius.bar))
            .padding(horizontal = Space.s14, vertical = Space.s10),
        horizontalAlignment = Alignment.End,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Space.s10),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = colors.text, size = Size.iconMedium)
            Column(Modifier.weight(1f)) {
                BasicText(title, style = AppTheme.text.label.copy(color = colors.text))
                if (text != null) BasicText(text, style = AppTheme.text.meta.copy(color = colors.textMuted))
            }
            when {
                working -> TurningRing(still = still)
                action != null && !under -> LineChip(action)
                progress != null -> LevelBar(progress, Modifier.width(BoardMeasure.lineBar))
            }
        }
        if (note != null) {
            BasicText(
                note,
                style = AppTheme.text.meta.copy(color = colors.textMuted),
                modifier = Modifier.fillMaxWidth().padding(top = Space.s6),
            )
        }
        if (action != null && under && !working) LineChip(action)
    }
}

/**
 * A line under the main page's head that tells something and offers two equal ways on (the board's `.hline.col`,
 * H1f): [title] in `label`, [text] in `meta`, and under them two outlined buttons of the same width. Neither is the
 * page's main action, so neither is filled. From large text (150%) the buttons stand one over the other, so their
 * words are never cut.
 */
@Composable
fun HeadNotice(title: String, text: String, first: LineAction, second: LineAction, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = Space.s16, end = Space.s16, top = Space.s8)
            .background(colors.surface, RoundedCornerShape(Radius.bar))
            .padding(Space.s14),
        verticalArrangement = Arrangement.spacedBy(Space.s4),
    ) {
        BasicText(title, style = AppTheme.text.label.copy(color = colors.text))
        BasicText(text, style = AppTheme.text.meta.copy(color = colors.textMuted))
        if (LocalDensity.current.fontScale >= TextScales.large) {
            Column(
                Modifier.fillMaxWidth().padding(top = Space.s8),
                verticalArrangement = Arrangement.spacedBy(Space.s8),
            ) {
                Button(first.label, first.onClick, Modifier.fillMaxWidth(), ButtonKind.Secondary)
                Button(second.label, second.onClick, Modifier.fillMaxWidth(), ButtonKind.Secondary)
            }
        } else {
            Row(Modifier.padding(top = Space.s8), horizontalArrangement = Arrangement.spacedBy(Space.s8)) {
                Button(first.label, first.onClick, Modifier.weight(1f), ButtonKind.Secondary)
                Button(second.label, second.onClick, Modifier.weight(1f), ButtonKind.Secondary)
            }
        }
    }
}

@Composable
private fun LineChip(action: LineAction) = Chip(action.label, selected = true, onClick = action.onClick, action = true)

/**
 * How far something is (the board's `.lvl`): a `surface2` track 8 high with an `accent` fill. Decorative: the words
 * beside it say the number.
 */
@Composable
fun LevelBar(fraction: Float, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.pill)
    Box(modifier.height(BoardMeasure.levelBar).background(colors.surface2, shape)) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(BoardMeasure.levelBar)
                .background(colors.accent, shape),
        )
    }
}

/** The lit door, the app's mark (design v10 I1), in one colour. Decorative. */
@Composable
fun BrandMark(size: Dp, tint: Color, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(Res.drawable.brand_mark),
        contentDescription = null,
        colorFilter = ColorFilter.tint(tint),
        modifier = modifier.size(size),
    )
}

/**
 * A page that says one thing under the mark (the board's U4): the mark on a tile of `accent`, [title] in `title`,
 * [text] in `meta`, then what the caller puts under them (the one button, or its progress), and a [caption].
 */
@Composable
fun MarkMessage(
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
    content: @Composable () -> Unit,
) {
    val colors = AppTheme.colors
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = Space.s32),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(BoardMeasure.markTile).background(colors.accent, RoundedCornerShape(Radius.bar)),
            contentAlignment = Alignment.Center,
        ) {
            BrandMark(BoardMeasure.markOnTile, colors.onAccent)
        }
        BasicText(
            title,
            style = AppTheme.text.title.copy(color = colors.text, textAlign = TextAlign.Center),
            modifier = Modifier.padding(top = Space.s14).semantics { heading() },
        )
        BasicText(
            text,
            style = AppTheme.text.meta.copy(color = colors.textMuted, textAlign = TextAlign.Center),
            modifier = Modifier.padding(top = Space.s6, bottom = Space.s16),
        )
        content()
        if (caption != null) {
            BasicText(
                caption,
                style = AppTheme.text.caption.copy(color = colors.textMuted, textAlign = TextAlign.Center),
                modifier = Modifier.padding(top = Space.s10),
            )
        }
    }
}

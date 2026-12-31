package app.albayt.core.designsystem.component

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.person.Picture
import app.albayt.core.designsystem.resources.Res
import app.albayt.core.designsystem.resources.brand_mark
import app.albayt.core.designsystem.tokens.BoardMeasure
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales
import org.jetbrains.compose.resources.painterResource

/**
 * The moon in the head of the main page: tonight's phase, and where a tap on the head goes. [label] is the one
 * thing the head says aloud, for the moon, the app's name and the line under it together: what the moon is
 * tonight, and that the head opens the Moon page.
 */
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

    /**
     * Signed in: the person's circle at 40, with their picture ([picture], the number the account keeps) or their
     * [initials] while they have chosen none. [initials] is the name the person chose, or its letter: the circle
     * draws its first letter, by the one rule every circle has. [label] is what it says aloud («حسابي»).
     */
    data class Initials(
        val initials: String,
        val label: String,
        val picture: Int? = null,
        override val onClick: () -> Unit,
    ) : HeadAccount

    /** A visitor: «دخول». */
    data class SignIn(val label: String, override val onClick: () -> Unit) : HeadAccount
}

/**
 * The head of the main page (the board's H1): the moon at tonight's phase, the app's name in `title` with one line
 * under it in `meta` (the night of the month), and the way to the account at the end. Until the [moon] is known its
 * place is kept by an empty circle, so nothing moves when it arrives.
 *
 * **The moon, the name and the line are one target** (owner, 25 December 2026: "currently on main screen I have to
 * tap on moon to open moon page, make it when we tap on the whole bar"): a press anywhere on them opens the Moon
 * page, with the design system's own pressed look over all three, and a screen reader is told one thing for them
 * ([HeadMoon.label]). The way to the account stays a target of its own, 8 from it; the two share no room.
 *
 * While the head is on screen the Moon page's own moon is made ready ([MoonMadeAhead]), so the page a press opens
 * has its moon in its first frame.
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
        val opensTheMoon = if (moon == null) {
            Modifier
        } else {
            Modifier
                .semantics { contentDescription = moon.label }
                .tappable(RoundedCornerShape(Radius.inner), Role.Button, moon.onClick)
        }
        Row(
            modifier = Modifier.weight(1f).then(opensTheMoon),
            horizontalArrangement = Arrangement.spacedBy(Space.s8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TouchTarget {
                if (moon != null) {
                    MoonPhase(moon.lit, moon.waxing, BoardMeasure.headMoon, southernSky = moon.southernSky)
                    MoonMadeAhead(moon.lit, moon.waxing, BoardMeasure.pageMoon, moon.southernSky)
                } else {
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
        }
        when (account) {
            is HeadAccount.Initials -> TouchTarget(
                Modifier
                    .semantics { contentDescription = account.label }
                    .tappable(CircleShape, Role.Button, account.onClick),
            ) {
                // What the circle draws is not read out: the button says where it leads.
                Box(Modifier.clearAndSetSemantics { }) {
                    Circle(firstLetter(account.initials), Picture.of(account.picture), Measure.avatar, letterOf40())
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
 * wants the place, then [first] (قُرآن) as the one square over the [others] as rows. The page has two places since
 * 25 December 2026 (the owner: قُرآن and ذِكر), so [others] is one row today; the room they leave is shared two
 * parts over them and three under (round 5). It scrolls when it is taller than its room.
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
        if (besideTheRows(maxWidth, maxHeight)) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = Space.s16),
                // Z1 leaves 6 under the head where H1 leaves 12.
                verticalArrangement = Arrangement.spacedBy(Space.s6),
            ) {
                head()
                line()
                PlacesSideBySide(first, others)
            }
        } else {
            Upright(
                room = constraints.maxHeight,
                top = {
                    Column(verticalArrangement = Arrangement.spacedBy(Space.s12)) {
                        head()
                        line()
                    }
                },
                places = {
                    Column(verticalArrangement = Arrangement.spacedBy(Space.s12)) {
                        MainSquare(first.name, first.icon, first.onClick)
                        others.forEach { MainRow(it.name, it.icon, it.onClick, mark = it.mark) }
                    }
                },
            )
        }
    }
}

/**
 * The upright page (H1, since round 5): the [top] at the top, and the [places] in the [room] it leaves, which is
 * shared two parts over them and three under, so that the two doors stand a little above the middle, in the thumb's
 * reach. Where the room is small the parts shrink to the board's own margins, 12 over and 16 under, and the page
 * scrolls. Nothing is added under the places.
 */
@Composable
private fun Upright(room: Int, top: @Composable () -> Unit, places: @Composable () -> Unit) {
    Layout(
        contents = listOf(top, places),
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
    ) { (tops, doors), limits ->
        val loose = Constraints(minWidth = limits.maxWidth, maxWidth = limits.maxWidth)
        val head = tops.map { it.measure(loose) }
        val pair = doors.map { it.measure(loose) }
        val taken = head.sumOf { it.height } + pair.sumOf { it.height }
        val over = maxOf(Space.s12.roundToPx(), (room - taken) * PARTS_OVER / (PARTS_OVER + PARTS_UNDER))
        val whole = maxOf(room, taken + over + Space.s16.roundToPx())
        layout(limits.maxWidth, whole) {
            var y = 0
            head.forEach { placed ->
                placed.placeRelative(0, y)
                y += placed.height
            }
            y += over
            pair.forEach { placed ->
                placed.placeRelative(0, y)
                y += placed.height
            }
        }
    }
}

/** H1: the room around the two places is shared two parts over them and three under. */
private const val PARTS_OVER = 2
private const val PARTS_UNDER = 3

/** Whether a room of [width] by [height] puts the square beside the rows (the board's Z1). */
internal fun besideTheRows(width: Dp, height: Dp): Boolean =
    height < Size.shortHeightBelow && width >= Size.minWidth + Space.s12 + Measure.mainSquare

/**
 * Z1, for the page of two places: the square at the start, in its own size (the board's `.hsq`, 164), and the rows
 * 12 from it, each as high as a row is anywhere (72 at least), 10 apart, in the middle of the square's height.
 *
 * The board draws Z1 with three rows: the square 190 wide and as tall as the three, which share its height. One row
 * as tall as the square would be a second, wider square, and a square as low as one row is no square; so each keeps
 * the size the board gives it by itself (docs/design-requests.md, "Decided, not asked"). The square is never lower
 * than what stands beside it nor than its own words: where either needs more than 164, at any text size, it grows
 * to that, so its name is never cut and it does not lie down as a row here.
 */
@Composable
private fun PlacesSideBySide(first: MainPlace, others: List<MainPlace>) {
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(horizontal = Space.s16),
        horizontalArrangement = Arrangement.spacedBy(Space.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val beside = Modifier.width(Measure.mainSquare).heightIn(min = Measure.mainSquare).fillMaxHeight()
        PlaceSquare(first.name, first.icon, first.onClick, beside)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.s10)) {
            others.forEach { PlaceRow(it.name, it.icon, it.onClick, Modifier, it.mark) }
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
 * `mainRow`; its icon in a circle, its name in `title`, and its [mark] at the end. On air, the outline is `accentInk`
 * at 1.5.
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
        BasicText(name, style = AppTheme.text.title.copy(color = colors.text), modifier = Modifier.weight(1f))
        when (mark) {
            PlaceMark.None -> Unit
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
 * What the dock says aloud, from the caller's strings. [loading] is the play button's state while no sound comes;
 * [close] is the × at its end, which stops the sound and takes the dock away.
 */
data class DockLabels(val play: String, val pause: String, val close: String, val loading: String)

/**
 * The dock (the board's `.mp`, as ADR 0051 changed Q4b): the one slot at the bottom of a page for whichever sound
 * is playing, on the pages where that sound has its place. This is the recitation's; the radio's is [OnAirDock], in
 * the same frame ([DockFrame]): at least 56 high, on `bg` with a `line` outline, radius 16, with the second shadow
 * since it floats. A round button to play or pause (`text` with a `bg` icon), [title] in
 * `label` over [line] in `meta`, and close at its end ([ClosePlayer]), which stops the sound so that the dock goes.
 * A tap on the words opens the place that is playing.
 *
 * While the sound is being fetched ([loading]) a ring turns around the play button ([PlayButton]); with
 * [reducedMotion] it is still.
 *
 * A sound that failed says why in the second line, in [line]'s place, for as long as the dock stays ([problem]; the
 * design's answers of 30 December 2026, "A failure in the dock and in the player bar"). The sentence is whole, on as
 * many lines as it needs, and is said by itself to a screen reader when it comes. The button is then play, which
 * tries again, and no colour changes.
 */
@Composable
fun Dock(
    title: String,
    playing: Boolean,
    labels: DockLabels,
    onPlayPause: () -> Unit,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    line: String? = null,
    loading: Boolean = false,
    reducedMotion: Boolean = false,
    problem: String? = null,
) {
    val colors = AppTheme.colors
    DockFrame(modifier) {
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
            if (problem != null) {
                BasicText(
                    problem,
                    style = AppTheme.text.meta.copy(color = colors.textMuted),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            } else if (line != null) {
                BasicText(
                    line,
                    style = AppTheme.text.meta.copy(color = colors.textMuted),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        ClosePlayer(labels.close, onClose)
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

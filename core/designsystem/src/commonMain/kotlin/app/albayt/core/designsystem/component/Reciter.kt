package app.albayt.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Durations
import app.albayt.core.designsystem.tokens.Easings
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales

// A live as its reciter holds it (design v10 S3, S4): the bar over his Mushaf page and the foot under it. Each
// shows what it is given and decides nothing: the live's state, whether he is heard and what a press does are the
// screen's to pass on, and the service's behind it.

/**
 * A short fact of a live's bar with an icon before it, and what a screen reader hears in its place ([said]: a clock
 * and a number say nothing by themselves). [room] is the longest text it is expected to come to: its room is kept from
 * the start, so that a number that grows moves nothing.
 *
 * [words] stand in the place of [text] where the bar has room for them («لا أحد يستمع بعد» for a «٠», which alone reads
 * as nothing); [wordsRoom] is every one of them that may come. Whether there is room is decided by what may come and
 * not by what is there, so that the bar never changes its height when they give way to a number.
 */
class BarFact(
    val text: String,
    val said: String,
    val icon: AppIcon? = null,
    val room: String? = null,
    val words: String? = null,
    val wordsRoom: List<String> = emptyList(),
)

/**
 * The chat's button in a live's bar: [label], and [state] as a screen reader hears it («مفتوحة للجميع ، ٣ رسائل
 * جديدة»). [isOpen]: what it opens is open now. [hasNew]: something came that was not read.
 */
class BarChat(
    val label: String,
    val state: String,
    val isOpen: Boolean,
    val hasNew: Boolean,
    val onClick: () -> Unit,
)

/**
 * The bar over the reciter's page (the board's `.top` of S3 and S4, 50 at least, 6 above and below and 10 at its
 * sides): the live's [pill], how long it has been on air ([clock], in `label`), how many listen ([listeners], in
 * `meta` after the icon of people), the way to the [chat], and at its end the ⋯, which opens the way to end the live
 * ([more]).
 *
 * **The chat's button** is the board's chip with its icon alone, filled while what it opens is open; a dot in the
 * accent at its corner says that something came that was not read.
 *
 * A number of listeners that changes is lit in `text` and goes back to `textMuted` in one beat of the pill's dot: a
 * person came or went. Nothing moves, nothing sounds, and with less motion asked for it only changes.
 *
 * What does not fit beside the pill goes under it: a narrow phone, or large text. The ⋯ keeps its place at the end.
 *
 * **The bar is as tall in every state of the live,** since the page he reads from stands under it: the pill has the
 * room of the longest of [pills], the words it may come to say.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReciterTopBar(
    pill: @Composable () -> Unit,
    pills: List<String>,
    clock: BarFact,
    listeners: BarFact,
    chat: BarChat,
    more: TopBarBack,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = RECITER_BAR)
            .background(colors.bg)
            .padding(start = Space.s10, end = Space.s2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val large = AppTheme.text.label.copy(color = colors.text)
        val small = AppTheme.text.meta.copy(color = colors.textMuted)
        WordsWhereTheyFit(
            Modifier.weight(1f).padding(vertical = Space.s6),
            parts = {
                Unseen { pills.forEach { OnAirPill(it, still = true) } }
                Unseen { Fact(clock, large) }
                Unseen { Fact(listeners, small) }
                Unseen { Fact(listeners, small, inWords = true) }
            },
        ) { inWords ->
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Space.s10),
                verticalArrangement = Arrangement.spacedBy(Space.s2),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Box(contentAlignment = Alignment.CenterStart) {
                    Unseen { pills.forEach { OnAirPill(it, still = true) } }
                    pill()
                }
                Fact(clock, large)
                Fact(listeners, small, inWords = inWords, lit = colors.text)
            }
        }
        ChatChip(chat)
        IconButton(AppIcon.More, more.label, more.onClick)
    }
}

@Composable
private fun ChatChip(chat: BarChat) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.pill)
    val (fill, ink) = if (chat.isOpen) colors.text to colors.bg else colors.bg to colors.text
    TouchTarget(
        Modifier
            .semantics {
                contentDescription = chat.label
                stateDescription = chat.state
            }
            .tappable(shape, Role.Button, chat.onClick, ink = ink),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .heightIn(min = Measure.chip)
                    .background(fill, shape)
                    .border(Border.hairline, if (chat.isOpen) colors.text else colors.line, shape)
                    .padding(horizontal = Space.s12),
                contentAlignment = Alignment.Center,
            ) { Icon(AppIcon.Chat, contentDescription = null, tint = ink, size = Size.iconMini) }
            if (chat.hasNew) {
                // On the outline's own corner, parted from it by a ring of the page.
                Box(
                    Modifier.align(Alignment.TopEnd)
                        .background(colors.bg, CircleShape)
                        .padding(Border.ring)
                        .size(Space.s8)
                        .background(colors.accent, CircleShape),
                )
            }
        }
    }
}

/**
 * Lays out [content], told whether the last of the bar's facts may stand in its words: where they take no more lines
 * than its number does. [parts] are the facts as they flow, each as wide as it may come to be, with the last of them
 * twice: as its number, and in its words. They are measured and never shown.
 */
@Composable
private fun WordsWhereTheyFit(
    modifier: Modifier,
    parts: @Composable () -> Unit,
    content: @Composable (inWords: Boolean) -> Unit,
) = SubcomposeLayout(modifier) { constraints ->
    val wide = subcompose(BarSlot.Parts, parts).map { it.maxIntrinsicWidth(constraints.maxHeight) }
    val before = wide.dropLast(2)
    val (number, words) = wide.takeLast(2)
    val gap = Space.s10.roundToPx()
    val room = constraints.maxWidth
    // With something to spare for the words, since the figures of a clock are not all as wide.
    val inWords = lines(before + words, gap, room - gap) <= lines(before + number, gap, room) && words <= room
    val laid = subcompose(BarSlot.Content) { content(inWords) }.map { it.measure(constraints) }
    layout(laid.maxOf { it.width }, laid.maxOf { it.height }) { laid.forEach { it.placeRelative(0, 0) } }
}

private enum class BarSlot { Parts, Content }

/** How many lines parts this [wide] take in the [room], [gap] apart, as they flow. */
private fun lines(wide: List<Int>, gap: Int, room: Int): Int {
    var lines = 1
    var end = 0
    wide.forEach { part ->
        if (end > 0 && end + gap + part > room) {
            lines++
            end = part
        } else {
            end += part + if (end > 0) gap else 0
        }
    }
    return lines
}

/** With [inWords], the fact in its words where it has them now; [lit] is what its text is lit in when it changes. */
@Composable
private fun Fact(fact: BarFact, style: TextStyle, inWords: Boolean = false, lit: Color = style.color) = Row(
    Modifier.clearAndSetSemantics { contentDescription = fact.said },
    horizontalArrangement = Arrangement.spacedBy(Space.s4),
    verticalAlignment = Alignment.CenterVertically,
) {
    if (fact.icon != null) Icon(fact.icon, contentDescription = null, tint = style.color, size = Size.iconSmall)
    val changed = changed(fact.text)
    Box {
        val rooms = listOfNotNull(fact.room) + if (inWords) fact.wordsRoom else emptyList()
        Unseen { rooms.forEach { BasicText(it, style = style, maxLines = 1) } }
        BasicText(
            fact.words?.takeIf { inWords } ?: fact.text,
            style = style,
            maxLines = 1,
            color = { lerp(style.color, lit, changed.value) },
        )
    }
}

/** 1 the moment [text] changes, and softly 0 again; always 0 with less motion asked for, and for the first text. */
@Composable
private fun changed(text: String): Animatable<Float, AnimationVector1D> {
    val lit = remember { Animatable(0f) }
    val last = remember { arrayOf(text) }
    val still = LocalReducedMotion.current
    LaunchedEffect(text) {
        if (last[0] == text) return@LaunchedEffect
        last[0] = text
        if (still) return@LaunchedEffect
        lit.snapTo(1f)
        lit.animateTo(0f, tween(Durations.onAirPulse, easing = Easings.leaving))
    }
    return lit
}

/** Takes the room of each of [content], one on another, and shows nothing of it to anyone. */
@Composable
private fun Unseen(content: @Composable () -> Unit) =
    Box(Modifier.drawWithContent { }.clearAndSetSemantics { }) { content() }

/** What the round button of the reciter's foot is: the pause of a recitation, or the play of a break. */
enum class ReciterAct {
    /** S3: a `text` circle of 64 with the two bars. */
    Pause,

    /** S4: an `accent` circle of 52 with the play. */
    Play,
}

/** A person's own microphone in their foot: how it looks, how loud it is, what a press does, and how it is in words. */
@Immutable
class OwnMicrophone(
    val look: MicrophoneLook,
    /** What a screen reader hears of its press: «أغلق الميكروفون». */
    val label: String,
    /** How it is, in a few words that are always there: «ميكروفونك مفتوح». */
    val said: String,
    /** Null where it can be neither opened nor closed now. */
    val onPress: (() -> Unit)?,
    /** Every one of the words it may come to say: their room is kept. */
    val room: List<String> = emptyList(),
    /** How loud the voice that is sent is now, from 0 to 1. Read while drawing and nowhere else. */
    val level: () -> Float = { 0f },
)

/**
 * The reciter's foot (the board's `.dock2` and `.bigb`; S3, S4): one round button that stops the recitation for a
 * break or goes on with it, its [label] beside it, and his own [microphone], one line that is its control. Under them
 * one [caption] in the middle.
 *
 * - **The button stands in the middle,** the microphone's line before it and its own words after it, as S3 draws
 *   them. **A break** ([ReciterAct.Play]) has the same places, so that the line is where his finger left it; S4 puts
 *   its play at the start, beside the break's places.
 * - **[places]:** in a break, the places he may be in ([FootPlaces]), in a row of their own over the button's. S4 has
 *   them beside its play; here they are over it, so that what stood in the foot while he recited stays where it was.
 * - **[passing]** is what is so for a moment, or what he has done himself (his sound is being joined, he is heard, he
 *   closed his microphone): it stands in the caption's own place, in `text`, so that the foot is no taller for it and
 *   nothing over it moves or is covered.
 * - **[notice]** stands over both, in the foot's own room: what the reciter must know, and may have to answer.
 * - **From large text (150%)** the button is in the middle and the words go under it, whole.
 * - **[short]:** on a short screen the caption is not drawn, and the pause is as small as the play. Such a screen is
 *   mostly a wide one: at large text too the words stay at the button's sides, where they are whole there.
 *
 * A button that is off ([enabled] false: its press is on its way) keeps its look and says that it cannot be pressed.
 */
@Composable
fun ReciterFoot(
    act: ReciterAct,
    label: String,
    onAct: () -> Unit,
    microphone: OwnMicrophone,
    modifier: Modifier = Modifier,
    caption: String? = null,
    passing: String? = null,
    enabled: Boolean = true,
    short: Boolean = false,
    places: (@Composable () -> Unit)? = null,
    notice: (@Composable () -> Unit)? = null,
) {
    val colors = AppTheme.colors
    Column(modifier.fillMaxWidth().background(colors.bg)) {
        Divider()
        Column(
            Modifier.fillMaxWidth().padding(start = Space.s14, end = Space.s14, top = Space.s8, bottom = Space.s12),
            verticalArrangement = Arrangement.spacedBy(Space.s8),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            notice?.invoke()
            places?.invoke()
            val words = AppTheme.text.label.copy(color = colors.text, textAlign = TextAlign.Center)
            // The play is smaller than the pause and stands in the pause's own room, so that nothing in the foot, and
            // nothing over it, moves from the one to the other.
            val button = @Composable {
                Box(Modifier.size(if (short) BIG_BUTTON_SMALL else BIG_BUTTON), Alignment.Center) {
                    BigButton(act, label, onAct, enabled, small = short || act == ReciterAct.Play)
                }
            }
            val large = LocalDensity.current.fontScale >= TextScales.large
            when {
                large && short -> AtItsSidesOrUnder({ Microphone(microphone) }, button, { Said(label, words) })
                large -> {
                    button()
                    Said(label, words)
                    Microphone(microphone)
                }
                else -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f), Alignment.Center) { Microphone(microphone) }
                    button()
                    Box(Modifier.weight(1f), Alignment.Center) { Said(label, words) }
                }
            }
            val line = AppTheme.text.caption.copy(textAlign = TextAlign.Center)
            when {
                passing != null -> BasicText(
                    passing,
                    style = line.copy(color = colors.text),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
                )
                caption != null && !short -> BasicText(caption, style = line.copy(color = colors.textMuted))
            }
        }
    }
}

@Composable
private fun Microphone(microphone: OwnMicrophone) = MicrophoneLine(
    look = microphone.look,
    level = microphone.level,
    label = microphone.label,
    words = microphone.said,
    onClick = microphone.onPress,
    room = microphone.room,
    still = LocalReducedMotion.current,
)

/**
 * The reciter's foot while nobody hears him and it does not mend by itself (engineering, 27 December 2026, after a
 * live he recited to nobody for 85 seconds; docs/design-requests.md, "Decided, not asked"). It takes the whole foot's
 * place, in the accent's own tint, so that it cannot be missed: the microphone crossed out in an `accent` circle,
 * [title] in `title`, why in [text], the one thing that mends it ([act]), and beside it what the foot's own button did
 * ([other]). A screen reader is told it over whatever it was saying.
 */
@Composable
fun UnheardFoot(
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    act: LiveAct? = null,
    other: LiveAct? = null,
) {
    val colors = AppTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .background(colors.accentTint)
            .padding(horizontal = Space.s14, vertical = Space.s14),
        verticalArrangement = Arrangement.spacedBy(Space.s12),
    ) {
        Row(
            Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Assertive },
            horizontalArrangement = Arrangement.spacedBy(Space.s12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(UNHEARD).background(colors.accent, CircleShape), Alignment.Center) {
                Icon(AppIcon.MicClosed, contentDescription = null, tint = colors.onAccent, size = GLYPH)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.s2)) {
                BasicText(title, style = AppTheme.text.title.copy(color = colors.onAccentTint))
                BasicText(text, style = AppTheme.text.label.copy(color = colors.onAccentTint))
            }
        }
        val first = act?.let { @Composable { at: Modifier -> Button(it.label, it.onClick, at, icon = it.icon) } }
        val second = other?.let {
            @Composable { at: Modifier -> Button(it.label, it.onClick, at, kind = ButtonKind.Secondary) }
        }
        val both = listOfNotNull(first, second)
        if (LocalDensity.current.fontScale >= TextScales.mid) {
            both.forEach { it(Modifier.fillMaxWidth()) }
        } else if (both.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s8)) { both.forEach { it(Modifier.weight(1f)) } }
        }
    }
}

/**
 * [button] in the middle with [before] and [after] at its sides, as long as each is whole in one line there; or else
 * [after] under it, and [before] under that.
 */
@Composable
private fun AtItsSidesOrUnder(
    before: @Composable () -> Unit,
    button: @Composable () -> Unit,
    after: @Composable () -> Unit,
) = Layout(listOf(before, button, after), Modifier.fillMaxWidth()) { (befores, buttons, afters), constraints ->
    val width = constraints.maxWidth
    val round = buttons.single().measure(Constraints())
    val side = (width - round.width) / 2
    val fit = (befores + afters).all { it.maxIntrinsicWidth(Constraints.Infinity) <= side }
    val room = Constraints(maxWidth = if (fit) side else width)
    val first = befores.single().measure(room)
    val last = afters.single().measure(room)
    if (fit) {
        val height = maxOf(round.height, first.height, last.height)
        layout(width, height) {
            first.placeRelative((side - first.width) / 2, (height - first.height) / 2)
            round.placeRelative(side, (height - round.height) / 2)
            last.placeRelative(width - side + (side - last.width) / 2, (height - last.height) / 2)
        }
    } else {
        val column = listOf(round, last, first)
        val gap = Space.s8.roundToPx()
        layout(width, column.sumOf { it.height } + gap * (column.size - 1)) {
            var top = 0
            column.forEach {
                it.placeRelative((width - it.width) / 2, top)
                top += it.height + gap
            }
        }
    }
}

/** A button's words, drawn beside it. The button says them itself, so a screen reader is not given them twice. */
@Composable
private fun Said(text: String, style: TextStyle) =
    BasicText(text, style = style, modifier = Modifier.clearAndSetSemantics { })

@Composable
private fun BigButton(act: ReciterAct, label: String, onAct: () -> Unit, enabled: Boolean, small: Boolean) {
    val colors = AppTheme.colors
    val (fill, ink) = when (act) {
        ReciterAct.Pause -> colors.text to colors.bg
        ReciterAct.Play -> colors.accent to colors.onAccent
    }
    val press = if (enabled) {
        Modifier.tappable(CircleShape, Role.Button, onAct, ink = ink)
    } else {
        Modifier.semantics {
            role = Role.Button
            disabled()
        }
    }
    Box(
        Modifier
            .size(if (small) BIG_BUTTON_SMALL else BIG_BUTTON)
            .background(fill, CircleShape)
            .semantics { contentDescription = label }
            .then(press),
    ) {
        // Filled, as the board draws both here and in the radio's dial.
        Canvas(Modifier.fillMaxSize()) { glyph(bars = act == ReciterAct.Pause, ink, GLYPH.toPx()) }
    }
}

/**
 * What the reciter must know at once, over his foot: that he is not heard, and why (docs/specs/screens/live.md, "The
 * reciter's page"). The warning's own line, said by itself to a screen reader the moment it comes, and under it the
 * one thing that can be done, where there is one.
 */
@Composable
fun NotHeardNotice(text: String, modifier: Modifier = Modifier, act: LiveAct? = null) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.s4)) {
        WarningLine(text, Modifier.semantics { liveRegion = LiveRegionMode.Assertive }, icon = AppIcon.MicClosed)
        if (act != null) {
            Button(act.label, act.onClick, Modifier.fillMaxWidth(), kind = ButtonKind.Secondary, icon = act.icon)
        }
    }
}

/**
 * One line on the page's paper, over its page bar (the board's `.pgc`; S4's «البقرة ١٥٣ معروضة للمستمعين. اضغط آية
 * أخرى لتعرضها.»): in `caption` and the page's quiet colour, in the middle.
 */
@Composable
fun PageCaption(text: String, modifier: Modifier = Modifier) = BasicText(
    text,
    style = AppTheme.text.caption.copy(color = AppTheme.page.muted, textAlign = TextAlign.Center),
    modifier = modifier.fillMaxWidth().padding(horizontal = Space.screenGutter).padding(bottom = Space.s6),
)

/** S3's `.top`: at least this tall. */
private val RECITER_BAR: Dp = 50.dp

/** `.bigb` and `.bigb.sm`: the pause of a recitation, and the play of a break. */
private val BIG_BUTTON: Dp = 64.dp
private val BIG_BUTTON_SMALL: Dp = 52.dp

/** The crossed microphone's circle, while nobody hears him: seen from an arm's length. */
private val UNHEARD: Dp = 56.dp

/** The box of 24 the board draws its two marks in, as large as it draws it in both circles. */
private val GLYPH: Dp = 28.dp

package app.albayt.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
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
 */
class BarFact(val text: String, val said: String, val icon: AppIcon? = null, val room: String? = null)

/**
 * The bar over the reciter's page (the board's `.top` of S3 and S4, 50 at least, 6 above and below and 10 at its
 * sides): the live's [pill], how long it has been on air ([clock], in `label`), how many listen ([listeners], in
 * `meta` after the icon of people), and at its end the ⋯, which opens the way to end the live ([more]).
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
        FlowRow(
            Modifier.weight(1f).padding(vertical = Space.s6),
            horizontalArrangement = Arrangement.spacedBy(Space.s10),
            verticalArrangement = Arrangement.spacedBy(Space.s2),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Box(contentAlignment = Alignment.CenterStart) {
                Unseen { pills.forEach { OnAirPill(it, still = true) } }
                pill()
            }
            Fact(clock, AppTheme.text.label.copy(color = colors.text))
            Fact(listeners, AppTheme.text.meta.copy(color = colors.textMuted))
        }
        IconButton(AppIcon.More, more.label, more.onClick)
    }
}

@Composable
private fun Fact(fact: BarFact, style: TextStyle) = Row(
    Modifier.clearAndSetSemantics { contentDescription = fact.said },
    horizontalArrangement = Arrangement.spacedBy(Space.s4),
    verticalAlignment = Alignment.CenterVertically,
) {
    if (fact.icon != null) Icon(fact.icon, contentDescription = null, tint = style.color, size = Size.iconSmall)
    Box {
        if (fact.room != null) Unseen { BasicText(fact.room, style = style, maxLines = 1) }
        BasicText(fact.text, style = style, maxLines = 1)
    }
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
    /** How loud the voice that is sent is now, from 0 to 1. Read while drawing and nowhere else. */
    val level: () -> Float = { 0f },
)

/**
 * The reciter's foot (the board's `.dock2` and `.bigb`; S3, S4): one round button that stops the recitation for a
 * break or goes on with it, its [label] beside it, and his own [microphone] at the end. Under them one [caption] in
 * the middle.
 *
 * - **While reciting** ([ReciterAct.Pause]) the button stands in the middle, its words before it and the microphone
 *   after it. **In a break** ([ReciterAct.Play]) it stands at the start with its words beside it, in the room S4 gives
 *   to the break's three places, which are not built. The microphone stands at the same place in both.
 * - **The microphone's words** stand beside it where there is room for them; a screen reader has them in any case.
 * - **[passing]** is what is so for a moment, or what he has done himself (his sound is being joined, he is heard, he
 *   closed his microphone): it stands in the caption's own place, in `text`, so that the foot is no taller for it and
 *   nothing over it moves or is covered.
 * - **[notice]** stands over both, in the foot's own room: what the reciter must know, and may have to answer.
 * - **From large text (150%)** the two buttons are in the middle and the words go under them, whole.
 * - **[short]:** on a short screen the caption is not drawn, and the pause is as small as the play.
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
            val words = AppTheme.text.label.copy(color = colors.text)
            val button = @Composable { BigButton(act, label, onAct, enabled, small = short || act == ReciterAct.Play) }
            // The play is smaller than the pause and stands in the pause's own room, so that the foot is as tall in a
            // break as it is while reciting.
            val room = if (short) BIG_BUTTON_SMALL else BIG_BUTTON
            if (LocalDensity.current.fontScale >= TextScales.large) {
                Row(
                    Modifier.heightIn(min = room),
                    horizontalArrangement = Arrangement.spacedBy(Space.s24),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    button()
                    Microphone(microphone)
                }
                Said(label, words.copy(textAlign = TextAlign.Center))
                Said(microphone.said, AppTheme.text.meta.copy(color = colors.textMuted, textAlign = TextAlign.Center))
            } else {
                Row(
                    Modifier.heightIn(min = room),
                    horizontalArrangement = Arrangement.spacedBy(Space.s8),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (act == ReciterAct.Pause) {
                        Box(Modifier.weight(1f), Alignment.Center) {
                            Said(label, words.copy(textAlign = TextAlign.Center))
                        }
                        button()
                    } else {
                        button()
                        Box(Modifier.weight(PLAY_WORDS), Alignment.CenterStart) { Said(label, words) }
                    }
                    MicrophoneWithWords(microphone, Modifier.weight(1f))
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
private fun Microphone(microphone: OwnMicrophone) = MicrophoneButton(
    look = microphone.look,
    level = microphone.level,
    label = microphone.label,
    state = microphone.said,
    onClick = microphone.onPress,
    still = LocalReducedMotion.current,
)

/** The microphone at the end of its room, and its words before it where they fit in two lines. */
@Composable
private fun MicrophoneWithWords(microphone: OwnMicrophone, modifier: Modifier) =
    BoxWithConstraints(modifier, contentAlignment = Alignment.CenterEnd) {
        val words = maxWidth - MICROPHONE - Space.s8
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s8), verticalAlignment = Alignment.CenterVertically) {
            if (words >= MICROPHONE_WORDS * LocalDensity.current.fontScale) {
                val style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted, textAlign = TextAlign.End)
                Box(Modifier.weight(1f, fill = false)) { Said(microphone.said, style) }
            }
            Microphone(microphone)
        }
    }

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
            Box(Modifier.size(MICROPHONE).background(colors.accent, CircleShape), Alignment.Center) {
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

/** The least room of the microphone's words beside it: «ميكروفونك» in `meta`, at 100% of the text size. */
private val MICROPHONE_WORDS: Dp = 62.dp

/** In a break the button's words have this much of the room for each of the microphone's. */
private const val PLAY_WORDS = 1f

/** The box of 24 the board draws its two marks in, as large as it draws it in both circles. */
private val GLYPH: Dp = 28.dp

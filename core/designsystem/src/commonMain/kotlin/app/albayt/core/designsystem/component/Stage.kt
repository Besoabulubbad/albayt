package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales
import org.jetbrains.compose.resources.stringResource

// The stage of a live, as its screens draw it (design v10 L3a, L3c, L4b, Z7): the strip over the wheel, and the grid
// of everyone on it. Both draw people with [PersonCircle] and show what they are given: who is on the stage, who is
// heard and whose microphone is open are the service's to say.

/**
 * A person on the stage, as a circle shows them: the name they chose, and the number of their picture. [called] is what
 * is written beside the circle where that is not the name: «أنت» for whoever holds the phone (L4c), whose circle keeps
 * the letter of their name.
 */
@Immutable
class StagePerson(val name: String, val picture: Int? = null, val called: String = name)

/**
 * The stage as a strip (the board's `.stg`; L3a): who speaks now at its start, a circle of 40, their name in `label`
 * over one [line] in `meta` («يقرأ الآن», «يتحدث الآن»); then up to four of the [others] as circles of 32 that
 * overlap by 8; then [more] («+٤») in a circle of its own when the stage holds more. It is at least 48 high and
 * keeps 16 from the screen's sides, with 10 under it.
 *
 * - **[voice]:** how the speaker's voice stands. While they are heard, their ring and the four bars of a sound after
 *   the line, both living with its loudness where it is given; a stage nobody is heard on has neither, and a reciter
 *   who is away is faded.
 * - **[mic]:** the mark of the speaker's microphone on their circle (the board's `.mc`), where it is worth saying: a
 *   reciter who closed his own while he recites.
 * - **[quiet]:** the others are drawn muted (`.avs.mt`): "during the recitation only the reciter is heard" (L3a).
 * - **[compact]** (`.stg.two`; L4b, with the keyboard up): one outlined pill, 44 high, with no line under the name.
 * - **From large text (150%)** the others go under the speaker, in from the start by the speaker's circle and its
 *   gap (Z7: "the small circles move under the speaker").
 * - **A tap opens everyone** ([onOpen]; L3c). The strip is then one button, and a screen reader hears [said]: who
 *   speaks, and how many are on the stage, in the screen's words. Without [onOpen] it is heard the same and is not
 *   a button.
 */
@Composable
fun StageStrip(
    speaker: StagePerson,
    line: String,
    others: List<StagePerson>,
    said: String,
    modifier: Modifier = Modifier,
    more: String? = null,
    voice: PersonVoice = PersonVoice.Heard(),
    quiet: Boolean = false,
    compact: Boolean = false,
    mic: PersonMic? = null,
    onOpen: (() -> Unit)? = null,
) {
    val colors = AppTheme.colors
    val heard = voice as? PersonVoice.Heard
    val under = !compact && LocalDensity.current.fontScale >= TextScales.large
    val shape = RoundedCornerShape(if (compact) Radius.pill else Radius.option)
    val frame = if (compact) {
        Modifier
            .heightIn(min = STRIP_COMPACT)
            .border(Border.hairline, colors.lineSoft, shape)
            .padding(horizontal = Space.s6, vertical = Space.s4)
    } else {
        Modifier.heightIn(min = Size.tapTarget)
    }
    val press = if (onOpen != null) Modifier.tappable(shape, Role.Button, onOpen) else Modifier
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = Space.screenGutter, end = Space.screenGutter, bottom = Space.s10)
            // The press is the outer of the two: what clears the strip's own words must not clear its button.
            .then(press)
            .clearAndSetSemantics { contentDescription = said }
            .then(frame),
        verticalArrangement = Arrangement.spacedBy(Space.s6, Alignment.CenterVertically),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(if (compact) Space.s8 else Space.s10),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The ring is drawn outside the circle's own size: the strip leaves it the room.
            PersonCircle(
                speaker.name,
                Modifier.padding(if (compact) Space.s2 else Space.s4),
                speaker.picture,
                if (compact) PersonCircleSize.Small else PersonCircleSize.Medium,
                voice = voice,
                mic = mic,
            )
            Column(Modifier.weight(1f)) {
                BasicText(
                    speaker.called,
                    style = AppTheme.text.label.copy(color = colors.text),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!compact) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Space.s4),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText(line, style = AppTheme.text.meta.copy(color = colors.textMuted))
                        if (heard != null) OnAirBars(loudness = heard.loudness)
                    }
                }
            }
            if (compact && heard != null) OnAirBars(loudness = heard.loudness)
            if (!under) StageOthers(others, more, quiet)
        }
        if (under) StageOthers(others, more, quiet, Modifier.padding(start = STRIP_UNDER))
    }
}

/** The others on the stage: up to four circles of 32 that overlap by 8, then «+n». */
@Composable
private fun StageOthers(others: List<StagePerson>, more: String?, quiet: Boolean, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    if (others.isEmpty() && more == null) return
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(-STRIP_OVERLAP)) {
        others.take(STRIP_OTHERS).forEach { person ->
            // Each stands on the page's own ground, so the one before it does not show through.
            Box(Modifier.background(colors.bg, CircleShape)) {
                PersonCircle(person.name, picture = person.picture, size = PersonCircleSize.Small, quiet = quiet)
            }
        }
        if (more != null) {
            Box(
                Modifier
                    .size(Measure.avatarSmall)
                    .background(colors.surface, CircleShape)
                    .border(Border.hairline, colors.lineSoft, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    more,
                    style = AppTheme.text.captionStrong.copy(
                        color = colors.textMuted,
                        fontSize = heldSize(MORE_DIGITS),
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * A person in the grid of the stage: who they are, their [role] where they hold one, how their microphone stands
 * ([mic], with [micSaid] as a screen reader hears it: «الميكروفون مفتوح», «الميكروفون مغلق»), and how their voice
 * stands now ([voice]). [now] is what they do while they are heard, in the screen's words («يقرأ الآن»,
 * «يتحدث الآن»): it is written under their name for as long as it is so, and it is their state to a screen reader in
 * the place of the microphone's. With [onClick] the person can be acted on from here (M5).
 */
@Immutable
class StageSeat(
    val person: StagePerson,
    val mic: PersonMic,
    val micSaid: String,
    val role: PersonRole? = null,
    val voice: PersonVoice = PersonVoice.Still,
    val now: String? = null,
    val onClick: (() -> Unit)? = null,
)

/**
 * Everyone on the stage (the board's `.sg`; L3c): three in a row, up to nine. Each is a circle of 52 with the mark
 * of their microphone, their name in `label` under it, and under that their role in `caption`, in the role's own
 * word for everyone who holds it; a person with no role keeps the line's room, so the rows stay level. The one who
 * is heard has the ring, and in that line, in `accentInk`, what they do now ([StageSeat.now]) for as long as they
 * are heard: the ring is said in words too. Their role stands there again when they are quiet, and a screen reader
 * hears it all the while.
 *
 * [five]: five in a row, as the reciter's room draws them (`.sg.five`; S5), with circles of 40 and the names alone
 * under them: the circle says the role to a screen reader. From large text (150%) it is three again.
 *
 * A screen reader hears each person as one thing: the name, the role, and as their state that they are heard, or
 * else how their microphone stands. A person who can be acted on is a button, at least 48 to touch.
 */
@Composable
fun StageGrid(seats: List<StageSeat>, modifier: Modifier = Modifier, five: Boolean = false) {
    val close = five && LocalDensity.current.fontScale < TextScales.large
    val columns = if (close) GRID_COLUMNS_CLOSE else GRID_COLUMNS
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(if (close) Space.s10 else Space.s14)) {
        seats.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(if (close) Space.s2 else Space.s6)) {
                row.forEach { seat -> StageCell(seat, close, Modifier.weight(1f)) }
                repeat(columns - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun StageCell(seat: StageSeat, close: Boolean, modifier: Modifier) {
    val colors = AppTheme.colors
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.s2),
    ) {
        PersonCircle(
            name = seat.person.name,
            // The ring and the mark are drawn outside the circle's own size. A circle of 40 that can be pressed has 48
            // of room, and one that cannot takes as much, so that the names under them stand in one line.
            modifier = if (close && seat.onClick == null) Modifier.padding(Space.s8) else Modifier.padding(Space.s4),
            picture = seat.person.picture,
            size = if (close) PersonCircleSize.Medium else PersonCircleSize.Large,
            voice = seat.voice,
            mic = seat.mic,
            // Whoever is heard is said to be: an open microphone alone is not a voice.
            said = PersonSaid(seat.role, seat.now ?: seat.micSaid),
            onClick = seat.onClick,
        )
        // The circle has said the name and the role: the words under it are for the eye.
        Column(Modifier.clearAndSetSemantics { }, horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText(
                seat.person.name,
                style = AppTheme.text.label.copy(color = colors.text, textAlign = TextAlign.Center),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!close) {
                BasicText(
                    seat.now ?: seat.role?.let { stringResource(it.word) }.orEmpty(),
                    style = AppTheme.text.caption.copy(
                        color = if (seat.now != null) colors.accentInk else colors.textMuted,
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** `.stg.two`: the strip in one line is this tall. */
private val STRIP_COMPACT: Dp = 44.dp

/** `.avs .av`: each small circle lies this far over the one before it. */
private val STRIP_OVERLAP: Dp = 8.dp

/** `.big .stg .avs`: under the speaker, the others start this far in. */
private val STRIP_UNDER: Dp = 50.dp

/** L3a: "up to four others, then «+٤»". */
private const val STRIP_OTHERS = 4

/** `.av.more`: its digits are 11 and do not grow with the text, so that they stay inside their circle. */
private const val MORE_DIGITS = 11f

/** `.sg`: three in a row. */
private const val GRID_COLUMNS = 3

/** `.sg.five`. */
private const val GRID_COLUMNS_CLOSE = 5

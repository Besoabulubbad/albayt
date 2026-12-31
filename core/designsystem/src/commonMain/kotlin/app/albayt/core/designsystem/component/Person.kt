package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.person.Picture
import app.albayt.core.designsystem.person.PictureDisc
import app.albayt.core.designsystem.resources.Res
import app.albayt.core.designsystem.resources.person_role_moderator
import app.albayt.core.designsystem.resources.person_role_owner
import app.albayt.core.designsystem.resources.person_role_reciter
import app.albayt.core.designsystem.resources.person_role_senior_moderator
import app.albayt.core.designsystem.tokens.BoardMeasure
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Shares
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextRoles
import app.albayt.core.designsystem.tokens.TextScales
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * How large a person's circle is (the board's `.av.s`, `.av`, `.av.l`; design answers, "Profile pictures", as
 * corrected in round 3): a picture fills the circle its letter had.
 */
enum class PersonCircleSize {
    /** 20: whose message is answered, in the box that says so (`measure.avatarMini`, L4a). */
    Mini,

    /** 32: in the chat, in a list of people, and for the others on the stage. */
    Small,

    /** 40: who is speaking, the main page's head, and the row «حرف اسمك». */
    Medium,

    /** 52: in حسابي, on a person's page, and in the grid of everyone in a live. */
    Large,
}

/**
 * The small mark on a circle that says how the person's microphone stands (the board's `.mc`, on the grids of L3c
 * and S5): [Open], a disc of `accent` with the microphone in `onAccent`; [Closed], a disc of `bg` with a `lineSoft`
 * outline and the crossed microphone in `textMuted`. The two differ by their drawing, not by colour alone.
 */
enum class PersonMic { Open, Closed }

/**
 * A role, as its tag says it: «قارئ», «مشرف», «مشرف أول» or «مشرف عام» (A1b's caption; ADR 0040's levels, with the
 * owners of ADR 0041, whom no word on a screen names so since 27 December 2026). A member and a visitor hold none and
 * have no tag. The first owner's tag is an owner's: the board draws no other. A role is named as a role, in the same
 * words for everyone who holds it, never as a description of the person: no «مشرفة», whatever the board writes (the
 * owner, 26 December 2026).
 */
enum class PersonRole(internal val word: StringResource) {
    Reciter(Res.string.person_role_reciter),
    Moderator(Res.string.person_role_moderator),
    SeniorModerator(Res.string.person_role_senior_moderator),
    Owner(Res.string.person_role_owner),
}

/**
 * What a screen reader is told of a circle that stands by itself, with no words beside it that name the person
 * (the small circles of the stage, the grid of everyone in a live): the person's name, then their [role] in its
 * tag's word, and [state] as the circle's state, in the screen's own words («يتحدث الآن», that a microphone is open
 * or closed, that a hand is raised).
 */
@Immutable
data class PersonSaid(val role: PersonRole? = null, val state: String? = null)

/**
 * A person's circle (the board's `.av`; A1d): the person's picture, or the first letter of the name they chose while
 * they have chosen none. It shows what it is given and decides nothing.
 *
 * - **A letter:** a `line` outline of 1 and no fill, the letter in `text` at weight 500: 14 in a circle of 40 and 12
 *   in one of 32, growing with the text as far as 130% and no further, so that it stays inside its circle; 17 in
 *   one of 52, which does not grow with the text, as the board draws it.
 * - **A picture** ([picture], the number the account keeps): it fills the circle, with a hairline of `lineSoft` just
 *   inside its edge where the letter's outline was. A number no picture has shows the letter.
 * - **Heard** ([voice], [PersonVoice.Heard]; `.av.sp`): a ring of `accent`, `border.ring` wide, around the circle and
 *   `border.ring` away from it, the gap in `bg`. The letter's outline turns to `text`. The ring is drawn outside
 *   the circle's own size, as the board's is: what stands around the circle leaves it room.
 * - **As loud as they are** (its loudness; K7): a second ring of `accentTint` outside the first, which grows with the
 *   voice from nothing to `measure.voiceRing` (4), and rests with it. It takes the loudness as it was
 *   measured, eases it itself ([easedVoice]) and composes nothing. With reduced motion it is not drawn: the ring says
 *   who is heard.
 * - **Lost** ([PersonVoice.Lost]; L3k, K7): a person whose connection dropped and who is waited for. The circle is
 *   faded to `share.faded`, a letter as a quiet one, with no ring and no microphone's mark: how it stands is not
 *   known. The words beside it say it.
 * - **Quiet** ([quiet]; `.avs.mt`, the others on the stage while only the reciter is heard): the letter in
 *   `textMuted` and its outline in `lineSoft`. A picture stays as it is.
 * - **The microphone** ([mic]; `.mc`): the mark at the circle's lower corner on the start side, a little outside
 *   it. The board draws it on the circles of 52 and of 40.
 * - **The reciter, and a raised hand:** the board draws nothing on a circle for either. Who recites is said by the
 *   ring while they recite and by the role's word beside or under the name; a raised hand is a row of the
 *   moderator's list (M5).
 * - **A screen reader** is told nothing by a circle whose row or message already names the person. Standing by
 *   itself it is given [said], and says the name, the role and the state. With [onClick] it is a button, at least
 *   48 to touch, and is always given [said]: a button says what it is.
 */
@Composable
fun PersonCircle(
    name: String,
    modifier: Modifier = Modifier,
    picture: Int? = null,
    size: PersonCircleSize = PersonCircleSize.Medium,
    voice: PersonVoice = PersonVoice.Still,
    quiet: Boolean = false,
    mic: PersonMic? = null,
    said: PersonSaid? = null,
    onClick: (() -> Unit)? = null,
) {
    val role = said?.role?.let { stringResource(it.word) }
    val spoken = said?.let { heardTogether(listOfNotNull(name, role)) }
    val words = if (said == null) {
        Modifier
    } else {
        Modifier.semantics {
            if (spoken != null) contentDescription = spoken
            said.state?.let { stateDescription = it }
        }
    }
    val diameter = size.diameter
    // What is drawn is never read out: the letter is not the person's name.
    val drawing: @Composable () -> Unit = {
        Box(Modifier.size(diameter).clearAndSetSemantics { }) {
            val lost = voice == PersonVoice.Lost
            val heard = voice as? PersonVoice.Heard
            val loudness = heard?.loudness
            if (loudness != null && !LocalReducedMotion.current) VoiceRing(diameter, loudness)
            Circle(firstLetter(name), Picture.of(picture), diameter, size.letter(), heard != null, quiet || lost, lost)
            if (mic != null && !lost) MicMark(mic, diameter, size.micOutside)
        }
    }
    if (onClick == null) {
        Box(modifier.then(words)) { drawing() }
    } else {
        TouchTarget(modifier.then(words).tappable(CircleShape, Role.Button, onClick), drawing)
    }
}

/**
 * The circle itself, [diameter] across: [picture], or [letter] in [style] while there is none. [ringed], it has the
 * ring of `accent` around it (who is heard; the chosen picture of the picker). [faded], its picture is.
 */
@Composable
internal fun Circle(
    letter: String,
    picture: Picture?,
    diameter: Dp,
    style: TextStyle,
    ringed: Boolean = false,
    quiet: Boolean = false,
    faded: Boolean = false,
) {
    val colors = AppTheme.colors
    val ring = if (ringed) Modifier.ring(gap = colors.bg, ring = colors.accent) else Modifier
    if (picture != null) {
        val shows = if (faded) Modifier.alpha(Shares.faded) else Modifier
        PictureDisc(picture, diameter, shows.then(ring).border(Border.hairline, colors.lineSoft, CircleShape))
    } else {
        val outline = when {
            ringed -> colors.text
            quiet -> colors.lineSoft
            else -> colors.line
        }
        Box(ring.size(diameter).border(Border.hairline, outline, CircleShape), contentAlignment = Alignment.Center) {
            BasicText(
                text = letter,
                style = style.copy(color = if (quiet) colors.textMuted else colors.text, textAlign = TextAlign.Center),
                maxLines = 1,
                // A letter's line may be taller than a small circle: it keeps its middle, and is not pushed down.
                modifier = Modifier.wrapContentSize(unbounded = true),
            )
        }
    }
}

/**
 * The voice of a person who is heard, around their ring: soft, and as wide as [loudness], eased, says. It is a layer of
 * its own, so that a voice draws this again and nothing else of the page.
 */
@Composable
private fun VoiceRing(diameter: Dp, loudness: () -> Float) {
    val tint = AppTheme.colors.accentTint
    val shown = easedVoice(loudness)
    Spacer(
        Modifier.size(diameter).graphicsLayer().drawBehind {
            val level = shown()
            if (level > 0f) {
                // From under the ring of `accent`, so that the two are one drawing at any width, and never inside it: a
                // circle with a letter has no ground of its own, and would fill with the voice.
                val inner = size.minDimension / 2 + Border.ring.toPx() * UNDER_THE_RING
                val outer = size.minDimension / 2 + Border.ring.toPx() * 2 + VOICE_RING.toPx() * level
                drawCircle(tint, (inner + outer) / 2, style = Stroke(outer - inner))
            }
        },
    )
}

/** From the circle's edge to the middle of the ring around it, in the ring's own width: its gap, and half of it. */
private const val UNDER_THE_RING = 1.5f

/** How far the loudest voice reaches outside the ring of who speaks (K7). */
internal val VOICE_RING: Dp = Measure.voiceRing

/** `.av.sp`: [ring], `border.ring` wide, outside the circle, with as much of [gap] between the two. */
private fun Modifier.ring(gap: Color, ring: Color): Modifier = drawBehind {
    val width = Border.ring.toPx()
    val radius = size.minDimension / 2
    drawCircle(gap, radius + width / 2, style = Stroke(width))
    drawCircle(ring, radius + width + width / 2, style = Stroke(width))
}

/**
 * `.mc`: the microphone's mark, a disc of 20 with an icon of 12. It stands at the lower corner of a circle of
 * [diameter] on the start side, [outside] it sideways and 4 below it, and takes no room of its own.
 */
@Composable
private fun MicMark(mic: PersonMic, diameter: Dp, outside: Dp) {
    val colors = AppTheme.colors
    val open = mic == PersonMic.Open
    val side = BoardMeasure.micMark
    Box(
        modifier = Modifier
            .layout { measurable, _ ->
                val mark = measurable.measure(Constraints())
                layout(0, 0) {
                    mark.placeRelative(
                        x = -outside.roundToPx(),
                        y = (diameter + BoardMeasure.micMarkBelow - side).roundToPx(),
                    )
                }
            }
            .requiredSize(side)
            .background(if (open) colors.accent else colors.bg, CircleShape)
            .border(Border.hairline, if (open) colors.accent else colors.lineSoft, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon = if (open) AppIcon.MicOpen else AppIcon.MicClosed,
            contentDescription = null,
            tint = if (open) colors.onAccent else colors.textMuted,
            size = BoardMeasure.micMarkIcon,
        )
    }
}

private val PersonCircleSize.diameter: Dp
    get() = when (this) {
        PersonCircleSize.Mini -> Measure.avatarMini
        PersonCircleSize.Small -> Measure.avatarSmall
        PersonCircleSize.Medium -> Measure.avatar
        PersonCircleSize.Large -> Measure.avatarLarge
    }

/** How far the microphone's mark stands outside a circle of this size, sideways. */
private val PersonCircleSize.micOutside: Dp
    get() = if (this == PersonCircleSize.Large) BoardMeasure.micMarkBeside else BoardMeasure.micMarkBesideSmall

/** The letter's style in a circle of this size. */
@Composable
private fun PersonCircleSize.letter(): TextStyle = when (this) {
    PersonCircleSize.Mini -> letterOf20()
    PersonCircleSize.Small -> letterOf32()
    PersonCircleSize.Medium -> letterOf40()
    PersonCircleSize.Large -> letterOf52()
}

/** The letter of a circle of 20: `captionStrong` (11, 500), at that size whatever the text size (`.av.xs`). */
@Composable
internal fun letterOf20(): TextStyle =
    AppTheme.text.captionStrong.copy(fontSize = heldSize(TextRoles.captionStrong.sizeSp))

/** The letter of a circle of 32: `metaStrong` (12, 500), growing with the text as far as 130%. */
@Composable
internal fun letterOf32(): TextStyle = AppTheme.text.metaStrong.heldInItsCircle()

/** The letter of a circle of 40: `button` (14, 500), growing with the text as far as 130%. */
@Composable
internal fun letterOf40(): TextStyle = AppTheme.text.button.heldInItsCircle()

/** The letter of a circle of 52: `count` (17, 500), at that size whatever the text size (`.av.l{font-size:17px}`). */
@Composable
internal fun letterOf52(): TextStyle = AppTheme.text.count.copy(fontSize = heldSize(TextRoles.count.sizeSp))

/**
 * A circle keeps its size, so its letter stops growing at 130% (`textScale.mid`), as the other words inside a
 * drawing of a fixed size do: beyond it a letter of 12 would be 24 in a circle of 32, and leave it.
 */
@Composable
private fun TextStyle.heldInItsCircle(): TextStyle {
    val held = (TextScales.mid / LocalDensity.current.fontScale).coerceAtMost(1f)
    return copy(fontSize = fontSize * held)
}

/** A text size of [sp] that does not grow with the person's text size. */
@Composable
internal fun heldSize(sp: Float): TextUnit = with(LocalDensity.current) { sp.dp.toSp() }

/**
 * The letter a circle shows for [name]: its first letter, with the marks written over it, as a capital where the
 * script has one. What is not a letter or a digit is passed over (a space, a mark, a drawing), and a name with no
 * letter gives none: the circle is then empty.
 */
internal fun firstLetter(name: String): String {
    val start = name.indexOfFirst { it.isLetterOrDigit() }
    if (start < 0) return ""
    var end = start + 1
    while (end < name.length && name[end].category in MARKS) end++
    return name.substring(start, end).uppercase()
}

private val MARKS =
    setOf(CharCategory.NON_SPACING_MARK, CharCategory.ENCLOSING_MARK, CharCategory.COMBINING_SPACING_MARK)

/** [pieces] as a screen reader hears them, one after the other, in the language of the pages. */
@Composable
@ReadOnlyComposable
internal fun heardTogether(pieces: List<String>): String = AppFormatter(LocalAppLanguage.current).heard(pieces)

/**
 * A tag (the board's `.tag`): a small pill in `accentTint` with its words in `onAccentTint`, in `captionStrong`,
 * 2 above and below and 8 at its sides. It grows with the text. Beside a name it says the person's role
 * ([RoleTag]); the moderator's list of reports uses it for a count (M7).
 */
@Composable
fun Tag(text: String, modifier: Modifier = Modifier, toThisPerson: Boolean = false) {
    val colors = AppTheme.colors
    BasicText(
        text = text,
        style = AppTheme.text.captionStrong.copy(color = if (toThisPerson) colors.onAccent else colors.onAccentTint),
        maxLines = 1,
        modifier = modifier
            .background(if (toThisPerson) colors.accent else colors.accentTint, RoundedCornerShape(Radius.pill))
            .padding(horizontal = Space.s8, vertical = Space.s2),
    )
}

/**
 * A role's tag beside a name (A1b, O3, O4, L4a): [role] in the board's word for it, the same word for everyone who
 * holds it. Whether a person holds a role is the service's to say; this shows the one it is given.
 */
@Composable
fun RoleTag(role: PersonRole, modifier: Modifier = Modifier) = Tag(stringResource(role.word), modifier)

package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.BoardMeasure
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales

/**
 * Two cards side by side (the board's `.grid2`; the ذِكر page, W2c): two equal columns 8 apart, 16 from the
 * screen's sides, both as tall as the taller one. From large text (150%) they stand one over the other, each as
 * wide as the page (design answers, sizes: "Cards that sit side by side go one under the other"). [first] is at
 * the start side, and on top.
 */
@Composable
fun CardPair(first: @Composable () -> Unit, second: @Composable () -> Unit, modifier: Modifier = Modifier) {
    Layout(
        content = {
            // A card fills the room its place is given, so the two end on one line.
            Box(propagateMinConstraints = true) { first() }
            Box(propagateMinConstraints = true) { second() }
        },
        modifier = modifier.fillMaxWidth().padding(horizontal = Space.screenGutter),
    ) { (one, two), constraints ->
        val width = constraints.maxWidth
        val gap = Space.cardGap.roundToPx()
        if (fontScale >= TextScales.large) {
            val whole = Constraints.fixedWidth(width)
            val over = one.measure(whole)
            val under = two.measure(whole)
            layout(width, over.height + gap + under.height) {
                over.placeRelative(0, 0)
                under.placeRelative(0, over.height + gap)
            }
        } else {
            val column = (width - gap) / 2
            val height = maxOf(one.minIntrinsicHeight(column), two.minIntrinsicHeight(column))
            val place = Constraints.fixed(column, height)
            val start = one.measure(place)
            val end = two.measure(place)
            layout(width, height) {
                start.placeRelative(0, 0)
                end.placeRelative(width - column, 0)
            }
        }
    }
}

/**
 * One card of a [CardPair] (the board's `.gcard`): a `surface` fill, radius `card`, 12 inside, at least 176 high.
 * [outlined], it has an outline of 1.5 in `accentInk`, drawn inside its edge (`.gcard.now`). With [onClick] the
 * whole card is one button, washed over its fill while pressed.
 */
@Composable
private fun PairCard(
    outlined: Boolean,
    modifier: Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.card)
    Column(
        modifier = modifier
            .heightIn(min = PAIR_CARD)
            .background(colors.surface, shape)
            .then(if (outlined) Modifier.border(Border.strong, colors.accentInk, shape) else Modifier)
            .then(if (onClick != null) Modifier.tappable(shape, Role.Button, onClick) else Modifier)
            .padding(Space.cardPadding),
        content = content,
    )
}

/** The first line of a card of the pair: its [title] in `meta`, after the on-air dot when [onAir], and its icon. */
@Composable
private fun PairCardHead(title: String, icon: AppIcon, onAir: Boolean, still: Boolean) {
    val colors = AppTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(Space.s8), verticalAlignment = Alignment.CenterVertically) {
        if (onAir) OnAirDot(still = still)
        BasicText(title, style = AppTheme.text.meta.copy(color = colors.textMuted), modifier = Modifier.weight(1f))
        Icon(icon, contentDescription = null, tint = colors.textMuted, size = Size.iconMedium)
    }
}

/** The next recitation at the foot of the daily reading's card: its sun's mark, and its name with its time. */
data class DailyCardNext(val icon: AppIcon?, val text: String)

/**
 * The daily reading's card on the ذِكر page (the board's «تلاوة اليوم» in W2 and W2c): its [title] in `meta` with
 * the sun's icon, and then one of two things.
 *
 * - **Before the reading is begun** ([first]): what the reading is in one line of `meta`, and «ابدأ» in `label` and
 *   the accent's ink.
 * - **After that** it always holds three things in the same places: the hizb in hand in `title` ([hizb], «الحزب
 *   ٣»), how far in `meta` ([progress], «٣ من ١٠ صفحات») over one mark for each page ([PageMarks]), and the [next]
 *   recitation with its time. With every recitation turned off the foot is empty, and the card keeps its size.
 *
 * It never says that a recitation was not read, and has no count of days. The whole card is one button
 * ([onOpen]); a screen reader hears [said] as that button's name. While the hizb is not known yet ([pages] of 0)
 * the marks' place stays empty.
 */
@Composable
fun DailyCard(
    title: String,
    hizb: String,
    progress: String,
    read: Int,
    pages: Int,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    next: DailyCardNext? = null,
    first: DailyCardFirst? = null,
    said: String? = null,
) {
    val colors = AppTheme.colors
    val spoken = if (said != null) Modifier.clearAndSetSemantics { contentDescription = said } else Modifier
    PairCard(outlined = false, modifier.semantics(mergeDescendants = true) {}, onClick = onOpen) {
        Column(Modifier.weight(1f).then(spoken)) {
            PairCardHead(title, AppIcon.DailyReading, onAir = false, still = true)
            Spacer(Modifier.weight(1f))
            if (first != null) {
                BasicText(
                    first.line,
                    style = AppTheme.text.meta.copy(color = colors.text),
                    modifier = Modifier.padding(bottom = Space.s8),
                )
                BasicText(first.begin, style = AppTheme.text.label.copy(color = colors.accentInk))
            } else {
                BasicText(hizb, style = AppTheme.text.title.copy(color = colors.text))
                BasicText(
                    progress,
                    style = AppTheme.text.meta.copy(color = colors.textMuted),
                    modifier = Modifier.padding(bottom = Space.s8),
                )
                Box(Modifier.fillMaxWidth().height(BoardMeasure.pageMark)) { PageMarks(read, pages) }
                DailyCardFoot(next)
            }
        }
    }
}

/** What the card says before the reading is begun: one [line], and the word that begins it. */
data class DailyCardFirst(val line: String, val begin: String)

/** The card's foot: the next recitation, 8 under the marks. Its room is kept while there is none. */
@Composable
private fun DailyCardFoot(next: DailyCardNext?) {
    val colors = AppTheme.colors
    Row(
        Modifier.padding(top = Space.s8),
        horizontalArrangement = Arrangement.spacedBy(Space.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (next?.icon != null) {
            Icon(next.icon, contentDescription = null, tint = colors.textMuted, size = Size.iconMini)
        }
        // An empty line keeps the foot's height, so the hizb stands where it stood.
        BasicText(next?.text.orEmpty(), style = AppTheme.text.meta.copy(color = colors.textMuted), maxLines = 1)
    }
}

/**
 * The radio's card on the ذِكر page (the board's «القرآن» in W2c, W2b and E3): [title] in `meta` with the radio's
 * icon, the small [Dial] that plays in place, the [station]'s name in `label` and one [line] under it in `meta`
 * («الآن: …» while it plays, «اضغط للاستماع» when it does not, «تحتاج اتصالًا» with no connection).
 *
 * The card only shows what it is given: [state] is the caller's, and so are the words.
 *
 * - **Playing:** the on-air dot before the title, and an outline of 1.5 in `accentInk` (`.gcard.now`). With [still]
 *   (reduced motion) the dot does not pulse.
 * - **Stopped, loading, off:** no dot and no outline; the dial shows which ([DialState]).
 * - **Two targets:** the dial's button plays or stops ([onDial]); the rest of the card opens the radio ([onOpen]).
 *   While the dial is off a touch on its button does nothing; the rest of the card still opens the radio.
 * - **A screen reader** hears the card as one button that says what plays (the title, the station and the line),
 *   and the dial's button apart from it, with [labels].
 */
@Composable
fun StationCard(
    title: String,
    station: String,
    line: String,
    state: DialState,
    labels: DialLabels,
    onDial: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    icon: AppIcon = AppIcon.OnAir,
    still: Boolean = false,
) {
    val colors = AppTheme.colors
    val playing = state == DialState.Playing
    PairCard(outlined = playing, modifier = modifier, onClick = onOpen) {
        PairCardHead(title, icon, onAir = playing, still = still)
        Dial(
            state = state,
            labels = labels,
            onClick = onDial,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = Space.s6, bottom = Space.s4),
            size = DialSize.Card,
            still = still,
        )
        BasicText(
            station,
            style = AppTheme.text.label.copy(color = colors.text, textAlign = TextAlign.Center),
            modifier = Modifier.fillMaxWidth(),
        )
        BasicText(
            line,
            style = AppTheme.text.meta.copy(color = colors.textMuted, textAlign = TextAlign.Center),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * The head of the radio's page (the board's R1): the [Dial], the [station]'s name in `title`, one [line] in `meta`
 * («على الهواء ، الآن: …»), and what comes [next] in `caption` («بعدها: …»), all centred, with 14 under them
 * before the page's rows.
 *
 * It only shows what it is given: [state] and every word are the caller's.
 *
 * - **Playing:** the on-air dot stands before [line]; with [still] (reduced motion) it does not pulse.
 * - **Loading:** the ring turns around the dial's button ([Dial]); the caller's [line] may say so in words.
 * - **Off** (no connection; design answers, point 24: "The dial is off. «الإذاعة تحتاج اتصالًا», with «أعد
 *   المحاولة»"): the dial faded, the words in [line]'s place, and [action] as an outlined button under them, where
 *   the board's E3 puts a way to try again: under the words that say what is missing.
 * - **A screen reader** hears the dial's button with [labels], then the lines as they are written. The words that
 *   stand with an [action] (what is missing, after a press that could not play) are said by themselves when they
 *   come. What is on air is never said by itself: it would be spoken over the recitation.
 */
@Composable
fun RadioHead(
    station: String,
    state: DialState,
    labels: DialLabels,
    onDial: () -> Unit,
    modifier: Modifier = Modifier,
    line: String? = null,
    next: String? = null,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    still: Boolean = false,
) {
    val colors = AppTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = Space.screenGutter, end = Space.screenGutter, bottom = Space.s14),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Dial(state, labels, onDial, Modifier.padding(vertical = Space.s8), DialSize.Page, still)
        BasicText(station, style = AppTheme.text.title.copy(color = colors.text, textAlign = TextAlign.Center))
        if (line != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Space.s8, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (state == DialState.Playing) OnAirDot(still = still)
                // Words that say what is missing come after a press: a screen reader hears them by themselves.
                val said = if (action != null) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier
                BasicText(
                    line,
                    style = AppTheme.text.meta.copy(color = colors.textMuted, textAlign = TextAlign.Center),
                    modifier = Modifier.weight(1f, fill = false).then(said),
                )
            }
        }
        if (next != null) {
            BasicText(
                next,
                style = AppTheme.text.caption.copy(color = colors.textMuted, textAlign = TextAlign.Center),
                modifier = Modifier.padding(top = Space.s2),
            )
        }
        if (action != null && onAction != null) {
            Button(action, onAction, Modifier.padding(top = Space.s10), ButtonKind.Secondary)
        }
    }
}

/**
 * A line that says how things stand, under the top bar (the board's `.sysl`; «لا اتصال الآن» in E3): centred words
 * in `meta`, 16 from the sides, 2 above and 6 below. It is words only and offers nothing to press.
 */
@Composable
fun SystemLine(text: String, modifier: Modifier = Modifier) {
    val style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted, textAlign = TextAlign.Center)
    if (!LocalBarsHold.current) {
        // What the caller says of the line (that it is said by itself, that it is a heading) is said of its words.
        BasicText(
            text,
            style = style,
            modifier = modifier
                .fillMaxWidth()
                .padding(start = Space.screenGutter, end = Space.screenGutter, top = Space.s2, bottom = Space.s6),
        )
        return
    }
    // Around a fitted page the line keeps its height, and its words take of the room over and under them.
    BarWords(
        words = listOf(AppTheme.text.meta),
        modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter),
        above = Space.s2,
        below = Space.s6,
    ) {
        BasicText(text, style = style, modifier = modifier.fillMaxWidth())
    }
}

/**
 * A card that says, where the content would be, why it is not there, with one way on (the board's E3, "the pattern
 * for every screen that needs a connection"): [title] in `label`, [text] in `meta` under it, and [action] as an
 * outlined button across the card («أعد المحاولة»). Plain words, no icon. Like every [Card], the caller gives it its
 * place and its sides. Without an [action] it is the words alone: nothing is missing that a press could bring (a
 * schedule with no live in it).
 */
@Composable
fun NoticeCard(
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = AppTheme.colors
    Card(modifier) {
        Column(Modifier.padding(bottom = Space.s2), verticalArrangement = Arrangement.spacedBy(Space.s2)) {
            BasicText(title, style = AppTheme.text.label.copy(color = colors.text))
            BasicText(text, style = AppTheme.text.meta.copy(color = colors.textMuted))
        }
        if (action != null && onAction != null) Button(action, onAction, Modifier.fillMaxWidth(), ButtonKind.Secondary)
    }
}

/** `.gcard`: a card of the pair is at least this tall, so the two keep their size whatever they hold. */
private val PAIR_CARD: Dp = 176.dp

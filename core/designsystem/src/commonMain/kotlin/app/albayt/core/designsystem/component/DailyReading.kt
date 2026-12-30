package app.albayt.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.BoardMeasure
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space

/**
 * The pages of a hizb as a row of marks (the board's `.drow`, T1): one for each page, [read] of them filled with
 * `accent`, the rest outlined in `line`, 8 high with 4 between them. They share the width they are given.
 *
 * It says nothing to a screen reader: the line beside it says the count in words.
 */
@Composable
fun PageMarks(read: Int, pages: Int, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Row(
        modifier.fillMaxWidth().clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(Space.s4),
    ) {
        repeat(pages.coerceAtLeast(0)) { index ->
            val filled = index < read
            Box(
                Modifier
                    .weight(1f)
                    .height(BoardMeasure.pageMark)
                    .then(
                        if (filled) {
                            Modifier.background(colors.accent, CircleShape)
                        } else {
                            Modifier.border(Border.hairline, colors.line, CircleShape)
                        },
                    ),
            )
        }
    }
}

/**
 * The hizb in hand at the head of the daily reading's page: its [name] in `title` («الحزب ٣»), its [PageMarks],
 * [progress] in `meta` («٣ من ١٠ صفحات»), [where] it lies in `caption` («البقرة ، من الصفحة ٢٢ إلى ٣١»), and the
 * page's one filled button, [action] («ابدأ», «تابع من الصفحة ٢٥»).
 *
 * The name is the page's heading for a screen reader. While the Mushaf's parts are still read ([pages] of 0) the
 * marks' place stays empty and nothing moves when they come.
 */
@Composable
fun HizbInHand(
    name: String,
    progress: String,
    where: String,
    read: Int,
    pages: Int,
    action: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Space.screenGutter)
            .background(colors.surface, RoundedCornerShape(Radius.card))
            .padding(Space.cardPadding),
        verticalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        BasicText(
            name,
            style = AppTheme.text.title.copy(color = colors.text),
            modifier = Modifier.semantics { heading() },
        )
        Box(Modifier.fillMaxWidth().height(BoardMeasure.pageMark)) { PageMarks(read, pages) }
        BasicText(progress, style = AppTheme.text.meta.copy(color = colors.text))
        BasicText(where, style = AppTheme.text.caption.copy(color = colors.textMuted))
        Button(action, onAction, Modifier.fillMaxWidth().padding(top = Space.s4))
    }
}

/**
 * The daily reading's bar in the Mushaf, where the player's bar stands (the board's `.dock`): [title] in `label`
 * («بقي ٨ صفحات من الحزب ٣»), one [line] in `meta` under it, and at its end one press in words, [action]
 * («توقّف هنا», «أتممت الحزب»).
 *
 * The words are said by themselves when they change, politely: a person who turns pages by ear hears how much is
 * left without leaving the page.
 */
@Composable
fun ReadingDock(title: String, line: String, action: String, onAction: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    DockFrame(modifier) {
        Column(
            Modifier
                .weight(1f)
                .padding(start = Space.s12, end = Space.s8, top = Space.s6, bottom = Space.s6)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        ) {
            BasicText(
                title,
                style = AppTheme.text.label.copy(color = colors.text),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            BasicText(
                line,
                style = AppTheme.text.meta.copy(color = colors.textMuted),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Button(action, onAction, kind = ButtonKind.Text)
    }
}

/** Where the sun stands against the horizon on an alarm's page. */
enum class SunAt {
    /** Before the light: the sun is under the horizon. */
    Under,

    /** At its rising or its setting: half of it is over the horizon. */
    On,

    /** After its rising: the whole of it is over the horizon. */
    Over,
}

/**
 * The sun against a line of horizon, for an alarm's page: a disc that is filled with `accent` where it is over the
 * horizon and only outlined in `line` where it is under it, so the three places of [SunAt] are told apart by shape
 * as well as by height. The horizon is one line in `line` across the drawing.
 *
 * It is not mirrored in right-to-left layouts, and says nothing to a screen reader: the words under it say whose
 * alarm it is.
 */
@Composable
fun SunHorizon(at: SunAt, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Canvas(modifier.fillMaxWidth().height(BoardMeasure.alarmSky).clearAndSetSemantics {}) {
        val radius = BoardMeasure.alarmSun.toPx() / 2
        val line = Border.hairline.toPx()
        val horizon = size.height - radius - line
        val centre = Offset(
            size.width / 2,
            when (at) {
                SunAt.Under -> horizon + radius * UNDER
                SunAt.On -> horizon
                SunAt.Over -> horizon - radius * OVER
            },
        )
        // Over the horizon the sun is whole; under it, its outline only.
        clipRect(0f, 0f, size.width, horizon) { drawCircle(colors.accent, radius, centre) }
        clipRect(0f, horizon, size.width, size.height) {
            drawCircle(colors.line, radius - line / 2, centre, style = Stroke(line))
        }
        drawLine(colors.line, Offset(0f, horizon), Offset(size.width, horizon), line)
        // The light that goes before it: a soft arc over the horizon while the sun is still under it.
        if (at == SunAt.Under) {
            clipRect(0f, 0f, size.width, horizon) {
                val glow = radius * GLOW
                drawArc(
                    color = colors.accentTint,
                    startAngle = HALF_TURN,
                    sweepAngle = HALF_TURN,
                    useCenter = true,
                    topLeft = Rect(Offset(size.width / 2, horizon), glow).topLeft,
                    size = Rect(Offset(size.width / 2, horizon), glow).size,
                )
            }
        }
    }
}

/**
 * What an alarm's page says: whose it is ([title], «تلاوة الفجر»), its [time] as a clock shows it, one [line] under
 * them («الحزب ٣ ، البقرة ، من الصفحة ٢٢»), and its three answers in words.
 */
data class AlarmPageWords(
    val title: String,
    val time: String,
    val line: String,
    val read: String,
    val later: String,
    val notNow: String,
)

/**
 * An alarm's page, whole, as it shows over a locked screen (ADR 0062): the [sun] against its horizon (none for an
 * alarm that follows no sun), the time in the largest size the page has, whose alarm it is and its one line, and at
 * the foot the three answers: the filled one reads now, the outlined one rings again later, the words alone say not
 * now.
 *
 * - Everything is centred in the column the app's pages keep; on a short or a wide screen the page scrolls and
 *   the answers stay reachable.
 * - **A screen reader** hears the title, the time and the line as the page's heading, once, and then the three
 *   buttons.
 * - It draws no system bars and holds no sound: the caller owns the window and the ringing.
 */
@Composable
fun AlarmPage(
    words: AlarmPageWords,
    sun: SunAt?,
    onRead: () -> Unit,
    onLater: () -> Unit,
    onNotNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    Box(modifier.fillMaxSize().background(colors.bg), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .widthIn(max = Size.columnMaxWidth)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.screenGutter, vertical = Space.s32),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            if (sun != null) SunHorizon(sun, Modifier.padding(bottom = Space.s24))
            Column(
                Modifier.fillMaxWidth().semantics(mergeDescendants = true) { heading() },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space.s6),
            ) {
                BasicText(
                    words.time,
                    style = AppTheme.text.title.copy(color = colors.text, textAlign = TextAlign.Center),
                )
                BasicText(
                    words.title,
                    style = AppTheme.text.subhead.copy(color = colors.text, textAlign = TextAlign.Center),
                )
                BasicText(
                    words.line,
                    style = AppTheme.text.meta.copy(color = colors.textMuted, textAlign = TextAlign.Center),
                )
            }
            Spacer(Modifier.weight(1f))
            Column(
                Modifier.fillMaxWidth().padding(top = Space.s32),
                verticalArrangement = Arrangement.spacedBy(Space.s10),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Button(words.read, onRead, Modifier.fillMaxWidth())
                Button(words.later, onLater, Modifier.fillMaxWidth(), kind = ButtonKind.Secondary)
                Button(words.notNow, onNotNow, kind = ButtonKind.Text)
            }
        }
    }
}

/** How far under the horizon the sun's centre is before the light, and how far over it after, in its own radius. */
private const val UNDER = 1.6f
private const val OVER = 1.5f

/** The light before the sun reaches this many of its radius along the horizon. */
private const val GLOW = 2.6f
private const val HALF_TURN = 180f

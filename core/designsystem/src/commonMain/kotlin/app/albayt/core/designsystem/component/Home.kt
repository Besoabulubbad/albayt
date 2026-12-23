package app.albayt.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.MoonColors
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.button
import androidx.compose.ui.geometry.Size as GeometrySize

/**
 * The 6 dp the design gives for the week bars and their gap (§6 WeekStrip); no token holds it. The progress ring's
 * stroke and the pager dots use the same measure (decided, docs/design-requests.md §9).
 */
private val Bar: Dp = 6.dp

/*
 * The pieces of the earlier الذكر tab below (the reading card, the week, the tiles) are not in design v10. They stay,
 * in the new colours, until the main page replaces that tab (plan, stage 1), and leave with these sizes.
 */
private val MoonRowSize: Dp = 44.dp
private val RingSize: Dp = 56.dp

/** A screen's large title and the line under it (A1: «الذكر», «الأربعاء ، الليلة ٢٣ من الشهر»). */
@Composable
fun ScreenTitle(title: String, modifier: Modifier = Modifier, subtitle: String? = null) {
    Column(modifier.fillMaxWidth().padding(horizontal = Space.screenGutter)) {
        BasicText(
            title,
            style = AppTheme.text.display.copy(color = AppTheme.colors.text),
            modifier = Modifier.semantics { heading() },
        )
        if (subtitle != null) BasicText(subtitle, style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted))
    }
}

/**
 * The moon at a phase (ICONS.md, custom drawing): `moon.lit` on `moon.shadow`, the terminator an ellipse. [lit] is
 * the lit fraction (0 to 1). Waxing, the lit side is on the right as seen from the northern hemisphere; [southernSky]
 * turns it round. The sky is not mirrored in right-to-left layouts. Decorative: the row around it says the phase.
 */
@Composable
fun MoonPhase(lit: Float, waxing: Boolean, size: Dp, modifier: Modifier = Modifier, southernSky: Boolean = false) {
    val fraction = lit.coerceIn(0f, 1f)
    val litOnRight = waxing != southernSky
    Canvas(modifier.size(size).border(Border.hairline, AppTheme.colors.line, CircleShape)) {
        val d = this.size.minDimension
        val r = d / 2
        drawCircle(MoonColors.shadow, r)
        drawArc(
            color = MoonColors.lit,
            startAngle = if (litOnRight) -QUARTER_TURN else QUARTER_TURN,
            sweepAngle = HALF_TURN,
            useCenter = true,
        )
        val rx = r * kotlin.math.abs(2 * fraction - 1)
        drawOval(
            color = if (fraction >= HALF) MoonColors.lit else MoonColors.shadow,
            topLeft = Offset(r - rx, 0f),
            size = GeometrySize(2 * rx, d),
        )
    }
}

private const val QUARTER_TURN = 90f
private const val HALF_TURN = 180f
private const val FULL_TURN = 360f
private const val HALF = 0.5f

/** What MoonRow shows: «القمر: تربيع أخير» and «مضيء ٤٦٪ ، عمره ٢٢ يومًا ، المحاق بعد ٨ ليالٍ». */
data class MoonRowState(val title: String, val details: String, val lit: Float, val waxing: Boolean)

/** The moon row on الذكر (design v8 §6): the moon at today's phase, the phase and its details, a chevron. */
@Composable
fun MoonRow(state: MoonRowState, onClick: () -> Unit, modifier: Modifier = Modifier, southernSky: Boolean = false) {
    val colors = AppTheme.colors
    Card(modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s12)) {
            MoonPhase(state.lit, state.waxing, MoonRowSize, southernSky = southernSky)
            Column(Modifier.weight(1f)) {
                BasicText(state.title, style = AppTheme.text.subhead.copy(color = colors.text))
                BasicText(state.details, style = AppTheme.text.meta.copy(color = colors.textMuted))
            }
            Icon(AppIcon.Forward, null, colors.textMuted, Size.icon)
        }
    }
}

/**
 * A progress ring (ICONS.md): [track] under [fill], round caps, starting at 12 o'clock and running clockwise in both
 * directions, with [label] («٣/١٠») in the centre. With large text the ring grows so the label stays inside it.
 */
@Composable
fun ProgressRing(
    fraction: Float,
    label: String,
    track: Color,
    fill: Color,
    modifier: Modifier = Modifier,
    size: Dp = RingSize,
) {
    val labelStyle = AppTheme.text.label.copy(color = fill)
    val measurer = rememberTextMeasurer()
    val labelWidth = with(LocalDensity.current) { measurer.measure(label, labelStyle, maxLines = 1).size.width.toDp() }
    val ring = maxOf(size, labelWidth + (Bar + Space.s8) * 2)
    Box(modifier.size(ring), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(ring)) {
            val stroke = Bar.toPx()
            val inset = stroke / 2
            val arcSize = GeometrySize(this.size.width - stroke, this.size.height - stroke)
            drawArc(track, 0f, FULL_TURN, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
            drawArc(
                color = fill,
                startAngle = -QUARTER_TURN,
                sweepAngle = FULL_TURN * fraction.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        BasicText(label, style = labelStyle, maxLines = 1)
    }
}

/**
 * What the تلاوة card shows. [reminder] is the reminder time («٥:٣٠ ص»), or null with no reminder; [ringLabel]
 * «٣/١٠»; [place] «البقرة ، الصفحات ٢٢–٣١»; [progress] «قرأت ٣ صفحات من ١٠»; [action] «أكمل من الصفحة ٢٥».
 */
data class TilawaCardState(
    val overline: String,
    val reminder: String?,
    val portion: String,
    val place: String,
    val progress: String,
    val fraction: Float,
    val ringLabel: String,
    val action: String,
)

/**
 * The تلاوة card on الذكر (design v8 §6): the one `accent` card there. The overline and the reminder (with a bell)
 * in `onAccentMuted`; the portion in `title`, its place and progress in `meta`; the ring (`accentRing` track,
 * `onAccent` fill) on the end side; a full-width `onAccent` pill to carry on reading.
 */
@Composable
fun TilawaCard(state: TilawaCardState, onContinue: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val muted = AppTheme.text.meta.copy(color = colors.onAccent)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.accent, RoundedCornerShape(Radius.card))
            .padding(Space.s16),
        verticalArrangement = Arrangement.spacedBy(Space.s12),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(state.overline, style = muted, modifier = Modifier.weight(1f))
            if (state.reminder != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.s4),
                ) {
                    Icon(AppIcon.Reminders, null, colors.onAccent, Measure.iconSmall)
                    BasicText(state.reminder, style = muted)
                }
            }
        }
        Row(
            modifier = Modifier.semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.s12),
        ) {
            Column(Modifier.weight(1f)) {
                BasicText(
                    state.portion,
                    style = AppTheme.text.title.copy(color = colors.onAccent),
                    modifier = Modifier.semantics { heading() },
                )
                BasicText(state.place, style = AppTheme.text.meta.copy(color = colors.onAccent))
                BasicText(state.progress, style = AppTheme.text.meta.copy(color = colors.onAccent))
            }
            ProgressRing(
                state.fraction,
                state.ringLabel,
                track = colors.accentInk,
                fill = colors.onAccent,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Measure.button)
                .background(colors.onAccent, RoundedCornerShape(Radius.pill))
                .tappable(RoundedCornerShape(Radius.pill), Role.Button, onContinue),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                state.action,
                style = AppTheme.text.button.copy(color = colors.accent, textAlign = TextAlign.Center),
                modifier = Modifier.padding(horizontal = Space.s16, vertical = Space.s8),
            )
        }
    }
}

/** One day of the week strip. */
enum class DayState { None, Started, Finished }

/** A day: its letter («ح») and how much was read. */
data class WeekDay(val letter: String, val state: DayState)

/**
 * The week strip (design v8 §6): seven 6 dp pill bars from the start side, `accent` finished, `accentSoft` started,
 * `line` none, the day letters under them; the [title] and the [total] («٢ س ١٠ د») above. Screen readers hear
 * [spoken] («٤ أيام من ٧ ، ساعتان و١٠ دقائق») instead of seven bars. No streak numbers, no badges.
 */
@Composable
fun WeekStrip(title: String, total: String, days: List<WeekDay>, spoken: String, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Card(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(
                title,
                style = AppTheme.text.subhead.copy(color = colors.text),
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            BasicText(total, style = AppTheme.text.meta.copy(color = colors.textMuted))
        }
        Column(
            modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
            verticalArrangement = Arrangement.spacedBy(Space.s8),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(Bar)) {
                days.forEach { day ->
                    val color = when (day.state) {
                        DayState.Finished -> colors.accent
                        DayState.Started -> colors.accentInk
                        DayState.None -> colors.lineSoft
                    }
                    Box(Modifier.weight(1f).height(Bar).background(color, RoundedCornerShape(Radius.pill)))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Bar)) {
                days.forEach { day ->
                    BasicText(
                        day.letter,
                        style = AppTheme.text.caption.copy(color = colors.textMuted, textAlign = TextAlign.Center),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/**
 * A scope or section tile (design v8 §6): the icon (`iconM`, `accent`) over the name (`subhead`), and [line]
 * (`meta`) when given. Not ready ([soon] given): a dashed `lineStrong` border, quiet colours, «قريبًا» as its line,
 * and no tap.
 */
data class ScopeTileItem(
    val icon: AppIcon,
    val name: String,
    val line: String? = null,
    val soon: String? = null,
    val onClick: (() -> Unit)? = null,
)

/** One tile; see [ScopeTileItem]. */
@Composable
fun ScopeTile(item: ScopeTileItem, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.card)
    val ready = item.soon == null
    val dashColor = colors.line
    val ground = if (ready) {
        Modifier.background(colors.surface, shape).border(Border.hairline, colors.lineSoft, shape)
    } else {
        Modifier.drawBehind {
            val stroke = Border.hairline.toPx()
            val dash = Space.s4.toPx()
            drawRoundRect(
                color = dashColor,
                topLeft = Offset(stroke / 2, stroke / 2),
                size = GeometrySize(size.width - stroke, size.height - stroke),
                cornerRadius = CornerRadius(Radius.card.toPx()),
                style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))),
            )
        }
    }
    val click = if (ready && item.onClick != null) Modifier.tappable(shape, Role.Button, item.onClick) else Modifier
    Column(
        modifier = modifier
            .then(ground)
            .then(click)
            .semantics(mergeDescendants = true) {}
            .padding(vertical = Space.s16, horizontal = Space.s8),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        Icon(item.icon, null, if (ready) colors.accentInk else colors.textMuted, Size.icon)
        BasicText(
            item.name,
            style = AppTheme.text.subhead.copy(
                color = if (ready) colors.text else colors.textMuted,
                textAlign = TextAlign.Center,
            ),
        )
        val line = item.soon ?: item.line
        if (line != null) {
            BasicText(line, style = AppTheme.text.meta.copy(color = colors.textMuted, textAlign = TextAlign.Center))
        }
    }
}

/** The section tiles on الذكر (design v8 §6): ادرس، الضياء، الفرقان in a row of equal height, driven by data. */
@Composable
fun SectionTiles(items: List<ScopeTileItem>, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        items.forEach { ScopeTile(it, Modifier.weight(1f).fillMaxHeight()) }
    }
}

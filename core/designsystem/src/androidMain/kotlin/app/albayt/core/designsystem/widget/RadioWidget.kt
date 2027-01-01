package app.albayt.core.designsystem.widget

import android.app.PendingIntent
import android.widget.RemoteViews
import app.albayt.core.designsystem.R
import app.albayt.core.designsystem.component.DialState
import kotlin.math.min

/**
 * What the widget of the radio says.
 *
 * @property station «علي جابر».
 * @property now what is on air.
 * @property next what follows it.
 * @property play what a press on the button does, as a screen reader says it.
 * @property settings what the gear opens, as a screen reader says it.
 * @property problem says why nothing is heard: in the place of [station] on the small one, of [now] on the medium.
 */
@Suppress("LongParameterList") // one for each thing it says
class RadioWidgetSays(
    val title: String,
    val station: String,
    val now: String?,
    val next: String?,
    val play: String,
    val onAir: String,
    val settings: String,
    val state: DialState,
    val problem: String? = null,
)

/** What a press on each part of the radio's widget does; [opens] is the ground's. */
class RadioWidgetPresses(val play: PendingIntent, val settings: PendingIntent, val opens: PendingIntent)

/**
 * The widget of the radio (design v10 G1). The button in the dial's middle plays or stops in place; it is small, so
 * that the dial around it opens the radio as everything else does (owner, 1 January 2027). The gear opens the widget's
 * own choices (ADR 0066).
 */
fun radioWidget(drawing: WidgetDrawing, says: RadioWidgetSays, presses: RadioWidgetPresses): RemoteViews =
    if (drawing.room.width >= WIDE) medium(drawing, says, presses) else small(drawing, says, presses)

/** The title, the dial in the room left, and who recites. */
private fun small(drawing: WidgetDrawing, says: RadioWidgetSays, presses: RadioWidgetPresses): RemoteViews {
    val room = drawing.room
    val headed = min(room.width, room.height) >= HEADED
    val asked = WidgetWords.asked(drawing.context, drawing.look.text)
    val words = STATION + if (headed) HEAD else 0f
    val sheet = WidgetSheet(
        drawing,
        R.layout.widget_radio_small,
        WidgetScale(room, BOARD, fixed = BOARD - words, words = words, asked),
    )
    val inside = room.width - AROUND
    return with(sheet) {
        shared(says, presses, inside)
        show(R.id.widget_head, headed)
        // In the least room the gear would touch the dial; the phone's own way to a widget's settings is still there.
        show(R.id.widget_gear, headed)
        val station = word(R.id.widget_station, says.problem ?: says.station, WidgetWord.Title, inside)
        val title = if (headed) maxOf(sized(MARK), sized(HEAD)) else 0f
        button(min(inside, room.height - AROUND - GAPS - title - heightOf(station)))
        views
    }
}

/** The dial, and the title, who recites and what is on air beside it. */
private fun medium(drawing: WidgetDrawing, says: RadioWidgetSays, presses: RadioWidgetPresses): RemoteViews {
    val asked = WidgetWords.asked(drawing.context, drawing.look.text)
    val scale = WidgetScale(drawing.room, WIDE_BOARD, fixed = BOARD - WIDE_WORDS, words = WIDE_WORDS, asked)
    return with(WidgetSheet(drawing, R.layout.widget_radio_medium, scale)) {
        size(R.id.widget_dial, DIAL, DIAL)
        val inside = drawing.room.width - AROUND - sized(DIAL) - AFTER_DIAL
        shared(says, presses, inside)
        word(R.id.widget_station, says.station, WidgetWord.Main, inside)
        word(R.id.widget_now, says.problem ?: says.now, WidgetWord.Small, inside, WidgetInk.Muted)
        val next = says.next.takeIf { says.problem == null }
        word(R.id.widget_next, next, WidgetWord.Small, inside, WidgetInk.Muted)
        button(sized(DIAL))
        views
    }
}

private fun WidgetSheet.shared(says: RadioWidgetSays, presses: RadioWidgetPresses, inside: Float) {
    views.setOnClickPendingIntent(R.id.widget_root, presses.opens)
    icon(R.id.widget_mark, MARK)
    word(R.id.widget_title, says.title, WidgetWord.Head, inside - sized(MARK) - BESIDE_TITLE)
    show(R.id.widget_on_air, says.state == DialState.Playing)
    views.setContentDescription(R.id.widget_on_air, says.onAir)
    tint(R.id.widget_on_air, WidgetInk.Accent)
    press(R.id.widget_gear, says.settings, presses.settings)
    icon(R.id.widget_gear_icon, GEAR, WidgetInk.Muted)
    tint(R.id.widget_dial_ring, WidgetInk.LineSoft)
    tint(R.id.widget_dial_ticks, WidgetInk.Line)
    tint(R.id.widget_dial_place, WidgetInk.Accent)
    press(R.id.widget_play, says.play, presses.play)
    show(R.id.widget_play_ring, says.state == DialState.Loading)
    tint(R.id.widget_play_ring, WidgetInk.Text)
    tint(R.id.widget_play_disc, WidgetInk.Text)
    val still = says.state == DialState.Stopped || says.state == DialState.Off
    views.setImageViewResource(
        R.id.widget_play_sign,
        if (still) R.drawable.widget_play_start else R.drawable.widget_play_stop,
    )
    tint(R.id.widget_play_sign, WidgetInk.Ground)
}

/** The button in a dial of [dial] dp: a third of it, and no smaller than a finger finds. */
private fun WidgetSheet.button(dial: Float) {
    val side = maxOf(dial * BUTTON, LEAST_BUTTON) / sized(1f)
    size(R.id.widget_play, side, side)
}

private const val BOARD = 154f
private const val WIDE_BOARD = 324f
private const val WIDE = 270f

/** Under this the title would leave the dial no room, or have none itself beside the gear. */
private const val HEADED = 138f
private const val AROUND = 28f

/** Over and under the small one's dial. */
private const val GAPS = 10f
private const val DIAL = 104f
private const val AFTER_DIAL = 16f

/** The room of the button, whose disc is a little smaller, as a share of the dial: the board's is 0.42. */
private const val BUTTON = 0.36f
private const val LEAST_BUTTON = 32f

/** The heights of the words at the board's size: the title, who recites, and the four lines of the wide one. */
private const val HEAD = 20f
private const val STATION = 24f
private const val WIDE_WORDS = 96f
private const val MARK = 18f
private const val GEAR = 18f

/** What is beside the title on its line: the mark's gap, the dot, and the gear. */
private const val BESIDE_TITLE = 46f

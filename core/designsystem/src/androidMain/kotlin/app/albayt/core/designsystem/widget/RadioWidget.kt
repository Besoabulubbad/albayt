package app.albayt.core.designsystem.widget

import android.app.PendingIntent
import android.widget.RemoteViews
import app.albayt.core.designsystem.R
import app.albayt.core.designsystem.component.DialState
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Shares
import app.albayt.core.designsystem.tokens.Size
import kotlin.math.min

/**
 * What the widget of the radio says.
 *
 * @property station «علي جابر».
 * @property now what is on air.
 * @property next what follows it.
 * @property play what a press on the button does, as a screen reader says it.
 * @property settings what the gear opens, as a screen reader says it.
 * @property still the person asked for less movement: the ring of a sound on its way does not turn.
 * @property problem says why nothing is heard: in the place of [station] on the small one, of [now] on the medium.
 */
@Suppress("LongParameterList") // one for each thing it says
class RadioWidgetSays(
    val title: String,
    val station: String,
    val now: String?,
    val next: String?,
    val play: String,
    val settings: String,
    val state: DialState,
    val still: Boolean = false,
    val problem: String? = null,
)

/** What a press on each part of the radio's widget does; [opens] is the ground's. */
class RadioWidgetPresses(val play: PendingIntent, val settings: PendingIntent, val opens: PendingIntent)

/**
 * The widget of the radio (design v10 G6). The button in the dial's middle plays or stops in place; it is small, so
 * that the dial around it opens the radio as everything else does (owner, 1 January 2027). The gear ends the title's
 * line and opens the widget's own choices (ADR 0066).
 *
 * With no connection ([DialState.Off]) the whole dial is faded, and its button tries again.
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
    bare = true
    views.setOnClickPendingIntent(R.id.widget_root, presses.opens)
    icon(R.id.widget_mark, MARK)
    word(R.id.widget_title, says.title, WidgetWord.Head, inside - sized(MARK) - BESIDE_TITLE)
    press(R.id.widget_gear, says.settings, presses.settings)
    icon(R.id.widget_gear_icon, GEAR, WidgetInk.Muted)
    tint(R.id.widget_dial_ring, WidgetInk.LineSoft)
    tint(R.id.widget_dial_ticks, WidgetInk.Line)
    tint(R.id.widget_dial_place, WidgetInk.Accent)
    press(R.id.widget_play, says.play, presses.play)
    onItsWay(says)
    tint(R.id.widget_play_disc, WidgetInk.Text)
    val still = says.state == DialState.Stopped || says.state == DialState.Off
    views.setImageViewResource(
        R.id.widget_play_sign,
        if (still) R.drawable.widget_play_start else R.drawable.widget_play_stop,
    )
    tint(R.id.widget_play_sign, WidgetInk.Ground)
    val seen = if (says.state == DialState.Off) (Shares.faded * WHOLE).toInt() else WHOLE
    Dial.forEach { views.setInt(it, "setImageAlpha", seen) }
}

/** The ring of a sound on its way turns; where the home screen cannot give it the widget's colour it stands still. */
private fun WidgetSheet.onItsWay(says: RadioWidgetSays) {
    val loading = says.state == DialState.Loading
    val turns = loading && !says.still && turning(R.id.widget_play_turning, WidgetInk.Text)
    show(R.id.widget_play_turning, turns)
    show(R.id.widget_play_ring, loading && !turns)
    tint(R.id.widget_play_ring, WidgetInk.Text)
}

/** The button in a dial of [dial] dp: a third of it, inside what a finger finds. */
private fun WidgetSheet.button(dial: Float) {
    val disc = maxOf(dial * Shares.widgetDialButton, LEAST_DISC)
    val ring = disc + 2 * sized(AROUND_DISC)
    exactly(R.id.widget_play, maxOf(Size.tapTarget.value, ring))
    exactly(R.id.widget_play_ring, ring)
    exactly(R.id.widget_play_turning, ring)
    exactly(R.id.widget_play_disc, disc * DISC_IN_ITS_PICTURE)
    exactly(R.id.widget_play_sign, disc * DISC_IN_ITS_PICTURE)
}

/** The pictures the dial and its button are made of. */
private val Dial = listOf(
    R.id.widget_dial_ring,
    R.id.widget_dial_ticks,
    R.id.widget_dial_place,
    R.id.widget_play_disc,
    R.id.widget_play_sign,
)
private const val WHOLE = 255

private const val BOARD = 154f
private val WIDE_BOARD = Measure.widgetRoom.value
private const val WIDE = 270f

/** Under this the title would leave the dial no room, or have none itself beside the gear. */
private const val HEADED = 138f
private const val AROUND = 28f

/** Over and under the small one's dial. */
private const val GAPS = 10f
private const val DIAL = 104f
private const val AFTER_DIAL = 16f

/** In the least room the sign on the disc is still told. */
private const val LEAST_DISC = 24f

/** The disc is 38 across in a picture of 44, which the play and the pause are drawn in too. */
private const val DISC_IN_ITS_PICTURE = 44f / 38

/** A gap and the ring's own line, on each side of the disc. */
private const val AROUND_DISC = 5f

/** The heights of the words at the board's size: the title, who recites, and the four lines of the wide one. */
private const val HEAD = 20f
private const val STATION = 24f
private const val WIDE_WORDS = 96f
private const val MARK = 18f
private const val GEAR = 18f

/** What is beside the title on its line: the mark's gap, and the gear with a gap before it. */
private const val BESIDE_TITLE = 34f

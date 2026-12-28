package app.albayt.core.designsystem.component

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * How a chat stands on a page: what the page has [over] it (the stage and the requests of S5), what is said in it
 * ([chat]), and what a person writes in ([field]). It fills the room it is given.
 *
 * - **The chat has all that the others leave it.** Where that is less than about two messages, on a small phone, on a
 *   phone on its side or with large text, what is over it and the chat are scrolled together (design answers, "Sizes":
 *   the bars stay, the middle scrolls), and the chat has most of the room once it is scrolled to.
 * - **The field stands still under them,** and where that too would leave less than two messages, it is the end of what
 *   is scrolled.
 * - **A small arrow on the lower edge says that there is more** (28 December 2026), for as long as there is: at the
 *   largest text an ayah over the chat fills what is in sight, and nothing else would say that there is a chat.
 * - **A [line] that is said for a moment** stands over the field and never on it: nobody's typing is covered.
 * - **While [over] is null,** as it may be while a person writes, the chat has the whole room over the field. It is the
 *   same list all along, at the message its reader is at, and the same field, with its keyboard; and what was scrolled
 *   to is there again with [over].
 *
 * Where the field stands is decided as it is laid out, and never by another place in the tree: a field that moved there
 * would lose the keyboard it is written with. One that takes the focus where it is out of sight, by a hardware keyboard
 * or a switch, is scrolled to.
 */
@Composable
fun ChatFrame(
    over: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    field: @Composable () -> Unit = {},
    line: (@Composable () -> Unit)? = null,
    chat: @Composable () -> Unit,
) {
    val scrolled = rememberScrollState()
    val whole = rememberScrollState()
    val scroll = if (over == null) whole else scrolled
    val place = remember { FieldPlace() }
    val scope = rememberCoroutineScope()
    val still = LocalReducedMotion.current
    SubcomposeLayout(modifier.clipToBounds()) { constraints ->
        val room = constraints.maxHeight
        val enough = (MESSAGES * fontScale).roundToPx()
        val written = subcompose(Part.Field) {
            Box(
                Modifier
                    .onFocusChanged { if (it.hasFocus && !place.stands) scope.launch { scroll.toItsEnd(still) } }
                    // A finger that draws the page from here draws it as anywhere else.
                    .scrollable(scroll, Orientation.Vertical, reverseDirection = true),
            ) { field() }
        }.map { it.measure(constraints.copy(minHeight = 0)) }
        val foot = written.sumOf { it.height }
        val stands = over == null || room - foot >= enough
        place.stands = stands
        val view = if (stands) room - foot else room
        val middle = subcompose(Part.Middle) {
            Middle(over, chat, scroll, view, enough, below = if (stands) 0 else foot)
        }.map { it.measure(Constraints.fixed(constraints.maxWidth, view)) }
        val more = subcompose(Part.More) { if (over != null) GoesOnMark() }.map { it.measure(Constraints()) }
        val said = subcompose(Part.Line) { line?.invoke() }.map { it.measure(constraints.copy(minHeight = 0)) }
        layout(constraints.maxWidth, room) {
            middle.forEach { it.place(0, 0) }
            if (scroll.canScrollForward) {
                more.forEach { it.place((constraints.maxWidth - it.width) / 2, view - it.height) }
            }
            val under = if (stands) 0 else scroll.maxValue - scroll.value
            written.forEach { it.place(0, room - foot + under) }
            // Over the field wherever it is now, and in sight where the field is not.
            val floor = (room - foot + under).coerceAtMost(room)
            said.forEach { it.place((constraints.maxWidth - it.width) / 2, floor - it.height) }
        }
    }
}

private suspend fun ScrollState.toItsEnd(still: Boolean) {
    if (still) scrollTo(maxValue) else animateScrollTo(maxValue)
}

private enum class Part { Middle, Field, More, Line }

/** Whether the field stands still, as it was last laid out: asked when it takes the focus. */
private class FieldPlace {
    var stands = true
}

/** What is [over] the chat and the chat, in a [view] of so many pixels, with the room of the field [below] them. */
@Composable
private fun Middle(
    over: (@Composable () -> Unit)?,
    chat: @Composable () -> Unit,
    scroll: ScrollState,
    view: Int,
    enough: Int,
    below: Int,
) = Layout(
    contents = listOf(over ?: {}, chat),
    modifier = Modifier.verticalScroll(scroll),
) { (overs, chats), constraints ->
    val above = overs.map { it.measure(constraints.copy(minHeight = 0)) }
    val used = above.sumOf { it.height }
    val left = (view - used).takeIf { it >= enough } ?: maxOf(view - used, (view * MOST).roundToInt())
    val said = chats.map { it.measure(Constraints.fixed(constraints.maxWidth, left)) }
    layout(constraints.maxWidth, used + left + below) {
        var top = 0
        above.forEach {
            it.placeRelative(0, top)
            top += it.height
        }
        said.forEach { it.placeRelative(0, top) }
    }
}

/**
 * Whether a page of this [height] has room for a chat to be written in with a bar over it and a foot under it. Where it
 * has not (a phone on its side with the keyboard up, or large text on a small one) they wait until it is written.
 *
 * The board leaves the writing on a phone on its side to the phone's own full-screen box (Z4). Compose does not show
 * that box: it asks every keyboard not to (`IME_FLAG_NO_FULLSCREEN`), so the page itself makes the room.
 */
@Composable
fun hasRoomToWriteIn(height: Dp): Boolean = height >= WITH_BARS * LocalDensity.current.fontScale

/** The room of about two messages: ours, as is the next, since the board draws one size of phone. */
private val MESSAGES = 120.dp

/** [MESSAGES], with a field, a bar of one row and a foot of one row. */
private val WITH_BARS = 336.dp

/** How much of the room a chat has where what stands over it leaves it less than two messages. */
private const val MOST = 0.7f

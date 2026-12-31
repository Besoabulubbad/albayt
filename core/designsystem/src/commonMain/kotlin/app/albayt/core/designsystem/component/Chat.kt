package app.albayt.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.BoardTimes
import app.albayt.core.designsystem.tokens.Elevations
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration

/**
 * What is said in the chat of a live, the newest last (the board's `.msg` and `.sysl`; L4a, L3j, S3d, S5): a list that
 * takes the room it is given. While there is little in it, it begins at the top.
 *
 * - **It does not move under its reader.** At the end of the list it follows: what comes stands over the field. Whoever
 *   has scrolled up stays at the message they read, whatever comes or goes, and [toTheEnd] stands over the list's end
 *   with how many came since: a press goes there. What they send themselves takes them there too.
 * - **The keyboard takes from its top,** and never from the newest message.
 * - A press on a message's ⋮ is [onMenu], on what tries a message again [onAgain], and on its «أعجبني» [onLike], each
 *   with the message's key.
 * - A press on what a message answers ([ChatQuote]) goes to that message, which stands on the accent's tint for
 *   1.6 seconds (`chat.answeredShownMs`, L4i); the tint goes over the last 400 ms of them, and at once where motion
 *   is reduced. Its reader is then further up, as after a scroll of their own, and the pill at the list's end is the
 *   way back.
 * - **It does not move under a finger** (L4e): while one is on a message, or a message's menu is open ([held]),
 *   what arrives waits under the pill.
 * - What a screen reader does with a message by one of its own actions is [onAct], with the message's key and the
 *   action's.
 *
 * It shows what it is given: who may write and what is hidden are the service's.
 */
@Composable
fun ChatList(
    entries: List<ChatEntry>,
    onMenu: (String) -> Unit,
    onAgain: (String) -> Unit,
    toTheEnd: @Composable (came: Int) -> String,
    modifier: Modifier = Modifier,
    onLike: (String) -> Unit = {},
    held: Boolean = false,
    onAct: (message: String, act: String) -> Unit = { _, _ -> },
) {
    val list = rememberLazyListState()
    val place = remember(list) { ReadingPlace(list) }
    val scope = rememberCoroutineScope()
    val still = LocalReducedMotion.current
    val now by rememberUpdatedState(entries)
    // The message a press on its answer brought the reader to, for as long as it is marked.
    var shown by remember { mutableStateOf<String?>(null) }
    val toAnswered: (String) -> Unit = { key ->
        val at = now.asReversed().indexOfFirst { it.key == key }
        if (at >= 0) {
            scope.launch {
                if (still) list.scrollToItem(at) else list.animateScrollToItem(at)
                place.rests()
                shown = key
                delay(shownFor(still))
                if (shown == key) shown = null
            }
        }
    }
    var fingers by remember { mutableIntStateOf(0) }
    // Told before the list is laid out with what came: so it is followed at once, and nothing is seen to jump.
    SideEffect { place.comes(entries, waits = held || fingers > 0) }
    LaunchedEffect(place) { snapshotFlow { list.isScrollInProgress }.collect { if (!it) place.rests() } }
    Box(modifier) {
        LazyColumn(
            Modifier.fillMaxSize(),
            state = list,
            // From the end up: it is the end that stays where it is when the room or the list changes.
            reverseLayout = true,
            verticalArrangement = Arrangement.Top,
        ) {
            items(entries.asReversed(), key = { it.key }, contentType = { it is ChatEntry.Message }) { entry ->
                when (entry) {
                    is ChatEntry.Message -> {
                        val tint by tintOf(shown == entry.key, still)
                        val presses = remember(entry.key) {
                            MessagePresses(
                                menu = { onMenu(entry.key) },
                                again = { onAgain(entry.key) },
                                like = { onLike(entry.key) },
                                quote = toAnswered,
                                act = { onAct(entry.key, it) },
                                finger = { on -> fingers = (fingers + if (on) 1 else -1).coerceAtLeast(0) },
                            )
                        }
                        ChatMessage(entry, shown = { tint }, presses)
                    }
                    is ChatEntry.Line -> SystemLine(entry.words)
                }
            }
        }
        if (!place.follows) {
            ToTheEnd(toTheEnd(place.cameSince(entries)), Modifier.align(Alignment.BottomCenter)) {
                scope.launch {
                    if (still) list.scrollToItem(0) else list.animateScrollToItem(0)
                    // Told here too: a list that is set at its end at once never says that it moved.
                    place.rests()
                }
            }
        }
    }
}

/** Where the reader of a chat is in it: at its end, which is followed, or at a message further up, which is kept. */
private class ReadingPlace(private val list: LazyListState) {
    /** The end of the list is in sight, and stays so. */
    var follows by mutableStateOf(true)
        private set

    private var newest: String? = null

    /** What the list held when its reader left its end. */
    private var left: Set<String> = emptySet()

    private val isAtEnd: Boolean get() = list.firstVisibleItemIndex == 0

    /** A scroll is over, whoever scrolled: a finger, a screen reader, or the press that goes to the end. */
    fun rests() {
        follows = isAtEnd
    }

    /** The list holds [entries] now. [waits]: a finger is on a message, or its menu is open, and nothing moves. */
    fun comes(entries: List<ChatEntry>, waits: Boolean = false) {
        val last = entries.lastOrNull()
        val sentHere = (last as? ChatEntry.Message)?.mine == true
        // A list that is being moved is let be: where it comes to rest says whether it is followed.
        val goesThere = sentHere || follows && !list.isScrollInProgress && !waits
        if (newest != null && last?.key != newest) {
            if (goesThere) {
                list.requestScrollToItem(0)
                follows = true
            } else if (waits) {
                // What came waits under the pill, counted from what was there before it: the list is held at the
                // message that was its last, which a list at its end would otherwise leave for the new one.
                val came = entries.size - 1 - entries.indexOfLast { it.key == newest }
                if (follows && came in 1 until entries.size) {
                    list.requestScrollToItem(list.firstVisibleItemIndex + came, list.firstVisibleItemScrollOffset)
                }
                follows = false
            }
        }
        if (follows) left = entries.mapTo(HashSet()) { it.key }
        newest = last?.key
    }

    /** How many messages of others came since the reader left the end. */
    fun cameSince(entries: List<ChatEntry>): Int =
        entries.count { it is ChatEntry.Message && !it.mine && it.key !in left }
}

/** A small pill that floats over the list's end, in the look of what floats over a page (the board's `.toast`). */
@Composable
private fun ToTheEnd(words: String, modifier: Modifier, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.pill)
    TouchTarget(modifier.padding(bottom = Space.s4).tappable(shape, Role.Button, onClick, ink = colors.bg)) {
        Row(
            Modifier
                .elevated(Elevations.level2, shape)
                .background(colors.text, shape)
                .padding(horizontal = Space.s14, vertical = Space.s8),
            horizontalArrangement = Arrangement.spacedBy(Space.s6),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(words, style = AppTheme.text.label.copy(color = colors.bg))
            Icon(AppIcon.Expand, contentDescription = null, tint = colors.bg, size = Size.iconSmall)
        }
    }
}

/** Words that run the way their first letter does, from the side where every line of the page begins. */
@Composable
internal fun TextStyle.inItsDirection(words: String): TextStyle {
    val page = LocalLayoutDirection.current
    val own = words.direction() ?: page
    return copy(
        textDirection = if (own == LayoutDirection.Rtl) TextDirection.Rtl else TextDirection.Ltr,
        textAlign = if (own == page) TextAlign.Start else TextAlign.End,
    )
}

/** The way the first letter of these words runs; null where they hold none (a number, a picture). */
internal fun String.direction(): LayoutDirection? = firstOrNull { it.isLetter() }?.let { letter ->
    if (RIGHT_TO_LEFT.any { letter in it }) LayoutDirection.Rtl else LayoutDirection.Ltr
}

/** Hebrew, Arabic and what stands with them, and the forms their letters take. */
private val RIGHT_TO_LEFT = listOf('֐'..'ࣿ', 'יִ'..'﷿', 'ﹰ'..'﻿')

/**
 * What stands in the chat's place while there is nothing to read in it (L4d: «المحادثة مغلقة الآن»): the chat's icon in
 * `textMuted`, [title] in `label` and [text] in `meta`, in the middle of the room it is given.
 */
@Composable
fun ChatNone(title: String, text: String, modifier: Modifier = Modifier) = Column(
    modifier.fillMaxWidth().padding(horizontal = Space.s32, vertical = Space.s16)
        .semantics(mergeDescendants = true) { },
    verticalArrangement = Arrangement.spacedBy(Space.s2, Alignment.CenterVertically),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    val colors = AppTheme.colors
    Icon(AppIcon.Chat, contentDescription = null, tint = colors.textMuted, size = Size.iconLarge)
    BasicText(
        title,
        style = AppTheme.text.label.copy(color = colors.text, textAlign = TextAlign.Center),
        modifier = Modifier.padding(top = Space.s4),
    )
    BasicText(text, style = AppTheme.text.meta.copy(color = colors.textMuted, textAlign = TextAlign.Center))
}

/** How much of its tint a message that was brought to has: there at once, and going slowly unless nothing moves. */
@Composable
private fun tintOf(shown: Boolean, still: Boolean): State<Float> = animateFloatAsState(
    targetValue = if (shown) 1f else 0f,
    animationSpec = if (shown || still) snap() else tween(FADE),
)

/** How long a message stands whole in its tint: its going takes the last part of its time, unless nothing moves. */
private fun shownFor(still: Boolean): Duration =
    if (still) BoardTimes.answeredShown else BoardTimes.answeredShown - BoardTimes.answeredFade

/** How long the tint of a message that was brought to takes to go. */
private val FADE: Int = BoardTimes.answeredFade.inWholeMilliseconds.toInt()

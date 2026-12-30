package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.BoardTimes
import app.albayt.core.designsystem.tokens.Elevations
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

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
 * - A press on what a message answers ([ChatQuote]) goes to that message, which stays marked for a moment. Its reader
 *   is then further up, as after a scroll of their own, and the pill at the list's end is the way back.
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
) {
    val list = rememberLazyListState()
    val place = remember(list) { ReadingPlace(list) }
    val scope = rememberCoroutineScope()
    val still = LocalReducedMotion.current
    val held by rememberUpdatedState(entries)
    // The message a press on its answer brought the reader to, for as long as it is marked.
    var shown by remember { mutableStateOf<String?>(null) }
    val toAnswered: (String) -> Unit = { key ->
        val at = held.asReversed().indexOfFirst { it.key == key }
        if (at >= 0) {
            scope.launch {
                if (still) list.scrollToItem(at) else list.animateScrollToItem(at)
                place.rests()
                shown = key
                delay(BoardTimes.answeredShown)
                if (shown == key) shown = null
            }
        }
    }
    // Told before the list is laid out with what came: so it is followed at once, and nothing is seen to jump.
    SideEffect { place.comes(entries) }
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
                    is ChatEntry.Message -> ChatMessage(
                        message = if (shown == entry.key) entry.copy(marked = true) else entry,
                        onMenu = { onMenu(entry.key) },
                        onAgain = { onAgain(entry.key) },
                        onLike = { onLike(entry.key) },
                        onQuote = toAnswered,
                    )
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

    /** The list holds [entries] now. */
    fun comes(entries: List<ChatEntry>) {
        val last = entries.lastOrNull()
        val sentHere = (last as? ChatEntry.Message)?.mine == true
        // A list that is being moved is let be: where it comes to rest says whether it is followed.
        val goesThere = sentHere || follows && !list.isScrollInProgress
        if (newest != null && last?.key != newest && goesThere) {
            list.requestScrollToItem(0)
            follows = true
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

/**
 * One message (`.msg`): the writer's circle of 32; their name in `label`, the tag of one who runs the live and the
 * time in `caption`; under them the words in `field`, whole; and the ⋮ at the end, 48 to touch. 16 from the sides, 8
 * above and below. A message whose menu is open stands on `surface` (`.selm`, M6).
 *
 * - **«أعجبني» stands before the ⋮** ([ChatLike]; ours, the board draws none): the hand of 16 with how many under it
 *   in `caption`, 48 to touch. `textMuted`; once it is this person's own, `accentInk` and drawn filled, so that it is
 *   not told by colour alone. Where nobody said it and this person may not, nothing stands there.
 * - **The words are the person's own,** in the app's font, whatever they hold: nothing in them is drawn as a verse and
 *   no address can be pressed. Words of the other direction run their own way and stand at the same side.
 * - **What it answers stands inside it** ([Quote]; ours, the board draws none), under the writer's name and over the
 *   words, so that who answers whom is one look (the owner, 30 December 2026). **A long press on the message is its
 *   ⋮** (the same word of the owner's): it is the way to answer it. **A name in
 *   its words** stands on `accentTint` in the weight of `label`: the accent's ink is black in light, and would not
 *   be told from the words around it. **Said to this person,** it has a tag after its time.
 * - **One that was not sent** says so under its words, with the way on.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatMessage(
    message: ChatEntry.Message,
    onMenu: () -> Unit,
    onAgain: () -> Unit,
    onLike: () -> Unit,
    onQuote: (String) -> Unit,
) {
    val colors = AppTheme.colors
    val text = AppTheme.text
    val role = message.role?.let { stringResource(it.word) }
    val said =
        listOfNotNull(message.name, role, message.time, message.call, message.words, message.note, message.state)
    val name = SpanStyle(
        color = colors.onAccentTint,
        background = colors.accentTint,
        fontWeight = text.label.fontWeight,
    )
    val haptic = LocalHapticFeedback.current
    // A long press anywhere on the message is its ⋮: what may be done with it, the answer first.
    val held = if (message.menu == null) {
        Modifier
    } else {
        Modifier.pointerInput(onMenu) {
            detectTapGestures(
                onLongPress = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onMenu()
                },
            )
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (message.marked) Modifier.background(colors.surface) else Modifier)
            .padding(start = Space.screenGutter),
    ) {
        Column(Modifier.weight(1f).then(held)) {
            Row(Modifier.padding(vertical = Space.s8), horizontalArrangement = Arrangement.spacedBy(Space.s10)) {
                Box(Modifier.clearAndSetSemantics {}) {
                    PersonCircle(message.name, picture = message.picture, size = PersonCircleSize.Small)
                }
                Column(Modifier.weight(1f)) {
                    FlowRow(
                        // The whole message is heard here; what it answers is heard after it, and can be pressed.
                        Modifier.clearAndSetSemantics {
                            contentDescription = said.joinToString(META_SEPARATOR)
                            if (message.menu != null) {
                                onLongClick(message.menu) {
                                    onMenu()
                                    true
                                }
                            }
                        },
                        horizontalArrangement = Arrangement.spacedBy(Space.s6),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText(message.name, style = text.label.copy(color = colors.text))
                        if (message.role != null) RoleTag(message.role)
                        BasicText(message.time, style = text.caption.copy(color = colors.textMuted))
                        if (message.call != null) Tag(message.call)
                        if (message.note != null) {
                            BasicText(message.note, style = text.caption.copy(color = colors.textMuted))
                        }
                    }
                    if (message.quote != null) Quote(message.quote, onMarked = message.marked, onQuote = onQuote)
                    val arrived = !message.onItsWay && message.notSent == null
                    BasicText(
                        message.words.with(message.names, name),
                        style = text.field.copy(color = if (arrived) colors.text else colors.textMuted)
                            .inItsDirection(message.words),
                        modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
                    )
                }
            }
            if (message.notSent != null) NotSent(message.notSent, message.again, onAgain)
        }
        if (message.like != null) Like(message.name, message.like, onLike)
        if (message.menu != null) {
            Box(
                Modifier
                    .size(Size.tapTarget)
                    .semantics { contentDescription = message.name + META_SEPARATOR + message.menu }
                    .tappable(CircleShape, Role.Button, onMenu),
                Alignment.Center,
            ) { Icon(AppIcon.Menu, contentDescription = null, tint = colors.textMuted, size = Size.iconSmall) }
        } else {
            Box(Modifier.size(Space.screenGutter))
        }
    }
}

/** [this] with each of [names] in [style]. A place the words do not have marks nothing. */
private fun String.with(names: List<IntRange>, style: SpanStyle): AnnotatedString = buildAnnotatedString {
    append(this@with)
    names.forEach { if (it.first >= 0 && it.last < length && !it.isEmpty()) addStyle(style, it.first, it.last + 1) }
}

/**
 * What a message answers, inside it: under its writer's name and over its words, so that one look says who answers
 * whom. A block on `surface` (on `bg` in a message that is itself marked) with the corners of `Radius.small`: the
 * mark of an answer, the name of whoever is answered in `captionStrong`, and one line of their words in `caption`.
 * 48 to touch: a press goes to that message. One that is here no more (deleted, hidden, or older than what the live
 * still has) is one muted line with the same mark, and is not pressed.
 */
@Composable
private fun Quote(quote: ChatQuote, onMarked: Boolean, onQuote: (String) -> Unit) {
    val colors = AppTheme.colors
    val text = AppTheme.text
    val shape = RoundedCornerShape(Radius.small)
    val press = if (quote.key == null) {
        Modifier
    } else {
        Modifier.heightIn(min = Size.tapTarget).tappable(shape, Role.Button, { onQuote(quote.key) })
    }
    Row(
        Modifier
            .padding(vertical = Space.s4)
            .fillMaxWidth()
            .background(if (onMarked) colors.bg else colors.surface, shape)
            .then(press)
            .clearAndSetSemantics { contentDescription = quote.said }
            .padding(horizontal = Space.s10, vertical = Space.s6),
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(AppIcon.Reply, contentDescription = null, tint = colors.textMuted, size = Size.iconSmall)
        Column(Modifier.weight(1f)) {
            if (quote.name != null) {
                BasicText(
                    quote.name,
                    style = text.captionStrong.copy(color = colors.text),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicText(
                quote.words,
                style = text.caption.copy(color = colors.textMuted).inItsDirection(quote.words),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** «أعجبني» of a message: the hand, and under it how many said it. One thing to a screen reader, with its count. */
@Composable
private fun Like(name: String, like: ChatLike, onLike: () -> Unit) {
    val ink = if (like.mine) AppTheme.colors.accentInk else AppTheme.colors.textMuted
    val said = Modifier.semantics(mergeDescendants = true) {
        contentDescription = name + META_SEPARATOR + like.said
        if (like.state != null) stateDescription = like.state
    }
    Column(
        Modifier
            .sizeIn(minWidth = Size.tapTarget, minHeight = Size.tapTarget)
            .then(said)
            .then(if (like.pressable) Modifier.tappable(CircleShape, Role.Button, onLike) else Modifier),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            if (like.mine) AppIcon.Liked else AppIcon.Like,
            contentDescription = null,
            tint = ink,
            size = Size.iconSmall,
        )
        if (like.count != null) BasicText(like.count, style = AppTheme.text.caption.copy(color = ink), maxLines = 1)
    }
}

/** Why a message did not arrive, under its words, and what tries it again. */
@Composable
private fun NotSent(why: String, again: String?, onAgain: () -> Unit) = Column(
    // In line with the words over it: past the circle and what parts them.
    Modifier.padding(start = Measure.avatarSmall + Space.s10, bottom = Space.s4),
) {
    val colors = AppTheme.colors
    BasicText(why, style = AppTheme.text.caption.copy(color = colors.danger))
    // Words that are pressed, in line with those over them: a button would stand further in.
    if (again != null) {
        Box(
            Modifier.heightIn(min = Size.tapTarget).tappable(RoundedCornerShape(Radius.small), Role.Button, onAgain),
            Alignment.Center,
        ) { BasicText(again, style = AppTheme.text.label.copy(color = colors.accentInk)) }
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

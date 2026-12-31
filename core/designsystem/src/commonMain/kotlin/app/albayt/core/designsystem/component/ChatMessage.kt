package app.albayt.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.BoardTimes
import app.albayt.core.designsystem.tokens.Durations
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Shares
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.TextScales
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.geometry.Size as Area

/**
 * One message (`.msg`, L4a): the writer's circle of 32; their name in `label`, the tag of one who runs the live and
 * the time in `caption`; under them the words in `field`, whole; at the end the hand of «أعجبني» and the ⋮, each 48
 * to touch. 16 from the sides, 8 above and below.
 *
 * - **A long press anywhere on it opens its menu** (L4e; the owner, 30 December 2026), and so does its ⋮, so that
 *   nothing is behind a gesture alone; a mouse opens it by its second button. From the press until the menu closes
 *   the row is washed with a tenth of the ink (`share.pressedWash`). A screen reader is given what the menu holds as
 *   the message's own actions ([ChatEntry.Message.acts]).
 * - **«أعجبني» stands before the ⋮** ([ChatLike], K6): the hand of 20 with how many under it in `caption`.
 *   `textMuted`; once it is this person's own, `accentInk`, drawn filled, the count in `captionStrong`, so that it
 *   is not told by colour alone. Where nobody said it and this person may not, nothing stands there.
 * - **From large text (150%) the hand and the ⋮ stand under the words,** at the row's end, the count beside the
 *   hand, and the words take the row's whole width: beside them, two columns of 48 left room for two or three words
 *   a line. Not on a short screen (a phone on its side; ours): there the row is wide, and a line more for each
 *   message would leave none of them in sight over a keyboard.
 * - **The words are the person's own,** in the app's font, whatever they hold: nothing in them is drawn as a verse and
 *   no address can be pressed. Words of the other direction run their own way and stand at the same side.
 * - **What it answers stands inside it** ([AnsweredBox]), under the writer's name and over the words, 4 over the box
 *   and 2 under it, so that who answers whom is one look. A press on it goes to that message.
 * - **A name in its words** stands on `accentTint` in the weight of `label`: the accent's ink is black in light, and
 *   would not be told from the words around it. **Said to this person,** it has a tag after its time, on the accent
 *   itself, so that it is not taken for the tag of a role.
 * - **Brought to by a press on its answer** (L4i) it stands on `accentTint`, with corners 12 and 4 in from the
 *   screen's sides, as much as [shown] says (1 whole, 0 not at all).
 * - **One that was not sent** says so under its words, with the way on.
 */
@Composable
internal fun ChatMessage(message: ChatEntry.Message, shown: () -> Float, presses: MessagePresses) {
    val colors = AppTheme.colors
    var pressed by remember { mutableStateOf(false) }
    val washed = pressed || message.marked
    val wash by animateColorAsState(
        targetValue = if (washed) colors.text.copy(alpha = Shares.pressedWash) else Color.Transparent,
        animationSpec = movement(Durations.fast),
    )
    val tint = colors.accentTint
    val row = Modifier.fillMaxWidth().drawBehind {
        val much = shown()
        if (much > 0f) {
            val inset = Space.s4.toPx()
            drawRoundRect(
                color = tint.copy(alpha = tint.alpha * much),
                topLeft = Offset(inset, 0f),
                size = Area(size.width - 2 * inset, size.height),
                cornerRadius = CornerRadius(Radius.inner.toPx()),
            )
        }
        drawRect(wash)
    }.padding(start = Space.screenGutter)
    val held = if (message.menu == null) Modifier else Modifier.held(presses) { pressed = it }
    if (LocalDensity.current.fontScale >= TextScales.large && !onAShortScreen()) {
        Column(row) {
            Said(message, presses, Modifier.fillMaxWidth().padding(end = Space.screenGutter).then(held))
            AtItsEnd(message, presses, beside = true, Modifier.align(Alignment.End))
        }
    } else {
        Row(row) {
            Said(message, presses, Modifier.weight(1f).then(held))
            AtItsEnd(message, presses, beside = false)
        }
    }
}

/**
 * A long press opens the message's menu, and a mouse's second button. [washed] is told when a finger has rested on
 * it for a moment, and when it left: a finger that only passes, moving the list, washes nothing.
 */
@Composable
private fun Modifier.held(presses: MessagePresses, washed: (Boolean) -> Unit): Modifier {
    val haptic = LocalHapticFeedback.current
    return pointerInput(presses) {
        detectTapGestures(
            onPress = {
                presses.finger(true)
                coroutineScope {
                    val rests = launch {
                        delay(BoardTimes.pressShows)
                        washed(true)
                    }
                    tryAwaitRelease()
                    rests.cancel()
                }
                washed(false)
                presses.finger(false)
            },
            onLongPress = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                presses.menu()
            },
        )
    }.pointerInput(presses) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) presses.menu()
            }
        }
    }
}

/** Who wrote it and when, what it answers, and its words. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Said(message: ChatEntry.Message, presses: MessagePresses, modifier: Modifier) {
    val colors = AppTheme.colors
    val text = AppTheme.text
    val role = message.role?.let { stringResource(it.word) }
    val said =
        listOfNotNull(message.name, role, message.time, message.call, message.words, message.note, message.state)
    val heard = heardTogether(said)
    val name = SpanStyle(
        color = colors.onAccentTint,
        background = colors.accentTint,
        fontWeight = text.label.fontWeight,
    )
    Column(modifier) {
        Row(Modifier.padding(vertical = Space.s8), horizontalArrangement = Arrangement.spacedBy(Space.s10)) {
            Box(Modifier.clearAndSetSemantics {}) {
                PersonCircle(message.name, picture = message.picture, size = PersonCircleSize.Small)
            }
            Column(Modifier.weight(1f)) {
                FlowRow(
                    // The whole message is heard here; what it answers is heard after it, and can be pressed.
                    Modifier.clearAndSetSemantics {
                        contentDescription = heard
                        if (message.menu != null) {
                            onLongClick(message.menu) {
                                presses.menu()
                                true
                            }
                        }
                        if (message.acts.isNotEmpty()) {
                            customActions = message.acts.map { act ->
                                CustomAccessibilityAction(act.label) {
                                    presses.act(act.key)
                                    true
                                }
                            }
                        }
                    },
                    horizontalArrangement = Arrangement.spacedBy(Space.s6),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(message.name, style = text.label.copy(color = colors.text))
                    if (message.role != null) RoleTag(message.role)
                    BasicText(message.time, style = text.caption.copy(color = colors.textMuted))
                    if (message.call != null) Tag(message.call, toThisPerson = true)
                    if (message.note != null) {
                        BasicText(message.note, style = text.caption.copy(color = colors.textMuted))
                    }
                }
                if (message.quote != null) Quote(message.quote, presses.quote)
                val arrived = !message.onItsWay && message.notSent == null
                BasicText(
                    message.words.with(message.names, name),
                    style = text.field.copy(color = if (arrived) colors.text else colors.textMuted)
                        .inItsDirection(message.words),
                    modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
                )
            }
        }
        if (message.notSent != null) NotSent(message.notSent, message.again, presses.again)
    }
}

/** [this] with each of [names] in [style]. A place the words do not have marks nothing. */
private fun String.with(names: List<IntRange>, style: SpanStyle): AnnotatedString = buildAnnotatedString {
    append(this@with)
    names.forEach { if (it.first >= 0 && it.last < length && !it.isEmpty()) addStyle(style, it.first, it.last + 1) }
}

/**
 * What a message answers, inside it. A press goes to that message; one that is here no more (deleted, hidden, of
 * somebody this person blocked, or older than what the live still has) is not pressed.
 */
@Composable
private fun Quote(quote: ChatQuote, onQuote: (String) -> Unit) {
    val press = if (quote.key == null) {
        Modifier
    } else {
        Modifier
            .heightIn(min = Size.tapTarget)
            .tappable(RoundedCornerShape(Radius.inner), Role.Button, { onQuote(quote.key) })
    }
    AnsweredBox(
        Answered(quote.words, quote.name, picture = quote.picture),
        Modifier.padding(top = Space.s4, bottom = Space.s2).fillMaxWidth(),
        inside = press.clearAndSetSemantics { contentDescription = quote.said },
    )
}

/** What stands at a message's end: the hand of «أعجبني», then its ⋮. [beside]: under the words, at large text. */
@Composable
private fun AtItsEnd(
    message: ChatEntry.Message,
    presses: MessagePresses,
    beside: Boolean,
    modifier: Modifier = Modifier,
) =
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (message.like != null) Like(message.name, message.like, beside, presses.like)
        if (message.menu != null) {
            val menuHeard = heardTogether(listOf(message.name, message.menu))
            Box(
                Modifier
                    .size(Size.tapTarget)
                    .semantics { contentDescription = menuHeard }
                    .tappable(CircleShape, Role.Button, presses.menu),
                Alignment.Center,
            ) { Icon(AppIcon.Menu, contentDescription = null, tint = AppTheme.colors.textMuted, size = Size.iconSmall) }
        } else if (!beside) {
            Box(Modifier.size(Space.screenGutter))
        }
    }

/**
 * «أعجبني» of a message: the hand, and under it how many said it; [beside] it at large text. One thing to a screen
 * reader, with its count.
 */
@Composable
private fun Like(name: String, like: ChatLike, beside: Boolean, onLike: () -> Unit) {
    val ink = if (like.mine) AppTheme.colors.accentInk else AppTheme.colors.textMuted
    val count = if (like.mine) AppTheme.text.captionStrong else AppTheme.text.caption
    val likeHeard = heardTogether(listOf(name, like.said))
    val modifier = Modifier
        .sizeIn(minWidth = Size.tapTarget, minHeight = Size.tapTarget)
        .semantics(mergeDescendants = true) {
            contentDescription = likeHeard
            if (like.state != null) stateDescription = like.state
        }
        .then(if (like.pressable) Modifier.tappable(CircleShape, Role.Button, onLike) else Modifier)
    val drawn: @Composable () -> Unit = {
        Icon(if (like.mine) AppIcon.Liked else AppIcon.Like, contentDescription = null, tint = ink, size = Size.icon)
        if (like.count != null) BasicText(like.count, style = count.copy(color = ink), maxLines = 1)
    }
    if (beside) {
        Row(
            modifier.padding(horizontal = Space.s8),
            horizontalArrangement = Arrangement.spacedBy(Space.s4, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) { drawn() }
    } else {
        Column(modifier, Arrangement.Center, Alignment.CenterHorizontally) { drawn() }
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

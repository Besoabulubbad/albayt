package app.albayt.feature.live

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.ChatActSaid
import app.albayt.core.designsystem.component.ChatEntry
import app.albayt.core.designsystem.component.ChatField
import app.albayt.core.designsystem.component.ChatFieldGone
import app.albayt.core.designsystem.component.ChatFrame
import app.albayt.core.designsystem.component.ChatLike
import app.albayt.core.designsystem.component.ChatList
import app.albayt.core.designsystem.component.ChatName
import app.albayt.core.designsystem.component.ChatNames
import app.albayt.core.designsystem.component.ChatNone
import app.albayt.core.designsystem.component.ChatQuote
import app.albayt.core.designsystem.component.ChatReplying
import app.albayt.core.designsystem.component.PersonRole
import app.albayt.core.live.MessageId
import app.albayt.core.live.Moment
import app.albayt.core.live.PersonId
import app.albayt.core.live.Reaction
import app.albayt.core.localization.AppFormatter
import app.albayt.core.ui.Plural
import app.albayt.core.ui.pluralString
import app.albayt.core.ui.words
import app.albayt.feature.live.resources.Res
import app.albayt.feature.live.resources.live_chat_answers_me
import app.albayt.feature.live.resources.live_chat_block
import app.albayt.feature.live.resources.live_chat_closed
import app.albayt.feature.live.resources.live_chat_closed_on_words
import app.albayt.feature.live.resources.live_chat_closed_text
import app.albayt.feature.live.resources.live_chat_count
import app.albayt.feature.live.resources.live_chat_delete
import app.albayt.feature.live.resources.live_chat_delete_mine
import app.albayt.feature.live.resources.live_chat_dislike
import app.albayt.feature.live.resources.live_chat_dislike_undo
import app.albayt.feature.live.resources.live_chat_dislikes
import app.albayt.feature.live.resources.live_chat_empty
import app.albayt.feature.live.resources.live_chat_empty_text
import app.albayt.feature.live.resources.live_chat_end
import app.albayt.feature.live.resources.live_chat_hint
import app.albayt.feature.live.resources.live_chat_like
import app.albayt.feature.live.resources.live_chat_liked
import app.albayt.feature.live.resources.live_chat_likes_more
import app.albayt.feature.live.resources.live_chat_menu
import app.albayt.feature.live.resources.live_chat_name
import app.albayt.feature.live.resources.live_chat_names_me
import app.albayt.feature.live.resources.live_chat_new_few
import app.albayt.feature.live.resources.live_chat_new_many
import app.albayt.feature.live.resources.live_chat_new_one
import app.albayt.feature.live.resources.live_chat_new_two
import app.albayt.feature.live.resources.live_chat_not_sent
import app.albayt.feature.live.resources.live_chat_not_sent_why
import app.albayt.feature.live.resources.live_chat_on_its_way
import app.albayt.feature.live.resources.live_chat_open
import app.albayt.feature.live.resources.live_chat_opened
import app.albayt.feature.live.resources.live_chat_reply
import app.albayt.feature.live.resources.live_chat_reply_cancel
import app.albayt.feature.live.resources.live_chat_reply_gone
import app.albayt.feature.live.resources.live_chat_reply_to
import app.albayt.feature.live.resources.live_chat_report
import app.albayt.feature.live.resources.live_chat_send
import app.albayt.feature.live.resources.live_chat_stop
import app.albayt.feature.live.resources.live_chat_stopped
import app.albayt.feature.live.resources.live_chat_too_soon
import app.albayt.feature.live.resources.live_chat_write
import app.albayt.feature.live.resources.live_person_unnamed
import app.albayt.feature.live.resources.live_retry
import app.albayt.feature.live.resources.recite_chat_closed
import app.albayt.feature.live.resources.recite_chat_closed_text
import app.albayt.feature.live.resources.recite_remove
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/**
 * The chat of a live in the room a page gives it (design v10 L4a, L3j, S3d, S5; docs/specs/screens/live.md, "The
 * chat"): what was said, or why there is nothing to read, and under it what a person writes in, or what stands in its
 * place. [start] stands beside the field: the hand, a microphone; and [above] over it, whatever is in the field (M8).
 * A page that only reads has no field ([writes]). What else the page has [over] it is scrolled with it where there is
 * not room for both. [his]: it is the reciter's own page, whose words for a chat that is off are to the one who turns
 * it on.
 *
 * While it is on the page, what it shows is read ([ChatIntent.InSight]).
 */
@Composable
internal fun ChatOfTheLive(
    chat: ChatIs,
    format: AppFormatter,
    onChat: (ChatIntent) -> Unit,
    modifier: Modifier = Modifier,
    writes: Boolean = true,
    his: Boolean = false,
    over: (@Composable () -> Unit)? = null,
    above: (@Composable () -> Unit)? = null,
    start: (@Composable () -> Unit)? = null,
    line: (@Composable () -> Unit)? = null,
) {
    val tells by rememberUpdatedState(onChat)
    DisposableEffect(Unit) {
        tells(ChatIntent.InSight(true))
        onDispose { tells(ChatIntent.InSight(false)) }
    }
    val field = @Composable {
        Column {
            above?.invoke()
            if (writes) Field(chat, format, onChat, his, start)
        }
    }
    ChatFrame(over, modifier, field, line) { Read(chat, format, onChat, his, writes) }
}

/** What was said, or why there is nothing to read. */
@Composable
private fun Read(
    chat: ChatIs,
    format: AppFormatter,
    onChat: (ChatIntent) -> Unit,
    his: Boolean,
    writes: Boolean,
) = when {
    !chat.isOpen -> ChatNone(
        title = stringResource(if (his) Res.string.recite_chat_closed else Res.string.live_chat_closed),
        text = stringResource(if (his) Res.string.recite_chat_closed_text else Res.string.live_chat_closed_text),
    )
    // What was said is on its way: nothing is said of it, and least of all that there is none.
    chat.isComing -> Unit
    chat.lines.none { it is ChatLine.Message } -> ChatNone(
        title = stringResource(Res.string.live_chat_empty),
        text = stringResource(Res.string.live_chat_empty_text),
    )
    else -> ChatList(
        entries = entriesOf(chat, format, writes),
        onMenu = { onChat(ChatIntent.OpenMenu(MessageId(it))) },
        onAgain = { onChat(ChatIntent.Again(MessageId(it))) },
        toTheEnd = { came ->
            if (came == 0) stringResource(Res.string.live_chat_end) else newMessages(came, format)
        },
        onLike = { onChat(ChatIntent.Like(MessageId(it))) },
        // While a message's menu is open the list does not move under it: what arrives waits under the pill.
        held = chat.menu != null,
        onAct = { message, act -> onChat(ChatIntent.DoWith(MessageId(message), ChatAct.valueOf(act))) },
    )
}

/** «٣ رسائل جديدة». */
@Composable
internal fun newMessages(count: Int, format: AppFormatter): String = pluralString(NEW, count, format.number(count))

/** What a person writes in, by how they stand with writing. */
@Composable
private fun Field(
    chat: ChatIs,
    format: AppFormatter,
    onChat: (ChatIntent) -> Unit,
    his: Boolean,
    start: (@Composable () -> Unit)?,
) {
    val closed = stringResource(Res.string.live_chat_closed_on_words)
    val count = stringResource(Res.string.live_chat_count, format.digits(chat.typed), format.digits(chat.longest))
    val over: (@Composable () -> Unit)? =
        if (chat.replyingTo != null || chat.names.isNotEmpty()) ({ OverTheField(chat, onChat) }) else null
    when (chat.writing) {
        Writing.Closed -> Unit
        Writing.Stopped -> ChatFieldGone(stringResource(Res.string.live_chat_stopped))
        Writing.Open, Writing.ClosedOnWords, Writing.NeedsAccount -> ChatField(
            value = chat.draft,
            onValueChange = { onChat(ChatIntent.Typed(it)) },
            placeholder = stringResource(Res.string.live_chat_write),
            send = stringResource(Res.string.live_chat_send),
            onSend = { onChat(ChatIntent.Send) }
                .takeIf { chat.writing == Writing.Open && chat.draft.isNotBlank() && !chat.tooSoon },
            // He closed it himself, and his switch says so over it.
            note = closed.takeIf { chat.writing == Writing.ClosedOnWords && !his }
                ?: stringResource(Res.string.live_chat_too_soon).takeIf { chat.tooSoon },
            count = count.takeIf { chat.typed >= chat.countedFrom },
            onPress = { onChat(ChatIntent.SignIn) }.takeIf { chat.writing == Writing.NeedsAccount },
            start = start,
            above = over,
            focus = chat.replyingTo?.id,
        )
    }
}

/**
 * The chat's lines as the list draws them. [writes]: the page has a field; where it has none (while he recites, S3d)
 * there is nothing to answer with, and no message offers it.
 */
@Composable
private fun entriesOf(chat: ChatIs, format: AppFormatter, writes: Boolean): List<ChatEntry> {
    val reasons = chat.lines.mapNotNull { ((it as? ChatLine.Message)?.sending as? Sending.NotSent)?.why }.distinct()
        .associateWith { it.words()?.body }
    val words = ChatWords(
        unnamed = stringResource(Res.string.live_person_unnamed),
        opened = stringResource(Res.string.live_chat_open),
        openedByAnother = stringResource(Res.string.live_chat_opened),
        menu = stringResource(Res.string.live_chat_menu),
        onItsWay = stringResource(Res.string.live_chat_on_its_way),
        notSent = stringResource(Res.string.live_chat_not_sent),
        whyNotSent = reasons.mapValues { (_, why) ->
            why?.let { stringResource(Res.string.live_chat_not_sent_why, it) }
        },
        again = stringResource(Res.string.live_retry),
        like = stringResource(Res.string.live_chat_like),
        liked = stringResource(Res.string.live_chat_liked),
        likes = countsOf(format),
        dislikes = dislikesOf(format),
        answers = answersOf(),
        answeredGone = stringResource(Res.string.live_chat_reply_gone),
        answersMe = stringResource(Res.string.live_chat_answers_me),
        namesMe = stringResource(Res.string.live_chat_names_me),
        hint = stringResource(Res.string.live_chat_hint),
        acts = actsSaid(writes),
        deleteMine = stringResource(Res.string.live_chat_delete_mine),
    )
    val marked = chat.menu?.message?.id
    return remember(chat.lines, marked, words, format, chat.zone) {
        chat.lines.map { line ->
            when (line) {
                is ChatLine.Opened -> ChatEntry.Line(
                    key = "opened ${line.nth}",
                    words = if (line.byTheReciter) words.opened else words.openedByAnother,
                )
                ChatLine.Hint -> ChatEntry.Line(key = "hint", words = words.hint)
                is ChatLine.Message -> words.entry(line, line.at.hour(format, chat.zone), marked = line.id == marked)
            }
        }
    }
}

/**
 * What a screen reader is offered of each thing a menu may hold, by the row's own word: the menu's acts are the
 * message's own actions to it (L4e). One's own message is taken away by «احذف», another's by «احذف الرسالة».
 */
@Composable
private fun actsSaid(writes: Boolean): Map<ChatAct, String> {
    val said = mapOf(
        ChatAct.Reply to stringResource(Res.string.live_chat_reply),
        ChatAct.Dislike to stringResource(Res.string.live_chat_dislike),
        ChatAct.UndoDislike to stringResource(Res.string.live_chat_dislike_undo),
        ChatAct.Report to stringResource(Res.string.live_chat_report),
        ChatAct.Block to stringResource(Res.string.live_chat_block),
        ChatAct.Delete to stringResource(Res.string.live_chat_delete),
        ChatAct.StopWriting to stringResource(Res.string.live_chat_stop),
        ChatAct.Remove to stringResource(Res.string.recite_remove),
    )
    return remember(said, writes) { if (writes) said else said - ChatAct.Reply }
}

/** The tag of one who runs the live. */
internal fun LivePart?.role(): PersonRole? = when (this) {
    LivePart.Reciter -> PersonRole.Reciter
    LivePart.Moderator -> PersonRole.Moderator
    null -> null
}

private fun ChatWords.entry(line: ChatLine.Message, time: String, marked: Boolean): ChatEntry {
    val notSent = line.sending as? Sending.NotSent
    val onItsWay = line.sending == Sending.OnItsWay
    return ChatEntry.Message(
        key = line.id.value,
        name = line.by.name ?: unnamed,
        picture = line.by.picture,
        role = line.by.part.role(),
        time = time,
        words = line.text,
        menu = menu.takeIf { !onItsWay },
        mine = line.mine,
        onItsWay = onItsWay,
        state = this.onItsWay.takeIf { onItsWay },
        notSent = notSent?.let { whyNotSent[it.why] ?: this.notSent },
        again = again.takeIf { notSent?.mayAgain == true },
        marked = marked,
        // Nothing stands there where nobody said it and this person may not.
        like = ChatLike(
            said = like,
            count = likes(line.likes).takeIf { line.likes > 0 },
            mine = line.reaction == Reaction.Like,
            state = liked.takeIf { line.reaction == Reaction.Like },
            pressable = line.mayReact,
        ).takeIf { line.mayReact || line.likes > 0 },
        note = line.dislikes?.takeIf { it > 0 }?.let(dislikes),
        quote = line.quote?.let(::quote),
        acts = line.acts.mapNotNull { act ->
            val said = if (act == ChatAct.Delete && line.mine) deleteMine else acts[act]
            said?.let { ChatActSaid(act.name, it) }
        },
        names = line.names,
        call = when (line.toMe) {
            ToMe.Answers -> answersMe
            ToMe.Names -> namesMe
            null -> null
        },
    )
}

/** What a message answers, as the list draws it: a press goes to it while it is here. */
private fun ChatWords.quote(answered: Quoted): ChatQuote {
    val text = answered.text ?: return ChatQuote(words = answeredGone, said = answeredGone)
    val name = answered.by?.name ?: unnamed
    return ChatQuote(text, "${answers(name)}: $text", name, key = answered.id.value, picture = answered.by?.picture)
}

/** «ردّ على سارة». Its words are read once, with a mark where the name goes. */
@Composable
private fun answersOf(): (String) -> String {
    val words = stringResource(Res.string.live_chat_reply_to, NUMBER)
    return remember(words) { { name -> words.replace(NUMBER, name) } }
}

/** What stands over the field: the message that is answered, and the people whose name is being written. */
@Composable
private fun OverTheField(chat: ChatIs, onChat: (ChatIntent) -> Unit) {
    val unnamed = stringResource(Res.string.live_person_unnamed)
    chat.replyingTo?.let { answered ->
        val name = answered.by?.name ?: unnamed
        ChatReplying(
            name = name,
            picture = answered.by?.picture,
            title = stringResource(Res.string.live_chat_reply_to, name),
            words = answered.text.orEmpty(),
            cancel = stringResource(Res.string.live_chat_reply_cancel),
            onCancel = { onChat(ChatIntent.CancelReply) },
        )
    }
    if (chat.names.isNotEmpty()) {
        ChatNames(
            people = chat.names.map {
                val name = it.name ?: unnamed
                ChatName(it.id.value, name, stringResource(Res.string.live_chat_name, name), it.picture, it.part.role())
            },
            onPick = { onChat(ChatIntent.Name(PersonId(it))) },
        )
    }
}

/** How many, as it is written in the little room under the hand: «٣», and past [MOST_COUNTED] «+٩٩٩». */
@Composable
private fun countsOf(format: AppFormatter): (Int) -> String {
    val most = stringResource(Res.string.live_chat_likes_more, format.digits(MOST_COUNTED))
    return remember(most, format) { { count -> if (count > MOST_COUNTED) most else format.digits(count) } }
}

/** «لم يعجب ٣». Its words are read once, with a mark where the number goes: a list is not drawn reading strings. */
@Composable
private fun dislikesOf(format: AppFormatter): (Int) -> String {
    val words = stringResource(Res.string.live_chat_dislikes, NUMBER)
    return remember(words, format) { { count -> words.replace(NUMBER, format.digits(count)) } }
}

private const val MOST_COUNTED = 999
private const val NUMBER = "\u0001"

private fun Moment.hour(format: AppFormatter, zone: TimeZone): String =
    Instant.fromEpochMilliseconds(ms).toLocalDateTime(zone).let { format.hour(it.hour, it.minute) }

/** «٣ رسائل جديدة». */
private val NEW = Plural(
    zero = Res.string.live_chat_new_many,
    one = Res.string.live_chat_new_one,
    two = Res.string.live_chat_new_two,
    few = Res.string.live_chat_new_few,
    many = Res.string.live_chat_new_many,
    other = Res.string.live_chat_new_many,
)

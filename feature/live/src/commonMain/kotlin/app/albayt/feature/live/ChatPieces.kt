package app.albayt.feature.live

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.ChatEntry
import app.albayt.core.designsystem.component.ChatField
import app.albayt.core.designsystem.component.ChatFieldGone
import app.albayt.core.designsystem.component.ChatList
import app.albayt.core.designsystem.component.ChatNone
import app.albayt.core.designsystem.component.PersonRole
import app.albayt.core.live.MessageId
import app.albayt.core.live.Moment
import app.albayt.core.localization.AppFormatter
import app.albayt.core.ui.Plural
import app.albayt.core.ui.pluralString
import app.albayt.core.ui.words
import app.albayt.feature.live.resources.Res
import app.albayt.feature.live.resources.live_chat_closed
import app.albayt.feature.live.resources.live_chat_closed_on_words
import app.albayt.feature.live.resources.live_chat_closed_text
import app.albayt.feature.live.resources.live_chat_count
import app.albayt.feature.live.resources.live_chat_empty
import app.albayt.feature.live.resources.live_chat_empty_text
import app.albayt.feature.live.resources.live_chat_end
import app.albayt.feature.live.resources.live_chat_menu
import app.albayt.feature.live.resources.live_chat_new_few
import app.albayt.feature.live.resources.live_chat_new_many
import app.albayt.feature.live.resources.live_chat_new_one
import app.albayt.feature.live.resources.live_chat_new_two
import app.albayt.feature.live.resources.live_chat_not_sent
import app.albayt.feature.live.resources.live_chat_not_sent_why
import app.albayt.feature.live.resources.live_chat_on_its_way
import app.albayt.feature.live.resources.live_chat_open
import app.albayt.feature.live.resources.live_chat_opened
import app.albayt.feature.live.resources.live_chat_send
import app.albayt.feature.live.resources.live_chat_stopped
import app.albayt.feature.live.resources.live_chat_write
import app.albayt.feature.live.resources.live_person_unnamed
import app.albayt.feature.live.resources.live_retry
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/**
 * The chat of a live in the room a page gives it (design v10 L4a, L3j, S3d, S5; docs/specs/screens/live.md, "The
 * chat"): what was said, or why there is nothing to read, and under it what a person writes in, or what stands in its
 * place. [start] stands beside the field: the hand, a microphone. A page that only reads has no field ([writes]).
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
    zone: TimeZone = TimeZone.currentSystemDefault(),
    start: (@Composable () -> Unit)? = null,
) {
    val tells by rememberUpdatedState(onChat)
    DisposableEffect(Unit) {
        tells(ChatIntent.InSight(true))
        onDispose { tells(ChatIntent.InSight(false)) }
    }
    Column(modifier) {
        val room = Modifier.weight(1f)
        when {
            !chat.isOpen -> ChatNone(
                title = stringResource(Res.string.live_chat_closed),
                text = stringResource(Res.string.live_chat_closed_text),
                modifier = room,
            )
            chat.lines.none { it is ChatLine.Message } -> ChatNone(
                title = stringResource(Res.string.live_chat_empty),
                text = stringResource(Res.string.live_chat_empty_text),
                modifier = room,
            )
            else -> ChatList(
                entries = entriesOf(chat, format, zone),
                onMenu = { onChat(ChatIntent.OpenMenu(MessageId(it))) },
                onAgain = { onChat(ChatIntent.Again(MessageId(it))) },
                toTheEnd = { came ->
                    val new = pluralString(NEW, came, format.number(came))
                    if (came == 0) stringResource(Res.string.live_chat_end) else new
                },
                modifier = room,
            )
        }
        if (writes) Field(chat, format, onChat, start)
    }
}

/** What a person writes in, by how they stand with writing. */
@Composable
private fun Field(chat: ChatIs, format: AppFormatter, onChat: (ChatIntent) -> Unit, start: (@Composable () -> Unit)?) {
    val closed = stringResource(Res.string.live_chat_closed_on_words)
    val count = stringResource(Res.string.live_chat_count, format.digits(chat.typed), format.digits(chat.longest))
    when (chat.writing) {
        Writing.Closed -> Unit
        Writing.Stopped -> ChatFieldGone(stringResource(Res.string.live_chat_stopped))
        Writing.Open, Writing.ClosedOnWords, Writing.NeedsAccount -> ChatField(
            value = chat.draft,
            onValueChange = { onChat(ChatIntent.Typed(it)) },
            placeholder = stringResource(Res.string.live_chat_write),
            send = stringResource(Res.string.live_chat_send),
            onSend = { onChat(ChatIntent.Send) }.takeIf { chat.writing == Writing.Open && chat.draft.isNotBlank() },
            note = closed.takeIf { chat.writing == Writing.ClosedOnWords },
            count = count.takeIf { chat.typed >= chat.countedFrom },
            onPress = { onChat(ChatIntent.SignIn) }.takeIf { chat.writing == Writing.NeedsAccount },
            start = start,
        )
    }
}

/** The chat's lines as the list draws them. */
@Composable
private fun entriesOf(chat: ChatIs, format: AppFormatter, zone: TimeZone): List<ChatEntry> {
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
    )
    val marked = chat.menu?.message?.id
    return remember(chat.lines, marked, words, format, zone) {
        chat.lines.map { line ->
            when (line) {
                is ChatLine.Opened -> ChatEntry.Line(
                    key = "opened ${line.nth}",
                    words = if (line.byTheReciter) words.opened else words.openedByAnother,
                )
                is ChatLine.Message -> words.entry(line, line.at.hour(format, zone), marked = line.id == marked)
            }
        }
    }
}

private fun ChatWords.entry(line: ChatLine.Message, time: String, marked: Boolean): ChatEntry {
    val notSent = line.sending as? Sending.NotSent
    val onItsWay = line.sending == Sending.OnItsWay
    return ChatEntry.Message(
        key = line.id.value,
        name = line.by.name ?: unnamed,
        picture = line.by.picture,
        role = when (line.by.part) {
            LivePart.Reciter -> PersonRole.Reciter
            LivePart.Moderator -> PersonRole.Moderator
            null -> null
        },
        time = time,
        words = line.text,
        menu = menu.takeIf { !onItsWay },
        mine = line.mine,
        onItsWay = onItsWay,
        state = this.onItsWay.takeIf { onItsWay },
        notSent = notSent?.let { whyNotSent[it.why] ?: this.notSent },
        again = again.takeIf { notSent?.mayAgain == true },
        marked = marked,
    )
}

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

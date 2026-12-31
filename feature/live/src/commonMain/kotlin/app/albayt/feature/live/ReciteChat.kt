package app.albayt.feature.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.BarChat
import app.albayt.core.designsystem.component.ChatMenuList
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.LocalReducedMotion
import app.albayt.core.designsystem.component.MenuItem
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SheetSwitch
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.component.lastOf
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.localization.AppFormatter
import app.albayt.feature.live.resources.Res
import app.albayt.feature.live.resources.live_chat_delete
import app.albayt.feature.live.resources.live_chat_delete_mine
import app.albayt.feature.live.resources.live_chat_menu_note
import app.albayt.feature.live.resources.live_chat_reply
import app.albayt.feature.live.resources.live_chat_stop
import app.albayt.feature.live.resources.live_chat_stop_note
import app.albayt.feature.live.resources.live_person_unnamed
import app.albayt.feature.live.resources.recite_chat
import app.albayt.feature.live.resources.recite_chat_closed
import app.albayt.feature.live.resources.recite_chat_off
import app.albayt.feature.live.resources.recite_chat_on
import app.albayt.feature.live.resources.recite_chat_open
import app.albayt.feature.live.resources.recite_remove
import app.albayt.feature.live.resources.recite_remove_no
import app.albayt.feature.live.resources.recite_remove_note
import app.albayt.feature.live.resources.recite_remove_title
import app.albayt.feature.live.resources.recite_remove_yes
import app.albayt.feature.live.resources.recite_removed
import app.albayt.feature.live.resources.recite_stopped_writing
import org.jetbrains.compose.resources.stringResource

/** The chat's button in his bar: whether the chat is on and what came in it, and the way to it. */
@Composable
internal fun barChat(state: ReciteUiState, format: AppFormatter, onIntent: (ReciteIntent) -> Unit): BarChat {
    val stands = stringResource(if (state.chat.isOpen) Res.string.recite_chat_on else Res.string.recite_chat_off)
    val new = state.chat.unread
    return BarChat(
        label = stringResource(Res.string.recite_chat),
        state = if (new > 0) format.parts(stands, newMessages(new, format)) else stands,
        isOpen = state.chatSheet,
        hasNew = new > 0,
        onClick = { onIntent(ReciteIntent.OpenChat) },
    )
}

/** The chat's switch in his room (S5), in one line: «المحادثة مفتوحة للجميع». */
@Composable
internal fun ChatSwitch(chat: ChatIs, onIntent: (ReciteIntent) -> Unit) = RowList {
    ListRow(howTheChatStands(chat.isTurnedOn), trailing = chatToggle(chat) { onIntent(ReciteIntent.InChat(it)) })
}

/** «المحادثة مفتوحة للجميع», or that it is closed. */
@Composable
internal fun howTheChatStands(isOn: Boolean): String =
    stringResource(if (isOn) Res.string.recite_chat_open else Res.string.recite_chat_closed)

/** The switch itself, for whoever holds it: the reciter, and while he is away whoever runs the live. */
@Composable
internal fun chatToggle(chat: ChatIs, enabled: Boolean = true, onChat: (ChatIntent) -> Unit) = RowTrailing.Toggle(
    checked = chat.isTurnedOn,
    onCheckedChange = { onChat(ChatIntent.Turn(it)) },
    onLabel = stringResource(Res.string.recite_chat_on),
    offLabel = stringResource(Res.string.recite_chat_off),
    enabled = enabled,
)

/**
 * The chat while he recites (S3d): a sheet over the lower half of the page, with its switch and what is written, which
 * he reads. He writes in a break, in the room: while he recites his hands are on the page.
 */
@Composable
internal fun ChatSheet(
    state: ReciteUiState,
    format: AppFormatter,
    onIntent: (ReciteIntent) -> Unit,
    still: Boolean,
) = ModalSheet(
    visible = state.chatSheet && state.live?.reciting == true,
    onDismiss = { onIntent(ReciteIntent.CloseChat) },
    reducedMotion = still || LocalReducedMotion.current,
    scrolls = false,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.s6)) {
        SheetSwitch(
            stringResource(Res.string.recite_chat),
            chatToggle(state.chat) { onIntent(ReciteIntent.InChat(it)) },
        )
        ChatOfTheLive(
            chat = state.chat,
            format = format,
            onChat = { onIntent(ReciteIntent.InChat(it)) },
            modifier = Modifier.fillMaxHeight(HALF),
            writes = false,
            his = true,
        )
    }
}

/**
 * The menu of a message for whoever runs the live, and of one's own, opened by a long press on it and by its ⋮ (M6,
 * L4f): the message at its head, «ردّ» first and alone, then what may be done with it and with who wrote it, as the
 * rules give it ([ChatMenu.acts]). No row is red. Removing a person is asked once more, in the same sheet, since it
 * cannot be undone: there the button is. No line puts a name in a grammatical case or follows a person's gender.
 */
@Composable
internal fun ChatMenuSheet(
    menu: ChatMenu?,
    format: AppFormatter,
    onChat: (ChatIntent) -> Unit,
    still: Boolean,
    writes: Boolean = true,
) {
    val shown = lastOf(menu)
    val close = { onChat(ChatIntent.CloseMenu) }
    ModalSheet(
        visible = menu != null,
        onDismiss = close,
        reducedMotion = still || LocalReducedMotion.current,
        actions = {
            if (shown?.removing == true) {
                TwoAnswers(
                    stay = stringResource(Res.string.recite_remove_no),
                    go = stringResource(Res.string.recite_remove_yes),
                    enabled = true,
                    onStay = close,
                    onGo = { onChat(ChatIntent.Do(ChatAct.Remove)) },
                )
            }
        },
    ) {
        if (shown == null) return@ModalSheet
        val name = shown.message.by.name ?: stringResource(Res.string.live_person_unnamed)
        if (shown.removing) {
            SheetText(
                title = stringResource(Res.string.recite_remove_title),
                text = format.parts(name, stringResource(Res.string.recite_remove_note)),
            )
        } else {
            ChatMenuList(
                name = name,
                words = shown.message.text,
                picture = shown.message.by.picture,
                // Where he has no field (while he recites, S3d) there is nothing to answer with.
                first = ChatAct.Reply.takeIf { writes && it in shown.acts }?.item(shown.message.mine, onChat),
                items = shown.acts.filter { it != ChatAct.Reply }
                    .mapNotNull { act -> act.item(shown.message.mine, onChat) },
                note = stringResource(Res.string.live_chat_menu_note),
            )
        }
    }
}

/** What a page of whoever runs the live says once somebody was removed, or stopped from writing, from there. */
@Composable
internal fun doneInChat(act: ChatAct, name: String?, format: AppFormatter): String = stringResource(
    if (act == ChatAct.Remove) Res.string.recite_removed else Res.string.recite_stopped_writing,
    format.isolate(name ?: stringResource(Res.string.live_person_unnamed)),
)

@Composable
private fun ChatAct.item(mine: Boolean, onChat: (ChatIntent) -> Unit): MenuItem? {
    val act = { onChat(ChatIntent.Do(this)) }
    return when (this) {
        ChatAct.Reply -> MenuItem(AppIcon.Reply, stringResource(Res.string.live_chat_reply), onClick = act)
        ChatAct.Delete -> MenuItem(
            AppIcon.Delete,
            stringResource(if (mine) Res.string.live_chat_delete_mine else Res.string.live_chat_delete),
            onClick = act,
        )
        ChatAct.StopWriting -> MenuItem(
            AppIcon.ChatOff,
            stringResource(Res.string.live_chat_stop),
            stringResource(Res.string.live_chat_stop_note),
            act,
        )
        ChatAct.Remove -> MenuItem(
            AppIcon.SignOut,
            stringResource(Res.string.recite_remove),
            stringResource(Res.string.recite_remove_note),
            act,
        )
        // Whoever listens is offered these, on the listener's page.
        ChatAct.Report, ChatAct.Block, ChatAct.Dislike, ChatAct.UndoDislike -> null
    }
}

/** The part of its sheet that the chat has over the page: the lower half of it stays the page's. */
private const val HALF = 0.5f

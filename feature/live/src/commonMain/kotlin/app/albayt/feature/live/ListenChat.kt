package app.albayt.feature.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.component.LocalReducedMotion
import app.albayt.core.designsystem.component.MenuItem
import app.albayt.core.designsystem.component.MenuList
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.RoundAct
import app.albayt.core.designsystem.component.RoundMark
import app.albayt.core.designsystem.component.SheetTitle
import app.albayt.core.designsystem.component.lastOf
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.localization.AppFormatter
import app.albayt.core.ui.words
import app.albayt.feature.live.resources.Res
import app.albayt.feature.live.resources.live_chat_block
import app.albayt.feature.live.resources.live_chat_block_note
import app.albayt.feature.live.resources.live_chat_blocked
import app.albayt.feature.live.resources.live_chat_delete_mine
import app.albayt.feature.live.resources.live_chat_dislike
import app.albayt.feature.live.resources.live_chat_dislike_note
import app.albayt.feature.live.resources.live_chat_dislike_undo
import app.albayt.feature.live.resources.live_chat_disliked
import app.albayt.feature.live.resources.live_chat_menu_note
import app.albayt.feature.live.resources.live_chat_not_done
import app.albayt.feature.live.resources.live_chat_not_done_so
import app.albayt.feature.live.resources.live_chat_reply
import app.albayt.feature.live.resources.live_chat_report
import app.albayt.feature.live.resources.live_chat_report_note
import app.albayt.feature.live.resources.live_chat_reported
import app.albayt.feature.live.resources.live_person_unnamed
import app.albayt.feature.live.resources.recite_chat
import org.jetbrains.compose.resources.stringResource

/**
 * The chat's button while the live is recited (L3i): it joins the foot's row once the reciter opened the chat, with how
 * many messages came since it was last in sight.
 */
@Composable
internal fun ChatRound(chat: ChatIs, format: AppFormatter, enabled: Boolean, onOpen: () -> Unit) = RoundAct(
    icon = AppIcon.Chat,
    label = stringResource(Res.string.recite_chat),
    onClick = onOpen,
    mark = chat.unread.takeIf { it > 0 }?.let { RoundMark.Count(format.digits(it.coerceAtMost(MOST_COUNTED))) },
    state = chat.unread.takeIf { it > 0 }?.let { newMessages(it, format) },
    enabled = enabled,
)

/**
 * The chat while the live is recited (L3j): a sheet over the lower half of the page, so that the ayah stays in sight
 * over it and the wheel goes on. Closed by the reciter while words stand unsent, it keeps them, and says so. What the
 * page says for a moment is said in it, over the field: a report and its «تراجع» are of a message that is read here.
 */
@Composable
internal fun ListenChatSheet(
    state: LiveUiState,
    format: AppFormatter,
    onIntent: (LiveIntent) -> Unit,
    still: Boolean,
) = ModalSheet(
    visible = state.chatSheet && state.page is LivePage.OnAir,
    onDismiss = { onIntent(LiveIntent.CloseChat) },
    reducedMotion = still || LocalReducedMotion.current,
    scrolls = false,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.s6)) {
        SheetTitle(stringResource(Res.string.recite_chat))
        ChatOfTheLive(
            chat = state.chat,
            format = format,
            onChat = { onIntent(LiveIntent.InChat(it)) },
            modifier = Modifier.fillMaxHeight(HALF),
            line = { SaidLine(state, format, onIntent) },
        )
    }
}

/**
 * The ⋮ of a message for whoever listens (L4e): «بلّغ», one press, and «احجب»; and of one's own, «احذف». Titled with
 * the writer's name alone, as whoever runs the live has it ([ChatMenuSheet]).
 */
@Composable
internal fun ListenerMenuSheet(state: LiveUiState, onIntent: (LiveIntent) -> Unit, still: Boolean) {
    val menu = state.chat.menu
    val shown = lastOf(menu)
    ActsSheet(
        visible = menu != null,
        name = shown?.message?.by?.name,
        acts = shown?.acts.orEmpty(),
        mine = shown?.message?.mine == true,
        still = still,
        onDismiss = { onIntent(LiveIntent.InChat(ChatIntent.CloseMenu)) },
        onAct = { onIntent(LiveIntent.InChat(ChatIntent.Do(it))) },
    )
}

/** The same two, of somebody of the stage pressed in «في البث». */
@Composable
internal fun PersonSheet(state: LiveUiState, onIntent: (LiveIntent) -> Unit, still: Boolean) {
    val shown = lastOf(state.person)
    ActsSheet(
        visible = state.person != null,
        name = shown?.person?.name,
        acts = shown?.acts.orEmpty(),
        mine = false,
        still = still,
        onDismiss = { onIntent(LiveIntent.ClosePerson) },
        onAct = { onIntent(if (it == ChatAct.Block) LiveIntent.Block else LiveIntent.Report) },
    )
}

@Suppress("LongParameterList") // what it is about, what may be done, and the two ways out
@Composable
private fun ActsSheet(
    visible: Boolean,
    name: String?,
    acts: List<ChatAct>,
    mine: Boolean,
    still: Boolean,
    onDismiss: () -> Unit,
    onAct: (ChatAct) -> Unit,
) = ModalSheet(visible, onDismiss, reducedMotion = still || LocalReducedMotion.current) {
    MenuList(
        items = acts.mapNotNull { act -> act.item { onAct(act) } },
        title = name ?: stringResource(Res.string.live_person_unnamed),
        note = stringResource(Res.string.live_chat_menu_note).takeIf { mine },
    )
}

@Composable
private fun ChatAct.item(onPress: () -> Unit): MenuItem? = when (this) {
    ChatAct.Report -> MenuItem(
        AppIcon.Report,
        stringResource(Res.string.live_chat_report),
        stringResource(Res.string.live_chat_report_note),
        onPress,
    )
    ChatAct.Block -> MenuItem(
        AppIcon.Block,
        stringResource(Res.string.live_chat_block),
        stringResource(Res.string.live_chat_block_note),
        onPress,
    )
    ChatAct.Reply -> MenuItem(AppIcon.Reply, stringResource(Res.string.live_chat_reply), onClick = onPress)
    ChatAct.Delete -> MenuItem(AppIcon.Delete, stringResource(Res.string.live_chat_delete_mine), onClick = onPress)
    ChatAct.Dislike -> MenuItem(
        AppIcon.Dislike,
        stringResource(Res.string.live_chat_dislike),
        stringResource(Res.string.live_chat_dislike_note),
        onPress,
    )
    ChatAct.UndoDislike ->
        MenuItem(AppIcon.Dislike, stringResource(Res.string.live_chat_dislike_undo), onClick = onPress)
    // Whoever runs the live is offered these, on their own pages.
    ChatAct.StopWriting, ChatAct.Remove -> null
}

/** What the page says once of its chat. */
@Composable
internal fun ChatSaid.words(): String = when (this) {
    is ChatSaid.ReportSent -> stringResource(Res.string.live_chat_reported)
    is ChatSaid.Done -> stringResource(Res.string.live_chat_blocked)
    ChatSaid.Disliked -> stringResource(Res.string.live_chat_disliked)
    is ChatSaid.NotDone -> notDone(problem)
}

@Composable
private fun notDone(problem: Problem?): String {
    val why = problem?.words()?.body ?: return stringResource(Res.string.live_chat_not_done_so)
    return stringResource(Res.string.live_chat_not_done, why)
}

/** The part of its sheet that the chat has over the page: the upper half of it stays the wheel's. */
private const val HALF = 0.5f

/** The mark on the button holds two digits. */
private const val MOST_COUNTED = 99

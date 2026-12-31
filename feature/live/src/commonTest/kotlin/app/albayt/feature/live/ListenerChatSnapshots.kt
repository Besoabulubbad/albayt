package app.albayt.feature.live

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import app.albayt.core.domain.SoundState
import app.albayt.core.live.MessageId
import app.albayt.core.live.Moment
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.Reported
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.AppLanguage
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen

/** The listener's chat (design v10 L3i, L3j, L4a, L4e, L6c), in every state its page has. */
internal val listenerChatSnapshots = listOf(
    // L4a: a break, the chat under the fixed ayah, and the hand beside the field.
    SnapshotCase("live_chat", fullMatrix = true, screen = SnapshotScreen.Page) { Listens(aBreakWith(theChat())) },
    SnapshotCase("live_chatEmpty") { Listens(aBreakWith(theChat().copy(lines = emptyList()))) },
    SnapshotCase("live_chatTyped") { Listens(aBreakWith(theChat().copy(draft = "هل نقف هنا؟", typed = 11))) },
    // L4b: what stands over the chat while they write. No picture has a keyboard, so it is pictured by itself.
    SnapshotCase("live_chatWhileWriting", fullMatrix = true) {
        val state = aBreakWith(theChat())
        val voices = Voices(remember { mutableStateOf(VoicesHeard()) }, there = true)
        WhileWriting(state.page as LivePage.OnAir, state, AppFormatter(AppLanguage.Arabic), voices, onIntent = {})
    },
    // Not signed in: it is read, and a press on the field opens the way in.
    SnapshotCase("live_chatVisitor") {
        Listens(aBreakWith(theChat().copy(writing = Writing.NeedsAccount), Standing.None))
    },
    // Somebody of the stage: their own row stands under the field.
    SnapshotCase("live_chatSeated", fullMatrix = true) {
        Listens(aBreakWith(theChat(), Standing.Seated(OwnMicrophoneIs.Closed)))
    },
    // L6c: stopped from writing, with the hand still theirs; L3j: closed on words that were not sent.
    SnapshotCase("live_chatStopped", fullMatrix = true) {
        Listens(aBreakWith(theChat().copy(writing = Writing.Stopped)))
    },
    SnapshotCase("live_chatClosedOnWords", fullMatrix = true) { Listens(aBreakWith(closedOnWords)) },
    // L3i: he recites with the chat on: its button beside the hand, and what came since.
    SnapshotCase("live_chatButton", fullMatrix = true, screen = SnapshotScreen.Page) {
        Listens(recitesWith(theChat().copy(unread = 3)))
    },
    SnapshotCase("live_chatButtonSeated") {
        Listens(recitesWith(theChat().copy(unread = 3), Standing.Seated(OwnMicrophoneIs.HeldClosed)))
    },
    // L3j: opened over the wheel, which goes on.
    SnapshotCase("live_chatSheet", fullMatrix = true, screen = SnapshotScreen.Page) {
        Listens(recitesWith(theChat()).copy(chatSheet = true))
    },
    // L4e: a message's menu and a person's, and what is said of each act.
    SnapshotCase("live_chatMenu", fullMatrix = true) {
        Listens(aBreakWith(theChat().copy(menu = ChatMenu(sarasMessage, forAListener))))
    },
    // After «لم يعجبني»: the menu offers to take it back, and the page says once where it went.
    SnapshotCase("live_chatMenuDisliked") {
        val acts = listOf(ChatAct.Reply, ChatAct.UndoDislike, ChatAct.Report, ChatAct.Block)
        Listens(aBreakWith(theChat().copy(menu = ChatMenu(sarasMessage, acts))))
    },
    SnapshotCase("live_chatDisliked") {
        Listens(aBreakWith(theChat()).copy(said = LiveSaid.InChat(ChatSaid.Disliked)))
    },
    // A service from before the likes, and one who was stopped from writing: nothing stands at a message's end.
    SnapshotCase("live_chatNoLikes") {
        val plain = theChat().lines.map { if (it is ChatLine.Message) it.copy(likes = 0, mayReact = false) else it }
        Listens(aBreakWith(theChat().copy(lines = plain)))
    },
    SnapshotCase("live_chatMenuOwn") {
        val own = ChatMenu(sarasMessage.copy(mine = true), listOf(ChatAct.Reply, ChatAct.Delete))
        Listens(aBreakWith(theChat().copy(menu = own)))
    },
    // A visitor's menu has no «ردّ»: the head and the second card are all there is.
    SnapshotCase("live_chatMenuVisitor") {
        val reads = theChat().copy(
            writing = Writing.NeedsAccount,
            menu = ChatMenu(sarasMessage, listOf(ChatAct.Dislike, ChatAct.Report, ChatAct.Block)),
        )
        Listens(aBreakWith(reads))
    },
    // Said once on a phone, in the list, the first time an open chat is seen on it (L4a).
    SnapshotCase("live_chatHint") {
        val lines = theChat().lines.let { it.take(2) + ChatLine.Hint + it.drop(2) }
        Listens(aBreakWith(theChat().copy(lines = lines)))
    },
    // The eleventh message within fifteen seconds: the words are in the field again, and it sends nothing (K6).
    SnapshotCase("live_chatTooSoon") {
        Listens(aBreakWith(theChat().copy(draft = "شكرًا", typed = 5, tooSoon = true)))
    },
    // A message is being answered, and a name is being written: both stand over the field.
    SnapshotCase("live_chatAnswering", fullMatrix = true) {
        val answering = theChat().let { it.copy(lines = it.lines + anAnswer.copy(mayReact = true)) }.copy(
            draft = "شكرًا @",
            typed = 7,
            replyingTo = Quoted(sarasMessage.id, sarasMessage.by, sarasMessage.text),
            names = listOf(
                Writer(PersonId("5"), "مريم عبد الرحمن", 22),
                Writer(PersonId("3"), "يوسف", null),
                sarasMessage.by,
                Writer(PersonId("1"), "ليلى", 33, LivePart.Moderator),
            ),
        )
        Listens(aBreakWith(answering))
    },
    // Said to this person: an answer to what they wrote, and their name.
    SnapshotCase("live_chatToMe") {
        val lines = (theChat().lines + anAnswer).map {
            when ((it as? ChatLine.Message)?.id?.value) {
                "5" -> (it as ChatLine.Message)
                    .copy(toMe = ToMe.Names, text = "@ليلى جزاكم الله خيرًا", names = listOf(0..4))
                "6" -> (it as ChatLine.Message).copy(toMe = ToMe.Answers, quote = Quoted(MessageId("0")))
                else -> it
            }
        }
        Listens(aBreakWith(theChat().copy(lines = lines)))
    },
    SnapshotCase("live_chatPerson") {
        Listens(aBreakWith(theChat()).copy(person = PersonMenu(sara, listOf(ChatAct.Report, ChatAct.Block))))
    },
    SnapshotCase("live_chatReported", fullMatrix = true) { Listens(aBreakWith(theChat()).copy(said = reported)) },
    SnapshotCase("live_chatSheetReported") { Listens(recitesWith(theChat()).copy(chatSheet = true, said = reported)) },
    SnapshotCase("live_chatBlocked") {
        Listens(aBreakWith(theChat()).copy(said = LiveSaid.InChat(ChatSaid.Done(ChatAct.Block, sarasMessage.by))))
    },
)

/** The chat as a listener reads it: nothing in it is theirs, and nothing is typed. */
internal fun theChat() = aChat().let { chat ->
    chat.copy(
        // Nothing in it is theirs, so each may be liked; and how many did not like one is not a listener's to know.
        lines = chat.lines.map {
            if (it is ChatLine.Message) it.copy(mine = false, mayReact = true, dislikes = null) else it
        },
        draft = "",
        typed = 0,
    )
}

/** What a listener may do with another's message. */
internal val forAListener = listOf(ChatAct.Reply, ChatAct.Dislike, ChatAct.Report, ChatAct.Block)

private val closedOnWords = ChatIs(draft = "هل نقف هنا؟", typed = 11, writing = Writing.ClosedOnWords)

internal val sarasMessage = ChatLine.Message(
    MessageId("2"),
    Writer(PersonId("sara"), "سارة", 25),
    "هل الصبر في الآية ١٥٣ عام في كل أمر؟",
    Moment(73_440_000),
)

private val ahmad = OnStage(PersonId("ahmad"), "أحمد", 12, micOpen = true, isReciter = true)
internal val sara = OnStage(PersonId("sara"), "سارة", 25, micOpen = true, isReciter = false)
private val oneself = OnStage(PersonId("me"), "ليلى", 33, micOpen = false, isReciter = false, isMe = true)

private fun LiveUiState.with(chat: ChatIs, phase: Phase, place: PlaceShown, standing: Standing) = copy(
    title = "تلاوة المساء",
    page = LivePage.OnAir(
        OnAirLive(
            phase = phase,
            listeners = 1420,
            stage = listOf(ahmad, sara) + listOfNotNull(oneself.takeIf { standing is Standing.Seated }),
            seats = 9,
            chatOpen = chat.isOpen,
            place = place,
        ),
    ),
    signedIn = standing != Standing.None,
    sound = SoundState.On(),
    standing = standing,
    asks = true,
    chat = chat,
)

/** A break with [chat] on the page, for somebody who stands in the live as [standing] says. */
internal fun aBreakWith(chat: ChatIs, standing: Standing = Standing.Listens(HandIs.Down)) =
    LiveUiState().with(chat, Phase.Break, LiveSamples.wheel(1, fixed = FixedWhy.Chosen), standing)

/** The same while the reciter is away: the ayah he stopped at is fixed, and the chat goes on. */
internal fun awayWith(chat: ChatIs, standing: Standing = Standing.Listens(HandIs.Down)) =
    LiveUiState().with(chat, Phase.ReciterAway, LiveSamples.wheel(1, fixed = FixedWhy.LastRecited), standing)

/** The same while he recites, with the chat behind its button. */
internal fun recitesWith(chat: ChatIs, standing: Standing = Standing.Listens(HandIs.Down)) =
    LiveUiState().with(chat, Phase.Reciting, LiveSamples.wheel(1), standing)

private val reported = LiveSaid.InChat(
    ChatSaid.ReportSent(Reported.AMessage(MessageId("2"))),
)

@Composable
private fun Listens(state: LiveUiState) = LiveScreen(state, onIntent = {}, still = true)

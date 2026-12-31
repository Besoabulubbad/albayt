package app.albayt.feature.live

import app.albayt.core.live.ChatAsk
import app.albayt.core.live.MessageId
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.StateAsk
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.CastMember
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.realtime.standin.StandInPhone
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.time.Duration

/**
 * What the tests of a live's chat stand on: the stand-in for the service, which runs the real rules, a reciter on a
 * phone of his own, and pages that show the chat and nothing else, each for one person on one phone.
 */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class LiveChatKit {

    protected val house = StandInHouse()
    protected val live = house.scriptedLive
    protected val reciter = house.phone("his-phone")
    protected val memory = ChatMemory()
    private var ids = 0

    /** A page that shows the chat and nothing else: it is told of the live as its pages are, and keeps what is said. */
    internal inner class Shown(val phone: StandInPhone, scope: TestScope, memory: ChatMemory) : LiveChat.Page {
        val said = mutableListOf<ChatSaid>()
        var signIns = 0
        private val works = mutableListOf<Job>()
        private val scope = scope.backgroundScope
        val chat = LiveChat(live, phone.lives, memory, this, HouseClock(house)) { MessageId("message-${ids++}") }

        init {
            works += this.scope.launch {
                phone.lives.state.collect { link ->
                    when (link) {
                        is LiveLink.In -> chat.seen(link.seen, returning = false)
                        is LiveLink.Returning -> chat.seen(link.seen, returning = true)
                        else -> Unit
                    }
                }
            }
        }

        val now: ChatIs get() = chat.chat
        val messages: List<ChatLine.Message> get() = now.lines.filterIsInstance<ChatLine.Message>()
        val read: List<String> get() = messages.map { it.text }

        override fun launch(work: suspend () -> Unit): Job = scope.launch { work() }.also { works += it }
        override fun changed() = Unit
        override fun say(said: ChatSaid) {
            this.said += said
        }

        override fun signIn() {
            signIns++
        }

        /** The page is left, and what it was doing with it. */
        fun leave() = works.forEach { it.cancel() }
    }

    internal suspend fun TestScope.onAir(chat: Boolean = true) {
        reciter.signInAs(Cast.reciter)
        reciter.lives.ask(live, StateAsk.Begin)
        reciter.lives.ask(live, StateAsk.StartBreak)
        if (chat) reciter.lives.ask(live, ChatAsk.OpenChat)
        runCurrent()
    }

    internal suspend fun TestScope.comes(who: CastMember, memory: ChatMemory = ChatMemory()): Shown {
        val phone = house.phone("phone-of-${who.id.value}")
        phone.signInAs(who)
        phone.lives.ask(live, PresenceAsk.Enter())
        return Shown(phone, this, memory).also { runCurrent() }
    }

    internal fun TestScope.does(page: Shown, vararg intents: ChatIntent) {
        intents.forEach { page.chat.does(it) }
        runCurrent()
    }

    internal fun TestScope.writes(page: Shown, text: String) = does(page, ChatIntent.Typed(text), ChatIntent.Send)

    internal fun TestScope.pass(time: Duration) {
        advanceTimeBy(time)
        runCurrent()
    }

    internal suspend fun TestScope.reciterAsks(ask: ChatAsk) {
        reciter.lives.ask(live, ask)
        runCurrent()
    }

    internal fun Shown.menuOf(text: String): ChatMenu {
        chat.does(ChatIntent.OpenMenu(messages.first { it.text == text }.id))
        return assertNotNull(now.menu)
    }

    internal fun StandInPhone.view() = assertIs<LiveLink.In>(lives.state.value).seen.view
}

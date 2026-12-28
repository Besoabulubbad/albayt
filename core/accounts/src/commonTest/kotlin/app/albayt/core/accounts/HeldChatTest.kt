package app.albayt.core.accounts

import app.albayt.core.live.Ask
import app.albayt.core.live.Asker
import app.albayt.core.live.Ayah
import app.albayt.core.live.ChatAsk
import app.albayt.core.live.DeviceId
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveView
import app.albayt.core.live.LocalDay
import app.albayt.core.live.MessageId
import app.albayt.core.live.PersonId
import app.albayt.core.live.PlaceAsk
import app.albayt.core.live.Plan
import app.albayt.core.live.Portion
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.Reported
import app.albayt.core.live.Role
import app.albayt.core.live.StateAsk
import app.albayt.core.live.seenBy
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.InVoice
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.SeenLive
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.VoiceName
import app.albayt.core.realtime.VoiceRoom
import app.albayt.core.realtime.VoiceState
import app.albayt.core.realtime.valueOrNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * A live's chat as a phone holds it, over a service that keeps the chat apart from the live and sends what came since
 * (docs/specs/live-chat-apart.md). The service in memory holds the live whole, so what the rules would send this
 * person is known at every moment, and what the phone shows is held to it. A service of before is
 * [LivesOnFirebaseTest]'s.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HeldChatTest {

    private val service = FakeService().apply { lives.keepsChatApart = true }

    private class Phone(val accounts: AccountsOnFirebase, val sound: MutableStateFlow<VoiceState>) {
        val lives get() = accounts.lives
        val seen: SeenLive
            get() = (lives.state.value as? LiveLink.In)?.seen ?: fail("not in a live: ${lives.state.value}")
        val view: LiveView get() = seen.view
        val me get() = assertNotNull(accounts.account.state.value.account).id
    }

    private suspend fun TestScope.phone(word: String, role: Role = Role.Member): Phone {
        val scope = CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler))
        val sound = MutableStateFlow<VoiceState>(VoiceState.Left)
        val accounts = AccountsOnFirebase(
            FakeSheet(SheetAnswer.Chosen(word, null)),
            PhoneSignIns(service),
            service,
            FakeKept(),
            { true },
            MutableStateFlow(true),
            scope,
            sound = sound,
            clock = testScheduler.timeSource,
        )
        val made = assertNotNull(accounts.session.signIn(SignInProvider.Google).valueOrNull())
        service.records.getValue(made.id.value).role = role.name
        accounts.refresh()
        return Phone(accounts, sound)
    }

    private suspend fun Phone.did(live: LiveId, ask: Ask) =
        assertEquals(Answer.Done(Unit), lives.ask(live, ask), "$ask")

    private suspend fun begun(reciter: Phone): LiveId {
        val live = assertNotNull(reciter.accounts.schedule.set(PLAN, at = null).valueOrNull())
        reciter.did(live, StateAsk.Begin)
        reciter.did(live, ChatAsk.OpenChat)
        return live
    }

    /** The room of [live] says its word to every one of [phones]. */
    private fun said(live: LiveId, vararg phones: Phone) = phones.forEach { phone ->
        val word = service.lives.number(live.value)
        val now = InVoice(VoiceName("me"), emptySet(), hasLeave = false, microphoneOpen = false, word)
        phone.sound.value = VoiceState.In(VoiceRoom.OfLive(live), now)
    }

    private fun asked(): List<JsonObject> {
        val ofALive = service.lives.asks.filter { it.word("ask") in setOf("live", "seeLive", "seeChat") }
        service.lives.asks.clear()
        return ofALive
    }

    private fun write(id: String) = ChatAsk.Write(MessageId(id), "رسالة $id")

    @Test
    fun at_the_rooms_word_the_chat_alone_is_asked_for_and_only_what_came_since_is_sent() = runTest {
        val (reciter, sara, noor) = Triple(phone("ahmad", Role.Reciter), phone("sara"), phone("noor"))
        val live = begun(reciter)
        listOf(sara, noor).forEach { it.did(live, PresenceAsk.Enter()) }
        repeat(3) { sara.did(live, write("m$it")) }
        said(live, noor)
        advanceTimeBy(2.seconds)
        assertEquals(listOf("m0", "m1", "m2"), noor.view.messages.map { it.id.value })
        asked()
        sara.did(live, write("m3"))
        asked()
        said(live, noor)
        runCurrent()
        val ask = asked().single()
        assertEquals("seeChat", ask.word("ask"))
        assertEquals(service.lives.number(live.value), ask.long("word"))
        // How far it had read, and that its person blocked nobody.
        assertEquals(listOf(3L, 0L), listOf(ask.long("chat"), ask.long("blocked")))
        assertEquals(listOf("m0", "m1", "m2", "m3"), noor.view.messages.map { it.id.value })
        assertEquals(service.lives.number(live.value), noor.view.revision)
        assertTrue(sara.me in noor.seen.faces)
    }

    @Test
    fun a_press_says_nothing_of_the_chat_and_a_message_of_that_very_moment_is_not_missed() = runTest {
        val (reciter, sara) = phone("ahmad", Role.Reciter) to phone("sara")
        val live = begun(reciter)
        sara.did(live, PresenceAsk.Enter())
        sara.did(live, write("m1"))
        said(live, reciter)
        advanceTimeBy(1.seconds)
        assertEquals(1, reciter.view.messages.size)
        // Written as he presses: his answer brings the place and not the message, and what he showed stays.
        sara.did(live, write("m2"))
        reciter.did(live, PlaceAsk.MovePlace(AYAH))
        assertEquals(AYAH, reciter.view.place)
        assertEquals(1, reciter.view.messages.size)
        said(live, reciter)
        advanceTimeBy(1.seconds)
        assertEquals(listOf("m1", "m2"), reciter.view.messages.map { it.id.value })
    }

    @Test
    fun asking_for_the_chat_is_no_word_that_the_phone_is_there_which_has_its_own_time() = runTest {
        val (reciter, sara, noor) = Triple(phone("ahmad", Role.Reciter), phone("sara"), phone("noor"))
        val live = begun(reciter)
        listOf(sara, noor).forEach { it.did(live, PresenceAsk.Enter()) }
        said(live, noor)
        advanceTimeBy(1.seconds)
        asked()
        // A message every four seconds for a minute and a half: each has the chat asked for.
        repeat(22) {
            sara.did(live, write("m$it"))
            said(live, noor)
            service.now += 4_000
            advanceTimeBy(4.seconds)
        }
        val mine = asked().filter { it.word("phone") == noor.phoneName(live) }.map { it.word("ask") }
        assertEquals(22, mine.count { it == "seeChat" })
        assertTrue(mine.count { it == "seeLive" } in 2..3, "$mine")
    }

    private fun Phone.phoneName(live: LiveId): String =
        service.lives.lives.getValue(live.value).people.getValue(me).links.keys.single().value

    @Test
    fun a_part_that_arrives_late_brings_nothing_back() = runTest {
        val (reciter, sara, noor) = Triple(phone("ahmad", Role.Reciter), phone("sara"), phone("noor"))
        val live = begun(reciter)
        listOf(sara, noor).forEach { it.did(live, PresenceAsk.Enter()) }
        sara.did(live, write("m1"))
        // Read while the message was there, and four seconds on its way.
        service.onTheWay = { ask -> if (ask.word("ask") == "seeLive") delay(4.seconds) }
        val late = launch { noor.accounts.refresh() }
        advanceTimeBy(1.seconds)
        service.onTheWay = {}
        sara.did(live, ChatAsk.DeleteMessage(MessageId("m1")))
        noor.accounts.refresh()
        assertTrue(noor.view.messages.isEmpty())
        advanceTimeBy(5.seconds)
        late.join()
        assertTrue(noor.view.messages.isEmpty(), "what was deleted does not come back with an older answer")
    }

    @Test
    fun an_answer_from_before_a_block_does_not_show_the_blocked_persons_words_again() = runTest {
        val (reciter, sara, noor) = Triple(phone("ahmad", Role.Reciter), phone("sara"), phone("noor"))
        val live = begun(reciter)
        listOf(sara, noor).forEach { it.did(live, PresenceAsk.Enter()) }
        noor.did(live, write("m1"))
        // Sara's phone asks, and the answer with the message is still on its way as she blocks its writer.
        service.onTheWay = { ask -> if (ask.word("ask") == "seeLive") delay(4.seconds) }
        val late = launch { sara.accounts.refresh() }
        advanceTimeBy(1.seconds)
        service.onTheWay = {}
        sara.did(live, ChatAsk.Block(noor.me))
        assertTrue(sara.view.messages.isEmpty())
        advanceTimeBy(5.seconds)
        late.join()
        assertTrue(sara.view.messages.isEmpty())
    }

    @Test
    fun a_moderators_message_keeps_its_mark_after_a_press_that_says_nothing_of_the_chat() = runTest {
        val (reciter, omar) = phone("ahmad", Role.Reciter) to phone("omar", Role.Moderator)
        val live = begun(reciter)
        omar.did(live, PresenceAsk.Enter())
        omar.did(live, write("m1"))
        said(live, reciter)
        advanceTimeBy(1.seconds)
        assertTrue(omar.me in reciter.view.moderators)
        reciter.did(live, PlaceAsk.MovePlace(AYAH))
        assertEquals(listOf("m1"), reciter.view.messages.map { it.id.value })
        assertTrue(omar.me in reciter.view.moderators)
        assertTrue(omar.me in reciter.seen.faces)
    }

    @Test
    fun a_phone_shows_what_the_rules_send_its_person_whatever_happens_and_in_whatever_order_it_arrives() = runTest {
        var compared = 0
        for (seed in 1..12) {
            val draw = Random(seed)
            service.onTheWay = {}
            val reciter = phone("ahmad-$seed", Role.Reciter)
            val moderator = phone("omar-$seed", Role.Moderator)
            val phones = listOf(reciter, moderator) + listOf("sara", "noor", "salma").map { phone("$it-$seed") }
            val live = begun(reciter)
            phones.drop(1).forEach { it.did(live, PresenceAsk.Enter()) }
            // From now on every answer is up to a second and a half on its way, so they pass one another.
            service.onTheWay = { ask -> if ("chat" in ask) delay(draw.nextInt(1500).milliseconds) }
            var made = 0
            repeat(60) {
                val some = MessageId("m${1 + draw.nextInt(maxOf(1, made))}")
                val ask = when (draw.nextInt(9)) {
                    0, 1, 2 -> write("m${++made}")
                    3 -> ChatAsk.DeleteMessage(some)
                    4 -> ChatAsk.Report(Reported.AMessage(some))
                    5 -> ChatAsk.Keep(Reported.AMessage(some))
                    6 -> PlaceAsk.MovePlace(Ayah(2, 1 + draw.nextInt(286)))
                    7 -> ChatAsk.Block(phones.random(draw).me).takeIf { draw.nextInt(5) == 0 } ?: write("m${++made}")
                    else -> ChatAsk.TakeBackReport(Reported.AMessage(some))
                }
                val one = phones.random(draw)
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { one.lives.ask(live, ask) }
                service.now += draw.nextInt(3000)
                advanceTimeBy(draw.nextInt(900).milliseconds)
                said(live, *phones.filter { draw.nextInt(4) > 0 }.toTypedArray())
            }
            said(live, *phones.toTypedArray())
            advanceTimeBy(12.seconds)
            val whole = service.lives.lives.getValue(live.value)
            for (phone in phones) {
                val by = Asker(phone.me, phone.view.me.role, DeviceId(phone.phoneName(live)))
                val truth = whole.seenBy(by, service.lives.blocked[phone.me.value].orEmpty().map(::PersonId).toSet())
                val which = "seed $seed, ${phone.me.value}"
                assertEquals(truth.messages, phone.view.messages, which)
                assertEquals(truth.running?.reportedMessages, phone.view.running?.reportedMessages, which)
                assertEquals(truth.place, phone.view.place, which)
                val writers = truth.messages.map { it.by }.toSet()
                val runs = phone.view.moderators.filter { it in writers }
                assertEquals(truth.moderators.filter { it in writers }, runs, which)
                assertTrue(phone.seen.faces.keys.containsAll(writers), which)
                compared += truth.messages.size
            }
            reciter.did(live, StateAsk.End())
            phones.forEach { it.accounts.session.signOut() }
        }
        assertTrue(compared > 300, "$compared messages")
    }

    @Test
    fun the_service_changed_under_a_live_lets_the_old_chat_go_and_shows_nothing_twice() = runTest {
        service.lives.keepsChatApart = false
        val (reciter, sara, noor) = Triple(phone("ahmad", Role.Reciter), phone("sara"), phone("noor"))
        val live = begun(reciter)
        listOf(sara, noor).forEach { it.did(live, PresenceAsk.Enter()) }
        repeat(2) { sara.did(live, write("old-$it")) }
        listOf(reciter, noor).forEach { it.accounts.refresh() }
        val all = listOf(reciter, sara, noor)
        assertEquals(listOf(2, 2, 2), all.map { it.view.messages.size })
        service.lives.isChangedForOneThatKeepsTheChatApart()
        // Three phones, and three first answers: a press, which says nothing of the chat; a message, and it is one that
        // the service of before had taken while its answer was lost, sent again under its name; and a mere look.
        reciter.did(live, PlaceAsk.MovePlace(AYAH))
        assertEquals(emptyList(), reciter.view.messages)
        sara.did(live, write("old-1"))
        assertEquals(listOf("old-1"), sara.view.messages.map { it.id.value })
        noor.accounts.refresh()
        assertEquals(listOf("old-1"), noor.view.messages.map { it.id.value })
        assertEquals(AYAH, noor.view.place)
        // From then on all three hold the chat a part at a time, by the word alone.
        asked()
        noor.did(live, write("new"))
        said(live, *all.toTypedArray())
        advanceTimeBy(2.seconds)
        all.forEach { assertEquals(listOf("old-1", "new"), it.view.messages.map { each -> each.id.value }) }
        assertTrue(asked().any { it.word("ask") == "seeChat" })
    }

    @Test
    fun a_service_from_before_is_never_asked_for_what_it_does_not_know() = runTest {
        service.lives.keepsChatApart = false
        val (reciter, sara, noor) = Triple(phone("ahmad", Role.Reciter), phone("sara"), phone("noor"))
        val live = begun(reciter)
        listOf(sara, noor).forEach { it.did(live, PresenceAsk.Enter()) }
        repeat(5) {
            sara.did(live, write("m$it"))
            said(live, noor)
            advanceTimeBy(1.seconds)
        }
        assertEquals(5, noor.view.messages.size)
        val mine = asked()
        assertTrue(mine.none { it.word("ask") == "seeChat" })
        assertTrue(mine.all { it["chat"] is JsonNull && (it["chat"] as JsonPrimitive).longOrNull == null })
    }

    private companion object {
        val PLAN = Plan("تلاوة", Portion.Hizb(1), LocalDay(20_000), minute = 0)
        val AYAH = Ayah(2, 255)
    }
}

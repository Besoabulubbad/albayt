package app.albayt.core.accounts

import app.albayt.core.common.Cause
import app.albayt.core.live.Ask
import app.albayt.core.live.Asker
import app.albayt.core.live.Ayah
import app.albayt.core.live.ChatAsk
import app.albayt.core.live.DeviceId
import app.albayt.core.live.EndReason
import app.albayt.core.live.Event
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveView
import app.albayt.core.live.LocalDay
import app.albayt.core.live.MessageId
import app.albayt.core.live.Moment
import app.albayt.core.live.Notice
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.PlaceAsk
import app.albayt.core.live.PlaceHead
import app.albayt.core.live.PlaceHeard
import app.albayt.core.live.Plan
import app.albayt.core.live.Portion
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.Refusal
import app.albayt.core.live.Role
import app.albayt.core.live.StageAsk
import app.albayt.core.live.StateAsk
import app.albayt.core.live.SubjectId
import app.albayt.core.live.Way
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.InVoice
import app.albayt.core.realtime.LiveCard
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.ScheduleState
import app.albayt.core.realtime.SeenLive
import app.albayt.core.realtime.SentOut
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.Subject
import app.albayt.core.realtime.VoiceName
import app.albayt.core.realtime.VoiceRoom
import app.albayt.core.realtime.VoiceState
import app.albayt.core.realtime.valueOrNull
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * A live on Firebase, held to this module's own rules over a service kept in memory, which judges by the shared
 * rules as the function does: how the phone learns that something changed, what it asks and how often, that order of
 * arrival means nothing, and what a lost connection becomes. Time is the test's. What the real function answers is
 * shown against the emulator suite (`EmulatorContractTest`, `EmulatorLivesTest`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LargeClass") // one test for each thing a phone is told, asks, loses or gets late
open class LivesOnFirebaseTest {

    /** Which service answers: one that keeps a live's chat apart from it, or one of before. */
    protected open val chatApart: Boolean get() = false

    /** The sign-in one phone's library keeps, over the one [service]. */
    private class OwnSignIns(private val service: FakeService) : SignIns {
        override var kept: String? = null
            private set

        override suspend fun enter(idToken: String): Entered {
            val id = "id-of-$idToken"
            service.signIns += id
            kept = id
            return Entered.As(id)
        }

        override suspend fun pass(renew: Boolean): Pass {
            val id = kept
            if (id == null || (renew && id !in service.signIns)) return Pass.Ended
            return Pass.Held("$id#0", service.records[id]?.role)
        }

        override fun leave() {
            kept = null
        }
    }

    private class Phone(
        val accounts: AccountsOnFirebase,
        val sound: MutableStateFlow<VoiceState>,
        val network: MutableStateFlow<Boolean>,
    ) {
        val lives get() = accounts.lives
        val link: LiveLink get() = lives.state.value
        val seen: SeenLive get() = (link as? LiveLink.In)?.seen ?: fail("the phone is not in a live: $link")
        val view: LiveView get() = seen.view

        /** The ayah of the wheel, and what its head says. */
        val wheel: Pair<Ayah?, PlaceHead> get() = view.place to seen.head
        val me get() = assertNotNull(accounts.account.state.value.account).id

        fun card(live: LiveId): LiveCard? =
            (accounts.schedule.state.value as ScheduleState.Known).lives.firstOrNull { it.id == live }

        private var said = 0L

        /** The Mac says in the room of [live] what it heard, on its reciter. */
        fun isTold(live: LiveId, count: Int, ayah: Ayah?, head: PlaceHead = PlaceHead.Following) {
            said += 1
            hears(live, inRoom(live)?.number, PlaceHeard(count, ayah, head, said))
        }

        /** The phone is in the voice room of [live], whose word is [number], and was told there what was [heard]. */
        fun hears(live: LiveId, number: Long?, heard: PlaceHeard? = inRoom(live)?.heard) {
            val now = InVoice(VoiceName("me"), emptySet(), hasLeave = false, microphoneOpen = false, number, heard)
            sound.value = VoiceState.In(VoiceRoom.OfLive(live), now)
        }

        private fun inRoom(live: LiveId): InVoice? =
            (sound.value as? VoiceState.In)?.takeIf { it.room == VoiceRoom.OfLive(live) }?.now
    }

    private val service = FakeService().apply { lives.keepsChatApart = chatApart }

    private suspend fun TestScope.phone(word: String, role: Role = Role.Member): Phone {
        val scope = CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler))
        val sound = MutableStateFlow<VoiceState>(VoiceState.Left)
        val network = MutableStateFlow(true)
        val accounts = AccountsOnFirebase(
            FakeSheet(SheetAnswer.Chosen(word, null)),
            OwnSignIns(service),
            service,
            FakeKept(),
            { true },
            MutableStateFlow(true),
            scope,
            sound = sound,
            clock = testScheduler.timeSource,
            network = network,
        )
        val made = assertNotNull(accounts.session.signIn(SignInProvider.Google).valueOrNull())
        service.records.getValue(made.id.value).role = role.name
        accounts.refresh()
        return Phone(accounts, sound, network)
    }

    private suspend fun Phone.did(live: LiveId, ask: Ask) = assertEquals(
        Answer.Done(Unit),
        lives.ask(live, ask),
        "$ask",
    )

    /** A live [reciter] set to begin now, and began. */
    private suspend fun begun(reciter: Phone): LiveId {
        val live = assertNotNull(reciter.accounts.schedule.set(PLAN, at = null).valueOrNull())
        reciter.did(live, StateAsk.Begin)
        return live
    }

    /** What was asked of a live that runs since the last look, by name: a request's in the rules, or "see". */
    private fun asked(): List<String> = service.lives.asks
        .filter { it.word("ask") in setOf("live", "seeLive", "seeChat") }
        .map { if (it.word("ask") == "live") (it.getValue("what") as JsonObject).word("ask").orEmpty() else "see" }
        .also { service.lives.asks.clear() }

    private fun <T> TestScope.watch(flow: Flow<T>): List<T> {
        val seen = ArrayList<T>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { flow.collect { seen += it } }
        return seen
    }

    @Test
    fun a_phone_nobody_is_signed_in_on_is_in_no_live_and_asks_the_service_nothing() = runTest {
        val phone = phone("reem")
        phone.accounts.session.signOut()
        asked()
        for (ask in listOf(PresenceAsk.Enter(), PresenceAsk.Enter(Way.Card), PresenceAsk.Leave, StateAsk.Begin)) {
            assertEquals(Answer.Refused(Refusal.NeedsAccount), phone.lives.ask(LiveId("live-1"), ask), "$ask")
        }
        assertEquals(LiveLink.Out, phone.link)
        assertTrue(asked().isEmpty())
    }

    /** A subject's line is read where the service sends one, and what this app does not know is passed over. */
    @Test
    fun a_subject_comes_with_its_line_or_without_and_with_whatever_a_later_service_adds() = runTest {
        val reciter = phone("ahmad", Role.Reciter)
        val live = begun(reciter)
        service.lives.spoil = { answer ->
            val subjects = buildJsonArray {
                addJsonObject {
                    put("id", "words")
                    put("name", "شرح كلمات")
                    put("about", "معنى كلمة في الآية")
                    put("later", 1)
                }
                addJsonObject {
                    put("id", "recitation")
                    put("name", "التلاوة")
                }
            }
            JsonObject(answer + ("subjects" to subjects))
        }
        val phone = phone("reem")
        phone.did(live, PresenceAsk.Enter(Way.Inside))
        assertEquals(
            listOf(
                Subject(SubjectId("words"), "شرح كلمات", "معنى كلمة في الآية"),
                Subject(SubjectId("recitation"), "التلاوة"),
            ),
            assertIs<LiveLink.In>(phone.link).seen.subjects,
        )
    }

    @Test
    fun a_live_is_entered_and_left_as_it_leaves_the_phone_and_its_card_says_the_same() = runTest {
        val reciter = phone("ahmad", Role.Reciter)
        val phone = phone("reem")
        val live = begun(reciter)
        phone.accounts.schedule.refresh()
        asked()
        val links = watch(phone.lives.state)
        phone.did(live, PresenceAsk.Enter(Way.Card))
        assertEquals(listOf(LiveLink.Out, LiveLink.Joining(live)), links.take(2))
        assertEquals(3, links.size)
        assertEquals(Way.Card, phone.view.me.way)
        assertEquals(1, phone.card(live)?.listeners)
        // Exactly what the function is asked: the live, this phone's name, the request in the rules' words, how far it
        // has read the chat and whether its person blocked anybody, and nothing of who asks, which the sign-in says.
        val sent = service.lives.asks.last { it.word("ask") == "live" }
        assertEquals(setOf("ask", "live", "phone", "what", "chat", "blocked"), sent.keys)
        assertEquals(live.value, sent.word("live"))
        assertEquals(
            buildJsonObject {
                put("ask", "Enter")
                put("way", "Card")
            },
            sent["what"],
        )
        val name = assertNotNull(sent.word("phone"))
        val held = phone.view.revision
        phone.did(live, PresenceAsk.Enter(Way.Inside))
        val again = service.lives.asks.last { it.word("ask") == "live" }
        assertEquals(name, again.word("phone"), "one name for one phone")
        assertEquals(held, again.long("newer"), "and the number it held")
        // The faces of the people the live names, and the reciter's among them.
        assertEquals(setOf(reciter.me), (phone.link as LiveLink.In).seen.faces.keys)
        // And what the reciter is called in the voice room, so that a page can show whose voice it is.
        assertEquals(
            mapOf(reciter.me to VoiceName("voice-of-${reciter.me.value}")),
            (phone.link as LiveLink.In).seen.voices,
        )
        phone.did(live, PresenceAsk.Leave)
        assertEquals(LiveLink.Out, phone.link)
        assertEquals(0, phone.card(live)?.listeners)
        // Left, it is asked about no more.
        asked()
        advanceTimeBy(1.hours)
        assertTrue(asked().isEmpty() || asked().none { it == "Leave" })
        assertEquals(Answer.Refused(Refusal.NotInTheLive), phone.lives.ask(live, PresenceAsk.Leave))
    }

    @Test
    fun the_rooms_word_has_the_live_asked_for_at_once_and_a_word_it_holds_does_not() = runTest {
        val reciter = phone("ahmad", Role.Reciter)
        val phone = phone("reem")
        val live = begun(reciter)
        phone.did(live, PresenceAsk.Enter())
        phone.hears(live, service.lives.number(live.value))
        advanceTimeBy(2.seconds)
        asked()
        // Another phone moves the place; the service writes the number into the room.
        reciter.did(live, PlaceAsk.MovePlace(AYAH))
        asked()
        phone.hears(live, service.lives.number(live.value))
        runCurrent()
        assertEquals(AYAH, phone.view.place)
        assertEquals(listOf("see"), asked())
        // The same word, a lower one, none, and the word of another room: nothing is asked.
        val number = service.lives.number(live.value)
        for (word in listOf(number, number - 1, null)) phone.hears(live, word)
        phone.hears(LiveId("another"), number + 5)
        phone.hears(live, number)
        advanceTimeBy(900.milliseconds)
        assertTrue(asked().none { it != "see" })
        assertEquals(AYAH, phone.view.place)
    }

    @Test
    fun a_room_that_lets_the_phone_go_has_the_live_asked_for_at_once() = runTest {
        val reciter = phone("ahmad", Role.Reciter)
        val phone = phone("reem")
        val live = begun(reciter)
        phone.did(live, PresenceAsk.Enter())
        phone.hears(live, service.lives.number(live.value))
        advanceTimeBy(5.seconds)
        reciter.did(live, StateAsk.End())
        assertEquals(Phase.Reciting, phone.view.phase)
        // The live is over and its room is closed: no word of it is left to say so.
        phone.sound.value = VoiceState.Out(VoiceRoom.OfLive(live), SentOut.Closed)
        runCurrent()
        assertEquals(Phase.Ended, phone.view.phase)
    }

    @Test
    fun changes_that_come_faster_than_two_a_second_are_asked_for_together() = runTest {
        service.lives.every = HOUR_MS
        val reciter = phone("ahmad", Role.Reciter)
        val phone = phone("reem")
        val live = begun(reciter)
        phone.did(live, PresenceAsk.Enter())
        phone.hears(live, service.lives.number(live.value))
        advanceTimeBy(5.seconds)
        reciter.accounts.session.signOut()
        asked()
        // Twenty changes in two seconds: the first is asked for at once, the rest twice a second.
        repeat(20) { round ->
            service.lives.happened(
                live.value,
                Event.Asked(asker("someone-$round"), PresenceAsk.Enter(), Moment(service.now + round)),
            )
            phone.hears(live, service.lives.number(live.value))
            advanceTimeBy(100.milliseconds)
        }
        advanceTimeBy(1.seconds)
        assertEquals(5, asked().size)
        assertEquals(service.lives.number(live.value), phone.view.revision, "and it holds the last of them")
    }

    @Test
    fun what_a_phone_costs_in_an_hour_is_what_the_page_says() = runTest {
        val reciter = phone("ahmad", Role.Reciter)
        val inTheRoom = phone("reem")
        val live = begun(reciter)
        // Each alone, so that each is counted alone: the reciter's phone is asked for by the service every three
        // seconds, a listener's in the room every thirty, one in no room every ten.
        reciter.accounts.session.signOut()
        inTheRoom.did(live, PresenceAsk.Enter())
        inTheRoom.hears(live, service.lives.number(live.value))
        runCurrent()
        asked()
        advanceTimeBy(1.hours + 1.milliseconds)
        assertEquals(120, asked().size)
        inTheRoom.sound.value = VoiceState.Left
        runCurrent()
        asked()
        advanceTimeBy(1.hours + 1.milliseconds)
        assertEquals(360, asked().size)
        // The reciter's own, wherever it is: each three seconds, as the service says it.
        val live2 = begun(phone("ahmad", Role.Reciter).also { service.lives.apart = 3_000 })
        inTheRoom.did(live, PresenceAsk.Leave)
        asked()
        advanceTimeBy(1.hours + 1.milliseconds)
        assertEquals(1200, asked().size, live2.value)
    }

    @Test
    fun an_answer_that_arrives_after_a_newer_one_changes_nothing() = runTest {
        val reciter = phone("ahmad", Role.Reciter)
        val phone = phone("reem")
        val live = begun(reciter)
        phone.did(live, PresenceAsk.Enter())
        reciter.did(live, PlaceAsk.MovePlace(AYAH))
        // An answer is made and is slow on its way back; meanwhile the place moves, and the phone asks again.
        val slow = CompletableDeferred<Unit>()
        service.onTheWay = { slow.await() }
        val first = async { phone.accounts.refresh() }
        advanceTimeBy(1.seconds)
        service.onTheWay = {}
        reciter.did(live, PlaceAsk.MovePlace(NEXT))
        phone.accounts.lives.ask(live, StageAsk.RaiseHand)
        assertEquals(NEXT, phone.view.place)
        val held = phone.view.revision
        slow.complete(Unit)
        first.await()
        assertEquals(NEXT, phone.view.place, "the older state came last, and is not taken")
        assertEquals(held, phone.view.revision)
    }

    @Test
    fun a_connection_missed_once_is_tried_again_quietly_and_then_said_and_the_phone_returns() = runTest {
        val reciter = phone("ahmad", Role.Reciter)
        val phone = phone("reem")
        val live = begun(reciter)
        phone.did(live, PresenceAsk.Enter())
        reciter.did(live, PlaceAsk.MovePlace(AYAH))
        advanceTimeBy(11.seconds)
        val links = watch(phone.lives.state)
        // Once: nothing is said, and it is asked again at once.
        service.lives.failing = Asked.Failed(Cause.Offline)
        advanceTimeBy(9.seconds + 200.milliseconds)
        service.lives.failing = null
        advanceTimeBy(1.seconds)
        assertEquals(1, links.size, "nothing was said: $links")
        // Longer: it says that it is returning, with the live as it was last seen.
        service.lives.failing = Asked.Failed(Cause.Offline)
        advanceTimeBy(12.seconds)
        val returning = assertIs<LiveLink.Returning>(phone.link)
        assertEquals(AYAH, returning.seen.view.place)
        reciter.accounts.session.signOut()
        service.lives.failing = null
        advanceTimeBy(3.seconds)
        assertIs<LiveLink.In>(phone.link)
    }

    /** In the live's sound a phone asks every thirty seconds: cut off just after, it would say nothing for as long. */
    @Test
    fun a_phone_that_knows_it_has_no_network_says_so_at_once_and_not_when_it_was_next_due() = runTest {
        val reciter = phone("ahmad", Role.Reciter)
        val phone = phone("reem")
        val live = begun(reciter)
        phone.did(live, PresenceAsk.Enter())
        phone.hears(live, phone.view.revision)
        advanceTimeBy(1.seconds)
        reciter.accounts.session.signOut()

        // From one network to the next there is none for a moment.
        val links = watch(phone.lives.state)
        phone.network.value = false
        advanceTimeBy(900.milliseconds)
        phone.network.value = true
        advanceTimeBy(5.seconds)
        assertEquals(1, links.size, "nothing was said: $links")

        service.lives.failing = Asked.Failed(Cause.Offline)
        phone.network.value = false
        advanceTimeBy(2.seconds)
        assertIs<LiveLink.Returning>(phone.link)
        service.lives.failing = null
        phone.network.value = true
        advanceTimeBy(3.seconds)
        assertIs<LiveLink.In>(phone.link)
    }

    /** Each second of it is one in which nobody hears the reciter, or the listener hears nobody. */
    @Test
    fun a_phone_whose_network_is_back_looks_at_once_and_not_when_it_would_next_have_tried() = runTest {
        val reciter = phone("ahmad", Role.Reciter)
        val phone = phone("reem")
        val live = begun(reciter)
        phone.did(live, PresenceAsk.Enter())
        reciter.accounts.session.signOut()
        service.lives.failing = Asked.Failed(Cause.Offline)
        phone.network.value = false
        // The last try was a tenth of a second ago, and the next is due in almost two seconds.
        advanceTimeBy(1.seconds + 600.milliseconds + 2.seconds + 100.milliseconds)
        assertIs<LiveLink.Returning>(phone.link)
        service.lives.failing = null
        phone.network.value = true
        advanceTimeBy(500.milliseconds)
        assertIs<LiveLink.In>(phone.link)

        // A network that is there and does not carry yet is asked again soon, and not after the whole wait.
        service.lives.failing = Asked.Failed(Cause.Offline)
        phone.network.value = false
        advanceTimeBy(5.seconds)
        phone.network.value = true
        advanceTimeBy(500.milliseconds)
        assertIs<LiveLink.Returning>(phone.link)
        service.lives.failing = null
        advanceTimeBy(600.milliseconds)
        assertIs<LiveLink.In>(phone.link)
    }

    @Test
    fun after_thirty_seconds_the_phone_stops_trying_and_entering_again_is_the_way_back() = runTest {
        val reciter = phone("ahmad", Role.Reciter)
        val phone = phone("reem")
        val live = begun(reciter)
        reciter.accounts.session.signOut()
        phone.did(live, PresenceAsk.Enter())
        service.lives.failing = Asked.Failed(Cause.Offline)
        advanceTimeBy(10.seconds + 29.seconds)
        assertIs<LiveLink.Returning>(phone.link)
        advanceTimeBy(5.seconds)
        assertEquals(LiveLink.Lost(live, Cause.Offline), phone.link)
        asked()
        advanceTimeBy(1.hours)
        assertTrue(asked().isEmpty(), "it stopped trying")
        assertEquals(Answer.Failed(Cause.Offline), phone.lives.ask(live, PresenceAsk.Enter()))
        assertEquals(LiveLink.Out, phone.link)
        service.lives.failing = null
        // The service had it still: that it is in it already is no reason to be kept out.
        phone.did(live, PresenceAsk.Enter())
        assertEquals(Way.Inside, phone.view.me.way)
    }

    @Test
    fun a_phone_the_service_let_go_enters_again_as_it_was_and_what_was_asked_is_asked_again() = runTest {
        val reciter = phone("ahmad", Role.Reciter)
        val phone = phone("reem")
        val live = begun(reciter)
        phone.did(live, PresenceAsk.Enter(Way.Card))
        service.lives.letGo(live.value, phone.me)
        asked()
        advanceTimeBy(11.seconds)
        assertTrue(asked().filter { it != "see" } == listOf("Enter"))
        assertEquals(Way.Card, phone.view.me.way)
        phone.did(live, PresenceAsk.Enter(Way.Inside))
        service.lives.letGo(live.value, phone.me)
        asked()
        phone.did(live, StageAsk.RaiseHand)
        assertEquals(listOf("RaiseHand", "Enter", "RaiseHand"), asked().filter { it != "see" })
        assertTrue(phone.view.me.handUp)
    }

    @Test
    fun a_reciter_nobody_would_hear_is_told_that_the_service_does_not_answer() = runTest {
        val reciter = phone("ahmad", Role.Reciter)
        val live = begun(reciter)
        // The voice server is gone: the service lets him go and does not take him back.
        service.lives.failing = Asked.Refused(Refusal.NotInTheLive.name)
        service.onTheWay = { service.lives.failing = Asked.Refused(Refusal.VoiceNotThere.name) }
        advanceTimeBy(11.seconds)
        assertEquals(LiveLink.Lost(live, Cause.Service), reciter.link)
    }

    @Test
    fun a_beginning_whose_answer_was_lost_is_found_done() = runTest {
        val reciter = phone("ahmad", Role.Reciter)
        val live = assertNotNull(reciter.accounts.schedule.set(PLAN, at = null).valueOrNull())
        // The service began it, and the answer did not arrive.
        val lost = service.lives
        lost.spoil = { JsonObject(emptyMap()) }
        assertEquals(Answer.Failed(Cause.Unexpected), reciter.lives.ask(live, StateAsk.Begin))
        assertEquals(LiveLink.Out, reciter.link)
        lost.spoil = { it }
        reciter.did(live, StateAsk.Begin)
        assertEquals(Phase.Reciting, reciter.view.phase)
        assertTrue(reciter.view.me.isReciter)
        // While it follows the live, asked again it is refused as the rules refuse it.
        assertEquals(Answer.Refused(Refusal.AlreadySo), reciter.lives.ask(live, StateAsk.Begin))
    }

    @Test
    fun a_live_that_is_over_says_how_and_is_asked_about_no_more() = runTest {
        val reciter = phone("ahmad", Role.Reciter)
        val phone = phone("reem")
        val live = begun(reciter)
        phone.did(live, PresenceAsk.Enter())
        reciter.did(live, StateAsk.StartBreak)
        reciter.did(live, ChatAsk.OpenChat)
        phone.did(live, ChatAsk.Write(MessageId("m1"), "سلام"))
        val told = watch(phone.lives.told)
        reciter.did(live, StateAsk.End())
        assertEquals(EndReason.ByTheReciter, reciter.view.endReason)
        assertNull(reciter.card(live), "it is on no card")
        advanceTimeBy(11.seconds)
        assertEquals(Phase.Ended, phone.view.phase)
        assertEquals(EndReason.ByTheReciter, phone.view.endReason)
        assertTrue(phone.view.messages.isEmpty() && phone.view.stage.isEmpty())
        assertEquals("تلاوة", phone.view.title, "what it was is what this phone was sent before")
        assertEquals(1, told.count { it == Notice.Ended(EndReason.ByTheReciter, chatKept = false) })
        asked()
        advanceTimeBy(1.hours)
        assertTrue(asked().isEmpty())
        assertEquals(Answer.Refused(Refusal.LiveEnded), phone.lives.ask(live, StageAsk.RaiseHand))
        assertEquals(Phase.Ended, phone.view.phase)
        assertEquals(Answer.Refused(Refusal.LiveEnded), phone.lives.ask(live, PresenceAsk.Leave))
        assertEquals(LiveLink.Out, phone.link)
    }

    @Test
    fun a_live_the_service_has_nothing_of_is_gone() = runTest {
        val reciter = phone("ahmad", Role.Reciter)
        val phone = phone("reem")
        val live = begun(reciter)
        phone.did(live, PresenceAsk.Enter())
        service.lives.lives.clear()
        advanceTimeBy(11.seconds)
        assertEquals(LiveLink.Lost(live, Cause.Gone), phone.link)
    }

    @Test
    fun a_person_who_was_removed_is_shown_it_and_is_asked_about_no_more() = runTest {
        val reciter = phone("ahmad", Role.Reciter)
        val phone = phone("reem")
        val live = begun(reciter)
        phone.did(live, PresenceAsk.Enter())
        val told = watch(phone.lives.told)
        reciter.did(live, StageAsk.Remove(phone.me))
        // They press something before their phone has heard: the state says it before the answer does.
        assertEquals(Answer.Refused(Refusal.Removed), phone.lives.ask(live, StageAsk.RaiseHand))
        assertTrue(phone.view.me.removed)
        assertEquals(listOf<Notice>(Notice.RemovedFromTheLive), told.toList())
        reciter.accounts.session.signOut()
        advanceTimeBy(11.seconds)
        asked()
        advanceTimeBy(1.hours)
        assertTrue(asked().isEmpty())
        assertEquals(Answer.Refused(Refusal.Removed), phone.lives.ask(live, PresenceAsk.Enter()))
        assertTrue(phone.view.me.removed)
    }

    @Test
    fun a_notice_is_said_once_however_often_its_state_is_asked_for() = runTest {
        val reciter = phone("ahmad", Role.Reciter)
        val phone = phone("reem")
        val live = begun(reciter)
        phone.did(live, PresenceAsk.Enter())
        val told = watch(phone.lives.told)
        reciter.did(live, PlaceAsk.MovePlace(AYAH))
        listOf(async { phone.accounts.refresh() }, async { phone.accounts.refresh() }).forEach { it.await() }
        phone.did(live, StageAsk.RaiseHand)
        assertEquals(listOf<Notice>(Notice.PlaceIs(AYAH)), told.toList())
        // One the app does not know, sent by a later service, is left out, and the state is taken all the same.
        reciter.did(live, PlaceAsk.MovePlace(NEXT))
        service.lives.spoil = { given ->
            val more = (given["told"] as? JsonArray).orEmpty().map {
                JsonObject((it as JsonObject) + ("what" to JsonPrimitive("SomethingNew")))
            }
            JsonObject(given + ("told" to JsonArray(more)))
        }
        phone.accounts.refresh()
        assertEquals(NEXT, phone.view.place)
        assertEquals(1, told.size)
    }

    @Test
    fun whoever_nudged_has_a_face_in_the_live_by_the_time_the_nudge_is_said() = runTest {
        val reciter = phone("ahmad", Role.Reciter)
        val moderator = phone("layla", Role.Moderator)
        val live = begun(reciter)
        moderator.did(live, PresenceAsk.Enter())
        val byThen = mutableListOf<Pair<PersonId?, Boolean>>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            reciter.lives.told.collect { said ->
                val faces = (reciter.lives.state.value as LiveLink.In).seen.faces
                if (said is Notice.Nudged) byThen += said.by to (said.by in faces)
            }
        }
        moderator.did(live, PlaceAsk.Nudge(AYAH, word = 2))
        reciter.accounts.refresh()
        val her = moderator.view.me.person
        assertEquals(listOf<Pair<PersonId?, Boolean>>(her to true), byThen)
        // The next answers do not bring it again, and the page may read the nudge only after them.
        reciter.did(live, PlaceAsk.MovePlace(AYAH))
        reciter.accounts.refresh()
        assertNull((reciter.view.stage.map { it.person } + reciter.view.moderators).find { it == her }, "she listens")
        assertTrue(her in (reciter.link as LiveLink.In).seen.faces)
    }

    @Test
    fun every_refusal_and_every_cause_is_passed_on_and_nothing_is_guessed_from_an_answer_that_is_none() = runTest {
        val reciter = phone("ahmad", Role.Reciter)
        val phone = phone("reem")
        val live = begun(reciter)
        for (why in Refusal.entries - Refusal.AlreadySo) {
            service.lives.failing = Asked.Refused(why.name)
            assertEquals(Answer.Refused(why), phone.lives.ask(live, PresenceAsk.Enter()), "$why")
            assertEquals(LiveLink.Out, phone.link, "$why")
        }
        service.lives.failing = Asked.Refused("NoWordOfOurs")
        assertEquals(Answer.Failed(Cause.Unexpected), phone.lives.ask(live, PresenceAsk.Enter()))
        for (cause in Cause.entries) {
            service.lives.failing = Asked.Failed(cause)
            assertEquals(Answer.Failed(cause), phone.lives.ask(live, PresenceAsk.Enter()), "$cause")
        }
        service.lives.failing = null
        val lacks = listOf("number", "view", "faces", "subjects", "told")
        for (field in lacks) {
            service.lives.spoil = { JsonObject(it - field) }
            assertEquals(Answer.Failed(Cause.Unexpected), phone.lives.ask(live, PresenceAsk.Enter()), field)
            assertEquals(LiveLink.Out, phone.link)
            service.lives.spoil = { it }
            phone.lives.ask(live, PresenceAsk.Leave)
        }
        phone.did(live, PresenceAsk.Enter())
    }

    @Test
    fun a_service_that_does_not_say_whose_a_voice_is_changes_nothing_else() = runTest {
        val reciter = phone("ahmad", Role.Reciter)
        val phone = phone("reem")
        val live = begun(reciter)
        service.lives.spoil = { JsonObject(it - "voices") }
        phone.did(live, PresenceAsk.Enter())
        val seen = (phone.link as LiveLink.In).seen
        assertEquals(emptyMap(), seen.voices)
        assertEquals(setOf(reciter.me), seen.faces.keys)
    }

    @Test
    fun entering_another_live_leaves_the_first_and_signing_out_leaves_it_too() = runTest {
        val reciter = phone("ahmad", Role.Reciter)
        val other = phone("fatima", Role.Owner)
        val phone = phone("reem")
        val first = begun(reciter)
        val second = begun(other)
        phone.did(first, PresenceAsk.Enter())
        phone.did(second, PresenceAsk.Enter())
        assertEquals(second, phone.view.id)
        assertEquals(0, service.lives.lives.getValue(first.value).listeners)
        assertEquals(1, service.lives.lives.getValue(second.value).listeners)
        phone.accounts.session.signOut()
        assertEquals(LiveLink.Out, phone.link)
        assertEquals(0, service.lives.lives.getValue(second.value).listeners)
    }

    @Test
    fun a_sign_in_that_is_no_more_ends_the_live_on_its_phone() = runTest {
        val reciter = phone("ahmad", Role.Reciter)
        val phone = phone("reem")
        val live = begun(reciter)
        phone.did(live, PresenceAsk.Enter())
        service.records -= phone.me.value
        service.signIns -= phone.me.value
        advanceTimeBy(11.seconds)
        assertEquals(LiveLink.Out, phone.link)
        assertNull(phone.accounts.account.state.value.account)
        asked()
        advanceTimeBy(60.seconds)
        assertTrue(asked().all { it == "see" })
    }

    @Test
    fun a_person_blocked_in_a_live_is_on_the_accounts_list_until_taken_off() = runTest {
        val reciter = phone("ahmad", Role.Reciter)
        val phone = phone("reem")
        val other = phone("nour")
        val live = begun(reciter)
        phone.did(live, PresenceAsk.Enter())
        other.did(live, PresenceAsk.Enter())
        reciter.did(live, StateAsk.StartBreak)
        reciter.did(live, ChatAsk.OpenChat)
        other.did(live, ChatAsk.Write(MessageId("m1"), "سلام"))
        phone.accounts.refresh()
        assertEquals(1, phone.view.messages.size)
        phone.did(live, ChatAsk.Block(other.me))
        assertTrue(phone.view.messages.isEmpty())
        assertEquals(listOf(other.me), phone.accounts.account.state.value.blocked.map { it.id })
        phone.accounts.refresh()
        assertEquals(
            listOf(other.me),
            phone.accounts.account.state.value.blocked.map { it.id },
            "as the service has it",
        )
        assertEquals(Answer.Done(Unit), phone.accounts.account.unblock(other.me))
        assertTrue(phone.accounts.account.state.value.blocked.isEmpty())
        assertEquals(1, phone.view.messages.size, "their words are sent again")
        assertFalse(phone.accounts.account.unblock(other.me) is Answer.Done)
    }

    /** The wheel that follows him: it is the room that says where he is, and the service is asked for nothing. */
    @Test
    fun the_ayah_the_mac_heard_is_shown_at_once_with_nothing_asked_until_a_person_puts_another() = runTest {
        val reciter = phone("ahmad", Role.Reciter)
        val phone = phone("reem")
        val live = begun(reciter)
        phone.did(live, PresenceAsk.Enter())
        assertEquals(null to PlaceHead.ByHand, phone.wheel)
        reciter.did(live, PlaceAsk.MovePlace(AYAH))
        phone.hears(live, service.lives.number(live.value))
        advanceTimeBy(1.seconds)
        assertEquals(AYAH to PlaceHead.ByHand, phone.wheel)
        asked()

        phone.isTold(live, count = 1, NEXT)
        assertEquals(NEXT to PlaceHead.Following, phone.wheel)
        phone.isTold(live, count = 1, NEXT, PlaceHead.Unsure)
        assertEquals(NEXT to PlaceHead.Unsure, phone.wheel)
        phone.isTold(LiveId("another"), count = 1, AYAH)
        assertEquals(NEXT to PlaceHead.Unsure, phone.wheel, "what is said in another room is not this live's")
        assertTrue(asked().isEmpty())

        // A person's word stands before all that was heard before it, whichever reaches the phone first.
        reciter.did(live, PlaceAsk.MovePlace(FAR))
        phone.hears(live, service.lives.number(live.value))
        advanceTimeBy(1.seconds)
        assertEquals(FAR to PlaceHead.ByHand, phone.wheel)
        phone.isTold(live, count = 1, NEXT)
        assertEquals(FAR to PlaceHead.ByHand, phone.wheel)
        phone.isTold(live, count = 2, FAR)
        assertEquals(FAR to PlaceHead.Following, phone.wheel)
        phone.isTold(live, count = 3, NEXT)
        assertEquals(NEXT to PlaceHead.Following, phone.wheel, "the Mac knew of it before this phone did")
    }

    @Test
    fun a_mac_that_says_nothing_while_he_recites_is_said_to_have_stopped_and_a_break_is_not_silence() = runTest {
        val reciter = phone("ahmad", Role.Reciter)
        val phone = phone("reem")
        val live = begun(reciter)
        phone.did(live, PresenceAsk.Enter())
        phone.isTold(live, count = 0, AYAH)
        advanceTimeBy(24.seconds)
        assertEquals(AYAH to PlaceHead.Following, phone.wheel)
        phone.isTold(live, count = 0, AYAH)
        advanceTimeBy(24.seconds)
        assertEquals(AYAH to PlaceHead.Following, phone.wheel, "said again, though nothing changed")
        advanceTimeBy(2.seconds)
        assertEquals(AYAH to PlaceHead.Stopped, phone.wheel)
        phone.isTold(live, count = 0, NEXT)
        assertEquals(NEXT to PlaceHead.Following, phone.wheel)

        // In a break it is the live's fixed ayah, and by hand. His play begins the waiting anew.
        service.lives.heard(live, 0, NEXT)
        reciter.did(live, StateAsk.StartBreak)
        phone.accounts.refresh()
        assertEquals(NEXT to PlaceHead.ByHand, phone.wheel)
        advanceTimeBy(5.minutes)
        reciter.did(live, StateAsk.Resume)
        phone.accounts.refresh()
        assertEquals(NEXT to PlaceHead.Following, phone.wheel)
        advanceTimeBy(24.seconds)
        assertEquals(NEXT to PlaceHead.Following, phone.wheel)
        advanceTimeBy(2.seconds)
        assertEquals(NEXT to PlaceHead.Stopped, phone.wheel)
    }

    @Test
    fun a_phone_in_no_room_is_given_the_ayah_that_was_heard_with_the_answer_that_nothing_is_newer() = runTest {
        val reciter = phone("ahmad", Role.Reciter)
        val phone = phone("reem")
        val live = begun(reciter)
        phone.did(live, PresenceAsk.Enter())
        reciter.did(live, PlaceAsk.MovePlace(AYAH))
        advanceTimeBy(11.seconds)
        val number = phone.view.revision
        service.lives.heard(live, 1, NEXT)
        advanceTimeBy(11.seconds)
        assertEquals(NEXT to PlaceHead.ByHand, phone.wheel)
        assertEquals(number, phone.view.revision)
    }

    @Test
    fun a_reciter_who_went_and_came_back_finds_the_wheel_where_the_mac_left_it() = runTest {
        val reciter = phone("ahmad", Role.Reciter)
        val phone = phone("reem")
        val live = begun(reciter)
        phone.did(live, PresenceAsk.Enter())
        phone.isTold(live, count = 0, AYAH)
        val before = PlaceHeard(count = 0, AYAH, PlaceHead.Following, said = 1)
        phone.isTold(live, count = 0, NEXT)
        // This phone comes into the room anew while his is gone, and what he carried with it.
        phone.hears(live, service.lives.number(live.value), heard = null)
        assertEquals(NEXT to PlaceHead.Following, phone.wheel)
        // He is back, with the words of an old pass on him, until the Mac says again where he is.
        phone.hears(live, service.lives.number(live.value), before)
        assertEquals(NEXT to PlaceHead.Following, phone.wheel)
        phone.isTold(live, count = 0, AYAH)
        assertEquals(AYAH to PlaceHead.Following, phone.wheel)
        // This phone loses the room and the service: the live is held as it was last seen, at the last ayah told.
        phone.sound.value = VoiceState.Left
        service.lives.failing = Asked.Failed(Cause.Offline)
        advanceTimeBy(14.seconds)
        assertEquals(AYAH, assertIs<LiveLink.Returning>(phone.link).seen.view.place)
        phone.isTold(live, count = 0, NEXT)
        assertEquals(NEXT, assertIs<LiveLink.Returning>(phone.link).seen.view.place)
    }

    private fun asker(who: String) = Asker(PersonId(who), Role.Member, DeviceId("phone-of-$who"))

    private companion object {
        val PLAN = Plan("تلاوة", Portion.Hizb(1), LocalDay(20_000), minute = 0)
        val AYAH = Ayah(2, 255)
        val NEXT = Ayah(2, 256)
        val FAR = Ayah(2, 260)
        const val HOUR_MS = 3_600_000L
    }
}

/** The same, over the service that keeps a live's chat apart from it (docs/specs/live-chat-apart.md). */
class LivesOnFirebaseChatApartTest : LivesOnFirebaseTest() {
    override val chatApart: Boolean get() = true
}

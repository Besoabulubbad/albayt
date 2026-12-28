package app.albayt.core.accounts

import app.albayt.core.live.LocalDay
import app.albayt.core.live.Moment
import app.albayt.core.live.Phase
import app.albayt.core.live.Plan
import app.albayt.core.live.Portion
import app.albayt.core.live.Role
import app.albayt.core.realtime.LiveCard
import app.albayt.core.realtime.ScheduleState
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.valueOrNull
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * The service's word that the lives' schedule moved, as a phone hears it (docs/specs/realtime.md, "A page that shows
 * the lives follows them"), over a service kept in memory: when the phone listens and when it stops, and what a word
 * that arrives sets going. When the real functions send it is the emulator's to show (`moved.test.ts`); that it
 * arrives at a phone, and how soon, is seen on a real phone.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ScheduleWordTest {

    private val google = SignInProvider.Google

    /** The messaging service's side of the subject: what it was asked, in order. */
    private class FakeSubject : LivesSubject {
        val asked = ArrayList<String>()

        override fun listen() {
            asked += LISTEN
        }

        override fun stop() {
            asked += STOP
        }
    }

    /** One phone in the house of [service]. [telling]: it can be told of its person's account too. */
    private class Phone(
        private val scope: CoroutineScope,
        val service: FakeService = FakeService(),
        word: String = "reem",
        private val telling: Telling? = null,
    ) {
        val sheet = FakeSheet(SheetAnswer.Chosen(word, null))
        val kept = FakeKept()
        val signIns = PhoneSignIns(service)
        val subject = FakeSubject()
        var inFront = true

        fun start() = AccountsOnFirebase(
            sheet,
            signIns,
            service,
            kept,
            { true },
            MutableStateFlow(true),
            scope,
            telling,
            hearing = Hearing(subject) { inFront },
        )

        /** What the phone asked of `house` about the schedule, and what it asked of everything else. */
        fun scheduleAsks(): Int =
            service.lives.asks.count { (it.getValue("ask") as JsonPrimitive).content == "schedule" }

        fun otherAsks(): Int = service.asks.size + service.houseAsks.size
    }

    private fun TestScope.scope() =
        CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler))

    // When it listens.

    @Test
    fun a_phone_nobody_ever_signed_in_on_asks_the_messaging_service_nothing() = runTest {
        val phone = Phone(scope())
        val accounts = phone.start()
        accounts.refresh()
        accounts.renewed()
        accounts.registered("fid-of-this-phone")
        assertEquals(emptyList<String>(), phone.subject.asked)
    }

    @Test
    fun it_listens_from_a_sign_in_to_a_sign_out_and_from_each_start_with_somebody_signed_in() = runTest {
        val phone = Phone(scope())
        val accounts = phone.start()
        accounts.session.signIn(google)
        assertEquals(listOf(LISTEN), phone.subject.asked)
        // What changes of the person and the app's returns are no reason to ask again.
        accounts.account.setName("ريم")
        accounts.refresh()
        assertEquals(listOf(LISTEN), phone.subject.asked)
        // The app's next start: said once more, so that a phone updated while somebody was signed in listens too.
        val again = phone.start()
        assertEquals(listOf(LISTEN, LISTEN), phone.subject.asked)
        again.session.signOut()
        assertEquals(listOf(LISTEN, LISTEN, STOP), phone.subject.asked)
        phone.start()
        assertEquals(listOf(LISTEN, LISTEN, STOP), phone.subject.asked, "nobody is signed in at this start")
    }

    @Test
    fun it_stops_with_a_deleted_account_and_when_the_service_no_longer_knows_the_person() = runTest {
        val phone = Phone(scope())
        val accounts = phone.start()
        accounts.session.signIn(google)
        accounts.session.deleteAccount()
        assertEquals(listOf(LISTEN, STOP), phone.subject.asked)

        // Deleted from another phone: learned at the next asking.
        accounts.session.signIn(google)
        val id = assertNotNull(phone.signIns.kept)
        phone.service.records -= id
        phone.service.signIns -= id
        accounts.refresh()
        assertEquals(listOf(LISTEN, STOP, LISTEN, STOP), phone.subject.asked)
    }

    @Test
    fun a_new_number_of_either_kind_listens_again_while_somebody_is_signed_in() = runTest {
        val phone = Phone(scope())
        val accounts = phone.start()
        accounts.session.signIn(google)
        accounts.registered("fid-made-anew")
        accounts.renewed()
        assertEquals(listOf(LISTEN, LISTEN, LISTEN), phone.subject.asked)
        accounts.session.signOut()
        accounts.renewed()
        assertEquals(listOf(LISTEN, LISTEN, LISTEN, STOP), phone.subject.asked)
    }

    @Test
    fun the_notices_switch_and_the_phones_leave_have_no_part_in_it() = runTest {
        val board = FakeBoard(allowed = false)
        val phone = Phone(scope(), telling = Telling(FakeAddress(), board) { START })
        phone.kept.noticesOff = true
        val accounts = phone.start()
        accounts.session.signIn(google)
        assertEquals(listOf(LISTEN), phone.subject.asked)
        assertTrue(phone.service.phones.isEmpty(), "no address of the phone is given for it")
        val before = phone.scheduleAsks()
        assertTrue(accounts.told(MOVED))
        assertEquals(before + 1, phone.scheduleAsks())
        assertTrue(board.shown.isEmpty(), "nothing is shown for it")
        accounts.notices.want(false)
        assertEquals(listOf(LISTEN), phone.subject.asked)
    }

    // What a word sets going.

    @Test
    fun a_live_another_person_sets_and_cancels_is_followed_at_each_word_and_the_schedule_alone_is_asked() = runTest {
        val phone = Phone(scope())
        val member = phone.start()
        member.session.signIn(google)
        val reciter = Phone(scope(), phone.service, "ahmad").start()
        val made = assertNotNull(reciter.session.signIn(google).valueOrNull())
        phone.service.records.getValue(made.id.value).role = Role.Reciter.name
        reciter.refresh()
        assertEquals(emptyList<LiveCard>(), member.lives())

        // It begins now, on another phone: this one does not know, until the word.
        val live = assertNotNull(reciter.schedule.set(PLAN, at = null).valueOrNull())
        assertEquals(emptyList<LiveCard>(), member.lives())
        val (asked, others) = phone.scheduleAsks() to phone.otherAsks()
        assertTrue(member.told(MOVED))
        assertEquals(listOf(live to Phase.AboutToBegin), member.lives().map { it.id to it.phase })
        assertEquals(asked + 1, phone.scheduleAsks())
        assertEquals(others, phone.otherAsks(), "not the account, not the role, not the requests")

        reciter.schedule.cancel(live)
        assertTrue(member.told(MOVED))
        assertEquals(emptyList<LiveCard>(), member.lives())
    }

    @Test
    fun behind_a_word_asks_nothing_and_the_return_to_the_app_does() = runTest {
        val phone = Phone(scope())
        val accounts = phone.start()
        accounts.session.signIn(google)
        val before = phone.scheduleAsks()
        phone.inFront = false
        assertTrue(accounts.told(MOVED), "it is this one's word all the same")
        assertEquals(before, phone.scheduleAsks())
        phone.inFront = true
        assertEquals(before, phone.scheduleAsks(), "it is not owed")
        accounts.refresh()
        assertEquals(before + 1, phone.scheduleAsks())
    }

    @Test
    fun words_that_come_while_the_service_is_asked_ask_once_more_after_its_answer_and_never_beside_it() = runTest {
        val phone = Phone(scope())
        val accounts = phone.start()
        accounts.session.signIn(google)
        val before = phone.scheduleAsks()
        var answers = CompletableDeferred<Unit>()
        var under = 0
        var most = 0
        phone.service.onTheWay = {
            under += 1
            most = maxOf(most, under)
            answers.await()
            under -= 1
        }
        repeat(4) { assertTrue(accounts.told(MOVED)) }
        assertEquals(before + 1, phone.scheduleAsks(), "the first is asked at once, and the others wait for its answer")
        answers.also { answers = CompletableDeferred() }.complete(Unit)
        assertEquals(before + 2, phone.scheduleAsks(), "all of them together ask once more")
        answers.complete(Unit)
        assertEquals(before + 2, phone.scheduleAsks())
        assertEquals(1, most)
        // Whatever comes after is heard as the first was.
        accounts.told(MOVED)
        assertEquals(before + 3, phone.scheduleAsks())
    }

    @Test
    fun a_word_on_a_phone_nobody_is_signed_in_on_asks_nothing_and_stops_the_listening_again() = runTest {
        val phone = Phone(scope())
        val accounts = phone.start()
        assertTrue(accounts.told(MOVED))
        assertEquals(listOf(STOP), phone.subject.asked)
        assertEquals(0, phone.scheduleAsks() + phone.otherAsks())
        assertEquals(ScheduleState.NotHere, accounts.schedule.state.value)

        // One that comes in the middle of a sign-in takes nothing from the person who is then signed in.
        phone.subject.asked.clear()
        phone.sheet.whileOpen = { accounts.told(MOVED) }
        accounts.session.signIn(google)
        assertEquals(listOf(LISTEN), phone.subject.asked)
    }

    @Test
    fun every_other_word_is_left_to_whose_it_is() = runTest {
        val phone = Phone(scope())
        val accounts = phone.start()
        accounts.session.signIn(google)
        val before = phone.scheduleAsks()
        listOf(mapOf("kind" to "update", "code" to "15"), mapOf("kind" to "live-soon", "live" to "live-1"), emptyMap())
            .forEach { assertFalse(accounts.told(it), "$it") }
        assertEquals(before, phone.scheduleAsks())
        // A build that hears none says so of this one too.
        val without = AccountsOnFirebase(
            FakeSheet(),
            FakeService(),
            FakeService(),
            FakeKept(),
            { true },
            MutableStateFlow(true),
            scope(),
        )
        assertFalse(without.told(MOVED))
    }

    private fun AccountsOnFirebase.lives(): List<LiveCard> =
        assertIs<ScheduleState.Known>(schedule.state.value).lives

    private companion object {
        const val LISTEN = "listen"
        const val STOP = "stop"
        const val START = 1_798_000_000_000L

        /** The word as the messaging service hands it over: its kind, and nothing else. */
        val MOVED = mapOf("kind" to "lives-moved")

        /** A plan for the day and the minute of [FakeService.now], on the world's own clock. */
        val PLAN = Moment(START).let { now ->
            val minutes = now.ms / 60_000
            Plan("تلاوة المساء", Portion.Hizb(3), LocalDay((minutes / 1440).toInt()), (minutes % 1440).toInt())
        }
    }
}

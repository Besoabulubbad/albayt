package app.albayt.core.accounts

import app.albayt.core.live.LiveId
import app.albayt.core.live.LocalDay
import app.albayt.core.live.Moment
import app.albayt.core.live.Phase
import app.albayt.core.live.Plan
import app.albayt.core.live.Portion
import app.albayt.core.live.Refusal
import app.albayt.core.live.Repeat
import app.albayt.core.live.Role
import app.albayt.core.live.StateAsk
import app.albayt.core.live.Weekday
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.LiveCard
import app.albayt.core.realtime.ScheduleRefusal
import app.albayt.core.realtime.ScheduleState
import app.albayt.core.realtime.SessionState
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.valueOrNull
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * The lives' schedule from its first press to a reminder, as the Android app does it, against the Firebase emulator
 * suite under the made-up project `demo-albayt` (ADR 0054, amended; docs/specs/realtime.md, "The schedule, on
 * Firebase"): Firebase's own Authentication library, the app's own requests to the function `house`, and the real
 * functions deciding who sets a live, what the clock moves, and who is told of what.
 *
 * **Nothing is sent, and nothing can be:** Cloud Messaging has no emulator. The functions hand each word they would
 * send to a listener of this test's, which keeps it; a word is then handed to the phone's side as its messaging
 * service would hand it, and Android's notifications are a board that keeps what would be shown. That a word arrives
 * at a phone at all is seen on a real phone only.
 *
 * Time passes in the emulator alone: every request carries the house's moment, and the tick is run at it. The
 * moments a test waits for stand minutes clear of the ones the rules name, since this Mac's own clock goes on
 * meanwhile.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@LooperMode(LooperMode.Mode.INSTRUMENTATION_TEST)
class EmulatorScheduleTest {

    private val quiet = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val house = EmulatorHouse(quiet)

    /** What the functions would have sent to phones, in order: each as Cloud Messaging would be handed it. */
    private val sent = CopyOnWriteArrayList<JsonObject>()

    /** What they would have sent to the subject phones listen to, and whether it is brought to those that do. */
    private val moved = CopyOnWriteArrayList<JsonObject>()

    @Volatile
    private var brings = false
    private var sink: HttpServer? = null

    @Before
    fun onlyWithTheEmulators() {
        assumeTrue("asked for with -PaccountsEmulator=true", emulatorsAsked())
        val port = System.getenv("TRIAL_SINK")?.substringAfterLast(':')?.toIntOrNull() ?: SINK_PORT
        sink = HttpServer.create(InetSocketAddress("127.0.0.1", port), 0).apply {
            createContext("/") { exchange ->
                val word = Json.parseToJsonElement(exchange.requestBody.readBytes().decodeToString()).jsonObject
                if (word.subject() == null) sent += word else moved += word
                if (word.subject() == "lives" && brings) house.hear(word.data())
                exchange.sendResponseHeaders(OK, "sent".length.toLong())
                exchange.responseBody.use { it.write("sent".toByteArray()) }
            }
            start()
        }
    }

    @AfterTest
    fun ended() {
        sink?.stop(0)
        quiet.cancel()
    }

    private fun flow(test: suspend TestScope.() -> Unit) = runTest(timeout = 5.minutes, testBody = test)

    private fun JsonObject.address(): String? = this["to"]?.jsonObject?.get("fid")?.jsonPrimitive?.content

    private fun JsonObject.subject(): String? = this["to"]?.jsonObject?.get("topic")?.jsonPrimitive?.content

    private fun JsonObject.data(): Map<String, String> =
        getValue("data").jsonObject.mapValues { it.value.jsonPrimitive.content }

    /** What was sent since the last look, and forgets it. */
    private fun taken(): List<JsonObject> = sent.toList().also { sent.clear() }

    private fun List<JsonObject>.toWhom(): List<String> = map { "${it.address()}:${it.data()["kind"]}" }.sorted()

    /** Someone signs in on a phone that can be told, and the phone has settled what it is told of. */
    private suspend fun signedIn(person: Person, role: Role? = null): EmulatorPhone {
        val phone = house.newPhone(person, told = true)
        if (role?.isOwner == true) house.owners(others = listOf(person.email))
        assertNotNull(phone.accounts.session.signIn(SignInProvider.Google).valueOrNull())
        if (role != null && !role.isOwner) house.give(phone, role)
        phone.accounts.refresh()
        return phone
    }

    private fun EmulatorPhone.id(): String =
        assertIs<SessionState.SignedIn>(accounts.session.state.value).account.id.value

    private fun EmulatorPhone.known(): ScheduleState.Known = assertIs<ScheduleState.Known>(
        accounts.schedule.state.value,
    )

    private fun EmulatorPhone.card(live: LiveId): LiveCard? = known().lives.firstOrNull { it.id == live }

    /** Waits, in real time, for something the phone does quietly after a word arrived. */
    private suspend fun until(what: String, so: () -> Boolean) = withContext(Dispatchers.Default) {
        withTimeout(20.seconds) {
            while (!so()) delay(STEP_MS)
        }
        assertTrue(so(), what)
    }

    /** A plan whose day and minute are [at]'s on the world's own clock, which is this house's phones' time zone. */
    private fun planFor(at: Moment, plan: Plan = PLAN): Plan =
        plan.copy(day = LocalDay((at.ms / DAY_MS).toInt()), minute = ((at.ms % DAY_MS) / MINUTE_MS).toInt())

    /** The hour [after] from the house's moment, with five minutes more, on the minute. */
    private fun hourIn(after: kotlin.time.Duration): Moment =
        Moment(house.now() + (after + 5.minutes).inWholeMilliseconds).let { Moment(it.ms - it.ms % MINUTE_MS) }

    @Test
    @Suppress("LongMethod") // one flow in its own order, from the live set to nothing of it left
    fun a_live_is_set_a_member_is_reminded_once_before_its_hour_and_once_quietly_when_it_never_begins() = flow {
        val owner = signedIn(Person("فاطمة", "فاطمة الزهراء"), Role.Owner)
        assertNotNull(owner.accounts.account.setName("فاطمة").valueOrNull())
        val person = Person("سارة", "سارة الأمل")
        val member = signedIn(person)
        val tablet = signedIn(person)
        val bystander = signedIn(Person("نور", "نور الهدى"))
        assertEquals(member.id(), tablet.id(), "one person, on two phones")
        taken()

        // The owner, who can recite with no other role, sets a live for tomorrow.
        val at = hourIn(24.hours)
        val live = assertNotNull(owner.accounts.schedule.set(planFor(at), at).valueOrNull())
        assertEquals(at, owner.card(live)?.at, "the service worked out the same hour from the plan and the zone")
        // The member sees it at their phone's next asking: its title, who recites, and when.
        assertEquals(Answer.Done(Unit), member.accounts.schedule.refresh())
        val card = assertNotNull(member.card(live))
        assertEquals(PLAN.title, card.title)
        assertEquals(PLAN.portion, card.portion)
        assertEquals(at, card.at)
        assertEquals(Phase.Scheduled, card.phase)
        assertEquals(listOf<String?>(owner.id(), "فاطمة"), card.reciter.run { listOf(id.value, name) })
        // «ذكّرني»: kept for the person and the live, with the moment it was asked and nothing else.
        assertEquals(Answer.Done(Unit), member.accounts.schedule.remind(live, on = true))
        assertTrue(member.card(live)!!.reminded)
        assertEquals(setOf("at"), house.document("plans/${live.value}/reminded/${member.id()}")?.keys)
        tablet.accounts.schedule.refresh()
        assertTrue(tablet.card(live)!!.reminded, "on the person's other phone")
        bystander.accounts.schedule.refresh()
        assertFalse(bystander.card(live)!!.reminded)
        assertEquals(emptyList<String>(), taken().toWhom(), "asking to be reminded tells nobody anything")

        // The clock is moved to twelve minutes before its hour and more: nothing yet.
        house.pass(24.hours - 12.minutes)
        assertEquals(emptyList<String>(), taken().toWhom())
        assertEquals(Phase.Scheduled, member.card(live)?.phase)
        // Ten minutes on, it is near: exactly one word for each phone of the person who asked, and no other.
        house.pass(10.minutes)
        val soon = taken()
        assertEquals(listOf("${member.address}:live-soon", "${tablet.address}:live-soon").sorted(), soon.toWhom())
        for (word in soon) assertEquals(mapOf("kind" to "live-soon", "live" to live.value), word.data())
        assertEquals(Phase.AboutToBegin, member.card(live)?.phase)
        // The word reaches the phone: it asks the schedule, and shows the app's own words.
        assertTrue(member.accounts.told(soon.first().data()))
        until("the reminder is shown") { member.board.showing[NoticePlace.Live] != null }
        assertEquals(Notice.LiveSoon(PLAN.title, "فاطمة"), member.board.showing[NoticePlace.Live])
        // The minutes pass, and nobody is told a second time.
        house.pass(3.minutes)
        assertEquals(emptyList<String>(), taken().toWhom())

        // No build can begin a live yet. An hour past its hour it is over: who was told it is near is told, quietly,
        // that it is not so; the phone takes its notice down; and the row is gone from every schedule.
        house.pass(65.minutes)
        val off = taken()
        assertEquals(listOf("${member.address}:live-off", "${tablet.address}:live-off").sorted(), off.toWhom())
        for (word in off) {
            assertEquals(mapOf("kind" to "live-off", "live" to live.value), word.data())
            assertEquals("true", word["quiet"]?.jsonPrimitive?.content)
        }
        assertTrue(member.accounts.told(off.first().data()))
        assertNull(member.board.showing[NoticePlace.Live])
        assertEquals(1, member.board.shown.size, "one notice was ever shown")
        for (phone in listOf(owner, member, bystander)) assertNull(phone.card(live))
        for (path in listOf(
            "plans/${live.value}",
            "lives/${live.value}",
            "plans/${live.value}/reminded/${member.id()}",
        )) {
            assertNull(house.document(path), path)
        }
        // Whatever passes after, nothing more is said of it.
        house.pass(2.hours)
        assertEquals(emptyList<String>(), taken().toWhom())
    }

    /**
     * The owner's own case, 27 December 2026: ذِكر open on one phone, a live begun on another. The page follows the
     * schedule's state ([app.albayt.core.realtime.Schedule.state]); here nothing asks for it on the first phone but
     * the word.
     */
    @Test
    fun a_live_set_begun_and_ended_on_another_phone_is_followed_at_the_services_word_alone() = flow {
        val reciter = signedIn(Person("أحمد", "أحمد السالم"), Role.Reciter)
        val member = signedIn(Person("سارة", "سارة الأمل"))
        assertTrue(member.subject.listens && reciter.subject.listens, "from the sign-in on")
        assertEquals(emptyList<LiveCard>(), member.known().lives)
        // He was told of the role he was given: what is counted begins after it.
        taken()
        moved.clear()
        brings = true
        val took = ArrayList<Long>()
        suspend fun follows(what: String, press: suspend () -> Unit, so: () -> Boolean) {
            val from = System.nanoTime()
            press()
            until(what, so)
            took += (System.nanoTime() - from) / NANOS_IN_A_MS
        }

        var live = LiveId("not set yet")
        follows("the live that was set", {
            live = assertNotNull(reciter.accounts.schedule.set(PLAN, at = null).valueOrNull())
        }) { member.card(live)?.phase == Phase.AboutToBegin }
        follows("on air", {
            assertEquals(Answer.Done(Unit), reciter.accounts.lives.ask(live, StateAsk.Begin))
        }) { member.card(live)?.phase == Phase.Reciting }
        // What happens inside it is on no card, and no word is sent for it.
        for (ask in listOf(StateAsk.StartBreak, StateAsk.Resume)) {
            assertEquals(Answer.Done(Unit), reciter.accounts.lives.ask(live, ask))
        }
        follows("over", {
            assertEquals(Answer.Done(Unit), reciter.accounts.lives.ask(live, StateAsk.End()))
        }) { member.card(live) == null }
        println("from the reciter's press, answered, to the card on another phone: $took ms")
        assertEquals(List(3) { mapOf("kind" to "lives-moved") }, moved.map { it.data() })
        assertEquals(emptyList<String>(), taken().toWhom(), "nobody asked to be reminded, and nothing is shown")

        // Signed out, the phone listens no more.
        withContext(Dispatchers.Default) { member.accounts.session.signOut() }
        assertFalse(member.subject.listens)
    }

    @Test
    fun a_cancelled_live_tells_nobody_and_its_row_goes() = flow {
        val reciter = signedIn(Person("أحمد", "أحمد السالم"), Role.Reciter)
        val member = signedIn(Person("سارة", "سارة الأمل"))
        taken()
        val at = hourIn(3.hours)
        val live = assertNotNull(reciter.accounts.schedule.set(planFor(at), at).valueOrNull())
        member.accounts.schedule.refresh()
        assertEquals(Answer.Done(Unit), member.accounts.schedule.remind(live, on = true))
        // Its setter takes it off the schedule: the row goes from his phone at once, and from the member's at its
        // next asking; nothing of it is kept, the reminder neither.
        assertEquals(Answer.Done(Unit), reciter.accounts.schedule.cancel(live))
        assertNull(reciter.card(live))
        member.accounts.schedule.refresh()
        assertNull(member.card(live))
        for (path in listOf(
            "plans/${live.value}",
            "lives/${live.value}",
            "plans/${live.value}/reminded/${member.id()}",
        )) {
            assertNull(house.document(path), path)
        }
        // What was its hour comes and goes: no word is sent to anyone.
        house.pass(3.hours - 7.minutes)
        house.pass(10.minutes)
        house.pass(2.hours)
        assertEquals(emptyList<String>(), taken().toWhom())
        assertTrue(member.board.shown.isEmpty())
        // Asked again about it, the service says there is no such live.
        assertEquals(Answer.Refused(ScheduleRefusal.NoSuchLive), member.accounts.schedule.remind(live, on = true))
        assertEquals(Answer.Refused(Refusal.LiveEnded), reciter.accounts.schedule.cancel(live))
    }

    @Test
    fun a_live_is_changed_by_its_setter_and_an_owner_and_set_by_nobody_who_may_not_recite() = flow {
        val reciter = signedIn(Person("أحمد", "أحمد السالم"), Role.Reciter)
        val owner = signedIn(Person("فاطمة", "فاطمة الزهراء"), Role.Owner)
        val member = signedIn(Person("سارة", "سارة الأمل"))
        val at = hourIn(3.hours)
        assertEquals(Answer.Refused(Refusal.NotAReciter), member.accounts.schedule.set(planFor(at), at))
        // A live on chosen days has its own day among them (`planFault`): each week on the weekday of its hour.
        fun weekly(at: Moment): Plan = planFor(at, PLAN.copy(title = "تلاوة الأسبوع", portion = Portion.Surah(18)))
            .let { it.copy(repeat = Repeat.OnDays(setOf(it.day.weekday))) }
        val live = assertNotNull(reciter.accounts.schedule.set(weekly(at), at).valueOrNull())
        // The live is kept once, with its reciter's time zone, where no rule lets a phone read. Nothing of it is
        // written to the collection the rules let anyone read: the schedule is for a person who is signed in.
        val kept = assertNotNull(house.document("plans/${live.value}"))
        assertEquals("UTC", kept["zone"]?.jsonObject?.get("stringValue")?.jsonPrimitive?.content)
        assertNull(house.document("lives/${live.value}"), "no card where anyone may read")
        member.accounts.schedule.refresh()
        assertEquals(Answer.Refused(Refusal.NotTheReciter), member.accounts.schedule.change(live, planFor(at), at))
        assertEquals(Answer.Refused(Refusal.NotTheReciter), member.accounts.schedule.cancel(live))
        val later = hourIn(5.hours)
        assertEquals(Answer.Done(Unit), reciter.accounts.schedule.change(live, weekly(later), later))
        assertEquals(later, reciter.card(live)?.at)
        owner.accounts.schedule.refresh()
        assertEquals("تلاوة الأسبوع", owner.card(live)?.title)
        assertEquals(weekly(later).portion, owner.card(live)?.portion)
        assertEquals(weekly(later).repeat, owner.card(live)?.repeat)
        // "On one day, repeating: another" is no plan: the service answers it as a fault, and the live stays.
        val other = Weekday.entries.first { it != weekly(later).day.weekday }
        val crossed = weekly(later).copy(repeat = Repeat.OnDays(setOf(other)))
        assertIs<Answer.Failed>(reciter.accounts.schedule.change(live, crossed, later))
        owner.accounts.schedule.refresh()
        assertEquals(weekly(later).repeat, owner.card(live)?.repeat)
        val latest = hourIn(6.hours)
        assertEquals(Answer.Done(Unit), owner.accounts.schedule.change(live, planFor(latest), latest))
        reciter.accounts.schedule.refresh()
        assertEquals(PLAN.title, reciter.card(live)?.title)
        assertEquals(latest, reciter.card(live)?.at)
        assertEquals(reciter.id(), reciter.card(live)?.reciter?.id?.value)
        // "Tell me of every live" is kept with the account, only while it is asked for.
        assertEquals(Answer.Done(Unit), member.accounts.schedule.tellOfEveryLive(true))
        assertTrue(member.known().everyLive)
        assertNotNull(house.document("accounts/${member.id()}")?.get("everyLive"))
        assertEquals(Answer.Done(Unit), member.accounts.schedule.tellOfEveryLive(false))
        assertNull(house.document("accounts/${member.id()}")?.get("everyLive"))
    }

    @Test
    fun a_phone_nobody_is_signed_in_on_has_no_schedule_and_asks_the_service_nothing() = flow {
        val reciter = signedIn(Person("أحمد", "أحمد السالم"), Role.Reciter)
        val at = hourIn(3.hours)
        val live = assertNotNull(reciter.accounts.schedule.set(planFor(at), at).valueOrNull())
        val visitor = house.newPhone(null)
        val asked = house.wire.asked.size
        assertEquals(ScheduleState.NotHere, visitor.accounts.schedule.state.value)
        visitor.accounts.refresh()
        visitor.accounts.schedule.refresh()
        assertEquals(Answer.Refused(ScheduleRefusal.NeedsAccount), visitor.accounts.schedule.remind(live, on = true))
        assertEquals(Answer.Refused(Refusal.NeedsAccount), visitor.accounts.schedule.set(planFor(at), at))
        assertEquals(Answer.Refused(Refusal.NeedsAccount), visitor.accounts.schedule.cancel(live))
        assertEquals(ScheduleState.NotHere, visitor.accounts.schedule.state.value)
        assertEquals(asked, house.wire.asked.size, "nothing reached the functions")
    }

    private companion object {
        const val SINK_PORT = 9311
        const val OK = 200
        const val STEP_MS = 50L
        const val NANOS_IN_A_MS = 1_000_000L
        const val MINUTE_MS = 60_000L
        const val DAY_MS = 24 * 60 * MINUTE_MS
        val PLAN = Plan("تلاوة المساء", Portion.Hizb(3), LocalDay(0), minute = 0)
    }
}

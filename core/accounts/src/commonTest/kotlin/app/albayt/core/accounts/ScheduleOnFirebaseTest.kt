package app.albayt.core.accounts

import app.albayt.core.common.Cause
import app.albayt.core.live.Ayah
import app.albayt.core.live.LiveId
import app.albayt.core.live.LocalDay
import app.albayt.core.live.Moment
import app.albayt.core.live.Phase
import app.albayt.core.live.Plan
import app.albayt.core.live.Portion
import app.albayt.core.live.Refusal
import app.albayt.core.live.Repeat
import app.albayt.core.live.Role
import app.albayt.core.live.Weekday
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.LiveCard
import app.albayt.core.realtime.ScheduleRefusal
import app.albayt.core.realtime.ScheduleState
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.valueOrNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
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

/**
 * The lives' schedule on Firebase, held to this module's own rules over a service kept in memory, which answers
 * `house` as the function does and asks the shared rules as it does: whom the schedule is for, each request as it
 * leaves the phone, every refusal and every failure, and what one person's phone shows the next. What the real
 * function and the real database answer is shown against the emulator suite (`EmulatorContractTest`,
 * `EmulatorScheduleTest`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ScheduleOnFirebaseTest {

    /** The sign-in one phone's library keeps, over the one [service]: these tests have several phones in one house. */
    private class OwnSignIns(private val service: FakeService) : SignIns {
        override var kept: String? = null
            private set
        private var renewals = 0

        override suspend fun enter(idToken: String): Entered {
            val id = "id-of-$idToken"
            service.signIns += id
            kept = id
            return Entered.As(id)
        }

        override suspend fun pass(renew: Boolean): Pass {
            val id = kept
            if (id == null || (renew && id !in service.signIns)) return Pass.Ended
            if (renew) renewals += 1
            return Pass.Held("$id#$renewals", service.records[id]?.role)
        }

        override fun leave() {
            kept = null
        }
    }

    private class Phone(scope: CoroutineScope, val service: FakeService, word: String) {
        val sheet = FakeSheet(SheetAnswer.Chosen(word, null))
        val accounts = AccountsOnFirebase(
            sheet,
            OwnSignIns(service),
            service,
            FakeKept(),
            { true },
            MutableStateFlow(true),
            scope,
            zone = { ZONE },
        )
    }

    private val service = FakeService()

    private fun TestScope.phone(word: String) =
        Phone(CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)), service, word)

    /** [word] signs in on a phone of their own; with [role], the service's record says they hold it. */
    private suspend fun TestScope.signedIn(word: String, role: Role = Role.Member): AccountsOnFirebase {
        val accounts = phone(word).accounts
        val made = assertNotNull(accounts.session.signIn(SignInProvider.Google).valueOrNull())
        if (role != Role.Member) {
            service.records.getValue(made.id.value).role = role.name
            accounts.refresh()
        }
        return accounts
    }

    private fun AccountsOnFirebase.known(): ScheduleState.Known =
        schedule.state.value as? ScheduleState.Known ?: fail("the schedule is not known: ${schedule.state.value}")

    private fun AccountsOnFirebase.card(live: LiveId): LiveCard? = known().lives.firstOrNull { it.id == live }

    private val now get() = Moment(service.now)

    /** A plan for [hours] from now, whose day and minute are that moment's on the world's own clock. */
    private fun planIn(hours: Int, plan: Plan = PLAN): Pair<Plan, Moment> {
        val at = service.now - service.now % MINUTE + hours * HOUR
        return plan.copy(day = LocalDay((at / DAY).toInt()), minute = ((at % DAY) / MINUTE).toInt()) to Moment(at)
    }

    private suspend fun AccountsOnFirebase.set(hours: Int = 3, plan: Plan = PLAN): LiveId {
        val (planned, at) = planIn(hours, plan)
        return assertNotNull(schedule.set(planned, at).valueOrNull(), "the live was not set")
    }

    private fun asks(): List<String> = service.lives.asks.map { (it.getValue("ask") as JsonPrimitive).content }

    @Test
    fun a_phone_nobody_is_signed_in_on_has_no_schedule_and_asks_the_service_nothing() = runTest {
        val accounts = phone("reem").accounts
        val (plan, at) = planIn(3)
        assertEquals(ScheduleState.NotHere, accounts.schedule.state.value)
        assertEquals(Answer.Failed(Cause.Unexpected), accounts.schedule.refresh())
        // The rules' own answer to a visitor, given from the shared rules without asking.
        val live = LiveId("live-1")
        assertEquals(Answer.Refused(ScheduleRefusal.NeedsAccount), accounts.schedule.remind(live, on = true))
        assertEquals(Answer.Refused(ScheduleRefusal.NeedsAccount), accounts.schedule.remind(live, on = false))
        assertEquals(Answer.Refused(ScheduleRefusal.NeedsAccount), accounts.schedule.tellOfEveryLive(true))
        assertEquals(Answer.Refused(Refusal.NeedsAccount), accounts.schedule.set(plan, at))
        assertEquals(Answer.Refused(Refusal.NeedsAccount), accounts.schedule.change(live, plan, at))
        assertEquals(Answer.Refused(Refusal.NeedsAccount), accounts.schedule.cancel(live))
        assertEquals(ScheduleState.NotHere, accounts.schedule.state.value)
        assertTrue(service.asks.isEmpty() && service.lives.asks.isEmpty(), "the service was asked nothing")
    }

    @Test
    fun signed_in_the_schedule_is_asked_for_and_a_live_set_is_on_it_before_the_answer() = runTest {
        val reciter = signedIn("ahmad", Role.Reciter)
        service.records.getValue("id-of-ahmad").apply {
            name = "أحمد"
            picture = 12
        }
        assertEquals(emptyList<LiveCard>(), reciter.known().lives)
        assertEquals(now, reciter.known().asOf)
        val member = signedIn("sara")
        val (plan, at) = planIn(
            3,
            // The world's day is a Wednesday, and a live on chosen days has its own day among them.
            PLAN.copy(title = "تلاوة المساء", repeat = Repeat.OnDays(setOf(Weekday.Wednesday, Weekday.Monday))),
        )
        val live = assertNotNull(reciter.schedule.set(plan, at).valueOrNull())
        // As it left the phone: the plan, the phone's time zone by its name, and that it is not to begin now.
        assertEquals(
            buildJsonObject {
                put("ask", "setLive")
                put(
                    "plan",
                    buildJsonObject {
                        put("title", "تلاوة المساء")
                        put("portion", buildJsonObject { put("kind", "Hizb").also { put("number", 3) } })
                        put("day", plan.day.epochDay)
                        put("minute", plan.minute)
                        put("repeat", "OnDays")
                        put(
                            "days",
                            kotlinx.serialization.json.JsonArray(
                                listOf(JsonPrimitive("Monday"), JsonPrimitive("Wednesday")),
                            ),
                        )
                    },
                )
                put("zone", ZONE)
                put("now", false)
            },
            service.lives.asks.first { (it.getValue("ask") as JsonPrimitive).content == "setLive" },
        )
        val card = assertNotNull(reciter.card(live), "the state has the live before the answer")
        assertEquals("تلاوة المساء", card.title)
        assertEquals(Portion.Hizb(3), card.portion)
        assertEquals(at, card.at)
        assertEquals(Weekday.Wednesday, plan.day.weekday)
        assertEquals(Repeat.OnDays(setOf(Weekday.Wednesday, Weekday.Monday)), card.repeat)
        assertEquals(Phase.Scheduled, card.phase)
        assertEquals(0, card.listeners)
        assertFalse(card.reminded)
        assertEquals(listOf("id-of-ahmad", "أحمد", 12), card.reciter.run { listOf(id.value, name, picture) })
        // There is no listener: it is on another person's phone at that phone's next asking.
        assertNull(member.card(live))
        assertEquals(Answer.Done(Unit), member.schedule.refresh())
        assertEquals(card, member.card(live))
        // Set to begin now, it has no hour.
        val (other, _) = planIn(5)
        val atOnce = assertNotNull(reciter.schedule.set(other, null).valueOrNull())
        assertNull(reciter.card(atOnce)?.at)
        assertEquals(Phase.AboutToBegin, reciter.card(atOnce)?.phase)
        assertEquals(JsonPrimitive(true), service.lives.asks.last { it["plan"] != null }["now"])
    }

    @Test
    fun every_portion_and_every_repeat_crosses_whole() = runTest {
        val reciter = signedIn("ahmad", Role.Reciter)
        val portions = listOf(
            Portion.Hizb(60),
            Portion.Juz(30),
            Portion.Surah(114),
            Portion.Range(Ayah(2, 142), Ayah(3, 5)),
        )
        val repeats = listOf(Repeat.Once, Repeat.Daily, Repeat.OnDays(Weekday.entries.toSet()))
        for (portion in portions) {
            for (repeat in repeats) {
                val live = reciter.set(plan = PLAN.copy(portion = portion, repeat = repeat))
                assertEquals(listOf(portion, repeat), reciter.card(live)?.run { listOf(this.portion, this.repeat) })
            }
        }
        assertEquals(setOf(ZONE), service.lives.zones.toSet(), "every plan is sent with the phone's time zone")
    }

    @Test
    fun a_reminder_is_the_persons_and_is_shown_at_once_without_asking_for_the_schedule_again() = runTest {
        val reciter = signedIn("ahmad", Role.Reciter)
        val live = reciter.set()
        val member = signedIn("sara")
        val tablet = signedIn("sara")
        val other = signedIn("nour")
        val before = asks().count { it == "schedule" }
        assertEquals(Answer.Done(Unit), member.schedule.remind(live, on = true))
        assertTrue(member.card(live)!!.reminded)
        assertEquals(before, asks().count { it == "schedule" }, "the card says so without another asking")
        // On the person's other phone at its next asking, and on nobody else's.
        tablet.schedule.refresh()
        other.schedule.refresh()
        assertTrue(tablet.card(live)!!.reminded)
        assertFalse(other.card(live)!!.reminded)
        assertEquals(Answer.Done(Unit), tablet.schedule.remind(live, on = false))
        assertFalse(tablet.card(live)!!.reminded)
        assertEquals(emptySet<String>(), service.lives.reminded[live.value])
        // "Tell me of every live" is the person's too.
        assertFalse(member.known().everyLive)
        assertEquals(Answer.Done(Unit), member.schedule.tellOfEveryLive(true))
        assertTrue(member.known().everyLive)
        other.schedule.refresh()
        assertFalse(other.known().everyLive)
        assertEquals(Answer.Done(Unit), member.schedule.tellOfEveryLive(false))
        assertFalse(member.known().everyLive)
        assertEquals(emptySet<String>(), service.lives.everyLive)
    }

    @Test
    fun a_reminder_of_a_live_that_is_gone_or_has_begun_is_refused_and_the_schedule_follows() = runTest {
        val reciter = signedIn("ahmad", Role.Reciter)
        val member = signedIn("sara")
        val gone = reciter.set()
        val begun = reciter.set(hours = 4)
        member.schedule.refresh()
        assertEquals(Answer.Done(Unit), reciter.schedule.cancel(gone))
        // The member's phone still shows it: the service says it is no more, and the row goes with the answer.
        assertNotNull(member.card(gone))
        assertEquals(Answer.Refused(ScheduleRefusal.NoSuchLive), member.schedule.remind(gone, on = true))
        assertNull(member.card(gone))
        service.lives.begin(begun.value, service.now)
        assertEquals(Phase.Scheduled, member.card(begun)?.phase)
        assertEquals(Answer.Refused(ScheduleRefusal.AlreadyBegun), member.schedule.remind(begun, on = true))
        assertEquals(Phase.Reciting, member.card(begun)?.phase)
        assertEquals(begun, member.known().lives.first().id, "the live on air is first")
    }

    @Test
    fun a_live_is_changed_and_cancelled_and_each_refusal_is_the_services_own_word() = runTest {
        val reciter = signedIn("ahmad", Role.Reciter)
        val owner = signedIn("fatima", Role.Owner)
        val member = signedIn("sara")
        val live = reciter.set()
        val (plan, at) = planIn(6, PLAN.copy(title = "تلاوة الليل", portion = Portion.Juz(30)))
        assertEquals(Answer.Refused(Refusal.NotTheReciter), member.schedule.change(live, plan, at))
        assertEquals(Answer.Refused(Refusal.NotTheReciter), member.schedule.cancel(live))
        assertEquals(Answer.Refused(Refusal.NotAReciter), member.schedule.set(plan, at))
        assertEquals(
            Answer.Refused(Refusal.HourPassed),
            planIn(-1).let { (past, was) -> reciter.schedule.set(past, was) },
        )
        assertEquals(
            Answer.Refused(Refusal.HourPassed),
            planIn(-1).let { (past, was) -> reciter.schedule.change(live, past, was) },
        )
        assertEquals(Answer.Done(Unit), reciter.schedule.change(live, plan, at))
        assertEquals(
            listOf("تلاوة الليل", Portion.Juz(30), at),
            reciter.card(live)?.run { listOf(title, portion, this.at) },
        )
        assertEquals("id-of-ahmad", reciter.card(live)?.reciter?.id?.value)
        // An owner changes it and takes it off; then it is over for everyone who asks.
        val (later, hour) = planIn(8)
        assertEquals(Answer.Done(Unit), owner.schedule.change(live, later, hour))
        assertEquals(hour, owner.card(live)?.at)
        assertEquals(Answer.Done(Unit), owner.schedule.cancel(live))
        assertNull(owner.card(live))
        assertNotNull(reciter.card(live), "his phone has not asked since")
        assertEquals(Answer.Refused(Refusal.LiveEnded), reciter.schedule.cancel(live))
        assertNull(reciter.card(live), "and learns of it with the answer")
        assertEquals(Answer.Refused(Refusal.LiveEnded), reciter.schedule.change(live, plan, at))
        // Begun, it is not changed or cancelled.
        val begun = reciter.set()
        service.lives.begin(begun.value, service.now)
        assertEquals(Answer.Refused(Refusal.AlreadyBegun), reciter.schedule.cancel(begun))
        assertEquals(Phase.Reciting, reciter.card(begun)?.phase)
    }

    @Test
    fun a_service_that_cannot_be_asked_is_said_with_its_cause_and_changes_nothing() = runTest {
        val reciter = signedIn("ahmad", Role.Reciter)
        val live = reciter.set()
        val known = reciter.known()
        val (plan, at) = planIn(5)
        for (cause in Cause.entries) {
            service.lives.failing = Asked.Failed(cause)
            assertEquals(Answer.Failed(cause), reciter.schedule.refresh(), "$cause")
            assertEquals(ScheduleState.Unknown(cause, known), reciter.schedule.state.value, "$cause")
            assertEquals(Answer.Failed(cause), reciter.schedule.remind(live, on = true), "$cause")
            assertEquals(Answer.Failed(cause), reciter.schedule.tellOfEveryLive(true), "$cause")
            assertEquals(Answer.Failed(cause), reciter.schedule.set(plan, at), "$cause")
            assertEquals(Answer.Failed(cause), reciter.schedule.change(live, plan, at), "$cause")
            assertEquals(Answer.Failed(cause), reciter.schedule.cancel(live), "$cause")
            assertEquals(ScheduleState.Unknown(cause, known), reciter.schedule.state.value, "$cause")
        }
        service.lives.failing = null
        assertEquals(1, service.lives.lives.size, "nothing was set, changed or cancelled")
        assertEquals(Answer.Done(Unit), reciter.schedule.refresh())
        assertEquals(known, reciter.schedule.state.value)
    }

    @Test
    fun an_answer_that_is_not_what_it_must_be_is_a_fault_of_the_app_and_nothing_is_guessed_from_it() = runTest {
        val reciter = signedIn("ahmad", Role.Reciter)
        val live = reciter.set()
        val known = reciter.known()
        val spoils: List<(JsonObject) -> JsonObject> = listOf(
            { JsonObject(it - "lives") },
            { JsonObject(it - "asOf") },
            { JsonObject(it - "everyLive") },
            { JsonObject(it + ("lives" to JsonPrimitive("none"))) },
            { answer ->
                val cards = (answer.getValue("lives") as kotlinx.serialization.json.JsonArray)
                    .map { card -> JsonObject((card as JsonObject) + ("phase" to JsonPrimitive("Paused"))) }
                JsonObject(answer + ("lives" to kotlinx.serialization.json.JsonArray(cards)))
            },
        )
        for (spoil in spoils) {
            service.lives.spoil = spoil
            assertEquals(Answer.Failed(Cause.Unexpected), reciter.schedule.refresh())
            assertEquals(ScheduleState.Unknown(Cause.Unexpected, known), reciter.schedule.state.value)
        }
        service.lives.spoil = { JsonObject(it - "live") }
        val (plan, at) = planIn(5)
        assertEquals(Answer.Failed(Cause.Unexpected), reciter.schedule.set(plan, at))
        service.lives.spoil = { it }
        // A refusal this app does not know is a fault of the app, never read as another.
        service.lives.failing = Asked.Refused("NotOnTuesdays")
        assertEquals(Answer.Failed(Cause.Unexpected), reciter.schedule.cancel(live))
        assertEquals(Answer.Failed(Cause.Unexpected), reciter.schedule.remind(live, on = true))
        assertEquals(Answer.Failed(Cause.Unexpected), reciter.schedule.refresh())
    }

    @Test
    fun nothing_of_one_persons_schedule_is_shown_to_the_next_or_to_nobody() = runTest {
        val reciter = signedIn("ahmad", Role.Reciter)
        val live = reciter.set()
        val phone = phone("sara")
        val sara = phone.accounts
        assertNotNull(sara.session.signIn(SignInProvider.Google).valueOrNull())
        assertEquals(Answer.Done(Unit), sara.schedule.remind(live, on = true))
        assertTrue(sara.card(live)!!.reminded)
        sara.session.signOut()
        assertEquals(ScheduleState.NotHere, sara.schedule.state.value)
        assertEquals(Answer.Refused(ScheduleRefusal.NeedsAccount), sara.schedule.remind(live, on = false))
        // Someone else signs in on the same phone: the schedule is theirs, with no reminder of the person before.
        phone.sheet.answer = SheetAnswer.Chosen("nour", null)
        assertNotNull(sara.session.signIn(SignInProvider.Google).valueOrNull())
        assertFalse(sara.card(live)!!.reminded)
        // A failure now is said beside what this person last knew, never the one before.
        service.lives.failing = Asked.Failed(Cause.Offline)
        sara.schedule.refresh()
        val last = assertIs<ScheduleState.Unknown>(sara.schedule.state.value).last
        assertFalse(assertNotNull(last).lives.first { it.id == live }.reminded)
    }

    @Test
    fun a_person_the_service_no_longer_knows_is_signed_out_by_the_request_that_learns_it() = runTest {
        val member = signedIn("sara")
        service.records.remove("id-of-sara")
        assertEquals(Answer.Refused(ScheduleRefusal.NeedsAccount), member.schedule.remind(LiveId("live-1"), on = true))
        assertEquals(ScheduleState.NotHere, member.schedule.state.value)
        assertIs<app.albayt.core.realtime.SessionState.SignedOut>(member.session.state.value)
    }

    private companion object {
        const val ZONE = "Asia/Amman"
        const val MINUTE = 60_000L
        const val HOUR = 60 * MINUTE
        const val DAY = 24 * HOUR
        val PLAN = Plan("تلاوة", Portion.Hizb(3), LocalDay(0), minute = 0)
    }
}

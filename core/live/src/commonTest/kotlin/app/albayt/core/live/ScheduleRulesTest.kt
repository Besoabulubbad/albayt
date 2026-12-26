package app.albayt.core.live

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** A live's place in the schedule before it begins: what its plan may be, and who changes or cancels it. */
class ScheduleRulesTest {

    private val reciter = Kind.Reciter.asker
    private val setter = Holder(reciter.id, reciter.role)
    private val hour = START + 3.hours

    private fun LiveState.asked(by: Holder, ask: PlanAsk, after: kotlin.time.Duration = 0.seconds) =
        replan(by, ask, START + after)

    @Test
    fun `a plan needs a title a portion that exists a minute of the day and a day when it names days`() {
        assertNull(planFault(PLAN))
        assertEquals(PlanFault.NoTitle, planFault(PLAN.copy(title = "   ")))
        assertNull(planFault(PLAN.copy(title = "ت")))
        assertNull(planFault(PLAN.copy(title = "  " + "ت".repeat(60) + "  ")))
        assertEquals(PlanFault.TitleTooLong, planFault(PLAN.copy(title = "ت".repeat(61))))
        assertEquals("تلاوة المساء", titleAsKept("  تلاوة   المساء "))
        val portions = mapOf(
            Portion.Hizb(1) to true, Portion.Hizb(60) to true, Portion.Hizb(0) to false, Portion.Hizb(61) to false,
            Portion.Juz(1) to true, Portion.Juz(30) to true, Portion.Juz(31) to false,
            Portion.Surah(1) to true, Portion.Surah(114) to true, Portion.Surah(115) to false,
            Portion.Range(Ayah(2, 142), Ayah(2, 202)) to true,
            Portion.Range(Ayah(2, 286), Ayah(3, 1)) to true,
            Portion.Range(Ayah(2, 202), Ayah(2, 142)) to false,
            Portion.Range(Ayah(3, 1), Ayah(2, 286)) to false,
            Portion.Range(Ayah(2, 0), Ayah(2, 5)) to false,
            Portion.Range(Ayah(0, 1), Ayah(2, 5)) to false,
        )
        for ((portion, exists) in portions) {
            assertEquals(
                if (exists) null else PlanFault.NoSuchPortion,
                planFault(PLAN.copy(portion = portion)),
                "$portion",
            )
        }
        assertNull(planFault(PLAN.copy(minute = 0)))
        assertNull(planFault(PLAN.copy(minute = 1439)))
        assertEquals(PlanFault.NoSuchMinute, planFault(PLAN.copy(minute = 1440)))
        assertEquals(PlanFault.NoSuchMinute, planFault(PLAN.copy(minute = -1)))
        assertEquals(PlanFault.NoDays, planFault(PLAN.copy(repeat = Repeat.OnDays(emptySet()))))
        assertNull(planFault(PLAN.copy(repeat = Repeat.OnDays(setOf(Weekday.Friday)))))
        assertNull(planFault(PLAN.copy(repeat = Repeat.Daily)))
    }

    @Test
    fun `a live that repeats on chosen days has its own day among them`() {
        // The plan's day is a Friday. "On Friday, repeating: Monday" is no plan; with Friday among the days it is.
        assertEquals(Weekday.Friday, PLAN.day.weekday)
        val monday = PLAN.copy(repeat = Repeat.OnDays(setOf(Weekday.Monday)))
        assertEquals(PlanFault.DayNotAmongDays, planFault(monday))
        assertNull(planFault(PLAN.copy(repeat = Repeat.OnDays(setOf(Weekday.Monday, Weekday.Friday)))))
        // Every day of a week against every single chosen day: only its own weekday is taken.
        for (ahead in 0 until Weekday.entries.size) {
            val day = PLAN.day + ahead
            for (chosen in Weekday.entries) {
                assertEquals(
                    if (chosen == day.weekday) null else PlanFault.DayNotAmongDays,
                    planFault(PLAN.copy(day = day, repeat = Repeat.OnDays(setOf(chosen)))),
                    "${day.weekday}, repeating: $chosen",
                )
            }
            // A live that does not repeat, or repeats every day, is on any day; all seven chosen is every day.
            assertNull(planFault(PLAN.copy(day = day)))
            assertNull(planFault(PLAN.copy(day = day, repeat = Repeat.Daily)))
            assertNull(planFault(PLAN.copy(day = day, repeat = Repeat.OnDays(Weekday.entries.toSet()))))
        }
        // No day chosen is said as that, before anything about which.
        assertEquals(PlanFault.NoDays, planFault(monday.copy(repeat = Repeat.OnDays(emptySet()))))
        // The time after a time is always one of the days, so a repeat never makes a plan with this fault.
        var plan = PLAN.copy(repeat = Repeat.OnDays(setOf(Weekday.Monday, Weekday.Friday)))
        repeat(2 * Weekday.entries.size) {
            val next = assertNotNull(plan.next(recited = true))
            plan = plan.copy(day = next.day)
            assertNull(planFault(plan), "${plan.day.weekday}")
        }
    }

    @Test
    fun `a live is not set for an hour that has passed`() {
        val past = openLive(LiveId("live"), reciter, PLAN, START, START, SUBJECTS)
        assertEquals(Opening.Refused(Refusal.HourPassed), past)
        assertIs<Opening.Opened>(openLive(LiveId("live"), reciter, PLAN, START + 1.seconds, START, SUBJECTS))
        // Who asks is judged first: a member is told he is no reciter, whatever the hour.
        val member = openLive(LiveId("live"), Kind.Listener.asker, PLAN, START, START, SUBJECTS)
        assertEquals(Opening.Refused(Refusal.NotAReciter), member)
    }

    @Test
    fun `its setter and an owner change and cancel a live that has not begun and nobody else does`() {
        val live = opened(at = hour)
        val change = PlanAsk.Change(PLAN.copy(title = "تلاوة الفجر"), hour + 1.hours)
        for (kind in Kind.entries) {
            val by = Holder(kind.id, kind.role)
            val expected = when {
                kind == Kind.Visitor -> Refusal.NeedsAccount
                kind == Kind.Reciter || kind.role.isOwner -> null
                else -> Refusal.NotTheReciter
            }
            for (ask in listOf(change, PlanAsk.Cancel)) {
                val answer = live.asked(by, ask)
                assertEquals(expected, (answer as? Replanned.Refused)?.why, "$kind $ask")
                assertEquals(expected, mayReplan(by, live.reciter, live.phase, cancel = ask == PlanAsk.Cancel), "$kind")
            }
        }
        val changed = assertIs<Replanned.Changed>(live.asked(setter, change))
        assertEquals("تلاوة الفجر", changed.state.plan.title)
        assertEquals(hour + 1.hours, changed.state.at)
        assertEquals(Phase.Scheduled, changed.state.phase)
        assertEquals(live.reciter, changed.state.reciter)
        assertTrue(changed.state.revision > live.revision)
        assertEquals(emptyList(), changed.tell)
        assertEquals(Replanned.Cancelled(emptyList()), live.asked(setter, PlanAsk.Cancel))
    }

    @Test
    fun `a setter who lost the role cancels what he set and does not change it`() {
        val live = opened(at = hour)
        val lost = setter.copy(role = Role.Member)
        val change = PlanAsk.Change(PLAN, hour + 1.hours)
        assertEquals(Replanned.Refused(Refusal.NotAReciter), live.asked(lost, change))
        assertIs<Replanned.Cancelled>(live.asked(lost, PlanAsk.Cancel))
        // An owner set it and was made a member: the same.
        val owners = opened(at = hour, by = Kind.RecitingOwner.asker)
        val was = Holder(Kind.RecitingOwner.id, Role.Member)
        assertEquals(Replanned.Refused(Refusal.NotAReciter), owners.asked(was, change))
        assertIs<Replanned.Cancelled>(owners.asked(was, PlanAsk.Cancel))
    }

    @Test
    fun `a live that has begun is not changed or cancelled and one that is over is gone`() {
        val begun = opened().go(reciter, StateAsk.Begin)
        val change = PlanAsk.Change(PLAN, hour)
        for (ask in listOf(change, PlanAsk.Cancel)) {
            assertEquals(Replanned.Refused(Refusal.AlreadyBegun), begun.asked(setter, ask), "$ask")
            assertEquals(
                Replanned.Refused(Refusal.AlreadyBegun),
                begun.asked(Holder(Kind.TopOwner.id, Role.TopOwner), ask),
                "$ask",
            )
            val ended = begun.go(reciter, StateAsk.End())
            assertEquals(Replanned.Refused(Refusal.LiveEnded), ended.asked(setter, ask), "$ask")
            // Its hour passed an hour ago and nobody began it: the request finds it over.
            val late = opened(at = hour).asked(setter, ask, after = 4.hours)
            assertEquals(Replanned.Refused(Refusal.LiveEnded), late, "$ask")
        }
    }

    @Test
    fun `a live is not moved to an hour that has passed`() {
        val live = opened(at = hour)
        assertEquals(Replanned.Refused(Refusal.HourPassed), live.asked(setter, PlanAsk.Change(PLAN, START)))
        val asked = live.asked(setter, PlanAsk.Change(PLAN, START + 30.minutes), after = 30.minutes)
        assertEquals(Replanned.Refused(Refusal.HourPassed), asked)
    }

    @Test
    fun `those who were told a live is near are told when it is cancelled moved away or never begun`() {
        val live = opened(at = hour)
        val near = live.wait(3.hours - 10.minutes)
        assertEquals(Phase.AboutToBegin, near.phase)
        val off = Tell(Audience.Reminded, Notice.CalledOff)
        // Cancelled before anyone was told: nobody is told anything.
        assertEquals(Replanned.Cancelled(emptyList()), live.asked(setter, PlanAsk.Cancel, after = 1.hours))
        // Cancelled after: they are told it is off.
        assertEquals(Replanned.Cancelled(listOf(off)), near.asked(setter, PlanAsk.Cancel, after = 3.hours - 5.minutes))
        // Moved a day on: off now, and they are reminded again ten minutes before the new hour.
        val moved = assertIs<Replanned.Changed>(
            near.asked(setter, PlanAsk.Change(PLAN, hour + 24.hours), after = 3.hours - 5.minutes),
        )
        assertEquals(Phase.Scheduled, moved.state.phase)
        assertEquals(listOf(off), moved.tell.filter { it.to == Audience.Reminded })
        val again = moved.state.decide(Event.TimePassed(hour + 24.hours - 10.minutes))
        assertTrue(Tell(Audience.Reminded, Notice.AboutToBegin) in again.tell)
        // Moved by five minutes, still near: nobody is told twice.
        val nudged = assertIs<Replanned.Changed>(
            near.asked(setter, PlanAsk.Change(PLAN, hour + 5.minutes), after = 3.hours - 5.minutes),
        )
        assertEquals(Phase.AboutToBegin, nudged.state.phase)
        assertEquals(emptyList(), nudged.tell.filter { it.to == Audience.Reminded })
        // Never begun: an hour after its hour it is over, and they are told so. Begun, they are not.
        val over = near.decide(Event.TimePassed(hour + 1.hours))
        assertEquals(EndReason.NotBegun, over.state.endReason)
        assertTrue(off in over.tell)
        val begun = near.ask(reciter, StateAsk.Begin)
        assertTrue(off !in begun.tell)
        // A live set to begin now told nobody that it is near, so nobody is told that it is off.
        val now = opened()
        assertEquals(Replanned.Cancelled(emptyList()), now.asked(setter, PlanAsk.Cancel))
        assertTrue(off !in now.decide(Event.TimePassed(START + 1.hours)).tell)
    }

    @Test
    fun `a reminder is a signed-in person's for a live that has not begun`() {
        for (phase in Phase.entries) {
            for (on in listOf(true, false)) {
                assertEquals(ReminderRefusal.NeedsAccount, reminderRefusal(Role.Visitor, phase, on), "$phase $on")
                val expected = when {
                    phase == Phase.Ended || phase == Phase.AfterChat -> ReminderRefusal.NoSuchLive
                    on && phase.running -> ReminderRefusal.AlreadyBegun
                    else -> null
                }
                for (role in Role.entries - Role.Visitor) {
                    assertEquals(expected, reminderRefusal(role, phase, on), "$role $phase $on")
                }
            }
        }
        assertEquals(ReminderRefusal.NoSuchLive, reminderRefusal(Role.Member, null, true))
    }

    @Test
    fun `a change of the time passing is told with the change`() {
        // The request arrives eleven minutes before the hour was due to be near: what time brought is not lost.
        val live = opened(at = hour)
        val changed = assertIs<Replanned.Changed>(
            live.asked(setter, PlanAsk.Change(PLAN, hour + 5.minutes), after = 3.hours - 2.minutes),
        )
        assertEquals(Phase.AboutToBegin, changed.state.phase)
        assertEquals(emptyList(), changed.tell.filter { it.to == Audience.Reminded && it.what == Notice.CalledOff })
    }
}

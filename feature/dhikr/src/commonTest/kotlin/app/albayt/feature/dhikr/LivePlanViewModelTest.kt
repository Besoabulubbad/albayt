package app.albayt.feature.dhikr

import app.albayt.core.common.AppClock
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.LiveId
import app.albayt.core.live.Moment
import app.albayt.core.live.Phase
import app.albayt.core.live.Plan
import app.albayt.core.live.Portion
import app.albayt.core.live.Refusal
import app.albayt.core.live.Repeat
import app.albayt.core.live.StateAsk
import app.albayt.core.live.Weekday
import app.albayt.core.live.planFault
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.Schedule
import app.albayt.core.realtime.ScheduleState
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.CastMember
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * «بث جديد» (S1) and the page of a live its person set, over the stand-in for the service and its real rules, and
 * over a schedule written by hand for what the house does not give: how the page opens, each control to its ends,
 * a plan held to the rules before it is asked, a live set, changed and cancelled as the schedule then has it, every
 * refusal in its own sentence, and a failure by each of the nine causes.
 */
class LivePlanViewModelTest {

    private val house = StandInHouse()
    private val phone = house.phone("this-phone")

    /** The stand-in's first moment: Friday, 1 January 2027, at six in the evening. */
    private val friday = LocalDate(2027, 1, 1)

    private suspend fun TestScope.page(
        live: LiveId? = null,
        by: CastMember? = Cast.reciter,
        schedule: Schedule = phone.schedule,
        clock: AppClock = HouseClock(house),
        begins: Boolean = false,
    ): LivePlanViewModel {
        if (by != null) phone.signInAs(by)
        return LivePlanViewModel(schedule, OnAir(this).radio, clock, live, begins).also { runCurrent() }
    }

    private fun LivePlanViewModel.write(title: String = "تلاوة الليل") = onIntent(LivePlanIntent.Title(title))

    private fun known(): ScheduleState.Known = assertIs<ScheduleState.Known>(phone.schedule.state.value)

    // ---- How it opens, and its controls

    @Test
    fun a_new_live_opens_at_the_next_whole_hour_with_the_first_hizb_and_is_not_whole_with_no_title() = runAppTest {
        val page = page()
        val state = page.state.value
        assertEquals(
            LivePlanUiState(longest = 60, today = friday, day = friday, hour = 19, minute = 0),
            state,
        )
        assertFalse(state.whole)
        page.write("   ")
        assertFalse(page.state.value.whole, "spaces are no title")
        page.write()
        assertTrue(page.state.value.whole)
        page.write("ت".repeat(61))
        assertTrue(page.state.value.titleTooLong)
        assertFalse(page.state.value.whole)
        page.write("  " + "ت".repeat(60) + "  ")
        assertTrue(page.state.value.whole, "counted without the spaces around it")
        // After eleven at night the next whole hour is tomorrow's first.
        val late = HeldClock(Instant.parse("2027-01-01T23:20:00Z"))
        val tomorrow = page(clock = late, by = null).state.value
        assertEquals(listOf(friday, LocalDate(2027, 1, 2), 0, 0), tomorrow.run { listOf(today, day, hour, minute) })
        // Where the person is, not where the service is: twenty past eleven in Amman is the same evening's.
        val amman = HeldClock(Instant.parse("2027-01-01T20:20:00Z"), TimeZone.of("Asia/Amman"))
        assertEquals(
            listOf(LocalDate(2027, 1, 2), 0),
            page(clock = amman, by = null).state.value.run { listOf(day, hour) },
        )
    }

    @Test
    fun each_stepper_stops_at_its_ends_and_a_surah_is_named_from_the_bundled_text() = runAppTest {
        val page = page()
        fun number() = page.state.value.number
        page.onIntent(LivePlanIntent.Step(-1))
        assertEquals(1, number())
        repeat(70) { page.onIntent(LivePlanIntent.Step(1)) }
        assertEquals(60, number())
        // Another kind starts at its first.
        page.onIntent(LivePlanIntent.Kind(PortionKind.Juz))
        assertEquals(1, number())
        repeat(40) { page.onIntent(LivePlanIntent.Step(1)) }
        assertEquals(30, number())
        page.onIntent(LivePlanIntent.Kind(PortionKind.Surah))
        runCurrent()
        assertEquals(listOf<Any?>(1, "الفاتحة"), page.state.value.run { listOf(number, surah) })
        repeat(2) { page.onIntent(LivePlanIntent.Step(1)) }
        runCurrent()
        assertEquals(listOf<Any?>(3, "آل عمران"), page.state.value.run { listOf(number, surah) })
        // A surah the bundled text does not name here has no name on the page, and is never guessed.
        repeat(200) { page.onIntent(LivePlanIntent.Step(1)) }
        runCurrent()
        assertEquals(listOf<Any?>(114, null), page.state.value.run { listOf(number, surah) })
        // The day: from today to sixty days on. The hour: one day's. The minute: by fives.
        page.onIntent(LivePlanIntent.Day(-1))
        assertEquals(friday, page.state.value.day)
        repeat(80) { page.onIntent(LivePlanIntent.Day(1)) }
        assertEquals(LocalDate(2027, 3, 2), page.state.value.day)
        repeat(30) { page.onIntent(LivePlanIntent.Hour(1)) }
        assertEquals(23, page.state.value.hour)
        repeat(30) { page.onIntent(LivePlanIntent.Hour(-1)) }
        assertEquals(0, page.state.value.hour)
        page.onIntent(LivePlanIntent.Minute(-1))
        assertEquals(0, page.state.value.minute)
        page.onIntent(LivePlanIntent.Minute(1))
        assertEquals(5, page.state.value.minute)
        repeat(20) { page.onIntent(LivePlanIntent.Minute(1)) }
        assertEquals(55, page.state.value.minute)
    }

    @Test
    fun an_hour_that_has_passed_keeps_the_plan_from_being_asked() = runAppTest {
        val written = WrittenSchedule(known())
        val page = page(schedule = written)
        page.write()
        // Six in the evening now: five o'clock today has passed.
        repeat(2) { page.onIntent(LivePlanIntent.Hour(-1)) }
        assertTrue(page.state.value.passed)
        assertFalse(page.state.value.whole)
        page.onIntent(LivePlanIntent.Submit)
        runCurrent()
        assertTrue(written.planned.isEmpty())
        page.onIntent(LivePlanIntent.Day(1))
        assertFalse(page.state.value.passed)
        assertTrue(page.state.value.whole)
        // The hour passes while the page stands open: the press finds it out, and asks nothing.
        page.onIntent(LivePlanIntent.Day(-1))
        repeat(3) { page.onIntent(LivePlanIntent.Hour(1)) }
        assertTrue(page.state.value.whole)
        house.pass(3.hours)
        page.onIntent(LivePlanIntent.Submit)
        runCurrent()
        assertTrue(page.state.value.passed)
        assertTrue(written.planned.isEmpty())
    }

    // ---- «أيام محددة»: the day's own weekday is always one of the days

    private fun LivePlanViewModel.days() = state.value.days

    @Test
    fun with_chosen_days_the_days_own_weekday_is_chosen_by_itself_cannot_be_let_go_and_follows_the_day() = runAppTest {
        val written = WrittenSchedule(known())
        val page = page(schedule = written)
        page.write()
        // The page opens on Friday. The segment is opened: Friday is chosen, and the plan is whole at once.
        page.onIntent(LivePlanIntent.Repeats(RepeatKind.Days))
        assertEquals(setOf(Weekday.Friday), page.days())
        assertTrue(page.state.value.whole)
        // It cannot be let go while it is the day's own.
        page.onIntent(LivePlanIntent.Weekly(Weekday.Friday))
        assertEquals(setOf(Weekday.Friday), page.days())
        // The day is moved: its chip follows it, a day at a time, and leaves none behind.
        page.onIntent(LivePlanIntent.Day(1))
        assertEquals(setOf(Weekday.Saturday), page.days())
        repeat(2) { page.onIntent(LivePlanIntent.Day(1)) }
        assertEquals(setOf(Weekday.Monday), page.days())
        // The days the person chose themselves stay: chosen, let go, chosen again.
        page.onIntent(LivePlanIntent.Weekly(Weekday.Thursday))
        page.onIntent(LivePlanIntent.Weekly(Weekday.Friday))
        page.onIntent(LivePlanIntent.Weekly(Weekday.Friday))
        page.onIntent(LivePlanIntent.Weekly(Weekday.Friday))
        assertEquals(setOf(Weekday.Monday, Weekday.Thursday, Weekday.Friday), page.days())
        page.onIntent(LivePlanIntent.Day(1))
        assertEquals(setOf(Weekday.Tuesday, Weekday.Thursday, Weekday.Friday), page.days())
        // The day comes to one the person chose, and goes on: that one is still theirs.
        repeat(2) { page.onIntent(LivePlanIntent.Day(1)) }
        assertEquals(setOf(Weekday.Thursday, Weekday.Friday), page.days())
        page.onIntent(LivePlanIntent.Weekly(Weekday.Thursday))
        assertEquals(setOf(Weekday.Thursday, Weekday.Friday), page.days(), "the day's own is not let go")
        page.onIntent(LivePlanIntent.Day(1))
        assertEquals(setOf(Weekday.Thursday, Weekday.Friday), page.days())
        page.onIntent(LivePlanIntent.Day(1))
        assertEquals(setOf(Weekday.Thursday, Weekday.Friday, Weekday.Saturday), page.days())
        // Another repeat and back: what was chosen is as it was, and the day's own is there.
        page.onIntent(LivePlanIntent.Repeats(RepeatKind.Once))
        page.onIntent(LivePlanIntent.Day(1))
        page.onIntent(LivePlanIntent.Repeats(RepeatKind.Days))
        assertEquals(setOf(Weekday.Thursday, Weekday.Friday, Weekday.Sunday), page.days())
        // What is sent is a plan the rules take: its day is one of its days.
        page.onIntent(LivePlanIntent.Submit)
        runCurrent()
        val sent = assertNotNull(written.planned.single().second)
        assertEquals(Weekday.Sunday, sent.day.weekday)
        assertEquals(Repeat.OnDays(setOf(Weekday.Thursday, Weekday.Friday, Weekday.Sunday)), sent.repeat)
        assertNull(planFault(sent))
    }

    @Test
    fun whatever_is_pressed_no_plan_leaves_the_page_with_its_day_outside_its_days() = runAppTest {
        // Every day the stepper reaches, with every one weekday pressed on it: the plan is one the rules take.
        val written = WrittenSchedule(known())
        val page = page(schedule = written)
        page.write()
        page.onIntent(LivePlanIntent.Repeats(RepeatKind.Days))
        repeat(2 * Weekday.entries.size) { step ->
            page.onIntent(LivePlanIntent.Day(1))
            page.onIntent(LivePlanIntent.Weekly(Weekday.entries[step % Weekday.entries.size]))
            assertTrue(page.state.value.whole)
            page.onIntent(LivePlanIntent.Submit)
            runCurrent()
            assertNull(planFault(assertNotNull(written.planned.last().second)), "step $step: ${page.days()}")
        }
        assertEquals(2 * Weekday.entries.size, written.planned.size)
    }

    @Test
    fun a_live_on_chosen_days_opens_with_them_and_moving_its_day_moves_that_days_chip() = runAppTest {
        // On Monday and Friday, its next time a Friday: moved to Saturday it is on Monday and Saturday.
        val friday = known().lives.first { it.reciter.id == Cast.owner.id }
        val both = friday.copy(repeat = Repeat.OnDays(setOf(Weekday.Monday, Weekday.Friday)))
        val written = WrittenSchedule(known().copy(lives = listOf(both)))
        val page = page(live = both.id, schedule = written)
        assertEquals(setOf(Weekday.Monday, Weekday.Friday), page.days())
        page.onIntent(LivePlanIntent.Weekly(Weekday.Friday))
        assertEquals(setOf(Weekday.Monday, Weekday.Friday), page.days(), "the day's own is not let go")
        page.onIntent(LivePlanIntent.Day(1))
        assertEquals(setOf(Weekday.Monday, Weekday.Saturday), page.days())
        page.onIntent(LivePlanIntent.Weekly(Weekday.Monday))
        assertEquals(setOf(Weekday.Saturday), page.days())
        page.onIntent(LivePlanIntent.Submit)
        runCurrent()
        assertNull(planFault(assertNotNull(written.planned.single().second)))
    }

    // ---- A live is set, changed and cancelled

    @Test
    fun a_reciter_sets_a_live_and_it_is_on_the_schedule_as_written_when_the_page_closes() = runAppTest {
        val page = page()
        page.write("  تلاوة   الليل ")
        page.onIntent(LivePlanIntent.Kind(PortionKind.Surah))
        repeat(17) { page.onIntent(LivePlanIntent.Step(1)) }
        page.onIntent(LivePlanIntent.Day(1))
        page.onIntent(LivePlanIntent.Hour(2))
        repeat(6) { page.onIntent(LivePlanIntent.Minute(1)) }
        page.onIntent(LivePlanIntent.Repeats(RepeatKind.Daily))
        val before = known().lives.map { it.id }
        page.effects.test {
            page.onIntent(LivePlanIntent.Submit)
            assertEquals(LivePlanEffect.Back, awaitItem())
        }
        val set = known().lives.single { it.id !in before }
        assertEquals("تلاوة الليل", set.title)
        assertEquals(Portion.Surah(18), set.portion)
        assertEquals(Instant.parse("2027-01-02T21:30:00Z").toEpochMilliseconds(), set.at?.ms)
        assertEquals(Repeat.Daily, set.repeat)
        assertEquals(Phase.Scheduled, set.phase)
        assertEquals(Cast.reciter.id, set.reciter.id)
    }

    @Test
    fun an_owner_sets_a_live_with_no_other_role() = runAppTest {
        val page = page(by = Cast.owner)
        page.write()
        page.effects.test {
            page.onIntent(LivePlanIntent.Submit)
            assertEquals(LivePlanEffect.Back, awaitItem())
        }
        assertEquals(Cast.owner.id, known().lives.single { it.title == "تلاوة الليل" }.reciter.id)
    }

    @Test
    fun the_hour_is_the_moment_where_the_person_is_and_the_plan_holds_their_own_day_and_minute() = runAppTest {
        val written = WrittenSchedule(known())
        // Twenty past eight in the evening on the world's clock: twenty past eleven at night in Amman.
        val amman = HeldClock(Instant.parse("2027-01-01T20:20:00Z"), TimeZone.of("Asia/Amman"))
        val page = page(schedule = written, clock = amman)
        page.write()
        repeat(6) { page.onIntent(LivePlanIntent.Hour(1)) }
        page.onIntent(LivePlanIntent.Submit)
        runCurrent()
        val (live, plan, at) = written.planned.single()
        assertNull(live)
        // Six in the morning of the second of January in Amman is three in the morning on the world's clock.
        assertEquals(Moment(Instant.parse("2027-01-02T03:00:00Z").toEpochMilliseconds()), at)
        assertEquals(
            Plan("تلاوة الليل", Portion.Hizb(1), app.albayt.core.live.LocalDay(20_820), minute = 6 * 60),
            plan,
        )
    }

    @Test
    fun a_live_its_person_set_opens_with_its_plan_and_is_changed_as_the_schedule_then_has_it() = runAppTest {
        val page = page(live = house.scriptedLive)
        // The scripted live: twenty minutes on, the third hizb, once.
        assertEquals(
            LivePlanUiState(
                live = house.scriptedLive,
                kind = PortionKind.Hizb,
                number = 3,
                title = "تلاوة المساء",
                longest = 60,
                today = friday,
                day = friday,
                hour = 18,
                minute = 20,
            ),
            page.state.value,
        )
        page.onIntent(LivePlanIntent.Hour(2))
        page.write("تلاوة العشاء")
        page.onIntent(LivePlanIntent.Kind(PortionKind.Juz))
        page.effects.test {
            page.onIntent(LivePlanIntent.Submit)
            assertEquals(LivePlanEffect.Back, awaitItem())
        }
        val changed = known().lives.first { it.id == house.scriptedLive }
        assertEquals("تلاوة العشاء", changed.title)
        assertEquals(Portion.Juz(1), changed.portion)
        assertEquals(Instant.parse("2027-01-01T20:20:00Z").toEpochMilliseconds(), changed.at?.ms)
    }

    @Test
    fun a_live_that_repeats_on_chosen_days_opens_with_them_and_one_about_to_begin_says_it_is_near() = runAppTest {
        phone.signInAs(Cast.owner)
        val fridays = known().lives.first { it.reciter.id == Cast.owner.id }
        val page = page(live = fridays.id, by = null)
        assertEquals(
            listOf(PortionKind.Surah, 18, RepeatKind.Days, setOf(Weekday.Friday), LocalDate(2027, 1, 8), 20, 0),
            page.state.value.run { listOf(kind, number, repeat, days, day, hour, minute) },
        )
        assertFalse(page.state.value.near)
        phone.session.signOut()
        house.pass(10.minutes)
        assertTrue(page(live = house.scriptedLive).state.value.near)
    }

    @Test
    fun cancelling_asks_first_and_then_the_live_is_on_no_schedule() = runAppTest {
        val page = page(live = house.scriptedLive)
        page.onIntent(LivePlanIntent.AskCancel)
        assertTrue(page.state.value.cancelling)
        page.onIntent(LivePlanIntent.Keep)
        assertFalse(page.state.value.cancelling)
        assertTrue(known().lives.any { it.id == house.scriptedLive }, "nothing was asked")
        page.onIntent(LivePlanIntent.AskCancel)
        page.effects.test {
            page.onIntent(LivePlanIntent.Cancel)
            assertEquals(LivePlanEffect.Back, awaitItem())
        }
        assertFalse(page.state.value.cancelling)
        assertTrue(known().lives.none { it.id == house.scriptedLive })
        // A new live has nothing to cancel: the press does nothing.
        val new = page(by = null)
        new.onIntent(LivePlanIntent.AskCancel)
        assertFalse(new.state.value.cancelling)
    }

    // ---- «الآن», in a build that has a sound for a live

    @Test
    fun where_a_live_is_heard_a_new_one_is_for_now_until_later_is_chosen() = runAppTest {
        val page = page(begins = true)
        assertTrue(page.state.value.run { begins && atOnce }, "the board's own first choice")
        page.write()
        // An hour that has passed says nothing of a live that begins now.
        page.onIntent(LivePlanIntent.Hour(-23))
        assertTrue(page.state.value.run { passed && whole })
        page.effects.test {
            page.onIntent(LivePlanIntent.Submit)
            val effect = assertIs<LivePlanEffect.OpenRecite>(awaitItem())
            val set = known().lives.first { it.id == effect.live }
            assertNull(set.at, "a live for now has no hour")
            assertEquals(Phase.AboutToBegin, set.phase, "and its reciter is in his check")
            assertEquals("تلاوة الليل", set.title)
        }

        val later = page(by = null, begins = true)
        later.write("تلاوة العشاء")
        later.onIntent(LivePlanIntent.AtOnce(now = false))
        assertFalse(later.state.value.atOnce)
        later.effects.test {
            later.onIntent(LivePlanIntent.Submit)
            assertEquals(LivePlanEffect.Back, awaitItem(), "a live for later is on ذِكر")
        }
        assertEquals(
            friday,
            known().lives.first { it.title == "تلاوة العشاء" }.at?.let {
                Instant.fromEpochMilliseconds(it.ms).toLocalDateTime(TimeZone.UTC).date
            },
        )
    }

    @Test
    fun a_repeat_chosen_for_later_is_not_sent_with_a_live_for_now() = runAppTest {
        val page = page(begins = true)
        page.write()
        page.onIntent(LivePlanIntent.AtOnce(now = false))
        page.onIntent(LivePlanIntent.Repeats(RepeatKind.Daily))
        page.onIntent(LivePlanIntent.AtOnce(now = true))
        page.effects.test {
            page.onIntent(LivePlanIntent.Submit)
            val live = assertIs<LivePlanEffect.OpenRecite>(awaitItem()).live
            assertEquals(Repeat.Once, known().lives.first { it.id == live }.repeat)
        }
    }

    @Test
    fun neither_a_build_with_no_sound_nor_a_live_already_set_is_offered_now() = runAppTest {
        val silent = page()
        silent.onIntent(LivePlanIntent.AtOnce(now = true))
        assertFalse(silent.state.value.run { begins || atOnce })
        val mine = page(live = house.scriptedLive, by = null, begins = true)
        mine.onIntent(LivePlanIntent.AtOnce(now = true))
        assertFalse(mine.state.value.atOnce)
    }

    // ---- What is refused, and what fails

    @Test
    fun a_live_that_is_not_on_the_schedule_is_said_to_be_gone_and_offers_nothing() = runAppTest {
        assertTrue(page(live = LiveId("no-such-live")).state.value.run { gone && !ready })
        // A build with no service has no schedule, and so no live.
        val none = LivePlanViewModel(NoService.schedule, OnAir(this).radio, HouseClock(house), LiveId("one"))
        runCurrent()
        assertTrue(none.state.value.gone)
        // One that has begun is not a plan to change.
        house.script.stepTo(app.albayt.core.realtime.standin.LiveScript.BEGINS)
        assertTrue(page(live = house.scriptedLive, by = null).state.value.gone)
    }

    @Test
    fun each_refusal_of_the_service_is_said_in_its_own_sentence_and_changes_nothing() = runAppTest {
        // A member holds no role that sets a live.
        val member = page(by = Cast.sara)
        member.write()
        member.onIntent(LivePlanIntent.Submit)
        runCurrent()
        assertEquals(PlanSaid.NotAReciter, member.state.value.said)
        assertFalse(member.state.value.busy)
        // What is said goes with the next change to the form.
        member.onIntent(LivePlanIntent.Hour(1))
        assertNull(member.state.value.said)
        phone.session.signOut()

        // Another reciter's live is not this reciter's to change or cancel.
        val dawn = known().lives.first { it.reciter.id == Cast.otherReciter.id }.id
        val other = page(live = dawn)
        other.onIntent(LivePlanIntent.Submit)
        runCurrent()
        assertEquals(PlanSaid.NotYours, other.state.value.said)
        other.onIntent(LivePlanIntent.Cancel)
        runCurrent()
        assertEquals(PlanSaid.NotYours, other.state.value.said)
        assertTrue(known().lives.any { it.id == dawn })

        // His own, taken off the schedule from another phone while this page stood open: it is gone.
        val mine = page(live = house.scriptedLive, by = null)
        house.phone("another").also { it.signInAs(Cast.owner) }.schedule.cancel(house.scriptedLive)
        mine.onIntent(LivePlanIntent.Hour(1))
        mine.onIntent(LivePlanIntent.Submit)
        runCurrent()
        assertEquals(listOf(PlanSaid.Gone, true), mine.state.value.run { listOf(said, gone) })
    }

    @Test
    fun the_other_refusals_have_their_sentences_too() = runAppTest {
        val written = WrittenSchedule(known())
        val page = page(schedule = written)
        page.write()
        val sentences = mapOf(
            Refusal.HourPassed to PlanSaid.HourPassed,
            Refusal.AlreadyBegun to PlanSaid.Begun,
            Refusal.NeedsAccount to PlanSaid.NeedsAccount,
            Refusal.NotTheReciter to PlanSaid.NotYours,
            Refusal.NotAReciter to PlanSaid.NotAReciter,
            Refusal.LiveEnded to PlanSaid.Gone,
            // One the rules give of a live that is running, which this page never asks of: said plainly.
            Refusal.NotBegun to PlanSaid.Refused,
        )
        for ((refusal, said) in sentences) {
            written.answer = Answer.Refused(refusal)
            page.onIntent(LivePlanIntent.Hour(1))
            page.onIntent(LivePlanIntent.Hour(-1))
            page.onIntent(LivePlanIntent.Submit)
            runCurrent()
            assertEquals(said, page.state.value.said, "$refusal")
        }
    }

    @Test
    fun a_failure_is_said_with_its_cause_for_each_of_the_nine_and_trying_again_asks_again() = runAppTest {
        phone.signInAs(Cast.reciter)
        for (cause in Cause.entries) {
            val written = WrittenSchedule(known())
            val page = page(schedule = written, by = null)
            page.write()
            written.answer = Answer.Failed(cause)
            page.onIntent(LivePlanIntent.Submit)
            runCurrent()
            assertEquals(PlanSaid.NotSet(Problem.of(cause)), page.state.value.said, "$cause")
            assertFalse(page.state.value.busy)
            // A second time for one cause says so; mended, the same press sets the live and the page closes.
            page.onIntent(LivePlanIntent.Retry)
            runCurrent()
            assertEquals(PlanSaid.NotSet(Problem.of(cause, again = true)), page.state.value.said, "$cause")
            written.answer = Answer.Done(Unit)
            page.effects.test {
                page.onIntent(LivePlanIntent.Retry)
                assertEquals(LivePlanEffect.Back, awaitItem())
            }
            assertEquals(3, written.planned.size, "$cause")
        }
    }

    @Test
    fun a_cancelling_that_fails_is_said_as_one_and_tried_again() = runAppTest {
        val card = card("mine", at = Instant.parse("2027-01-02T06:00:00Z"))
        val written = WrittenSchedule(known(card))
        val page = page(live = card.id, schedule = written)
        written.answer = Answer.Failed(Cause.Lost)
        page.onIntent(LivePlanIntent.AskCancel)
        page.onIntent(LivePlanIntent.Cancel)
        runCurrent()
        assertEquals(PlanSaid.NotCancelled(Problem.of(Cause.Lost)), page.state.value.said)
        written.answer = Answer.Done(Unit)
        page.effects.test {
            page.onIntent(LivePlanIntent.Retry)
            assertEquals(LivePlanEffect.Back, awaitItem())
        }
        assertEquals(listOf<Plan?>(null, null), written.planned.map { it.second })
    }

    @Test
    fun while_a_request_is_on_its_way_nothing_else_is_asked_and_the_form_holds_still() = runAppTest {
        house.slow = 600.milliseconds
        val page = page()
        page.write()
        page.onIntent(LivePlanIntent.Submit)
        runCurrent()
        assertTrue(page.state.value.busy)
        val held = page.state.value
        page.onIntent(LivePlanIntent.Submit)
        page.onIntent(LivePlanIntent.Hour(1))
        page.onIntent(LivePlanIntent.Title("غيره"))
        page.onIntent(LivePlanIntent.AskCancel)
        assertEquals(held, page.state.value)
        pass(SECOND_MS)
        assertFalse(page.state.value.busy)
        assertEquals(1, known().lives.count { it.title == "تلاوة الليل" })
    }

    @Test
    fun a_live_begun_since_the_page_opened_is_not_changed_or_cancelled() = runAppTest {
        val page = page(live = house.scriptedLive)
        house.phone("his-other-phone").also { it.signInAs(Cast.reciter) }.lives.ask(house.scriptedLive, StateAsk.Begin)
        page.onIntent(LivePlanIntent.Hour(1))
        page.onIntent(LivePlanIntent.Submit)
        runCurrent()
        assertEquals(PlanSaid.Begun, page.state.value.said)
        page.onIntent(LivePlanIntent.Cancel)
        runCurrent()
        assertEquals(PlanSaid.Begun, page.state.value.said)
    }
}

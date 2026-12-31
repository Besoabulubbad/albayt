package app.albayt.feature.dhikr

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsConsent
import app.albayt.core.analytics.RadioFrom
import app.albayt.core.analytics.ScreenName
import app.albayt.core.common.AppClock
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.LiveBeside
import app.albayt.core.domain.LiveHeard
import app.albayt.core.domain.WhyNotHeard
import app.albayt.core.live.Ayah
import app.albayt.core.live.LiveId
import app.albayt.core.live.Phase
import app.albayt.core.live.Portion
import app.albayt.core.live.Repeat
import app.albayt.core.live.Weekday
import app.albayt.core.model.HeardNow
import app.albayt.core.model.RadioState
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.JoinRefusal
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.NoVoice
import app.albayt.core.realtime.Schedule
import app.albayt.core.realtime.ScheduleState
import app.albayt.core.realtime.SessionState
import app.albayt.core.realtime.VoiceState
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.LiveScript
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.testing.FakeVoice
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * The live's part of ذِكر and the page of every live (design v10 W2, W2b, W2c, E3, X1), over the stand-in for the
 * service, which runs the real rules, and over a schedule written by hand for what its house does not start with.
 * Every state the schedule can be in, the scripted live stepped from its announcement to its end, «ذكّرني» with each
 * answer the service can give and a failure by each of the nine causes, and what is counted.
 */
@Suppress("LargeClass") // one test for each thing the schedule says, and for each press and what comes of it
class ScheduleViewModelTest {

    private val house = StandInHouse()
    private val phone = house.phone("this-phone")
    private val sent = RecordingSink()
    private val voice = FakeVoice()

    /** The minute's beat, which a test gives by hand: a page that kept time by itself would never let a test end. */
    private val beats = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /**
     * The page, for whoever is signed in on the phone: a member with no role, unless a test signed someone else in or
     * says [visitor].
     */
    private suspend fun TestScope.page(
        schedule: Schedule = phone.schedule,
        screen: ScreenName = ScreenName.Dhikr,
        clock: AppClock = HouseClock(house),
        visitor: Boolean = false,
        heard: Boolean = false,
        air: OnAir = OnAir(this),
        beside: LiveBeside = beside(if (heard) voice else NoVoice, phone, air),
    ): ScheduleViewModel {
        if (!visitor && phone.session.state.value is SessionState.SignedOut) phone.signInAs(Cast.sara)
        return ScheduleViewModel(
            schedule,
            phone.session,
            phone.notices,
            beside,
            air.radio,
            clock,
            Analytics(sent, AnalyticsConsent.Unknown),
            screen,
            beats,
        ).also { runCurrent() }
    }

    private val ScheduleViewModel.known: LivePart.Known get() = assertIs<LivePart.Known>(state.value.part)

    // ---- What the schedule says

    @Test
    fun a_build_with_no_service_has_no_live_part_from_its_first_frame_and_asks_nothing() = runAppTest {
        val air = OnAir(this)
        val page = ScheduleViewModel(
            NoService.schedule,
            NoService.session,
            NoService.notices,
            beside(NoVoice, NoService, air),
            air.radio,
            HouseClock(house),
            Analytics(sent, AnalyticsConsent.Unknown),
            ScreenName.Dhikr,
            beats,
        )
        assertEquals(LivePart.NotHere, page.state.value.part, "before anything ran")
        runCurrent()
        page.onIntent(ScheduleIntent.Shown)
        page.onIntent(ScheduleIntent.Retry)
        beats.tryEmit(Unit)
        pass(2 * MINUTE_MS)
        assertEquals(ScheduleUiState(part = LivePart.NotHere, viewer = Viewer(), told = Told.NotTold), page.state.value)
        assertEquals(emptyList(), sent.events)
    }

    @Test
    fun the_schedule_on_its_way_is_loading_and_the_house_starts_with_three_lives_to_come() = runAppTest {
        val waiting = WrittenSchedule(ScheduleState.Loading)
        val loading = page(waiting)
        assertEquals(LivePart.Loading, loading.state.value.part)

        val page = page()
        val start = Instant.fromEpochMilliseconds(StandInHouse.START.ms)
        assertEquals(emptyList(), page.known.onAir)
        assertEquals(
            listOf(
                // Twenty minutes on, by a «قارئ»; every dawn, by another; every Friday, by an owner.
                LiveToCome(
                    id = house.scriptedLive,
                    title = "تلاوة المساء",
                    reciter = "أحمد",
                    announced = Announced.Hizb(3),
                    at = start + 20.minutes,
                    repeat = Repeat.Once,
                    soon = false,
                    reminded = false,
                ),
                page.known.coming[1].copy(
                    title = "تلاوة الفجر",
                    reciter = "أنس",
                    announced = Announced.Hizb(1),
                    at = Instant.parse("2027-01-02T05:00:00Z"),
                    repeat = Repeat.Daily,
                    soon = false,
                    reminded = false,
                ),
                page.known.coming[2].copy(
                    title = "تلاوة الجمعة",
                    reciter = "فاطمة",
                    // The test's bundled text names three surahs, and the Friday's is none of them.
                    announced = Announced.Surah(null),
                    at = Instant.parse("2027-01-08T20:00:00Z"),
                    repeat = Repeat.OnDays(setOf(Weekday.Friday)),
                    soon = false,
                    reminded = false,
                ),
            ),
            page.known.coming,
        )
        assertEquals(start, page.known.now, "the lines are counted from the phone's own clock")
        assertEquals(TimeZone.UTC, page.known.zone)
        assertEquals(emptyList(), sent.events, "a schedule that is known is nothing to count")
    }

    @Test
    fun a_surah_and_a_range_are_named_from_the_bundled_text_and_a_reciter_may_have_no_name() = runAppTest {
        val at = Instant.parse("2027-01-02T05:00:00Z")
        val page = page(
            WrittenSchedule(
                known(
                    card("a", portion = Portion.Surah(2), phase = Phase.Reciting, listeners = 1420),
                    card("b", portion = Portion.Juz(30), reciter = null, at = at),
                    card("c", portion = Portion.Range(Ayah(2, 142), Ayah(3, 92)), phase = Phase.AboutToBegin),
                    card("d", portion = Portion.Range(Ayah(2, 142), Ayah(18, 10)), at = at, reminded = true),
                ),
            ),
        )
        assertEquals(listOf(LiveOnAir(LiveId("a"), "تلاوة", "أنس", Announced.Surah("البقرة"), 1420)), page.known.onAir)
        val coming = page.known.coming
        assertEquals(Announced.Juz(30), coming[0].announced)
        assertNull(coming[0].reciter)
        assertEquals(Announced.Range("البقرة", 142, "آل عمران", 92), coming[1].announced)
        assertNull(coming[1].at, "a live set to begin at once has no hour")
        assertTrue(coming[1].soon)
        // A surah the bundled text does not name is not guessed.
        assertEquals(Announced.Range("البقرة", 142, null, 10), coming[2].announced)
        assertTrue(coming[2].reminded)
    }

    @Test
    fun the_scripted_live_goes_on_air_stays_through_its_break_and_leaves_when_it_ends() = runAppTest {
        val page = page()
        val script = house.script
        fun onAir() = page.known.onAir.map { it.id }
        fun coming() = page.known.coming.map { it.id }

        script.stepTo(LiveScript.ABOUT_TO_BEGIN)
        runCurrent()
        assertEquals(emptyList(), onAir(), "ten minutes before its hour it is not on air")
        assertTrue(page.known.coming.first().soon, "and its line says that it begins soon")

        script.stepTo(LiveScript.BEGINS)
        runCurrent()
        assertEquals(listOf(house.scriptedLive), onAir())
        assertEquals(2, coming().size, "the two that repeat are still to come")
        assertTrue(house.scriptedLive !in coming())

        script.stepTo(LiveScript.PEOPLE_ENTER)
        runCurrent()
        val listening = assertIs<ScheduleState.Known>(phone.schedule.state.value).lives.first().listeners
        assertTrue(listening > 0)
        assertEquals(listening, page.known.onAir.single().listeners, "the count is the service's own")

        listOf(LiveScript.BREAK, LiveScript.RECITING_AGAIN, LiveScript.RECITER_DROPS, LiveScript.RECITER_RETURNS)
            .forEach { step ->
                script.stepTo(step)
                runCurrent()
                assertEquals(listOf(house.scriptedLive), onAir(), "on air after: $step")
            }

        // It ended and keeps its chat: it is neither on air nor to come.
        script.stepTo(LiveScript.ENDS)
        runCurrent()
        assertEquals(emptyList(), onAir())
        assertTrue(house.scriptedLive !in coming())
        script.stepTo(LiveScript.CHAT_CLOSES)
        runCurrent()
        assertEquals(emptyList(), onAir())
        assertEquals(2, coming().size)
        assertEquals(emptyList(), sent.events, "nothing of a live's coming and going is counted")
    }

    @Test
    fun a_schedule_that_cannot_be_known_says_its_cause_and_never_what_was_last_known() = runAppTest {
        val page = page()
        house.script.stepTo(LiveScript.BEGINS)
        runCurrent()
        assertEquals(1, page.known.onAir.size)

        Cause.entries.forEach { cause ->
            house.failWith(cause)
            runCurrent()
            assertEquals(LivePart.Unknown(cause), page.state.value.part, "the live that was on air is not shown")
        }
        house.failWith(null)
        runCurrent()
        assertEquals(1, page.known.onAir.size)
    }

    @Test
    fun retry_asks_the_schedule_again_once_at_a_time_and_a_mended_service_is_known_again() = runAppTest {
        phone.signInAs(Cast.sara)
        house.failWith(Cause.Offline)
        val page = page()
        assertEquals(LivePart.Unknown(Cause.Offline), page.state.value.part)

        // Still no connection: the press is answered, and the page says the same.
        house.slow = 600.milliseconds
        page.onIntent(ScheduleIntent.Retry)
        page.onIntent(ScheduleIntent.Retry)
        runCurrent()
        assertTrue(page.state.value.refreshing)
        pass(SECOND_MS)
        assertEquals(false, page.state.value.refreshing)
        assertEquals(LivePart.Unknown(Cause.Offline), page.state.value.part)

        house.failWith(null)
        runCurrent()
        assertEquals(3, page.known.coming.size)
    }

    @Test
    fun the_page_coming_on_screen_asks_the_schedule_again_and_reads_the_clock() = runAppTest {
        val clock = HeldClock(Instant.parse("2027-01-01T18:00:00Z"))
        val written = WrittenSchedule(known(card("a", at = Instant.parse("2027-01-02T05:00:00Z"))))
        val page = page(written, clock = clock)
        assertEquals(clock.at, page.known.now)
        assertEquals(0, written.refreshes)

        clock.at += 3.hours
        page.onIntent(ScheduleIntent.Shown)
        runCurrent()
        assertEquals(1, written.refreshes)
        assertEquals(clock.at, page.known.now, "«بعد ١١ ساعة» became «بعد ٨ ساعات»")
    }

    @Test
    fun the_lines_follow_the_clock_each_minute_while_the_page_stands() = runAppTest {
        val clock = HeldClock(Instant.parse("2027-01-01T18:00:00Z"))
        val page = page(WrittenSchedule(known(card("a", at = Instant.parse("2027-01-01T18:20:00Z")))), clock = clock)
        val opened = clock.at
        clock.at += 1.minutes
        runCurrent()
        assertEquals(opened, page.known.now, "not before the minute's beat")
        beats.tryEmit(Unit)
        runCurrent()
        assertEquals(clock.at, page.known.now)
        clock.at += 5.minutes
        beats.tryEmit(Unit)
        runCurrent()
        assertEquals(clock.at, page.known.now)
    }

    // ---- «ذكّرني»

    @Test
    fun a_reminder_is_kept_by_the_service_shown_from_its_answer_and_counted_and_so_is_taking_it_back() = runAppTest {
        val page = page()
        val live = house.scriptedLive
        page.onIntent(ScheduleIntent.Remind(live, on = true, mayNotify = true))
        runCurrent()
        assertTrue(page.known.coming.first().reminded, "the service keeps it, and the page follows the service")
        assertNull(page.state.value.asking, "a phone that lets the app notify is asked nothing first")
        assertEquals(emptySet(), page.state.value.busy)
        assertEquals(listOf("live_remind{on=yes}"), sent.events)

        // Another phone of the house did not ask: the reminder is this phone's own.
        val other = assertIs<ScheduleState.Known>(house.phone("another").schedule.state.value)
        assertEquals(false, other.lives.first().reminded)

        page.onIntent(ScheduleIntent.Remind(live, on = false, mayNotify = true))
        runCurrent()
        assertEquals(false, page.known.coming.first().reminded)
        assertEquals(listOf("live_remind{on=yes}", "live_remind{on=no}"), sent.events)
    }

    @Test
    fun a_phone_that_may_not_notify_is_asked_first_and_not_now_keeps_nothing() = runAppTest {
        val page = page()
        val live = house.scriptedLive
        page.effects.test {
            page.onIntent(ScheduleIntent.Remind(live, on = true, mayNotify = false))
            runCurrent()
            assertEquals(live, page.state.value.asking, "the sheet before the phone's own question (X1)")
            assertEquals(false, page.known.coming.first().reminded, "nothing is kept while it waits")

            page.onIntent(ScheduleIntent.NotNow)
            runCurrent()
            assertNull(page.state.value.asking)
            assertEquals(false, page.known.coming.first().reminded)
            assertEquals(emptyList(), sent.events)
            expectNoEvents()

            // Asked again, and allowed: the reminder is kept, and the phone's own question is opened.
            page.onIntent(ScheduleIntent.Remind(live, on = true, mayNotify = false))
            page.onIntent(ScheduleIntent.Allow)
            assertEquals(ScheduleEffect.AskLeave, awaitItem())
            runCurrent()
            assertNull(page.state.value.asking)
            assertTrue(page.known.coming.first().reminded)
            assertEquals(listOf("live_remind{on=yes}"), sent.events)
        }
    }

    @Test
    fun taking_a_reminder_back_never_asks_for_leave_and_allow_with_no_sheet_does_nothing() = runAppTest {
        val page = page()
        val live = house.scriptedLive
        page.onIntent(ScheduleIntent.Remind(live, on = true, mayNotify = true))
        runCurrent()
        page.effects.test {
            page.onIntent(ScheduleIntent.Remind(live, on = false, mayNotify = false))
            runCurrent()
            assertNull(page.state.value.asking)
            assertEquals(false, page.known.coming.first().reminded)

            page.onIntent(ScheduleIntent.Allow)
            runCurrent()
            expectNoEvents()
            assertEquals(false, page.known.coming.first().reminded)

            // The card under a reminder that the phone would not show opens the phone's settings.
            page.onIntent(ScheduleIntent.OpenNotifySettings)
            assertEquals(ScheduleEffect.AskLeave, awaitItem())
        }
    }

    @Test
    fun a_choice_on_its_way_holds_its_live_and_a_second_press_is_one_choice() = runAppTest {
        val page = page()
        val live = house.scriptedLive
        house.slow = 600.milliseconds
        page.onIntent(ScheduleIntent.Remind(live, on = true, mayNotify = true))
        page.onIntent(ScheduleIntent.Remind(live, on = false, mayNotify = true))
        runCurrent()
        assertEquals(setOf(live), page.state.value.busy)
        assertEquals(false, page.known.coming.first().reminded, "not shown before the service has answered")
        pass(SECOND_MS)
        assertEquals(emptySet(), page.state.value.busy)
        assertTrue(page.known.coming.first().reminded)
        assertEquals(listOf("live_remind{on=yes}"), sent.events, "the second press asked nothing")
    }

    @Test
    fun a_live_that_has_begun_or_has_gone_refuses_a_reminder_in_its_own_words() = runAppTest {
        val page = page()
        val live = house.scriptedLive
        house.script.stepTo(LiveScript.BEGINS)
        runCurrent()
        page.onIntent(ScheduleIntent.Remind(live, on = true, mayNotify = true))
        runCurrent()
        assertEquals(ScheduleSaid.LiveBegan, page.state.value.said)

        page.onIntent(ScheduleIntent.SaidRead)
        assertNull(page.state.value.said)

        page.onIntent(ScheduleIntent.Remind(LiveId("never-there"), on = true, mayNotify = true))
        runCurrent()
        assertEquals(ScheduleSaid.LiveGone, page.state.value.said)
        // A refusal has nothing to try again.
        page.onIntent(ScheduleIntent.RetryRemind)
        runCurrent()
        assertEquals(ScheduleSaid.LiveGone, page.state.value.said)
        assertEquals(emptyList(), sent.events.filter { it.startsWith("live_remind") }, "nothing was kept")
    }

    @Test
    fun a_reminder_that_fails_says_its_cause_for_each_of_the_nine_and_trying_again_keeps_it() = runAppTest {
        val live = house.scriptedLive
        Cause.entries.forEach { cause ->
            val page = page()
            house.failWith(cause)
            runCurrent()
            page.onIntent(ScheduleIntent.Remind(live, on = true, mayNotify = true))
            runCurrent()
            assertEquals(ScheduleSaid.NotKept(Problem.of(cause)), page.state.value.said, "the first failure: $cause")
            assertEquals(emptySet(), page.state.value.busy)

            page.onIntent(ScheduleIntent.RetryRemind)
            runCurrent()
            val again = ScheduleSaid.NotKept(Problem.of(cause, again = true))
            assertEquals(again, page.state.value.said, "the second, for $cause")

            house.failWith(null)
            runCurrent()
            page.onIntent(ScheduleIntent.RetryRemind)
            runCurrent()
            assertNull(page.state.value.said, "mended: the line goes")
            assertTrue(page.known.coming.first().reminded, "and the same choice is kept, after $cause")

            // Left as it was found, for the next cause.
            page.onIntent(ScheduleIntent.Remind(live, on = false, mayNotify = true))
            runCurrent()
        }
    }

    /** The design's answers of 30 December 2026, "How long a line with a button stays". */
    @Test
    fun a_line_with_nothing_to_press_goes_by_itself_after_six_seconds_counted_from_the_last_one() = runAppTest {
        val page = page()
        val gone = ScheduleIntent.Remind(LiveId("never-there"), on = true, mayNotify = true)
        page.onIntent(gone)
        runCurrent()
        assertEquals(ScheduleSaid.LiveGone, page.state.value.said)
        advanceTimeBy(4.seconds)
        runCurrent()
        assertEquals(ScheduleSaid.LiveGone, page.state.value.said, "still there after a confirmation's time")

        // Said again: its time begins again, and the first one's end does not take the second away.
        page.onIntent(gone)
        runCurrent()
        advanceTimeBy(4.seconds)
        runCurrent()
        assertEquals(ScheduleSaid.LiveGone, page.state.value.said, "ten seconds after the first, four after the second")
        advanceTimeBy(2.seconds)
        runCurrent()
        assertNull(page.state.value.said, "six seconds after the second")
    }

    @Test
    fun a_line_that_offers_to_try_again_waits_for_the_person_and_goes_when_the_page_is_left() = runAppTest {
        val page = page()
        phone.dropConnection()
        runCurrent()
        page.onIntent(ScheduleIntent.Remind(house.scriptedLive, on = true, mayNotify = true))
        runCurrent()
        val notKept = ScheduleSaid.NotKept(Problem.of(Cause.Offline))
        assertEquals(notKept, page.state.value.said)
        advanceTimeBy(10.minutes)
        runCurrent()
        assertEquals(notKept, page.state.value.said, "it has no time of its own")

        // The page is left for another: the line does not wait there.
        page.onIntent(ScheduleIntent.SaidRead)
        assertNull(page.state.value.said)
        advanceTimeBy(10.minutes)
        runCurrent()
        assertNull(page.state.value.said)
    }

    @Test
    fun a_line_that_offers_to_try_again_goes_when_the_live_is_no_longer_to_come() = runAppTest {
        val page = page()
        val live = house.scriptedLive
        house.failWith(Cause.Service)
        runCurrent()
        page.onIntent(ScheduleIntent.Remind(live, on = true, mayNotify = true))
        runCurrent()
        assertEquals(ScheduleSaid.NotKept(Problem.of(Cause.Service)), page.state.value.said)

        // The service answers again, and the live begins: there is nothing left to be reminded of.
        house.failWith(null)
        house.script.stepTo(LiveScript.BEGINS)
        beats.emit(Unit)
        runCurrent()
        assertTrue(page.known.onAir.any { it.id == live }, "the live is on air")
        assertNull(page.state.value.said, "the line that offered to try again is gone")
        // And its button asks nothing more.
        page.onIntent(ScheduleIntent.RetryRemind)
        runCurrent()
        assertNull(page.state.value.said)
    }

    @Test
    fun a_line_that_offers_to_try_again_stays_while_the_schedule_says_the_reminder_is_still_not_kept() = runAppTest {
        val page = page()
        val live = house.scriptedLive
        house.failWith(Cause.Service)
        runCurrent()
        page.onIntent(ScheduleIntent.Remind(live, on = true, mayNotify = true))
        runCurrent()
        val notKept = ScheduleSaid.NotKept(Problem.of(Cause.Service))

        // The service answers again, and the schedule is read anew: the reminder is still off, so the line stays.
        house.failWith(null)
        beats.emit(Unit)
        runCurrent()
        assertFalse(page.known.coming.first { it.id == live }.reminded)
        assertEquals(notKept, page.state.value.said)

        // Another phone of the same person keeps it: the schedule says so, and nothing is left to try again.
        val other = house.phone("another-phone")
        other.signInAs(Cast.sara)
        other.schedule.remind(live, true)
        beats.emit(Unit)
        runCurrent()
        assertTrue(page.known.coming.first { it.id == live }.reminded, "the reminder is as it was asked")
        assertNull(page.state.value.said)
    }

    @Test
    fun a_phone_whose_connection_drops_fails_as_offline() = runAppTest {
        val page = page()
        phone.dropConnection()
        runCurrent()
        page.onIntent(ScheduleIntent.Remind(house.scriptedLive, on = true, mayNotify = true))
        runCurrent()
        assertEquals(ScheduleSaid.NotKept(Problem.of(Cause.Offline)), page.state.value.said)
        phone.comeBack()
        runCurrent()
        page.onIntent(ScheduleIntent.RetryRemind)
        runCurrent()
        assertTrue(page.known.coming.first().reminded)
    }

    // ---- The ways out

    @Test
    fun all_and_back_ask_for_their_pages() = runAppTest {
        val page = page()
        page.effects.test {
            page.onIntent(ScheduleIntent.OpenAll)
            assertEquals(ScheduleEffect.OpenAll, awaitItem())
            page.onIntent(ScheduleIntent.Back)
            assertEquals(ScheduleEffect.Back, awaitItem())
        }
    }

    // ---- What is counted

    @Test
    fun a_dead_end_is_counted_once_in_a_visit_by_its_kind_under_the_pages_own_name() = runAppTest {
        val page = page()
        house.failWith(Cause.Offline)
        runCurrent()
        house.failWith(Cause.Service)
        runCurrent()
        house.failWith(Cause.Unexpected)
        runCurrent()
        house.failWith(null)
        runCurrent()
        house.failWith(Cause.Offline)
        runCurrent()
        assertEquals(
            listOf("screen_state{screen_name=dhikr, state=offline}", "screen_state{screen_name=dhikr, state=error}"),
            sent.events,
        )
    }

    @Test
    fun an_empty_schedule_is_a_dead_end_of_the_page_of_every_live_and_not_of_dhikr() = runAppTest {
        val nothing = known()
        val onDhikr = page(WrittenSchedule(nothing))
        assertEquals(emptyList(), onDhikr.known.onAir)
        assertEquals(emptyList(), onDhikr.known.coming)
        assertEquals(emptyList(), sent.events, "ذِكر has its radio: an empty schedule is no dead end there")

        page(WrittenSchedule(nothing), screen = ScreenName.LiveSchedule)
        assertEquals(listOf("screen_state{screen_name=live_schedule, state=empty}"), sent.events)
    }

    // ---- Who looks, and what a reminder is for them

    @Test
    fun a_visitor_is_refused_a_reminder_and_the_page_says_whether_a_way_in_is_offered() = runAppTest {
        val page = page(visitor = true)
        assertEquals(Viewer(signedIn = false, wayIn = true), page.state.value.viewer)
        assertEquals(Told.NotTold, page.state.value.told)
        assertTrue(page.known.coming.none { it.mine || it.reminded })
        // A press that reaches the service all the same is refused by the rules, and nothing is counted.
        page.onIntent(ScheduleIntent.Remind(house.scriptedLive, on = true, mayNotify = true))
        runCurrent()
        assertEquals(ScheduleSaid.NeedsAccount, page.state.value.said)
        assertEquals(emptyList(), sent.events)
        // «دخول» opens the way in; «بث جديد» is nobody's who may not recite.
        page.effects.test {
            page.onIntent(ScheduleIntent.SignIn)
            assertEquals(ScheduleEffect.OpenSignIn, awaitItem())
            page.onIntent(ScheduleIntent.NewLive)
            expectNoEvents()
        }
        // They sign in: the same page is now a member's, and a reminder is kept.
        phone.signInAs(Cast.sara)
        runCurrent()
        assertEquals(Viewer(signedIn = true), page.state.value.viewer)
        assertEquals(Told.Arrives, page.state.value.told)
        page.onIntent(ScheduleIntent.Remind(house.scriptedLive, on = true, mayNotify = true))
        runCurrent()
        assertTrue(page.known.coming.first().reminded)
    }

    @Test
    fun a_build_that_offers_no_way_in_says_so_of_its_visitor() = runAppTest {
        val closed = house.phone("no-way-in", offered = emptySet())
        val air = OnAir(this)
        val page = ScheduleViewModel(
            closed.schedule,
            closed.session,
            closed.notices,
            beside(NoVoice, closed, air),
            air.radio,
            HouseClock(house),
            Analytics(sent, AnalyticsConsent.Unknown),
            ScreenName.Dhikr,
            beats,
        )
        runCurrent()
        assertEquals(Viewer(), page.state.value.viewer)
    }

    @Test
    fun whether_a_reminder_reaches_this_phone_follows_the_accounts_notices() = runAppTest {
        val page = page()
        assertEquals(Told.Arrives, page.state.value.told)
        phone.notices.want(false)
        runCurrent()
        assertEquals(Told.TurnedOff, page.state.value.told)
        page.effects.test {
            page.onIntent(ScheduleIntent.OpenNews)
            assertEquals(ScheduleEffect.OpenNews, awaitItem())
        }
        phone.notices.want(true)
        runCurrent()
        assertEquals(Told.Arrives, page.state.value.told)
    }

    @Test
    fun whoever_may_recite_has_the_line_and_the_lives_they_set_are_marked_theirs() = runAppTest {
        phone.signInAs(Cast.reciter)
        val page = page()
        assertEquals(Viewer(signedIn = true, recites = true), page.state.value.viewer)
        // The scripted live is his; the other two are another reciter's and an owner's.
        assertEquals(listOf(true, false, false), page.known.coming.map { it.mine })
        page.effects.test {
            page.onIntent(ScheduleIntent.NewLive)
            assertEquals(ScheduleEffect.OpenPlan(null), awaitItem())
            page.onIntent(ScheduleIntent.OpenMine(house.scriptedLive))
            assertEquals(ScheduleEffect.OpenPlan(house.scriptedLive), awaitItem())
        }
        // An owner recites with no other role, and Friday's live is hers.
        phone.session.signOut()
        phone.signInAs(Cast.owner)
        runCurrent()
        assertEquals(Viewer(signedIn = true, recites = true, owner = true), page.state.value.viewer)
        assertEquals(listOf(false, false, true), page.known.coming.map { it.mine })
        // A member has neither.
        phone.session.signOut()
        phone.signInAs(Cast.sara)
        runCurrent()
        assertEquals(Viewer(signedIn = true), page.state.value.viewer)
        assertTrue(page.known.coming.none { it.mine })
    }

    @Test
    fun his_own_live_leads_to_his_page_only_where_a_live_is_heard() = runAppTest {
        phone.signInAs(Cast.reciter)
        val page = page(heard = true)
        house.script.stepTo(LiveScript.BEGINS)
        runCurrent()
        assertTrue(page.known.onAir.single().mine, "the live on air is his")
        page.effects.test {
            page.onIntent(ScheduleIntent.Recite(house.scriptedLive))
            assertEquals(ScheduleEffect.OpenRecite(house.scriptedLive), awaitItem())
        }
        val silent = page()
        silent.effects.test {
            silent.onIntent(ScheduleIntent.Recite(house.scriptedLive))
            expectNoEvents()
        }
        // To anyone else it is a live like any other.
        phone.session.signOut()
        phone.signInAs(Cast.sara)
        runCurrent()
        assertFalse(page.known.onAir.single().mine)
    }

    // ---- «استمع» (W2d; docs/specs/live-heard-beside.md)

    /** A member's page in a build that has a sound for a live, with the scripted live on the air. */
    private suspend fun TestScope.listening(
        air: OnAir = OnAir(this),
        beside: LiveBeside = beside(voice, phone, air),
    ): ScheduleViewModel {
        val page = page(air = air, beside = beside)
        house.script.stepTo(LiveScript.BEGINS)
        runCurrent()
        // An answer of the service takes a moment, so that what is said meanwhile is there to be read.
        house.slow = ANSWERS_AFTER.milliseconds
        return page
    }

    private fun TestScope.press(page: ScheduleViewModel, on: ScheduleIntent) {
        page.onIntent(on)
        pass(2 * ANSWERS_AFTER)
    }

    private val ScheduleViewModel.heard: LiveHeard get() = state.value.heard

    @Test
    fun listen_hears_a_live_where_the_person_is_in_place_of_the_radio_and_stop_leaves_it() = runAppTest {
        val air = OnAir(this)
        val page = listening(air)
        val live = page.known.onAir.single()
        assertTrue(page.state.value.canBeHeard)
        assertEquals(LiveHeard.None, page.heard)
        air.radio.play(RadioFrom.Dhikr)
        pass(ANSWERS_AFTER)
        assertIs<RadioState.Playing>(air.radio.state.value)

        page.onIntent(ScheduleIntent.Listen(live.id))
        runCurrent()
        assertEquals(LiveHeard.On(live.id, live.title, HeardNow.Joining), page.heard, "said at the press")
        pass(2 * ANSWERS_AFTER)
        assertEquals(LiveHeard.On(live.id, live.title, HeardNow.Reciting(null)), page.heard)
        assertEquals(RadioState.Off, air.radio.state.value)

        press(page, ScheduleIntent.StopListening)
        assertEquals(LiveHeard.None, page.heard)
        assertEquals(VoiceState.Left, voice.state.value)
        assertEquals(RadioState.Off, air.radio.state.value, "what it stopped does not come back by itself")
    }

    @Test
    fun a_live_that_another_page_asked_for_is_on_this_ones_card_and_asks_nothing_of_the_person() = runAppTest {
        val air = OnAir(this)
        val beside = beside(voice, phone, air)
        val page = listening(air, beside)
        beside.listen(house.scriptedLive)
        pass(2 * ANSWERS_AFTER)
        assertIs<LiveHeard.On>(page.heard)
        beside.stop()
        voice.joins = Answer.Refused(JoinRefusal.LocalNetworkNotAllowed)
        pass(ANSWERS_AFTER)
        beside.listen(house.scriptedLive)
        pass(2 * ANSWERS_AFTER)
        assertEquals(LiveHeard.Over(house.scriptedLive, WhyNotHeard.NeedsLocalNetwork), page.heard)
        assertFalse(page.state.value.askingNetwork, "the sheet is for a press on this page")
        // The card's own «اسمح» leads to the phone's question all the same, and its yes hears the live.
        page.effects.test {
            page.onIntent(ScheduleIntent.AllowNetwork(orSettings = true))
            assertEquals(ScheduleEffect.AskNetwork(orSettings = true), awaitItem())
        }
        voice.joins = Answer.Done(Unit)
        press(page, ScheduleIntent.NetworkAnswered(allowed = true))
        assertIs<LiveHeard.On>(page.heard)
    }

    @Test
    fun a_failure_says_its_cause_and_the_next_one_in_a_row_is_said_as_the_next() = runAppTest {
        val page = listening()
        val listen = ScheduleIntent.Listen(house.scriptedLive)
        val failed = LiveHeard.Over(house.scriptedLive, WhyNotHeard.Failed(Cause.Service))
        voice.joins = Answer.Failed(Cause.Service)
        press(page, listen)
        assertEquals(failed to false, page.heard to page.state.value.failedAgain)
        press(page, listen)
        assertEquals(failed to true, page.heard to page.state.value.failedAgain)

        voice.joins = Answer.Done(Unit)
        press(page, listen)
        assertIs<LiveHeard.On>(page.heard)
        assertFalse(page.state.value.failedAgain)
        press(page, ScheduleIntent.StopListening)
        voice.joins = Answer.Failed(Cause.Service)
        press(page, listen)
        assertEquals(failed to false, page.heard to page.state.value.failedAgain, "it was heard in between")
    }

    @Test
    fun where_the_phone_keeps_its_network_from_the_app_a_sheet_asks_first_and_the_phones_yes_hears_the_live() =
        runAppTest {
            val page = listening()
            voice.joins = Answer.Refused(JoinRefusal.LocalNetworkNotAllowed)
            press(page, ScheduleIntent.Listen(house.scriptedLive))
            assertTrue(page.state.value.askingNetwork)
            page.effects.test {
                page.onIntent(ScheduleIntent.AllowNetwork(orSettings = false))
                assertEquals(ScheduleEffect.AskNetwork(orSettings = false), awaitItem())
                assertFalse(page.state.value.askingNetwork)

                // The phone's own no: nothing more is asked, and the card says what is missing.
                press(page, ScheduleIntent.NetworkAnswered(allowed = false))
                assertEquals(LiveHeard.Over(house.scriptedLive, WhyNotHeard.NeedsLocalNetwork), page.heard)
                assertFalse(page.state.value.askingNetwork)

                voice.joins = Answer.Done(Unit)
                press(page, ScheduleIntent.NetworkAnswered(allowed = true))
                assertIs<LiveHeard.On>(page.heard)
                expectNoEvents()
            }
        }

    @Test
    fun not_now_on_that_sheet_asks_nothing_of_the_phone() = runAppTest {
        val page = listening()
        voice.joins = Answer.Refused(JoinRefusal.LocalNetworkNotAllowed)
        press(page, ScheduleIntent.Listen(house.scriptedLive))
        page.effects.test {
            press(page, ScheduleIntent.NetworkLater)
            expectNoEvents()
        }
        assertFalse(page.state.value.askingNetwork)
        assertEquals(LiveHeard.Over(house.scriptedLive, WhyNotHeard.NeedsLocalNetwork), page.heard)
    }

    @Test
    fun the_lives_own_page_is_opened_from_its_card() = runAppTest {
        val page = listening()
        page.effects.test {
            page.onIntent(ScheduleIntent.Open(house.scriptedLive))
            assertEquals(ScheduleEffect.OpenLive(house.scriptedLive), awaitItem())
        }
    }

    @Test
    fun the_schedule_is_asked_again_with_each_minutes_beat_while_the_page_stands() = runAppTest {
        val written = WrittenSchedule(known(card("one")))
        page(written)
        assertEquals(0, written.refreshes)
        beats.tryEmit(Unit)
        runCurrent()
        beats.tryEmit(Unit)
        runCurrent()
        assertEquals(2, written.refreshes)
    }

    private companion object {
        /** How long the service takes to answer while a live is listened to, in milliseconds. */
        const val ANSWERS_AFTER = 100L
    }
}

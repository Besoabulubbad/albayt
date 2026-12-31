package app.albayt.feature.dhikr

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsConsent
import app.albayt.core.analytics.ScreenName
import app.albayt.core.audio.SurahNames
import app.albayt.core.live.Phase
import app.albayt.core.live.Portion
import app.albayt.core.realtime.NoVoice
import app.albayt.core.realtime.SessionState
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * The page of lives reads the schedule each time the schedule changes and each time the person does, and a reading
 * takes time: each surah it names is read from the phone. A reading begun earlier can end after one begun later.
 * Whatever order they end in, the page shows the newest: a reciter who opens the app with his live on air is never
 * left without the line that takes him back to it.
 *
 * Each test holds every reading at the name of the second live's surah, makes its change, and then lets the readings
 * end in every order there is.
 */
class ScheduleNewestReadingTest {

    private val house = StandInHouse()
    private val phone = house.phone("this-phone")

    @Test
    fun a_reading_begun_before_the_person_was_known_never_takes_the_place_of_one_begun_after() = runAppTest {
        phone.signInAs(Cast.reciter)
        val me = assertIs<SessionState.SignedIn>(phone.session.state.value).account.id
        val lives = known(
            card("mine", portion = Portion.Surah(2), phase = Phase.ReciterAway, by = me),
            card("another", portion = Portion.Surah(HELD), phase = Phase.Reciting),
        )
        val ends = inEveryOrder(
            before = {
                phone.session.signOut()
                WrittenSchedule(lives)
            },
            change = { phone.signInAs(Cast.reciter) },
        ) { page ->
            val known = assertIs<LivePart.Known>(page.state.value.part)
            assertEquals(listOf(true, false), known.onAir.map { it.mine }, "the live on air is his")
            assertTrue(page.state.value.viewer.recites)
        }
        assertTrue(ends > 1, "more than one order was tried: $ends")
    }

    @Test
    fun a_reading_of_the_schedule_as_it_was_never_takes_the_place_of_one_of_the_schedule_as_it_is() = runAppTest {
        phone.signInAs(Cast.reciter)
        val me = assertIs<SessionState.SignedIn>(phone.session.state.value).account.id
        val another = card("another", portion = Portion.Surah(HELD), phase = Phase.Reciting)
        val was = known(card("mine", portion = Portion.Surah(2), phase = Phase.AboutToBegin, by = me), another)
        val now = known(card("mine", portion = Portion.Surah(2), phase = Phase.ReciterAway, by = me), another)
        val ends = inEveryOrder(
            before = { WrittenSchedule(was) },
            change = { schedule -> schedule.state.value = now },
        ) { page ->
            val known = assertIs<LivePart.Known>(page.state.value.part)
            assertEquals(listOf("mine", "another"), known.onAir.map { it.id.value }, "his live is on air")
            assertEquals(emptyList(), known.coming)
        }
        assertTrue(ends > 1, "more than one order was tried: $ends")
    }

    /**
     * Makes a page over the schedule [before] gives, with every reading held at the second live's name; makes the
     * [change]; then lets the held readings go one at a time, in every order there is, each on a page of its own.
     * [check] is given each page once nothing is held any more. Answers how many orders there were.
     */
    private suspend fun TestScope.inEveryOrder(
        before: suspend () -> WrittenSchedule,
        change: suspend (WrittenSchedule) -> Unit,
        check: (ScheduleViewModel) -> Unit,
    ): Int {
        var ends = 0

        /** Lets the held readings go as [order] says, and answers how many are still held after it. */
        suspend fun run(order: List<Int>): Int {
            val held = mutableListOf<CompletableDeferred<Unit>>()
            val names = SurahNames { surah ->
                if (surah == HELD) CompletableDeferred<Unit>().also { held += it }.await()
                "سورة"
            }
            val schedule = before()
            val air = OnAir(this, names = names)
            val page = ScheduleViewModel(
                schedule,
                phone.session,
                phone.notices,
                beside(NoVoice, phone, air),
                air.radio,
                HouseClock(house),
                Analytics(RecordingSink(), AnalyticsConsent.Unknown),
                ScreenName.Dhikr,
                MutableSharedFlow(),
            )
            runCurrent()
            change(schedule)
            runCurrent()
            for (choice in order) {
                held.filterNot { it.isCompleted }[choice].complete(Unit)
                runCurrent()
            }
            val left = held.count { !it.isCompleted }
            if (left == 0) {
                check(page)
                ends++
            }
            return left
        }

        suspend fun explore(order: List<Int>) {
            repeat(run(order)) { choice -> explore(order + choice) }
        }
        explore(emptyList())
        return ends
    }

    private companion object {
        /** The surah whose name each reading waits for. */
        const val HELD = 3
    }
}

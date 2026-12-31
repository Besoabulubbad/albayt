package app.albayt.feature.dhikr

import app.albayt.core.domain.DailyCall
import app.albayt.core.domain.DailyKind
import app.albayt.core.domain.DailyPlace
import app.albayt.core.domain.DailyRules
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * «تلاوة اليوم» (ADR 0062) over the reading as the app wires it: what the pages show, what «ابدأ» and the filled
 * button do, when the leave to notify is asked for, and what each press on a recitation keeps.
 */
class DailyViewModelTest {

    private fun TestScope.page(kit: DailyKit): DailyViewModel = DailyViewModel(kit.reading).also { runCurrent() }

    private fun DailyViewModel.minutes(): List<Int> = state.value.day?.sittings.orEmpty().map { it.minute }

    @Test
    fun the_page_opens_on_the_first_hizb_with_the_three_recitations_at_the_suns_times() = runAppTest { dispatchers ->
        val page = page(DailyKit(dispatchers))
        val day = assertNotNull(page.state.value.day)
        assertFalse(page.state.value.loading)
        assertFalse(day.begun)
        assertEquals(listOf(1, 0, 1), listOf(day.hizb.number, day.read, day.page))
        assertEquals(listOf(DailyKind.Dawn, DailyKind.Morning, DailyKind.Evening), day.sittings.map { it.time.kind })
        assertEquals(listOf(6 * 60 + 10, 7 * 60 + 56, 17 * 60 + 50), page.minutes())
        assertTrue(day.sittings.all { it.bySun && it.time.call == DailyCall.Notice })
    }

    @Test
    fun a_mushaf_that_cannot_be_read_is_said_and_retry_reads_again() = runAppTest { dispatchers ->
        val page = page(DailyKit(dispatchers, readable = false))
        assertTrue(page.state.value.failed)
        assertNull(page.state.value.day)
        page.onIntent(DailyIntent.Retry)
        runCurrent()
        assertTrue(page.state.value.failed, "still unreadable: said again, not left loading")
        assertFalse(page.state.value.loading)
    }

    @Test
    fun begin_starts_the_reading_and_asks_for_the_leave_only_where_it_is_missing() = runAppTest { dispatchers ->
        val kit = DailyKit(dispatchers)
        val page = page(kit)
        page.effects.test {
            page.onIntent(DailyIntent.Begin(mayNotify = false))
            runCurrent()
            assertTrue(kit.store.kept.first().begun)
            assertEquals(true, page.state.value.day?.begun)
            assertTrue(page.state.value.asking, "three recitations call, and the phone does not let them yet")
            expectNoEvents()

            page.onIntent(DailyIntent.Leave.Allow)
            assertFalse(page.state.value.asking)
            assertEquals(DailyEffect.AskToNotify, awaitItem())
        }

        val allowed = page(DailyKit(dispatchers))
        allowed.onIntent(DailyIntent.Begin(mayNotify = true))
        runCurrent()
        assertFalse(allowed.state.value.asking)
    }

    @Test
    fun not_now_asks_nothing_of_the_phone_and_the_sheet_is_not_shown_twice_in_a_visit() = runAppTest { dispatchers ->
        val page = page(DailyKit(dispatchers))
        page.effects.test {
            page.onIntent(DailyIntent.Begin(mayNotify = false))
            runCurrent()
            page.onIntent(DailyIntent.Leave.NotNow)
            assertFalse(page.state.value.asking)

            page.onIntent(DailyIntent.OpenTime(DailyRules.DAWN))
            page.onIntent(DailyIntent.Time.Call(DailyCall.Alarm, mayNotify = false))
            runCurrent()
            assertFalse(page.state.value.asking)
            expectNoEvents()
        }
    }

    @Test
    fun a_reading_whose_recitations_do_not_call_begins_without_asking() = runAppTest { dispatchers ->
        val kit = DailyKit(dispatchers)
        val page = page(kit)
        DailyRules.standing.forEach { time -> kit.reading.change(time.id) { it.copy(call = DailyCall.None) } }
        runCurrent()
        page.onIntent(DailyIntent.Begin(mayNotify = false))
        runCurrent()
        assertFalse(page.state.value.asking)
        assertTrue(kit.store.kept.first().begun)
    }

    @Test
    fun the_button_opens_the_mushaf_at_the_place() = runAppTest { dispatchers ->
        val kit = DailyKit(dispatchers)
        val page = page(kit)
        page.effects.test {
            page.onIntent(DailyIntent.Read)
            assertEquals(DailyEffect.Read(page = 1), awaitItem())

            // The reader turned three pages; back on the page, the button goes on from the fourth.
            (1..4).forEach { kit.reading.shown(it) }
            page.onIntent(DailyIntent.Returned)
            runCurrent()
            assertEquals(listOf(3, 4), page.state.value.day?.let { listOf(it.read, it.page) })
            assertNull(page.state.value.finished)
            page.onIntent(DailyIntent.Read)
            assertEquals(DailyEffect.Read(page = 4), awaitItem())
        }
    }

    @Test
    fun a_hizb_finished_in_the_mushaf_is_said_once_on_the_way_back_until_the_person_reads_on() =
        runAppTest { dispatchers ->
            val kit = DailyKit(dispatchers)
            val card = page(kit)
            val page = page(kit)
            (1..11).forEach { kit.reading.shown(it) }

            // The card on ذِكر reads the day again as well, and takes nothing from the page.
            card.onIntent(DailyIntent.Shown)
            runCurrent()
            assertNull(card.state.value.finished)

            page.onIntent(DailyIntent.Returned)
            runCurrent()
            assertEquals(1, page.state.value.finished?.number)
            assertEquals(2, page.state.value.day?.hizb?.number)

            page.onIntent(DailyIntent.Returned)
            runCurrent()
            assertEquals(1, page.state.value.finished?.number, "it stands while the page does")

            page.effects.test {
                page.onIntent(DailyIntent.Read)
                assertEquals(DailyEffect.Read(page = 11), awaitItem())
            }
            assertNull(page.state.value.finished)
            page.onIntent(DailyIntent.Returned)
            runCurrent()
            assertNull(page.state.value.finished, "said once")
        }

    @Test
    fun what_comes_next_is_todays_next_recitation_and_after_the_last_tomorrows_first() = runAppTest { dispatchers ->
        val morning = page(DailyKit(dispatchers, now = dailyAt(4)))
        val next = assertNotNull(morning.state.value.upcoming)
        assertEquals(listOf<Any>(DailyKind.Dawn, false), listOf(next.sitting.time.kind, next.tomorrow))

        val night = page(DailyKit(dispatchers, now = dailyAt(20)))
        val tomorrow = assertNotNull(night.state.value.upcoming)
        assertEquals(listOf<Any>(DailyKind.Dawn, true), listOf(tomorrow.sitting.time.kind, tomorrow.tomorrow))
        assertEquals(6 * 60 + 10, tomorrow.sitting.minute)

        val off = DailyKit(dispatchers)
        DailyRules.standing.forEach { time -> off.reading.change(time.id) { it.copy(on = false) } }
        assertNull(page(off).state.value.upcoming, "with every recitation off nothing comes next")
    }

    @Test
    fun a_time_chosen_on_the_clock_is_the_persons_own_and_the_sun_takes_it_back() = runAppTest { dispatchers ->
        val page = page(DailyKit(dispatchers))
        page.onIntent(DailyIntent.OpenTime(DailyRules.DAWN))
        assertEquals(6 * 60 + 10, page.state.value.sitting?.minute)

        page.effects.test {
            page.onIntent(DailyIntent.Time.Choose)
            assertEquals(DailyEffect.PickTime(6 * 60 + 10), awaitItem(), "the clock opens at the time it has")
        }
        assertEquals(true, page.state.value.sitting?.bySun, "nothing is changed until a time is chosen")

        page.onIntent(DailyIntent.Time.At(5 * 60 + 30))
        runCurrent()
        assertEquals(5 * 60 + 30, page.state.value.sitting?.minute)
        assertEquals(false, page.state.value.sitting?.bySun)

        page.onIntent(DailyIntent.Time.BySun)
        runCurrent()
        assertEquals(6 * 60 + 10, page.state.value.sitting?.minute)
        assertEquals(true, page.state.value.sitting?.bySun)
    }

    @Test
    fun the_hour_and_the_minute_step_a_time_where_the_phone_has_no_clock() = runAppTest { dispatchers ->
        val page = page(DailyKit(dispatchers))
        page.onIntent(DailyIntent.OpenTime(DailyRules.DAWN))
        page.onIntent(DailyIntent.Time.Hour(-1))
        runCurrent()
        assertEquals(5 * 60 + 10, page.state.value.sitting?.minute)
        page.onIntent(DailyIntent.Time.Minute(1))
        runCurrent()
        assertEquals(5 * 60 + 15, page.state.value.sitting?.minute)
    }

    @Test
    fun the_minute_steps_on_the_fives_inside_its_hour() {
        assertEquals(5 * 60 + 15, DailyViewModel.minute(5 * 60 + 12, 1))
        assertEquals(5 * 60 + 10, DailyViewModel.minute(5 * 60 + 12, -1))
        assertEquals(5 * 60 + 20, DailyViewModel.minute(5 * 60 + 15, 1))
        assertEquals(5 * 60 + 55, DailyViewModel.minute(5 * 60 + 55, 1), "it stops at the hour's end")
        assertEquals(5 * 60, DailyViewModel.minute(5 * 60, -1))
        assertEquals(23 * 60 + 30, DailyViewModel.hour(23 * 60 + 30, 1), "and the hour at the day's")
        assertEquals(30, DailyViewModel.hour(60 + 30, -1))
    }

    @Test
    fun the_switch_the_call_and_the_snooze_are_kept_at_once() = runAppTest { dispatchers ->
        val kit = DailyKit(dispatchers)
        val page = page(kit)
        page.onIntent(DailyIntent.OpenTime(DailyRules.EVENING))
        page.onIntent(DailyIntent.Time.Call(DailyCall.Alarm, mayNotify = true))
        page.onIntent(DailyIntent.Switch(DailyRules.EVENING, on = false))
        page.onIntent(DailyIntent.Snooze(on = false))
        runCurrent()
        val kept = kit.store.kept.first()
        val evening = kept.times.first { it.id == DailyRules.EVENING }
        assertEquals(DailyCall.Alarm, evening.call)
        assertFalse(evening.on)
        assertFalse(kept.snooze)
        assertEquals(false, page.state.value.day?.snooze)
        page.onIntent(DailyIntent.CloseSheet)
        assertNull(page.state.value.sitting)

        page.onIntent(DailyIntent.Snooze(on = true))
        runCurrent()
        assertTrue(kit.store.kept.first().snooze)
    }

    @Test
    fun the_chip_of_the_first_opening_goes_round_the_ways_of_calling() = runAppTest { dispatchers ->
        val kit = DailyKit(dispatchers)
        val page = page(kit)
        suspend fun dawn() = kit.store.kept.first().times.first { it.id == DailyRules.DAWN }.call
        val seen = mutableListOf<DailyCall>()
        repeat(3) {
            page.onIntent(DailyIntent.NextCall(DailyRules.DAWN, alarms = true, mayNotify = false))
            runCurrent()
            seen += dawn()
        }
        assertEquals(listOf(DailyCall.Alarm, DailyCall.None, DailyCall.Notice), seen)
        assertFalse(page.state.value.asking, "before the beginning nothing calls: «ابدأ» is where the leave is asked")

        // A phone with no alarm of the app's goes between the other two.
        page.onIntent(DailyIntent.NextCall(DailyRules.DAWN, alarms = false, mayNotify = true))
        runCurrent()
        assertEquals(DailyCall.None, dawn())
    }

    @Test
    fun a_recitation_is_added_with_its_sheet_and_the_clock_open_and_deleted_from_it() = runAppTest { dispatchers ->
        val kit = DailyKit(dispatchers)
        val page = page(kit)
        page.effects.test {
            page.onIntent(DailyIntent.Add)
            runCurrent()
            assertEquals(DailyEffect.PickTime(DailyRules.OFFERED), awaitItem())
        }
        val added = assertNotNull(page.state.value.sitting)
        assertEquals(DailyKind.Own, added.time.kind)
        assertEquals(DailyRules.OFFERED, added.minute)
        assertEquals(4, page.state.value.day?.sittings?.size)

        // A time of one's own has no sun to go back to.
        page.onIntent(DailyIntent.Time.BySun)
        runCurrent()
        assertEquals(DailyRules.OFFERED, page.state.value.sitting?.minute)

        page.onIntent(DailyIntent.Time.Delete)
        runCurrent()
        assertNull(page.state.value.sitting)
        assertEquals(3, page.state.value.day?.sittings?.size)
    }

    @Test
    fun the_three_cannot_be_deleted() = runAppTest { dispatchers ->
        val kit = DailyKit(dispatchers)
        val page = page(kit)
        page.onIntent(DailyIntent.OpenTime(DailyRules.MORNING))
        page.onIntent(DailyIntent.Time.Delete)
        runCurrent()
        assertEquals(3, kit.store.kept.first().times.size)
    }

    @Test
    fun another_hizb_is_chosen_among_the_sixty_asked_about_once_and_taken_in_hand() = runAppTest { dispatchers ->
        val kit = DailyKit(dispatchers)
        kit.store.update { it.copy(place = DailyPlace(hizb = 1, page = 4)) }
        val page = page(kit)
        assertNull(page.state.value.hizbs, "only their own page reads the sixty")
        page.onIntent(DailyIntent.Hizb.Shown)
        runCurrent()
        assertEquals((1..DailyRules.HIZBS).toList(), page.state.value.hizbs?.map { it.number })

        page.onIntent(DailyIntent.Hizb.Ask(7))
        runCurrent()
        val seventh = assertNotNull(page.state.value.startFrom)
        assertEquals(listOf<Any>(7, 61, "آل عمران"), listOf(seventh.number, seventh.firstPage, seventh.surahName))
        assertEquals(DailyPlace(hizb = 1, page = 4), kit.store.kept.first().place, "asking moves nothing")

        page.effects.test {
            page.onIntent(DailyIntent.CloseSheet)
            runCurrent()
            assertNull(page.state.value.startFrom)
            page.onIntent(DailyIntent.Hizb.Start)
            runCurrent()
            assertEquals(DailyPlace(hizb = 1, page = 4), kit.store.kept.first().place, "nothing asked, nothing moved")
            expectNoEvents()

            page.onIntent(DailyIntent.Hizb.Ask(7))
            page.onIntent(DailyIntent.Hizb.Start)
            assertEquals(DailyEffect.Back, awaitItem(), "the page closes once the place has moved")
        }
        assertNull(page.state.value.startFrom)
        assertEquals(DailyPlace(7), kit.store.kept.first().place)
        assertEquals(7, page.state.value.day?.hizb?.number)

        page.effects.test {
            page.onIntent(DailyIntent.Hizb.Ask(7))
            assertEquals(DailyEffect.Back, awaitItem(), "the place is there already: nothing to ask")
        }
        assertNull(page.state.value.startFrom)
    }

    @Test
    fun another_hizb_taken_in_hand_on_its_own_page_ends_the_finished_one_behind_it() = runAppTest { dispatchers ->
        val kit = DailyKit(dispatchers)
        kit.store.update { it.copy(begun = true, place = DailyPlace(hizb = 1, page = 10)) }
        val behind = page(kit)
        kit.reading.finish()
        behind.onIntent(DailyIntent.Returned)
        runCurrent()
        assertEquals(1, behind.state.value.finished?.number)

        val list = page(kit)
        list.onIntent(DailyIntent.Hizb.Shown)
        runCurrent()
        list.onIntent(DailyIntent.Hizb.Ask(7))
        list.onIntent(DailyIntent.Hizb.Start)
        runCurrent()
        behind.onIntent(DailyIntent.Returned)
        runCurrent()
        assertNull(behind.state.value.finished)
        assertEquals(7, behind.state.value.day?.hizb?.number)
    }

    @Test
    fun a_mushaf_that_cannot_be_read_has_no_hizbs_to_choose_and_says_so() = runAppTest { dispatchers ->
        val page = page(DailyKit(dispatchers, readable = false))
        page.onIntent(DailyIntent.Hizb.Shown)
        runCurrent()
        assertTrue(page.state.value.failed)
        page.onIntent(DailyIntent.Retry)
        runCurrent()
        assertTrue(page.state.value.failed)
        assertNull(page.state.value.hizbs)
    }

    @Test
    fun back_the_city_the_times_and_the_sound_ask_the_page_around_it() = runAppTest { dispatchers ->
        val page = page(DailyKit(dispatchers, city = false))
        assertEquals(false, page.state.value.day?.hasCity)
        assertNull(page.state.value.city)
        page.effects.test {
            page.onIntent(DailyIntent.OpenCity)
            assertEquals(DailyEffect.OpenCity, awaitItem())
            page.onIntent(DailyIntent.OpenTimes)
            assertEquals(DailyEffect.OpenTimes, awaitItem())
            page.onIntent(DailyIntent.OpenHizbs)
            assertEquals(DailyEffect.OpenHizbs, awaitItem())
            page.onIntent(DailyIntent.Sound)
            assertEquals(DailyEffect.ChooseSound, awaitItem())
            page.onIntent(DailyIntent.Back)
            assertEquals(DailyEffect.Back, awaitItem())
        }
        assertEquals("عمّان", page(DailyKit(dispatchers)).state.value.city?.name)
    }
}

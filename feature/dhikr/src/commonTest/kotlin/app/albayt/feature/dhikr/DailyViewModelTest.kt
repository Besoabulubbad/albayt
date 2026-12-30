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
 * «تلاوة اليوم» (ADR 0062) over the reading as the app wires it: what the page shows, what its one button does, and
 * what each press in a recitation's sheet keeps.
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
    fun the_first_press_on_the_button_is_the_beginning_and_opens_the_mushaf_at_the_place() = runAppTest { dispatchers ->
        val kit = DailyKit(dispatchers)
        val page = page(kit)
        page.effects.test {
            page.onIntent(DailyIntent.Read)
            assertEquals(DailyEffect.Read(page = 1, first = true), awaitItem())
            runCurrent()
            assertTrue(kit.store.kept.first().begun)

            // The reader turned three pages; back on the page, the button goes on from the fourth.
            (2..4).forEach { kit.reading.shown(it) }
            page.onIntent(DailyIntent.Shown)
            runCurrent()
            assertEquals(listOf(3, 4), page.state.value.day?.let { listOf(it.read, it.page) })
            page.onIntent(DailyIntent.Read)
            assertEquals(DailyEffect.Read(page = 4, first = false), awaitItem())
        }
    }

    @Test
    fun the_hour_and_the_minute_make_a_time_the_persons_own_and_the_sun_takes_it_back() = runAppTest { dispatchers ->
        val page = page(DailyKit(dispatchers))
        page.onIntent(DailyIntent.OpenTime(DailyRules.DAWN))
        assertEquals(6 * 60 + 10, page.state.value.sitting?.minute)

        page.onIntent(DailyIntent.Time.Hour(-1))
        runCurrent()
        assertEquals(5 * 60 + 10, page.state.value.sitting?.minute)
        assertEquals(false, page.state.value.sitting?.bySun)
        page.onIntent(DailyIntent.Time.Minute(1))
        runCurrent()
        assertEquals(5 * 60 + 15, page.state.value.sitting?.minute)

        page.onIntent(DailyIntent.Time.BySun)
        runCurrent()
        assertEquals(6 * 60 + 10, page.state.value.sitting?.minute)
        assertEquals(true, page.state.value.sitting?.bySun)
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
    fun the_switch_and_the_call_are_kept_at_once() = runAppTest { dispatchers ->
        val kit = DailyKit(dispatchers)
        val page = page(kit)
        page.onIntent(DailyIntent.OpenTime(DailyRules.EVENING))
        page.onIntent(DailyIntent.Time.Call(DailyCall.Alarm))
        page.onIntent(DailyIntent.Time.On(false))
        runCurrent()
        val evening = kit.store.kept.first().times.first { it.id == DailyRules.EVENING }
        assertEquals(DailyCall.Alarm, evening.call)
        assertFalse(evening.on)
        page.onIntent(DailyIntent.CloseSheet)
        assertNull(page.state.value.sitting)
    }

    @Test
    fun a_time_of_ones_own_is_added_with_its_sheet_open_and_deleted_from_it() = runAppTest { dispatchers ->
        val kit = DailyKit(dispatchers)
        val page = page(kit)
        page.onIntent(DailyIntent.Add)
        runCurrent()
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
    fun another_hizb_is_looked_at_by_steps_and_taken_in_hand() = runAppTest { dispatchers ->
        val kit = DailyKit(dispatchers)
        val page = page(kit)
        page.onIntent(DailyIntent.Hizb.Open)
        runCurrent()
        assertEquals(1, page.state.value.startFrom?.number)
        page.onIntent(DailyIntent.Hizb.Step(-1))
        runCurrent()
        assertEquals(1, page.state.value.startFrom?.number, "it stops at the first")
        repeat(6) {
            page.onIntent(DailyIntent.Hizb.Step(1))
            runCurrent()
        }
        val seventh = assertNotNull(page.state.value.startFrom)
        assertEquals(listOf<Any>(7, 61, "آل عمران"), listOf(seventh.number, seventh.firstPage, seventh.surahName))

        page.onIntent(DailyIntent.Hizb.Start)
        runCurrent()
        assertNull(page.state.value.startFrom)
        assertEquals(DailyPlace(7), kit.store.kept.first().place)
        assertEquals(7, page.state.value.day?.hizb?.number)
    }

    @Test
    fun back_and_the_citys_line_ask_the_page_around_it() = runAppTest { dispatchers ->
        val page = page(DailyKit(dispatchers, city = false))
        assertEquals(false, page.state.value.day?.hasCity)
        page.effects.test {
            page.onIntent(DailyIntent.OpenCity)
            assertEquals(DailyEffect.OpenCity, awaitItem())
            page.onIntent(DailyIntent.Back)
            assertEquals(DailyEffect.Back, awaitItem())
        }
    }
}

package app.albayt.app.shared

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import app.albayt.core.analytics.Entry
import app.albayt.core.analytics.RadioFrom
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.navigation.DailyReadingKey
import app.albayt.core.navigation.DhikrKey
import app.albayt.core.navigation.MushafSearchKey
import app.albayt.core.navigation.QuranHubKey
import app.albayt.core.navigation.RadioKey
import app.albayt.core.navigation.SearchDoor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** What is asked for from outside is answered once, by the window in front ([answeredIn]). */
@OptIn(ExperimentalCoroutinesApi::class)
class AskedFromOutsideTest {

    private class Window(state: Lifecycle.State) : LifecycleOwner {
        override val lifecycle = LifecycleRegistry.createUnsafe(this).apply { currentState = state }
    }

    @Before
    fun main() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun none() {
        AppEntry.reached()
        Dispatchers.resetMain()
    }

    @Test
    fun a_window_that_is_closing_leaves_the_ask_to_the_one_that_opens() = runTest(UnconfinedTestDispatcher()) {
        val closing = Window(Lifecycle.State.STARTED)
        val opening = Window(Lifecycle.State.CREATED)
        val answered = mutableListOf<String>()
        AppEntry.openShortcut(OutsidePlace.Daily)
        val ask = checkNotNull(AppEntry.ask.value)
        launch { ask.answeredIn(closing) { answered += "closing" } }
        launch { ask.answeredIn(opening) { answered += "opening" } }
        assertEquals(emptyList(), answered, "neither is in front yet")
        closing.lifecycle.currentState = Lifecycle.State.DESTROYED
        opening.lifecycle.currentState = Lifecycle.State.RESUMED
        assertEquals(listOf("opening"), answered)
        assertNull(AppEntry.ask.value)
    }

    @Test
    fun it_is_answered_once_though_two_windows_come_to_the_front() = runTest(UnconfinedTestDispatcher()) {
        val windows = List(2) { Window(Lifecycle.State.STARTED) }
        var answered = 0
        AppEntry.openShortcut(OutsidePlace.Index)
        val ask = checkNotNull(AppEntry.ask.value)
        windows.forEach { window -> launch { ask.answeredIn(window) { answered++ } } }
        windows.forEach { it.lifecycle.currentState = Lifecycle.State.RESUMED }
        assertEquals(1, answered)
    }

    @Test
    fun each_shortcut_opens_its_place_over_the_pages_it_is_reached_through_and_the_radio_s_begins_it() {
        fun asked(place: OutsidePlace) = AppEntry.openShortcut(place).let { checkNotNull(AppEntry.ask.value) }
        try {
            val search = asked(OutsidePlace.Search)
            assertEquals(listOf(QuranHubKey, MushafSearchKey(from = SearchDoor.Shortcut)), search.path)
            assertEquals("shortcut_open{shortcut=search}", search.count.toString())
            assertEquals(listOf<AppNavKey>(QuranHubKey), asked(OutsidePlace.Index).path)
            val radio = asked(OutsidePlace.Radio)
            assertEquals(listOf(DhikrKey, RadioKey), radio.path)
            assertEquals(RadioFrom.Shortcut, radio.plays)
            val daily = asked(OutsidePlace.Daily)
            assertEquals(listOf(DhikrKey, DailyReadingKey), daily.path)
            assertNull(daily.count, "the tracking plan has no code for it")
            OutsidePlace.entries.forEach { place ->
                assertEquals(Entry.Shortcut, asked(place).door)
                if (place != OutsidePlace.Radio) assertNull(asked(place).plays, "$place begins no sound")
            }
        } finally {
            AppEntry.reached()
        }
    }
}

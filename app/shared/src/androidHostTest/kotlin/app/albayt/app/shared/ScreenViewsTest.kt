package app.albayt.app.shared

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.Entry
import app.albayt.core.navigation.AccountKey
import app.albayt.core.navigation.DhikrKey
import app.albayt.core.navigation.HomeKey
import app.albayt.core.navigation.MoonKey
import app.albayt.core.navigation.MoonMonthKey
import app.albayt.core.navigation.MoonRemindersKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.MushafSearchKey
import app.albayt.core.navigation.QuranHubKey
import app.albayt.core.navigation.SearchDoor
import app.albayt.core.navigation.SettingsKey
import app.albayt.core.testing.RecordingSink
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Each screen is counted as it comes to the front, by its name and its door (tracking plan, rule 9, Q1 and Q2). */
class ScreenViewsTest {

    private val sent = RecordingSink()
    private val views = ScreenViews(Analytics(sent))

    @Test
    fun the_first_screen_is_reached_by_starting_the_app() {
        views.moved(listOf(HomeKey))
        assertEquals(listOf("screen_view{screen_name=main, from=launch}"), sent.events)
    }

    @Test
    fun a_screen_opened_from_another_names_it_and_the_way_back_is_its_own_door() {
        views.moved(listOf(HomeKey))
        views.moved(listOf(HomeKey, MoonKey))
        views.moved(listOf(HomeKey, MoonKey, MoonMonthKey))
        views.moved(listOf(HomeKey, MoonKey))
        views.moved(listOf(HomeKey))
        assertEquals(
            listOf(
                "screen_view{screen_name=main, from=launch}",
                "screen_view{screen_name=moon, from=main}",
                "screen_view{screen_name=moon_month, from=moon}",
                "screen_view{screen_name=moon, from=back}",
                "screen_view{screen_name=main, from=back}",
            ),
            sent.events,
        )
    }

    @Test
    fun a_screen_drawn_again_is_not_counted_again() {
        views.moved(listOf(HomeKey, AccountKey))
        views.moved(listOf(HomeKey, AccountKey)) // the phone turned, or the app came back to the front
        assertEquals(1, sent.events.size)
    }

    @Test
    fun a_screen_opened_by_a_notification_says_so_once() {
        views.moved(listOf(HomeKey))
        views.through(Entry.Notification) { listOf(HomeKey, MoonKey) }
        views.moved(listOf(HomeKey, MoonKey)) // the same history, seen again by the shell
        views.moved(listOf(HomeKey, MoonKey, MoonMonthKey))
        assertEquals("screen_view{screen_name=moon, from=notification}", sent.events[1])
        assertEquals("screen_view{screen_name=moon_month, from=moon}", sent.events[2])
        assertEquals(3, sent.events.size)
    }

    @Test
    fun a_notification_that_changes_nothing_does_not_mark_the_next_step() {
        views.moved(listOf(HomeKey, MoonKey))
        views.through(Entry.Notification) { listOf(HomeKey, MoonKey) } // already on the page it opens
        views.moved(listOf(HomeKey, MoonKey, MoonMonthKey))
        assertEquals("screen_view{screen_name=moon_month, from=moon}", sent.events.last())
        assertEquals(2, sent.events.size)
    }

    @Test
    fun the_reminders_sheet_is_the_moon_page_reached_from_the_settings() {
        views.moved(listOf(HomeKey, SettingsKey))
        views.moved(listOf(HomeKey, SettingsKey, MoonRemindersKey))
        assertEquals("screen_view{screen_name=moon, from=settings}", sent.events.last())
    }

    @Test
    fun what_a_screen_was_opened_with_is_never_counted() {
        views.moved(listOf(HomeKey, QuranHubKey))
        views.moved(listOf(HomeKey, QuranHubKey, MushafKey(page = 44)))
        views.moved(listOf(HomeKey, QuranHubKey, MushafKey(verseKey = "16:90")))
        views.moved(listOf(HomeKey, QuranHubKey, MushafSearchKey("صبر")))
        assertEquals(
            listOf(
                "screen_view{screen_name=index, from=launch}",
                "screen_view{screen_name=reader, from=index}",
                "screen_view{screen_name=reader, from=reader}",
                "screen_view{screen_name=search, from=reader}",
            ),
            sent.events,
        )
        assertTrue(sent.events.none { "44" in it || "16:90" in it || "صبر" in it })
    }

    @Test
    fun the_search_is_one_screen_whatever_its_key_holds() {
        // The words and the door a search was opened with are the key's own: the screen's name is read from the
        // key's kind alone, and the door is what the history says, not what the key says.
        views.moved(listOf(HomeKey, QuranHubKey))
        val first = MushafSearchKey(from = SearchDoor.Reader)
        views.moved(listOf(HomeKey, QuranHubKey, first))
        views.moved(listOf(HomeKey, QuranHubKey, first, MushafKey(page = 44)))
        views.moved(listOf(HomeKey, QuranHubKey, first, MushafKey(page = 44), MushafSearchKey("صبر", SearchDoor.Index)))
        assertEquals(
            listOf(
                "screen_view{screen_name=index, from=launch}",
                "screen_view{screen_name=search, from=index}",
                "screen_view{screen_name=reader, from=search}",
                "screen_view{screen_name=search, from=reader}",
            ),
            sent.events,
        )
    }

    @Test
    fun the_size_of_the_text_is_counted_as_one_of_three_codes() {
        assertEquals("normal", textScaleCode(1f).code)
        assertEquals("normal", textScaleCode(1.15f).code)
        assertEquals("large", textScaleCode(1.3f).code)
        assertEquals("large", textScaleCode(1.5f).code)
        assertEquals("largest", textScaleCode(1.75f).code)
        assertEquals("largest", textScaleCode(2f).code)
    }

    @Test
    fun the_page_of_dhikr_is_counted_under_the_plans_name_for_it() {
        assertEquals("dhikr", screenName(DhikrKey).code)
        // Nothing on a screen opens it yet; opened as a link opens a page, it is counted like any other.
        views.moved(listOf(HomeKey))
        views.through(Entry.Notification) { listOf(HomeKey, DhikrKey) }
        views.moved(listOf(HomeKey))
        assertEquals(
            listOf(
                "screen_view{screen_name=main, from=launch}",
                "screen_view{screen_name=dhikr, from=notification}",
                "screen_view{screen_name=main, from=back}",
            ),
            sent.events,
        )
    }

    @Test
    fun settings_and_the_account_have_their_own_names() {
        assertEquals("settings", screenName(SettingsKey).code)
        assertEquals("account", screenName(AccountKey).code)
    }
}

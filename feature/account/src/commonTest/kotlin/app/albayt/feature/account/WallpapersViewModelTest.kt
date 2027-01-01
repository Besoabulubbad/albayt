package app.albayt.feature.account

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.common.AppError
import app.albayt.core.common.Cause
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.designsystem.wallpaper.Wallpaper
import app.albayt.core.designsystem.wallpaper.WallpaperDesign
import app.albayt.core.designsystem.wallpaper.WallpaperGround
import app.albayt.core.domain.ChosenWallpaper
import app.albayt.core.navigation.WallpaperKey
import app.albayt.core.platform.WallpaperPlace
import app.albayt.core.testing.FakePhoneWallpaper
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** «الخلفيات» and a wallpaper of it (design v10 P1 to P3; docs/specs/screens/account.md) over a phone in memory. */
class WallpapersViewModelTest {

    private val phone = FakePhoneWallpaper()
    private val preferences = Prefs()
    private val chosen = ChosenWallpaper(preferences)
    private val widgets = Widgets(there = true)
    private val door = Wallpaper(WallpaperDesign.Door, WallpaperGround.Dark)

    private fun shelf(ground: String? = null) = WallpapersViewModel(ground, chosen, phone, widgets)

    private fun page(phone: FakePhoneWallpaper = this.phone, widgets: WidgetsOutside? = this.widgets) =
        WallpaperViewModel(door, chosen, phone, widgets)

    // ---- The shelf (P1)

    @Test
    fun the_shelf_opens_at_the_ground_it_is_given_and_shows_another_at_a_press() = runAppTest {
        assertEquals(WallpaperGround.Paper, shelf("Paper").state.value.ground)
        assertNull(shelf("Green").state.value.ground, "what is no ground is all of them")
        val shelf = shelf()
        shelf.onIntent(WallpapersIntent.Show(WallpaperGround.Lamp))
        assertEquals(WallpaperGround.Lamp, shelf.state.value.ground)
        shelf.effects.test {
            shelf.onIntent(WallpapersIntent.Open(door))
            assertEquals(WallpapersEffect.Open(WallpaperKey("Door-Dark", dark = true)), awaitItem())
            shelf.onIntent(WallpapersIntent.Back)
            assertEquals(WallpapersEffect.Back, awaitItem())
        }
    }

    @Test
    fun the_one_that_is_up_is_marked_until_the_phone_has_another() = runAppTest {
        page().onIntent(WallpaperIntent.Set)
        testScheduler.runCurrent()
        val marked = shelf()
        testScheduler.runCurrent()
        assertEquals(door, marked.state.value.current)

        phone.home++ // changed in the phone's own way
        val after = shelf()
        testScheduler.runCurrent()
        assertNull(after.state.value.current)
    }

    // ---- One wallpaper (P2, P3)

    @Test
    fun it_is_put_up_where_it_was_asked_and_the_widgets_take_its_colour() = runAppTest {
        val page = page()
        page.onIntent(WallpaperIntent.Begin)
        testScheduler.runCurrent()
        assertTrue(page.state.value.asking)
        assertEquals(WallpaperPlace.Home, page.state.value.place)
        assertEquals(true, page.state.value.matchOffered, "on as the question opens")
        assertTrue(phone.put.isEmpty(), "the phone's wallpaper waits for the question's own button")

        page.onIntent(WallpaperIntent.Choose(WallpaperPlace.Both))
        page.onIntent(WallpaperIntent.Set)
        testScheduler.runCurrent()
        val (picture, place) = phone.put.single()
        assertEquals(WallpaperPlace.Both, place)
        assertEquals(phone.screen(), picture.width to picture.height, "drawn at the phone's own size")
        assertEquals(listOf(door), widgets.matched)
        assertEquals(WallpaperSaid.Up(matched = true), page.state.value.said)
        assertEquals(false, page.state.value.asking)

        testScheduler.advanceTimeBy(7_000)
        assertNull(page.state.value.said, "the line goes by itself")
    }

    @Test
    fun the_widgets_stay_as_they_are_where_that_is_turned_off_or_the_lock_screen_is_meant() = runAppTest {
        val off = page()
        off.onIntent(WallpaperIntent.Begin)
        testScheduler.runCurrent()
        off.onIntent(WallpaperIntent.Match(on = false))
        off.onIntent(WallpaperIntent.Set)
        testScheduler.runCurrent()
        assertEquals(WallpaperSaid.Up(matched = false), off.state.value.said)

        val lock = page()
        lock.onIntent(WallpaperIntent.Begin)
        testScheduler.runCurrent()
        lock.onIntent(WallpaperIntent.Choose(WallpaperPlace.Lock))
        assertNull(lock.state.value.matchOffered, "the lock screen has no widget of ours")
        lock.onIntent(WallpaperIntent.Set)
        testScheduler.runCurrent()
        assertEquals(WallpaperSaid.Up(matched = false), lock.state.value.said)
        assertTrue(widgets.matched.isEmpty())
    }

    @Test
    fun with_no_widget_on_the_home_screen_nothing_is_offered_for_them() = runAppTest {
        val page = page(widgets = Widgets(there = false))
        page.onIntent(WallpaperIntent.Begin)
        testScheduler.runCurrent()
        assertNull(page.state.value.matchOffered)
        page.onIntent(WallpaperIntent.Set)
        testScheduler.runCurrent()
        assertEquals(WallpaperSaid.Up(matched = false), page.state.value.said)
    }

    @Test
    fun a_failure_is_said_and_tried_again_and_the_widgets_wait_for_it() = runAppTest {
        phone.fails = AppError.Unexpected()
        val page = page()
        page.onIntent(WallpaperIntent.Begin)
        testScheduler.runCurrent()
        page.onIntent(WallpaperIntent.Set)
        testScheduler.runCurrent()
        assertEquals(Cause.Unexpected, assertIs<WallpaperSaid.Failed>(page.state.value.said).problem.cause)
        assertTrue(widgets.matched.isEmpty())
        testScheduler.advanceTimeBy(60_000)
        assertIs<WallpaperSaid.Failed>(page.state.value.said, "it stays until it is tried again")

        phone.fails = null
        page.onIntent(WallpaperIntent.Retry)
        testScheduler.runCurrent()
        assertEquals(WallpaperSaid.Up(matched = true), page.state.value.said)
    }

    @Test
    fun a_phone_that_lets_no_app_change_it_saves_the_picture_at_once() = runAppTest {
        val phone = FakePhoneWallpaper(sets = false)
        val page = page(phone, widgets = null)
        page.onIntent(WallpaperIntent.Begin)
        testScheduler.runCurrent()
        assertEquals(false, page.state.value.asking, "it goes to one place: the person's pictures")
        assertNull(phone.put.single().second)
        assertEquals(WallpaperSaid.Saved, page.state.value.said)

        phone.fails = AppError.PermissionDenied
        page.onIntent(WallpaperIntent.Begin)
        testScheduler.runCurrent()
        assertEquals(Cause.Permission, assertIs<WallpaperSaid.Failed>(page.state.value.said).problem.cause)
    }

    @Test
    fun a_press_on_the_picture_leaves_it_alone_on_the_screen() = runAppTest {
        val page = page()
        page.onIntent(WallpaperIntent.PressPicture)
        assertTrue(page.state.value.bare)
        page.onIntent(WallpaperIntent.PressPicture)
        assertEquals(false, page.state.value.bare)
    }

    private class Widgets(private val there: Boolean) : WidgetsOutside {
        val matched = mutableListOf<Wallpaper>()
        override suspend fun anyToColour() = there
        override suspend fun match(wallpaper: Wallpaper): Boolean {
            if (there) matched += wallpaper
            return there
        }

        @Composable
        override fun On(wallpaper: Wallpaper, modifier: Modifier) = Unit
    }

    /** Preferences in memory. */
    private class Prefs : PreferencesRepository {
        private val values = MutableStateFlow<Map<String, String>>(emptyMap())
        override fun observe(key: String): Flow<String?> = values.map { it[key] }
        override suspend fun put(key: String, value: String) {
            values.value = values.value + (key to value)
        }
        override suspend fun remove(key: String) {
            values.value = values.value - key
        }
    }
}

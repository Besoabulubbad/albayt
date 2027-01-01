package app.albayt.app.shared.outside

import android.content.Intent
import app.albayt.app.shared.AppEntry
import app.albayt.app.shared.WidgetDoor
import app.albayt.core.analytics.Entry
import app.albayt.core.designsystem.wallpaper.WallpaperGround
import app.albayt.core.navigation.AccountKey
import app.albayt.core.navigation.DailyReadingKey
import app.albayt.core.navigation.DhikrKey
import app.albayt.core.navigation.IndexDoor
import app.albayt.core.navigation.MoonKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.MushafSearchKey
import app.albayt.core.navigation.QuranHubKey
import app.albayt.core.navigation.QuranHubTabKey
import app.albayt.core.navigation.RadioKey
import app.albayt.core.navigation.SearchDoor
import app.albayt.core.navigation.SettingsKey
import app.albayt.core.navigation.WallpapersKey
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Each door of a widget opens its own place (the plan, stage 6: "each widget and shortcut opens the right place"). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WidgetDoorsTest {

    private val doors = listOf(
        WidgetDoor.Search(),
        WidgetDoor.Search("الصبر والصلاة"),
        WidgetDoor.Index,
        WidgetDoor.Juz,
        WidgetDoor.Shelf,
        WidgetDoor.Surah(18),
        WidgetDoor.Daily(),
        WidgetDoor.Daily(25),
        WidgetDoor.Radio,
        WidgetDoor.Moon,
        WidgetDoor.Wallpapers(WallpaperGround.Paper),
        WidgetDoor.Wallpapers(null),
    )

    @After
    fun none() = AppEntry.reached()

    @Test
    fun the_window_is_told_the_door_that_was_pressed() =
        doors.forEach { assertEquals(it, WidgetDoorIntent.read(WidgetDoorIntent.write(Intent(), it))) }

    @Test
    fun what_is_no_door_opens_nothing() {
        assertNull(WidgetDoorIntent.read(Intent(Intent.ACTION_MAIN)))
        assertNull(WidgetDoorIntent.read(Intent("app.albayt.widget.door.OTHER")))
        assertNull(WidgetDoorIntent.read(Intent("app.albayt.widget.door.SURAH").putExtra("surah", 115)))
        val noPage = Intent("app.albayt.widget.door.DAILY").putExtra("page", 605)
        assertEquals(WidgetDoor.Daily(), WidgetDoorIntent.read(noPage), "the reading's own page")
    }

    @Test
    fun each_opens_its_place_and_says_nothing_of_what_was_searched_for_or_read() {
        val opened = doors.map { door ->
            AppEntry.openWidget(door)
            checkNotNull(AppEntry.ask.value)
        }
        assertEquals(setOf(Entry.Widget), opened.map { it.door }.toSet())
        assertEquals(
            listOf(
                listOf(QuranHubKey, MushafSearchKey(from = SearchDoor.Widget)),
                listOf(QuranHubKey, MushafSearchKey("الصبر والصلاة", SearchDoor.Widget)),
                listOf(QuranHubKey),
                listOf(QuranHubTabKey(IndexDoor.Juz)),
                listOf(QuranHubTabKey(IndexDoor.Shelf)),
                listOf(QuranHubKey, MushafKey(verseKey = "18:1")),
                listOf(DhikrKey, DailyReadingKey),
                listOf(DhikrKey, DailyReadingKey, MushafKey(page = 25, daily = true)),
                listOf(DhikrKey, RadioKey),
                listOf(MoonKey),
                listOf(AccountKey, SettingsKey, WallpapersKey("Paper")),
                listOf(AccountKey, SettingsKey, WallpapersKey()),
            ),
            opened.map { it.path },
        )
        assertEquals(
            listOf("search", "search", "index", "juz", "shelf", "surah").map { "widget_open{widget=quran, link=$it}" } +
                listOf(null, null, null, "widget_open{widget=moon, link=moon}", null, null),
            opened.map { it.count?.toString() },
        )
    }
}

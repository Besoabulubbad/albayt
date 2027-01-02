package app.albayt.core.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The app's one history: every key is saved and restored, and Back walks out the way you came in. */
class NavigationTest {

    private val samples: List<AppNavKey> = listOf(
        HomeKey, MoonKey, MoonMonthKey, MoonCrescentKey, MoonMomentsKey, MoonSunKey, MoonWhyKey, MoonNowKey,
        MoonRemindersKey, AccountKey, SettingsKey, SettingsAppearanceKey, SettingsTextFormKey, SettingsMoonKey,
        SettingsAccountNewsKey, WallpapersKey(), WallpapersKey("Paper"), WallpaperKey("Door-Dark", dark = true),
        ClipKey(2, 152), ClipKey(2, 152, 153),
        AboutKey, SourcesKey, WhatWeKeepKey, BlockedKey, SignInKey, PictureKey, RulesKey,
        HouseKey, HouseAccountsKey, HousePersonKey("48217730"), HouseRecordKey,
        HousePartsKey, HouseChosenKey("study"), HouseSubjectsKey, HouseAirKey,
        RecitingRequestKey, HouseRequestsKey, HouseRequestKey("sara"),
        QuranHubKey, QuranHubTabKey(IndexDoor.Juz), QuranHubTabKey(IndexDoor.Shelf),
        MushafKey(), MushafKey(page = 44), MushafKey(verseKey = "16:90"),
        MushafSearchKey(), MushafSearchKey("صبر"), MushafSearchKey(from = SearchDoor.Index),
        MushafSearchKey("صبر", SearchDoor.Reader), DownloadsKey,
        CollectionKey("0b1e6c9a-6f0e-4d0c-9d0b-6a1c2b3d4e5f"),
        NoteKey(surah = 67, fromAyah = 1, toAyah = 5),
        DhikrKey, RadioKey, RadioSettingsKey, LiveScheduleKey, LivePlanKey(), LivePlanKey("live-1"),
        LiveKey("live-1"), ReciteKey("live-1"),
        StudyAyahKey(surah = 2, ayah = 153), StudyWordKey("r:صبر"), StudyWalkKey("r:صبر", studyId = "c1"),
        StudyAyahKey(surah = 2, ayah = 43, alike = true), StudyBesideKey("form/صبر/", "after"), StudyAlikeKey,
        StudyCompareKey(), StudyCompareKey("صبر"),
        StudySearchStartKey, StudySearchKey(), StudySearchKey("صبر"), StudyFoundKey("صبر"),
    )

    @Test
    fun every_page_of_the_moon_is_known_as_one_so_the_shell_goes_dark_around_it() {
        val moon = samples.filter { it::class.simpleName.orEmpty().startsWith("Moon") }
        assertTrue(moon.size >= MOON_PAGES, "the moon's pages are among the samples")
        assertTrue(moon.all { it is MoonPageKey }, "a moon page that is not a MoonPageKey has light bars over it")
        assertFalse(samples.filterNot { it in moon }.any { it is MoonPageKey })
    }

    private val json = Json { serializersModule = appNavSerializersModule }
    private val serializer = PolymorphicSerializer(NavKey::class)

    @Test
    fun `every_key_round_trips_through_the_registered_serializers`() {
        samples.forEach { key ->
            val encoded = json.encodeToString(serializer, key)
            assertEquals(key, json.decodeFromString(serializer, encoded), encoded)
        }
    }

    @Test
    fun `a_search_saved_before_keys_named_their_door_is_still_read_and_names_none`() {
        val type = MushafSearchKey.serializer().descriptor.serialName
        val saved = """{"type":"$type","query":"صبر"}"""
        assertEquals(MushafSearchKey("صبر", from = null), json.decodeFromString(serializer, saved))
        assertEquals(MushafSearchKey(), json.decodeFromString(serializer, """{"type":"$type"}"""))
    }

    private val stack = NavBackStack<NavKey>(HomeKey)
    private val nav = StackNavigator(stack)
    private fun keys(): List<NavKey> = stack.toList()

    @Test
    fun `the_main_page_is_the_bottom_of_the_history`() {
        assertEquals(HomeKey, nav.top)
        assertFailsWith<IllegalArgumentException> { StackNavigator(NavBackStack<NavKey>(QuranHubKey)) }
    }

    @Test
    fun `back_walks_out_the_way_you_came_in_and_then_leaves_the_app`() {
        listOf(QuranHubKey, MushafKey(page = 2), MushafSearchKey(), MushafKey(verseKey = "2:255")).forEach(nav::goTo)
        assertEquals(MushafKey(verseKey = "2:255"), nav.top)
        assertTrue(nav.back())
        assertEquals(MushafSearchKey(), nav.top)
        assertTrue(nav.back())
        assertEquals(MushafKey(page = 2), nav.top)
        assertTrue(nav.back())
        assertEquals(QuranHubKey, nav.top)
        assertTrue(nav.back())
        assertEquals(HomeKey, nav.top)
        assertFalse(nav.back(), "at the main page, back is the platform's")
        assertEquals(listOf<NavKey>(HomeKey), keys())
    }

    @Test
    fun `opening_the_place_already_on_screen_opens_it_once`() {
        nav.goTo(QuranHubKey)
        nav.goTo(QuranHubKey)
        assertEquals(listOf<NavKey>(HomeKey, QuranHubKey), keys())
    }

    @Test
    fun `popTo_returns_to_a_key_or_to_the_main_page`() {
        listOf(QuranHubKey, MushafSearchKey(), MushafKey(page = 3)).forEach(nav::goTo)
        nav.popTo(QuranHubKey)
        assertEquals(listOf<NavKey>(HomeKey, QuranHubKey), keys())
        nav.popTo(DownloadsKey)
        assertEquals(listOf<NavKey>(HomeKey), keys())
    }

    @Test
    fun `returnTo_goes_back_to_a_place_in_the_history_and_opens_one_that_is_not`() {
        listOf(QuranHubKey, MushafSearchKey(), MushafKey(page = 3)).forEach(nav::goTo)
        nav.returnTo(QuranHubKey)
        assertEquals(listOf<NavKey>(HomeKey, QuranHubKey), keys())
        // A reader that a notification opened has no index under it: the index opens on top, and back returns.
        nav.resetTo(listOf(MushafKey(page = 3)))
        nav.returnTo(QuranHubKey)
        assertEquals(listOf<NavKey>(HomeKey, MushafKey(page = 3), QuranHubKey), keys())
    }

    @Test
    fun `goToReplacing_hands_a_place_over_to_the_next_and_never_drops_the_main_page`() {
        listOf(QuranHubKey, MushafSearchKey("صبر")).forEach(nav::goTo)
        nav.goToReplacing(MushafKey(verseKey = "2:153")) { it is MushafSearchKey }
        assertEquals(listOf<NavKey>(HomeKey, QuranHubKey, MushafKey(verseKey = "2:153")), keys())
        nav.goToReplacing(DownloadsKey) { true }
        assertEquals(listOf<NavKey>(HomeKey, DownloadsKey), keys())
    }

    @Test
    fun `resetTo_opens_a_link_over_the_main_page_so_back_walks_home`() {
        listOf(QuranHubKey, DownloadsKey).forEach(nav::goTo)
        nav.resetTo(listOf(QuranHubKey, MushafKey(page = 562)))
        assertEquals(listOf<NavKey>(HomeKey, QuranHubKey, MushafKey(page = 562)), keys())
        nav.resetTo(listOf(HomeKey))
        assertEquals(listOf<NavKey>(HomeKey), keys())
    }

    /** docs/specs/screens/shell.md, "The keyboard": the shell puts the keyboard away then. */
    @Test
    fun `whichever_way_another_place_comes_on_screen_the_shell_is_told_once_and_not_when_none_does`() {
        var left = 0
        val nav = StackNavigator(NavBackStack(HomeKey), onLeft = { left++ })
        fun told(times: Int, move: () -> Unit) {
            left = 0
            move()
            assertEquals(times, left, "${nav.top}")
        }
        told(times = 1) { nav.goTo(QuranHubKey) }
        told(times = 0) { nav.goTo(QuranHubKey) }
        told(times = 1) { nav.goTo(MushafSearchKey()) }
        told(times = 1) { nav.goToReplacing(MushafKey(page = 3)) { it is MushafSearchKey } }
        told(times = 1) { nav.returnTo(QuranHubKey) }
        told(times = 0) { nav.popTo(QuranHubKey) }
        told(times = 1) { nav.back() }
        told(times = 0) { nav.back() }
        told(times = 1) { nav.resetTo(listOf(QuranHubKey, MushafKey(page = 3))) }
    }

    private companion object {
        /**
         * Tonight, the month, the next crescent, the notable moments, with the sun, why it changes, where it is,
         * and tonight with its reminders open.
         */
        const val MOON_PAGES = 8
    }
}

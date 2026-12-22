package app.qurancommunity.core.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NavigationTest {

    private val samples: List<AppNavKey> = listOf(
        HomeKey, MoonKey, SettingsKey, CityPickerKey, WhatWeCollectKey, FeedbackKey, OnboardingKey, DownloadsKey,
        QuranHubKey, MushafKey(), MushafKey(page = 44), MushafKey(verseKey = "16:90"), MushafIndexKey,
        MushafSearchKey("صبر"), AyahStudyKey("2:219"), WordStudyKey("2:219:15"), SurahOverviewKey(2), HizbKey(),
        HizbKey(2), DoorsKey, DoorKey("infaq", "infaq-01"), DoorAllVersesKey("infaq"), HikmaPassageKey("isra"),
        DiyaaKey, StationKey(4), CollectionsKey, CollectionKey("c1"), LiveKey, VideoPlayerKey("v1"), CommunityKey,
        PostKey("p1", "r1"), ComposeKey(postType = "question", verseKey = "2:219"), VersePickerKey, ProfileKey("u1"),
        MyProfileKey, AdminKey, AdminReviewKey, AdminUserKey("u1"), AdminRolesKey, AdminLiveKey, AdminAnnounceKey,
        AdminFeedbackKey,
    )

    private val json = Json { serializersModule = appNavSerializersModule }
    private val serializer = PolymorphicSerializer(NavKey::class)

    @Test
    fun `every key round-trips through the registered serializers`() {
        samples.forEach { key ->
            val encoded = json.encodeToString(serializer, key)
            assertEquals(key, json.decodeFromString(serializer, encoded), encoded)
        }
    }

    private fun navigator(): TabNavigator = TabNavigator(
        stacks = Tab.entries.associateWith { NavBackStack<NavKey>(it.root) },
        current = mutableStateOf(Tab.Dhikr),
    )

    private fun TabNavigator.keys(tab: Tab = this.tab): List<NavKey> = stack(tab).toList()

    @Test
    fun `each tab keeps its own back stack`() {
        val nav = navigator()
        nav.goTo(MoonKey)
        nav.onTabTapped(Tab.Quran)
        nav.goTo(MushafKey(page = 2))
        nav.onTabTapped(Tab.Dhikr)
        assertEquals(listOf<NavKey>(HomeKey, MoonKey), nav.keys())
        assertEquals(listOf<NavKey>(QuranHubKey, MushafKey(page = 2)), nav.keys(Tab.Quran))
    }

    @Test
    fun `back pops the tab then returns to dhikr then leaves the app`() {
        val nav = navigator()
        nav.onTabTapped(Tab.Community)
        nav.goTo(PostKey("p1"))
        assertTrue(nav.back())
        assertEquals(Tab.Community, nav.tab)
        assertTrue(nav.back())
        assertEquals(Tab.Dhikr, nav.tab)
        assertFalse(nav.back())
    }

    @Test
    fun `tapping the current tab pops to its root and then asks to scroll to the top`() {
        val nav = navigator()
        nav.onTabTapped(Tab.Quran)
        listOf(MushafIndexKey, MushafKey(page = 3)).forEach(nav::goTo)
        nav.onTabTapped(Tab.Quran)
        assertEquals(listOf<NavKey>(QuranHubKey), nav.keys())
        assertEquals(0, nav.scrollToTop.intValue)
        nav.onTabTapped(Tab.Quran)
        assertEquals(1, nav.scrollToTop.intValue)
    }

    @Test
    fun `popTo returns to a key or to the tab's root`() {
        val nav = navigator()
        listOf(QuranHubKey, DoorsKey, DoorKey("infaq")).forEach(nav::goTo)
        nav.popTo(QuranHubKey)
        assertEquals(listOf<NavKey>(HomeKey, QuranHubKey), nav.keys())
        nav.popTo(SettingsKey)
        assertEquals(listOf<NavKey>(HomeKey), nav.keys())
    }

    @Test
    fun `goToReplacing hands a flow over to its result`() {
        val nav = navigator()
        nav.onTabTapped(Tab.Community)
        listOf(VersePickerKey, ComposeKey(postType = "verse")).forEach(nav::goTo)
        nav.goToReplacing(PostKey("p1")) { it is ComposeKey || it is VersePickerKey }
        assertEquals(listOf<NavKey>(CommunityKey, PostKey("p1")), nav.keys())
    }

    @Test
    fun `resetTo opens the deep link tab at its root and then the path`() {
        val nav = navigator()
        nav.goTo(MoonKey)
        nav.resetTo(listOf(CommunityKey, PostKey("p1", "r1")))
        assertEquals(Tab.Community, nav.tab)
        assertEquals(listOf<NavKey>(CommunityKey, PostKey("p1", "r1")), nav.keys())
        nav.resetTo(listOf(MushafKey(page = 562)))
        assertEquals(listOf<NavKey>(QuranHubKey, MushafKey(page = 562)), nav.keys(Tab.Quran))
        assertEquals(listOf<NavKey>(HomeKey, MoonKey), nav.keys(Tab.Dhikr), "other tabs keep their history")
    }

    @Test
    fun `every key belongs to one tab and only reading video picker and onboarding hide the bar`() {
        samples.forEach { tabOf(it) }
        assertEquals(
            setOf(
                MushafKey(),
                MushafKey(page = 44),
                MushafKey(verseKey = "16:90"),
                VideoPlayerKey("v1"),
                VersePickerKey,
                OnboardingKey,
            ),
            samples.filter { it.hidesTabBar }.toSet(),
        )
        Tab.entries.forEach { assertEquals(it, tabOf(it.root)) }
    }
}

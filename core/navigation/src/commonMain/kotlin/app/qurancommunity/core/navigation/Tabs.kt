package app.qurancommunity.core.navigation

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey

/**
 * The four tabs of design v8 (ADR 0018), in their order from the start side, each with the key at the bottom of its
 * own back stack.
 */
enum class Tab(val root: AppNavKey) {
    Dhikr(HomeKey),
    Community(CommunityKey),
    Quran(QuranHubKey),
    Settings(SettingsKey),
}

/**
 * The tab a deep link opens in (design v8 §7 deep links): the tab whose screens the key belongs to. Keys that can be
 * reached from several tabs (the reader, a verse) open in القرآن; anything else in الذكر.
 */
fun tabOf(key: AppNavKey): Tab = when (key) {
    CommunityKey, LiveKey, is VideoPlayerKey, is PostKey, is ComposeKey, VersePickerKey, is ProfileKey -> Tab.Community
    QuranHubKey, is MushafKey, MushafIndexKey, is MushafSearchKey, DownloadsKey, is AyahStudyKey,
    is WordStudyKey, is SurahOverviewKey, is HizbKey,
    -> Tab.Quran
    SettingsKey, CityPickerKey, WhatWeCollectKey, FeedbackKey, CollectionsKey, is CollectionKey, MyProfileKey,
    AdminKey, AdminReviewKey, is AdminUserKey, AdminRolesKey, AdminLiveKey, AdminAnnounceKey, AdminFeedbackKey,
    -> Tab.Settings
    else -> Tab.Dhikr
}

/**
 * Screens that hide the tab bar (design v8 §6 TabBar): full-screen reading, the video player, the verse picker and
 * onboarding.
 */
val AppNavKey.hidesTabBar: Boolean
    get() = this is MushafKey || this is VideoPlayerKey || this == VersePickerKey || this == OnboardingKey

/**
 * Bumped when the user taps the tab they are already on at its root: the screen scrolls to its top (design v8 §6
 * TabBar). Screens with a scrolling list read it and scroll when it changes.
 */
val LocalScrollToTop = compositionLocalOf { 0 }

/**
 * Four back stacks, one per [Tab], and the [current] tab (design v8 §7: each tab keeps its own back stack). Features
 * see it as a [Navigator]; `app:shared` creates the stacks with `rememberNavBackStack` and the current tab with
 * `rememberSaveable`, so all of it survives process death.
 */
class TabNavigator(
    private val stacks: Map<Tab, NavBackStack<NavKey>>,
    private val current: MutableState<Tab>,
) : Navigator {

    init {
        require(stacks.keys == Tab.entries.toSet()) { "One back stack per tab" }
    }

    /** The tab on screen. */
    val tab: Tab get() = current.value

    /** The back stack of [tab]. */
    fun stack(tab: Tab): NavBackStack<NavKey> = stacks.getValue(tab)

    /** The key on top of the current tab. */
    val top: AppNavKey get() = stack(tab).last() as AppNavKey

    /** Bumped on each scroll-to-top request; see [LocalScrollToTop]. */
    val scrollToTop = mutableIntStateOf(0)

    /**
     * A tap on a tab (design v8 §6 TabBar): another tab opens where it was left; the current tab pops to its root,
     * or, already there, scrolls to the top.
     */
    fun onTabTapped(tab: Tab) {
        when {
            tab != current.value -> current.value = tab
            stack(tab).size > 1 -> while (stack(tab).size > 1) stack(tab).removeAt(stack(tab).lastIndex)
            else -> scrollToTop.intValue++
        }
    }

    override fun goTo(key: AppNavKey) {
        stack(tab).add(key)
    }

    /** Pops the current tab; at a tab's root, back returns to الذكر; at الذكر's root it is the platform's. */
    override fun back(): Boolean {
        val stack = stack(tab)
        return when {
            stack.size > 1 -> {
                stack.removeAt(stack.lastIndex)
                true
            }
            tab != Tab.Dhikr -> {
                current.value = Tab.Dhikr
                true
            }
            else -> false
        }
    }

    override fun popTo(key: AppNavKey) {
        val stack = stack(tab)
        while (stack.size > 1 && stack.last() != key) stack.removeAt(stack.lastIndex)
    }

    override fun goToReplacing(key: AppNavKey, replaces: (AppNavKey) -> Boolean) {
        val stack = stack(tab)
        while (stack.size > 1 && (stack.last() as? AppNavKey)?.let(replaces) == true) stack.removeAt(stack.lastIndex)
        stack.add(key)
    }

    override fun openTab(tab: Tab) {
        current.value = tab
    }

    /** A deep link or notification: the tab of [path]'s first key, reset to its root, then [path]. */
    override fun resetTo(path: List<AppNavKey>) {
        val target = path.firstOrNull()?.let(::tabOf) ?: Tab.Dhikr
        val stack = stack(target)
        while (stack.size > 1) stack.removeAt(stack.lastIndex)
        path.filter { it != target.root }.forEach { stack.add(it) }
        current.value = target
    }
}

package app.albayt.app.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import app.albayt.app.shared.resources.Res
import app.albayt.app.shared.resources.shell_soon_action
import app.albayt.app.shared.resources.shell_soon_body
import app.albayt.app.shared.resources.shell_soon_title
import app.albayt.app.shared.resources.tab_community
import app.albayt.app.shared.resources.tab_dhikr
import app.albayt.app.shared.resources.tab_quran
import app.albayt.app.shared.resources.tab_settings
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.TabBar
import app.albayt.core.designsystem.component.TabItem
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.Downloads
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.navigation.LocalScrollToTop
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.Tab
import app.albayt.core.navigation.TabNavigator
import app.albayt.core.navigation.appSavedStateConfiguration
import app.albayt.core.navigation.hidesTabBar
import app.albayt.feature.home.homeEntries
import app.albayt.feature.mushaf.mushafEntries
import app.albayt.feature.quranhub.quranHubEntries
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * The app's shell (design v8, ADR 0018): four tabs, each with its own back stack that survives process death, and
 * the tab bar under them except in full-screen reading, the video player, the verse picker and onboarding.
 *
 * Each tab decorates its own entries, so a tab's screens keep their saved state and ViewModels while another tab is
 * on screen. Away from الذكر, the display also holds الذكر's top entry under the tab, so back at a tab's root returns
 * to الذكر where it was left (with the system's predictive-back preview).
 */
@Composable
internal fun AppScaffold(modifier: Modifier = Modifier) {
    val stacks = Tab.entries.associateWith { tab ->
        key(tab) { rememberNavBackStack(appSavedStateConfiguration, tab.root) }
    }
    val current = rememberSaveable(saver = TabSaver) { mutableStateOf(Tab.Dhikr) }
    val navigator = remember(stacks, current) { TabNavigator(stacks, current) }

    // A notification's tap opens its page.
    val entry by AppEntry.path.collectAsState()
    LaunchedEffect(entry) {
        entry?.let(navigator::resetTo)
        AppEntry.reached()
    }

    // The exact Mushaf page fonts start downloading on Wi-Fi from the first launch (ADR 0013), and the surahs asked for
    // go on (ADR 0034); the platform carries on in the background. (With onboarding this moves to its end.)
    val downloads = koinInject<Downloads>()
    LaunchedEffect(downloads) { downloads.begin() }
    // Once the first screen is drawn, القرآن is made ready behind it.
    val prepareQuran = koinInject<PrepareQuran>()
    LaunchedEffect(prepareQuran) {
        repeat(FRAMES_FIRST) { withFrameNanos { } }
        prepareQuran()
    }

    val entriesByTab = Tab.entries.associateWith { tab ->
        key(tab) {
            rememberDecoratedNavEntries(
                backStack = navigator.stack(tab),
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
                entryProvider = entryProvider(fallback = { comingSoon(it, navigator) }) { appEntries(navigator) },
            )
        }
    }
    val shown = entriesByTab.getValue(navigator.tab).let { tabEntries ->
        if (navigator.tab == Tab.Dhikr) tabEntries else listOf(entriesByTab.getValue(Tab.Dhikr).last()) + tabEntries
    }

    // With the keyboard up the tab bar steps aside and the content ends above the keyboard, so a search's results
    // scroll clear of it.
    val keyboard = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val aboveKeyboard = if (keyboard) Modifier.imePadding() else Modifier
    // The Mushaf page reaches the edges of the screen: behind the system bars the ground is the page's paper.
    val ground = if (navigator.top is MushafKey) AppTheme.page.paper else AppTheme.colors.bg
    Column(modifier.fillMaxSize().background(ground).then(aboveKeyboard)) {
        // The shell owns the insets (detekt InsetsOnlyInOwners): screens under the tab bar start below the status
        // bar; full-screen ones (reading, video, picker, onboarding) keep clear of every system bar.
        val bars = if (navigator.top.hidesTabBar) Modifier.safeDrawingPadding() else Modifier.statusBarsPadding()
        Box(Modifier.weight(1f).then(bars)) {
            CompositionLocalProvider(LocalScrollToTop provides navigator.scrollToTop.intValue) {
                NavDisplay(entries = shown, onBack = { navigator.back() })
            }
        }
        if (!navigator.top.hidesTabBar && !keyboard) {
            Box(Modifier.background(AppTheme.colors.bg).navigationBarsPadding()) {
                TabBar(
                    items = tabItems(),
                    selected = navigator.tab.ordinal,
                    onSelect = { navigator.onTabTapped(Tab.entries[it]) },
                )
            }
        }
    }
}

/** The tab bar's items, in [Tab] order (design v8 ICONS.md). */
@Composable
private fun tabItems(): List<TabItem> = listOf(
    TabItem(AppIcon.TabDhikr, stringResource(Res.string.tab_dhikr)),
    TabItem(AppIcon.TabCommunity, stringResource(Res.string.tab_community)),
    TabItem(AppIcon.TabQuran, stringResource(Res.string.tab_quran)),
    TabItem(AppIcon.TabSettings, stringResource(Res.string.tab_settings)),
)

/** The frames of the first screen and its fonts, before other work starts. */
private const val FRAMES_FIRST = 30

/** Saves the current tab by name, on every platform. */
private val TabSaver = Saver<MutableState<Tab>, String>(
    save = { it.value.name },
    restore = { mutableStateOf(Tab.valueOf(it)) },
)

/** Every feature's entries. Each feature PR adds its `<name>Entries(navigator)` here. */
private fun EntryProviderScope<NavKey>.appEntries(navigator: Navigator) {
    homeEntries(navigator)
    quranHubEntries(navigator)
    mushafEntries(navigator)
}

/** A destination whose screen is still being built (Phase 6): says so and offers the way back. */
private fun comingSoon(key: NavKey, navigator: Navigator): NavEntry<NavKey> = NavEntry(key) {
    Box(
        Modifier.fillMaxSize().safeDrawingPadding().padding(Space.screenGutter),
        contentAlignment = Alignment.Center,
    ) {
        EmptyState(
            title = stringResource(Res.string.shell_soon_title),
            body = stringResource(Res.string.shell_soon_body),
            action = stringResource(Res.string.shell_soon_action),
            onAction = { navigator.back() },
        )
    }
}

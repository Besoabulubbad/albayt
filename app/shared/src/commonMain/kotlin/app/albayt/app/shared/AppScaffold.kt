package app.albayt.app.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import app.albayt.app.shared.resources.shell_dock_ayah
import app.albayt.app.shared.resources.shell_dock_next
import app.albayt.app.shared.resources.shell_dock_pause
import app.albayt.app.shared.resources.shell_dock_play
import app.albayt.app.shared.resources.shell_dock_recitation
import app.albayt.app.shared.resources.shell_soon_action
import app.albayt.app.shared.resources.shell_soon_body
import app.albayt.app.shared.resources.shell_soon_title
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Dock
import app.albayt.core.designsystem.component.DockLabels
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.Downloads
import app.albayt.core.domain.Listening
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.navigation.HomeKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.StackNavigator
import app.albayt.core.navigation.appSavedStateConfiguration
import app.albayt.feature.home.homeEntries
import app.albayt.feature.mushaf.mushafEntries
import app.albayt.feature.quranhub.quranHubEntries
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * The app's shell (design v10, brief §4): one history that survives process death, with the main page at its bottom
 * and no tab bar; and one dock at the bottom of every screen for whichever sound is playing.
 */
@Composable
internal fun AppScaffold(modifier: Modifier = Modifier) {
    val stack = rememberNavBackStack(appSavedStateConfiguration, HomeKey)
    val navigator = remember(stack) { StackNavigator(stack) }

    // A notification's tap opens its page.
    val entry by AppEntry.path.collectAsState()
    LaunchedEffect(entry) {
        entry?.let(navigator::resetTo)
        AppEntry.reached()
    }

    // The exact Mushaf page fonts start downloading on Wi-Fi from the first launch (ADR 0013), and the surahs asked for
    // go on (ADR 0034); the platform carries on in the background. (With first launch this moves to its end.)
    val downloads = koinInject<Downloads>()
    LaunchedEffect(downloads) { downloads.begin() }
    // Once the first screen is drawn, القرآن is made ready behind it.
    val prepareQuran = koinInject<PrepareQuran>()
    LaunchedEffect(prepareQuran) {
        repeat(FRAMES_FIRST) { withFrameNanos { } }
        prepareQuran()
    }

    val entries = rememberDecoratedNavEntries(
        backStack = stack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider(fallback = { comingSoon(it, navigator) }) { appEntries(navigator) },
    )

    // The Mushaf page reaches the edges of the screen: behind the system bars the ground is the page's paper.
    val reading = navigator.top is MushafKey
    val ground = if (reading) AppTheme.page.paper else AppTheme.colors.bg
    // The shell owns the insets (detekt InsetsOnlyInOwners): every screen keeps clear of the system bars, and ends
    // above the keyboard, so a search's results scroll clear of it.
    Column(modifier.fillMaxSize().background(ground).safeDrawingPadding()) {
        Box(Modifier.weight(1f)) {
            NavDisplay(entries = entries, onBack = { navigator.back() })
        }
        // On the Mushaf page the reader's own player bar takes this slot, so the two never stack (the board's Q4b).
        if (!reading) RecitationDock(navigator)
    }
}

/**
 * The dock for the recitation (the board's Q4b): the ayah being recited, play or pause, and the next ayah. A tap on
 * the words opens the Mushaf there. It shows while a recitation is under way, playing or paused. The radio and the
 * live take the same slot with their own stages; only one sound plays at a time.
 */
@Composable
private fun RecitationDock(navigator: Navigator) {
    val listening = koinInject<Listening>()
    val playback by listening.state.collectAsState()
    val current = playback.current
    if (!playback.active || current == null) return
    val surah by produceState<String?>(null, current.surah) { value = listening.surahName(current.surah) }
    val name = surah ?: return
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    Dock(
        title = stringResource(Res.string.shell_dock_ayah, name, format.digits(current.ayah)),
        line = stringResource(Res.string.shell_dock_recitation),
        playing = playback.playing,
        labels = DockLabels(
            play = stringResource(Res.string.shell_dock_play),
            pause = stringResource(Res.string.shell_dock_pause),
            next = stringResource(Res.string.shell_dock_next),
        ),
        onPlayPause = listening::playPause,
        onNext = { listening.skip(forward = true) },
        onOpen = { navigator.goTo(MushafKey(verseKey = current.toString())) },
    )
}

/** The frames of the first screen and its fonts, before other work starts. */
private const val FRAMES_FIRST = 30

/** Every feature's entries. Each feature adds its `<name>Entries(navigator)` here. */
private fun EntryProviderScope<NavKey>.appEntries(navigator: Navigator) {
    homeEntries(navigator)
    quranHubEntries(navigator)
    mushafEntries(navigator)
}

/** A place whose screen is still being built: says so and offers the way back. */
private fun comingSoon(key: NavKey, navigator: Navigator): NavEntry<NavKey> = NavEntry(key) {
    Box(Modifier.fillMaxSize().padding(Space.screenGutter), contentAlignment = Alignment.Center) {
        EmptyState(
            title = stringResource(Res.string.shell_soon_title),
            body = stringResource(Res.string.shell_soon_body),
            action = stringResource(Res.string.shell_soon_action),
            onAction = { navigator.back() },
        )
    }
}

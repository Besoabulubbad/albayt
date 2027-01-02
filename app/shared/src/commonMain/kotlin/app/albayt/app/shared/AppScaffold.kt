package app.albayt.app.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import app.albayt.app.shared.resources.Res
import app.albayt.app.shared.resources.shell_dock_ayah
import app.albayt.app.shared.resources.shell_dock_close
import app.albayt.app.shared.resources.shell_dock_loading
import app.albayt.app.shared.resources.shell_dock_pause
import app.albayt.app.shared.resources.shell_dock_play
import app.albayt.app.shared.resources.shell_dock_recitation
import app.albayt.app.shared.resources.shell_soon_action
import app.albayt.app.shared.resources.shell_soon_body
import app.albayt.app.shared.resources.shell_soon_title
import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.Entry
import app.albayt.core.analytics.ProblemPart
import app.albayt.core.common.AppClock
import app.albayt.core.common.underNet
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Dock
import app.albayt.core.designsystem.component.DockLabels
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.KeyboardRoom
import app.albayt.core.designsystem.component.LocalRoomAbovePage
import app.albayt.core.designsystem.component.LocalRoomBelowPage
import app.albayt.core.designsystem.component.LocalStripAbovePage
import app.albayt.core.designsystem.component.PageColumn
import app.albayt.core.designsystem.component.rememberPageChange
import app.albayt.core.designsystem.tokens.DarkPalette
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.wallpaper.Wallpaper
import app.albayt.core.domain.Appearance
import app.albayt.core.domain.Downloads
import app.albayt.core.domain.Listening
import app.albayt.core.domain.ListeningSettings
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.domain.Radio
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.navigation.HomeKey
import app.albayt.core.navigation.MoonKey
import app.albayt.core.navigation.MoonPageKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.PageMeta
import app.albayt.core.navigation.RadioKey
import app.albayt.core.navigation.StackNavigator
import app.albayt.core.navigation.WallpaperKey
import app.albayt.core.navigation.appSavedStateConfiguration
import app.albayt.core.platform.Alarms
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.InstallStart
import app.albayt.core.platform.MotionSettings
import app.albayt.core.platform.ReminderOpened
import app.albayt.core.platform.UpdateState
import app.albayt.core.realtime.House
import app.albayt.core.ui.problem
import app.albayt.core.ui.said
import app.albayt.feature.account.UpdateActions
import app.albayt.feature.account.accountEntries
import app.albayt.feature.clip.clipEntries
import app.albayt.feature.dhikr.DailyCallKeeper
import app.albayt.feature.dhikr.DailyCallSync
import app.albayt.feature.dhikr.dhikrEntries
import app.albayt.feature.home.homeEntries
import app.albayt.feature.live.liveEntries
import app.albayt.feature.moon.MoonReminderKeeper
import app.albayt.feature.moon.moonEntries
import app.albayt.feature.mushaf.mushafEntries
import app.albayt.feature.quran.IndexShelf
import app.albayt.feature.quran.quranHubEntries
import app.albayt.feature.shelf.shelfEntries
import app.albayt.feature.shelf.shelfList
import app.albayt.feature.study.studyEntries
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * The app's shell (design v10, brief §4): one history that survives process death, with the main page at its bottom
 * and no tab bar; and one dock for whichever sound is playing, at the bottom of the pages where that sound has its
 * place ([SoundDock], [dockShowsOn], ADR 0051).
 */
@Composable
internal fun AppScaffold(modifier: Modifier = Modifier, appearance: Appearance = Appearance.System) {
    val stack = rememberNavBackStack(appSavedStateConfiguration, HomeKey)
    // A page that is left puts its keyboard away at once, and does not leave it to the next page to close: while the
    // two change, the page that was left is still there with its field.
    val focus = LocalFocusManager.current
    val navigator = remember(stack, focus) { StackNavigator(stack, onLeft = focus::clearFocus) }

    // Each screen is counted as it comes to the front, by its name and the door it was reached through.
    val views = countedScreens(stack, appearance)

    OpenFromNotifications(navigator, stack, views)

    // The exact Mushaf page fonts start downloading on Wi-Fi from the first launch (ADR 0013), and the surahs asked for
    // go on (ADR 0034); the platform carries on in the background. (With first launch this moves to its end.)
    val downloads = koinInject<Downloads>()
    // The shell's own work runs under the net (docs/specs/errors.md, version 1): it is work behind the pages, so
    // what it throws is written down and nothing is said; no page is taken for it.
    LaunchedEffect(downloads) { underNet { downloads.begin() } }
    // Once the first screen is drawn, القرآن is made ready behind it.
    val prepareQuran = koinInject<PrepareQuran>()
    LaunchedEffect(prepareQuran) {
        repeat(FRAMES_FIRST) { withFrameNanos { } }
        underNet(twiceIsSafe = true) { prepareQuran() }
    }

    // The app's own update (ADR 0041): asked for each time the app comes to the front, and never more often than
    // every few minutes.
    val updates = koinInject<AppUpdates>()
    val update by updates.state.collectAsState()
    val scope = rememberCoroutineScope()
    val clock = koinInject<AppClock>()
    var asked by remember { mutableStateOf<Instant?>(null) }
    // «ثبّت» waits for the sheet before Android's question (U3) the first time; back from that question, it goes on.
    var askLeave by remember { mutableStateOf(false) }
    var leaveAsked by remember { mutableStateOf(false) }
    val install = { if (updates.install() == InstallStart.NeedsPermission) askLeave = true }
    // «حدّث» fetches the update, and the first time also asks for leave to notify of its updates.
    val fetch = rememberUpdateFetch(updates)
    val download = fetch::press
    // «ثبّت» on the update's notification (U6) opens the app, which then installs as its own «ثبّت» does.
    val installAsked by updates.installAsked.collectAsState()
    LaunchedEffect(installAsked) {
        if (installAsked) {
            updates.installTaken()
            install()
        }
    }
    LifecycleResumeEffect(updates) {
        val now = clock.now()
        if (asked.let { it == null || now - it >= CHECK_GAP }) {
            asked = now
            scope.launch { underNet { updates.check() } }
        }
        if (leaveAsked) {
            leaveAsked = false
            updates.install()
        }
        onPauseOrDispose { }
    }
    val found = update as? UpdateState.Found
    // From «ثبّت» until Android's installer is done, the app says so where the button was.
    val handingOver by updates.installing.collectAsState()
    val after by updates.afterInstall.collectAsState()
    val installing = Installing(handingOver, after, still = koinInject<MotionSettings>().reduceMotion)
    // One line at a time under the head: the update, then a role given or taken (H1e), then that the
    // reminders asked for cannot be shown, then that counting is on (H1f).
    val role = roleLine()
    val reminders = remindersLine()
    val usage = usageLine(navigator)
    val line: @Composable () -> Unit = {
        if (found != null) {
            UpdateLine(
                found,
                installing,
                onDownload = download,
                onInstall = install,
            )
        } else {
            (role ?: reminders ?: usage)?.invoke()
        }
    }

    val entries = rememberDecoratedNavEntries(
        backStack = stack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
            // Each page is put in its column, and the top of the screen is kept clear around it, so that a page may
            // reach it. It ends above the keyboard while it holds a field, and only then ([KeyboardRoom]).
            remember {
                NavEntryDecorator { entry ->
                    InItsPlace(entry.metadata) { KeyboardRoom(Modifier.fillMaxSize()) { entry.Content() } }
                }
            },
        ),
        entryProvider = entryProvider(fallback = { comingSoon(it, navigator) }) {
            // The radio's page opened from the radio's dock in the reader is reached through the dock, as from
            // the dock on the main page: not from the page under it.
            val openRadio = {
                views.through(Entry.Dock) {
                    navigator.goTo(RadioKey)
                    stack.toList()
                }
            }
            appEntries(navigator, line, UpdateActions(download, install, fetch::ask), openRadio)
        },
    )

    // The Mushaf page reaches the edges of the screen: behind the system bars the ground is the page's paper.
    // A required update takes the whole app (U4): nothing else can be opened until it is installed.
    val required = found?.takeIf { it.required }
    val reading = navigator.top is MushafKey && required == null
    // The moon's pages are always dark (H4 to H10): the ground behind the system bars and the phone's own bars are
    // dark with them, whatever look the person chose. No dock shows under them (ADR 0051).
    val night = navigator.top is MoonPageKey && required == null
    // A wallpaper fills the screen, behind the phone's bars too: they stand on its ground, which is its own and not
    // the app's.
    val wallpaper = (navigator.top as? WallpaperKey)?.takeIf { required == null }
    ShellBars(night, reading, wallpaper?.dark, appearance)
    val ground = groundOf(wallpaper, reading, night)
    // The shell owns the insets (detekt InsetsOnlyInOwners): every screen keeps clear of the system bars. The sides and
    // the bottom are kept clear here; the top is kept clear around each page ([UnderTheStatusBar]), so that a page may
    // reach it. The keyboard is no part of this: it would squeeze every page on the screen, the one arrived at while
    // it closes too. A page that is written on ends above it by itself.
    val bars = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    Column(modifier.fillMaxSize().background(ground).windowInsetsPadding(bars.only(BelowTheTop))) {
        if (required != null) {
            val page = Modifier.weight(1f).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
            PageColumn(page) { RequiredUpdate(required, installing, updates::download, onInstall = install) }
        } else {
            Box(Modifier.weight(1f)) {
                // One page gives way to the next in the design's own time, the same on both phones (PageChange).
                val change = rememberPageChange(koinInject<MotionSettings>().reduceMotion)
                NavDisplay(
                    entries = entries,
                    onBack = { navigator.back() },
                    transitionSpec = { change.forward() },
                    popTransitionSpec = { change.back() },
                    predictivePopTransitionSpec = { change.backByHand() },
                )
                // What a net took and no screen answered is said here, over the page in front and above the dock,
                // and counted as the shell's own problem: `app`, whatever page it stood over.
                val analytics = koinInject<Analytics>()
                Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.ime)) {
                    UnansweredLine(onSaid = { cause -> analytics.problem(cause, ProblemPart.App) })
                }
            }
            // The dock of the sound that plays, on the main page and in that sound's own place, and nowhere else
            // (ADR 0051). On the Mushaf page the reader's own player bar takes this slot, or the radio's dock
            // while the radio plays, which the reader draws itself: so no two ever stack. While the keyboard is up
            // the dock stands on it: it is moved there, and takes no more of the pages' room than it always does.
            val keyboard = WindowInsets.ime.exclude(bars)
            Box(Modifier.offset { IntOffset(0, -keyboard.getBottom(this)) }) {
                SoundDock(navigator.top, navigator, stack, views)
            }
        }
    }
    // The shell's own sheets stand over the phone's bottom bar, as a page's do: where that bar has three buttons,
    // «ليس الآن» would else lie under them.
    Box(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(BelowTheTop))) {
        InstallLeaveSheet(
            visible = askLeave,
            onContinue = {
                askLeave = false
                leaveAsked = true
                updates.openInstallPermission()
            },
            onLater = { askLeave = false },
            reducedMotion = koinInject<MotionSettings>().reduceMotion,
        )
        MendedFileSheet()
        NotifyLeaveSheet(
            visible = fetch.asking,
            onAllow = fetch::allow,
            onLater = fetch::later,
            reducedMotion = koinInject<MotionSettings>().reduceMotion,
        )
    }
}

/**
 * A page asked for from outside opens, and is counted as reached through the door its ask names ([AppEntry]): a
 * notification's tap, a shortcut or a widget. The moon's reminders are worked out again each time the app opens; a
 * press on one opens the Moon page.
 */
@Composable
private fun OpenFromNotifications(navigator: StackNavigator, stack: List<NavKey>, views: ScreenViews) {
    val asked by AppEntry.ask.collectAsState()
    val house = koinInject<House>()
    val analytics = koinInject<Analytics>()
    val radio = koinInject<Radio>()
    val window = LocalLifecycleOwner.current
    LaunchedEffect(asked, window) {
        asked?.answeredIn(window) { ask ->
            ask.count?.let(analytics::log)
            views.through(ask.door) {
                // A page an owner reaches another way is opened over the owner's own pages.
                navigator.resetTo(ask.ownersPath?.takeIf { house.state.value.browses } ?: ask.path)
                stack.toList()
            }
            ask.plays?.let(radio::play)
        }
    }
    MoonReminderKeeper()
    DailyCallKeeper()
    val alarms = koinInject<Alarms>()
    val dailyCalls = koinInject<DailyCallSync>()
    val scope = rememberCoroutineScope()
    ReminderOpened { channel ->
        val onTheMoon = navigator.top is MoonPageKey
        when {
            channel == MOON_REMINDERS && !onTheMoon -> views.through(Entry.Notification) {
                navigator.goTo(MoonKey)
                stack.toList()
            }
            // A call of the daily reading, the quiet line or an alarm's «اقرأ الآن», opens the Mushaf at the
            // person's place in the reading's mode, over the reading's page: Back from the Mushaf is that page
            // (ADR 0062; the board's T5 and T6). An alarm is quiet first, and the quiet line leaves the phone.
            channel == DailyCallSync.DAILY || channel == Alarms.READ_NOW -> {
                if (channel == Alarms.READ_NOW) alarms.stop()
                scope.launch { dailyCalls.read(navigator.top)?.forEach(navigator::goTo) }
            }
        }
    }
}

private val BelowTheTop = WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom

/**
 * Puts a page where it belongs on the screen (design answers, "Sizes"; the board's Z1 and Z6): every page keeps the
 * phone layout, in a column in the middle of at most 560, and the sides stay empty; the reader says it fills the
 * width ([PageMeta.FILLS_WIDTH]) and is given all of it. A sheet a page opens is as wide as the column at most, and
 * its scrim covers the sides too (the design system's `ModalSheet`).
 *
 * Over an always-dark page ([PageMeta.NIGHT]) the sides and the strip behind the status bar are the page's own dark,
 * and come and go with the page.
 */
@Composable
private fun InItsPlace(metadata: Map<String, Any>, content: @Composable () -> Unit) {
    if (metadata[PageMeta.FILLS_WIDTH] == true) {
        UnderTheStatusBar(metadata, content)
    } else {
        PageColumn(Modifier.fillMaxSize(), night = metadata[PageMeta.NIGHT] == true) {
            UnderTheStatusBar(metadata, content)
        }
    }
}

/**
 * Keeps a page under the phone's status bar. A page that says it reaches the top ([PageMeta.REACHES_TOP]) is given
 * the whole height and told how much room the status bar takes ([LocalRoomAbovePage]); it keeps clear of the bar
 * itself. The Moon page does, so that its moon, which rides over its top bar, is inside the page: a page's drawing
 * is cut to the page while it fades in or out.
 *
 * A page kept under the bar is told how tall the strip above it is ([LocalStripAbovePage]): a sheet it opens dims
 * that strip with the page, so that the whole screen behind the sheet is dimmed.
 */
@Composable
private fun UnderTheStatusBar(metadata: Map<String, Any>, content: @Composable () -> Unit) {
    val top = WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
    val room = top.asPaddingValues().calculateTopPadding()
    if (metadata[PageMeta.REACHES_TOP] == true) {
        val below = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
        CompositionLocalProvider(
            LocalRoomAbovePage provides room,
            LocalRoomBelowPage provides below,
            content = content,
        )
    } else {
        Box(Modifier.fillMaxSize().windowInsetsPadding(top)) {
            CompositionLocalProvider(LocalStripAbovePage provides room, content = content)
        }
    }
}

/**
 * The phone's own bars follow the app's look; over a page that is always dark they take the dark side. In the reader
 * the ground behind them is the Mushaf page's paper, so there their icons follow the page's side, which «لون الصفحة»
 * may set apart from the app's. Over a wallpaper they follow its ground.
 */
@Composable
private fun ShellBars(night: Boolean, reading: Boolean, wallpaperIsDark: Boolean?, appearance: Appearance) = SystemBars(
    appearance = when (wallpaperIsDark) {
        true -> Appearance.Dark
        false -> Appearance.Light
        null -> if (night) Appearance.Dark else appearance
    },
    dark = wallpaperIsDark ?: (night || if (reading) AppTheme.darkPage else AppTheme.dark),
)

/**
 * The ground behind the system bars: the page's paper under the Mushaf, in the colour of «لون الصفحة», which the
 * theme carries; dark under the Moon page; else the app's.
 */
@Composable
private fun groundOf(wallpaper: WallpaperKey?, reading: Boolean, night: Boolean): Color = when {
    wallpaper != null -> Wallpaper.of(wallpaper.id)?.ground?.colour ?: AppTheme.colors.bg
    reading -> AppTheme.page.paper
    night -> DarkPalette.bg
    else -> AppTheme.colors.bg
}

/**
 * The dock for the recitation (the board's Q4b, as ADR 0051 changed it): play or pause, the ayah being recited, and
 * close at its end. A tap on the words opens the Mushaf there. Close stops the recitation, as the close of the
 * reader's player bar does, and with that the dock goes; the player's own side counts the stop, once
 * (`ListeningCounts`). It shows while a recitation is under way, playing or paused. The radio takes the same slot
 * with its own dock, and so does a live ([SoundDock]); only one sound plays at a time.
 *
 * A recitation whose sound failed stays where it stopped, and the second line says why for as long as the dock
 * stays (docs/specs/screens/listening.md, "A sound that fails"). Play goes on from that ayah.
 */
@Composable
internal fun RecitationDock(navigator: Navigator, stack: List<NavKey>, views: ScreenViews) {
    val listening = koinInject<Listening>()
    val playback by listening.state.collectAsState()
    val reciter by koinInject<ListeningSettings>().reciter.collectAsState(null)
    val current = playback.current
    if (!playback.active || current == null) return
    val surah by produceState<String?>(null, current.surah) {
        // A sound is never without its control: a name that cannot be read gives way to the surah's number.
        var name: String? = null
        underNet(twiceIsSafe = true) { name = listening.surahName(current.surah) }
        value = name.orEmpty()
    }
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    val name = (surah ?: return).ifEmpty { format.digits(current.surah) }
    Dock(
        title = stringResource(Res.string.shell_dock_ayah, format.surah(name), format.digits(current.ayah)),
        line = stringResource(Res.string.shell_dock_recitation, (reciter ?: return).said()),
        problem = playback.problem(),
        playing = playback.playing,
        loading = playback.loading,
        reducedMotion = koinInject<MotionSettings>().reduceMotion,
        labels = DockLabels(
            play = stringResource(Res.string.shell_dock_play),
            pause = stringResource(Res.string.shell_dock_pause),
            close = stringResource(Res.string.shell_dock_close),
            loading = stringResource(Res.string.shell_dock_loading),
        ),
        onPlayPause = listening::playPause,
        onClose = listening::stop,
        // The reader opened from here is reached through the dock, not from the page under it.
        onOpen = {
            views.through(Entry.Dock) {
                navigator.goTo(MushafKey(verseKey = current.toString()))
                stack.toList()
            }
        },
    )
}

/** The frames of the first screen and its fonts, before other work starts. */
private const val FRAMES_FIRST = 30

/** The least time between two questions about a newer version while the app is in use. */
private val CHECK_GAP = 15.minutes

/** Every feature's entries. Each feature adds its `<name>Entries(navigator)` here. */
private fun EntryProviderScope<NavKey>.appEntries(
    navigator: Navigator,
    line: @Composable () -> Unit,
    update: UpdateActions,
    openRadio: () -> Unit,
) {
    homeEntries(navigator, line)
    moonEntries(navigator)
    accountEntries(navigator, update)
    // «المرجعيات» is the shelf's list inside the index's screen: two features that may not know each other, so
    // the shell, which sees both, hands one to the other. The index asks for it only once its tab is chosen.
    quranHubEntries(navigator) {
        val shelf = shelfList(navigator)
        IndexShelf(rows = shelf.rows, over = shelf.sheets)
    }
    mushafEntries(navigator, openRadio)
    shelfEntries(navigator)
    studyEntries(navigator)
    clipEntries(navigator)
    dhikrEntries(navigator)
    liveEntries(navigator)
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

/** The channel of the moon's reminders, as `feature:moon` names it to the phone. */
private const val MOON_REMINDERS = "moon"

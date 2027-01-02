package app.albayt.app.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavKey
import app.albayt.app.shared.resources.Res
import app.albayt.app.shared.resources.shell_dock_live
import app.albayt.app.shared.resources.shell_dock_live_stop
import app.albayt.app.shared.resources.shell_dock_loading
import app.albayt.app.shared.resources.shell_dock_radio_now
import app.albayt.app.shared.resources.shell_dock_radio_on_air
import app.albayt.app.shared.resources.shell_dock_radio_stop
import app.albayt.core.analytics.Entry
import app.albayt.core.common.underNet
import app.albayt.core.designsystem.component.OnAirDock
import app.albayt.core.designsystem.component.OnAirDockLabels
import app.albayt.core.designsystem.component.PageColumn
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.domain.LiveBeside
import app.albayt.core.domain.LiveHeard
import app.albayt.core.domain.Radio
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.HeardNow
import app.albayt.core.model.RadioState
import app.albayt.core.model.Reciter
import app.albayt.core.model.Sound
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.navigation.LiveKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.RadioKey
import app.albayt.core.platform.MotionSettings
import app.albayt.core.ui.SoundLine
import app.albayt.core.ui.inDock
import app.albayt.core.ui.said
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * The one dock, for whichever sound plays (ADR 0038, "One sound"; ADR 0051): a live's while one is heard or on its
 * way, the radio's while the wish to hear the radio holds, and otherwise the recitation's, each only on the pages
 * [dockShowsOn] gives that sound. Only one of the three is ever asked for here, so no two can show. Where it shows, it
 * stays at the bottom of the page's column (Z6), in the app's look.
 */
@Composable
internal fun SoundDock(top: AppNavKey, navigator: Navigator, stack: List<NavKey>, views: ScreenViews) {
    val radio = koinInject<Radio>()
    val onRadio by radio.state.collectAsState()
    val beside = koinInject<LiveBeside>()
    val heard by beside.state.collectAsState()
    val live = heard as? LiveHeard.On
    when {
        live != null -> if (dockShowsOn(Sound.Live, top)) PageColumn { LiveDock(live, beside::stop, navigator) }
        onRadio.active ->
            if (dockShowsOn(Sound.Radio, top)) PageColumn { RadioDock(radio, onRadio, navigator, stack, views) }
        dockShowsOn(Sound.Recitation, top) -> PageColumn { RecitationDock(navigator, stack, views) }
    }
}

/**
 * The dock for a live that is heard beside the app (W2e; docs/specs/live-heard-beside.md, "The dock"): the live's
 * title, under it what is heard now («مباشر ، تلاوة ، البقرة ١٥٢», after the on-air dot while something is), and the
 * square that stops it at its end, where the radio's stop is (ADR 0051). It goes when the live ends, when it is
 * stopped, and when it is not heard any more; the live's card on ذِكر then says why.
 *
 * - **Stop** leaves the live.
 * - **A tap on the words** opens the live's own page, which takes the sound as it is, with no gap in it.
 * - The place is the one the service sent: an address and no verse.
 */
@Composable
private fun LiveDock(heard: LiveHeard.On, onStop: () -> Unit, navigator: Navigator) {
    val language = LocalAppLanguage.current
    OnAirDock(
        title = heard.title ?: stringResource(Res.string.shell_dock_live),
        line = heard.now.inDock(remember(language) { AppFormatter(language) }),
        labels = OnAirDockLabels(
            stop = stringResource(Res.string.shell_dock_live_stop),
            loading = stringResource(SoundLine.Joining.line),
        ),
        onAir = heard.now.isSounding,
        loading = heard.now == HeardNow.Joining,
        reducedMotion = koinInject<MotionSettings>().reduceMotion,
        onStop = onStop,
        onOpen = { navigator.goTo(LiveKey(heard.live.value)) },
        stopIcon = AppIcon.Stop,
    )
}

/**
 * The dock for the radio (design answers, "One dock, one sound": "the station, the surah on air, «على الهواء», and
 * stop"): the station by its reciter's name, the line R1 has while it plays («على الهواء ، الآن: سورة الكهف»), and
 * stop at its end. It shows while the wish to hear the radio holds: on air, and while its sound is on its way,
 * when its line says so. Stopped, or failed, it is not there: a radio that does not play has nothing to stop, and
 * its page says what happened.
 *
 * - **Stop** stops the radio, as its dial does, and with that the dock goes; the radio's own side counts the stop,
 *   once (`RadioCounts`). The dock cannot start the radio, so no `radio_play` ever comes from it.
 * - **A tap on the words** opens the radio's own page (R1), counted as reached through the dock. The dock is not
 *   on that page, nor on ذِكر: each holds the radio's dial ([dockShowsOn]).
 * - It never says an ayah.
 */
@Composable
private fun RadioDock(
    radio: Radio,
    state: RadioState,
    navigator: Navigator,
    stack: List<NavKey>,
    views: ScreenViews,
) {
    val onAir = (state as? RadioState.Playing)?.onAir?.surah
    val station by radio.station.collectAsState(Reciter.Default)
    val surah by produceState<String?>(null, onAir) {
        underNet(twiceIsSafe = true) { value = onAir?.let { radio.surahName(it) } }
    }
    val name = surah
    val line = when {
        onAir == null -> stringResource(Res.string.shell_dock_loading)
        name != null -> stringResource(
            Res.string.shell_dock_radio_now,
            AppFormatter(LocalAppLanguage.current).surah(name),
        )
        else -> stringResource(Res.string.shell_dock_radio_on_air)
    }
    OnAirDock(
        title = station.said(),
        line = line,
        labels = OnAirDockLabels(
            stop = stringResource(Res.string.shell_dock_radio_stop),
            loading = stringResource(Res.string.shell_dock_loading),
        ),
        onAir = onAir != null,
        loading = onAir == null,
        reducedMotion = koinInject<MotionSettings>().reduceMotion,
        onStop = radio::stop,
        // The radio's page opened from here is reached through the dock, not from the page under it.
        onOpen = {
            views.through(Entry.Dock) {
                navigator.goTo(RadioKey)
                stack.toList()
            }
        },
    )
}

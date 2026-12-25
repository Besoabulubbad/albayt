package app.albayt.app.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.navigation3.runtime.NavKey
import app.albayt.app.shared.resources.Res
import app.albayt.app.shared.resources.shell_dock_loading
import app.albayt.app.shared.resources.shell_dock_radio_now
import app.albayt.app.shared.resources.shell_dock_radio_on_air
import app.albayt.app.shared.resources.shell_dock_radio_station
import app.albayt.app.shared.resources.shell_dock_radio_stop
import app.albayt.core.analytics.Entry
import app.albayt.core.designsystem.component.OnAirDock
import app.albayt.core.designsystem.component.OnAirDockLabels
import app.albayt.core.designsystem.component.PageColumn
import app.albayt.core.domain.Radio
import app.albayt.core.model.RadioState
import app.albayt.core.model.Sound
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.RadioKey
import app.albayt.core.platform.MotionSettings
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * The one dock, for whichever sound plays (ADR 0038, "One sound"; ADR 0051): the radio's while the wish to hear the
 * radio holds, and otherwise the recitation's, each only on the pages [dockShowsOn] gives that sound. Only one of
 * the two is ever asked for here, so they cannot both show. Where it shows, it stays at the bottom of the page's
 * column (Z6), in the app's look.
 */
@Composable
internal fun SoundDock(top: AppNavKey, navigator: Navigator, stack: List<NavKey>, views: ScreenViews) {
    val radio = koinInject<Radio>()
    val onRadio by radio.state.collectAsState()
    if (onRadio.active) {
        if (dockShowsOn(Sound.Radio, top)) PageColumn { RadioDock(radio, onRadio, navigator, stack, views) }
    } else if (dockShowsOn(Sound.Recitation, top)) {
        PageColumn { RecitationDock(navigator, stack, views) }
    }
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
 * - **A tap on the words** opens the radio's own page (R1), counted as reached through the dock; on that page it
 *   does nothing, since that is where the person is.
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
    val surah by produceState<String?>(null, onAir) { value = onAir?.let { radio.surahName(it) } }
    val name = surah
    val line = when {
        onAir == null -> stringResource(Res.string.shell_dock_loading)
        name != null -> stringResource(Res.string.shell_dock_radio_now, name)
        else -> stringResource(Res.string.shell_dock_radio_on_air)
    }
    OnAirDock(
        title = stringResource(Res.string.shell_dock_radio_station),
        line = line,
        labels = OnAirDockLabels(
            stop = stringResource(Res.string.shell_dock_radio_stop),
            loading = stringResource(Res.string.shell_dock_loading),
        ),
        onAir = onAir != null,
        loading = onAir == null,
        reducedMotion = koinInject<MotionSettings>().reduceMotion,
        onStop = radio::stop,
        // The radio's page opened from here is reached through the dock, not from the page under it. On that page
        // itself nothing moves and nothing is counted: a place that is on screen is opened once.
        onOpen = {
            views.through(Entry.Dock) {
                navigator.goTo(RadioKey)
                stack.toList()
            }
        },
    )
}

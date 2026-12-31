package app.albayt.feature.mushaf

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import app.albayt.core.designsystem.component.OnAirDock
import app.albayt.core.designsystem.component.OnAirDockLabels
import app.albayt.core.localization.AppFormatter
import app.albayt.feature.mushaf.resources.Res
import app.albayt.feature.mushaf.resources.reader_loading
import app.albayt.feature.mushaf.resources.reader_player_reciter
import app.albayt.feature.mushaf.resources.reader_radio_now
import app.albayt.feature.mushaf.resources.reader_radio_on_air
import app.albayt.feature.mushaf.resources.reader_radio_stop
import org.jetbrains.compose.resources.stringResource

/**
 * The radio's dock in the reader (design answers, "One dock, one sound": on the Mushaf page "the radio's dock sits
 * in that same slot" as the player bar; docs/specs/screens/reader.md, "The radio on the Mushaf page"). It is the
 * dock the radio has everywhere else: the station by its reciter's name, the line of the radio's own page while it
 * is heard («على الهواء ، الآن: سورة الكهف»), and stop at its end.
 *
 * - **Stop** ends the radio, as its dial does, and the dock goes.
 * - **A tap on the words** opens the radio's own page.
 * - **While the sound is on its way** the line says so and a ring turns around the button, which still stops.
 * - **When the surah's name cannot be read** the line says «على الهواء» alone. It never says an ayah: the page
 *   lights it.
 * - **A tap on the dock beside its two parts does nothing,** as on the player bar: it is not the page's paper,
 *   where a tap hides or shows the top bar.
 */
@Composable
internal fun RadioDock(
    radio: RadioOnPage,
    format: AppFormatter,
    onIntent: (MushafIntent) -> Unit,
    reducedMotion: Boolean,
) {
    val line = when {
        !radio.heard -> stringResource(Res.string.reader_loading)
        radio.surah != null -> stringResource(Res.string.reader_radio_now, format.surah(radio.surah))
        else -> stringResource(Res.string.reader_radio_on_air)
    }
    OnAirDock(
        title = stringResource(Res.string.reader_player_reciter),
        line = line,
        labels = OnAirDockLabels(
            stop = stringResource(Res.string.reader_radio_stop),
            loading = stringResource(Res.string.reader_loading),
        ),
        onOpen = { onIntent(MushafIntent.OpenRadio) },
        onStop = { onIntent(MushafIntent.StopRadio) },
        modifier = Modifier.pointerInput(Unit) { detectTapGestures { } },
        onAir = radio.heard,
        loading = !radio.heard,
        reducedMotion = reducedMotion,
    )
}

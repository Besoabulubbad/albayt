package app.albayt.feature.mushaf

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import app.albayt.core.designsystem.component.OnAirDock
import app.albayt.core.designsystem.component.OnAirDockLabels
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.localization.AppFormatter
import app.albayt.core.model.HeardNow
import app.albayt.core.ui.SoundLine
import app.albayt.core.ui.inDock
import app.albayt.feature.mushaf.resources.Res
import app.albayt.feature.mushaf.resources.reader_live
import app.albayt.feature.mushaf.resources.reader_live_stop
import org.jetbrains.compose.resources.stringResource

/**
 * The dock of a live that is heard beside the app, in the reader (W2e; docs/specs/live-heard-beside.md, "The dock"):
 * in the slot of the player bar, as the radio's ([RadioDock]), for whoever follows the recitation in their own Mushaf.
 * The live's title, under it what is heard now («مباشر ، تلاوة ، البقرة ١٥٢», after the on-air dot while something
 * is), and the square that stops it at its end.
 *
 * - **Stop** leaves the live, and the dock goes.
 * - **A tap on the words** opens the live's own page, which takes the sound with no gap in it.
 * - **A tap on the dock beside its two parts does nothing,** as on the player bar: it is not the page's paper.
 */
@Composable
internal fun LiveDock(
    live: LiveOnPage,
    format: AppFormatter,
    onIntent: (MushafIntent) -> Unit,
    reducedMotion: Boolean,
) {
    OnAirDock(
        title = live.title ?: stringResource(Res.string.reader_live),
        line = live.now.inDock(format),
        labels = OnAirDockLabels(
            stop = stringResource(Res.string.reader_live_stop),
            loading = stringResource(SoundLine.Joining.line),
        ),
        onOpen = { onIntent(MushafIntent.OpenLive) },
        onStop = { onIntent(MushafIntent.StopLive) },
        modifier = Modifier.pointerInput(Unit) { detectTapGestures { } },
        onAir = live.now.isSounding,
        loading = live.now == HeardNow.Joining,
        reducedMotion = reducedMotion,
        stopIcon = AppIcon.Stop,
    )
}

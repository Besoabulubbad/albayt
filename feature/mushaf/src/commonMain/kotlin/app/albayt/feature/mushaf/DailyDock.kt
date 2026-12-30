package app.albayt.feature.mushaf

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import app.albayt.core.designsystem.component.ReadingDock
import app.albayt.core.localization.AppFormatter
import app.albayt.feature.mushaf.resources.Res
import app.albayt.feature.mushaf.resources.reader_daily_done
import app.albayt.feature.mushaf.resources.reader_daily_finished
import app.albayt.feature.mushaf.resources.reader_daily_last
import app.albayt.feature.mushaf.resources.reader_daily_last_note
import app.albayt.feature.mushaf.resources.reader_daily_next
import app.albayt.feature.mushaf.resources.reader_daily_note
import app.albayt.feature.mushaf.resources.reader_daily_page
import app.albayt.feature.mushaf.resources.reader_daily_stop
import org.jetbrains.compose.resources.stringResource

/**
 * The daily reading's bar in the reader (ADR 0062, docs/specs/screens/daily-reading.md), in the player bar's slot
 * while no sound holds it.
 *
 * - **While a hizb is read:** «الحزب ٣ ، الصفحة ٤ من ١٠», «تُحسب الصفحة حين تقلبها» under it, and «توقّف هنا», which
 *   closes the reader. The place is kept as the pages were turned, so stopping loses nothing.
 * - **On the hizb's last page:** «الحزب ٣ ، الصفحة الأخيرة», and the button is «أتممت الحزب». Turning the page
 *   finishes it as well.
 * - **For a moment after a hizb was finished:** «أتممت الحزب ٣» with the next one under it; then it counts the
 *   next.
 * - **A tap on the bar beside its button does nothing,** as on the player bar: it is not the page's paper.
 *
 * The next hizb after the sixtieth is the first: the rules', said here only as a number.
 */
@Composable
internal fun DailyDock(daily: DailyOnPage, format: AppFormatter, onIntent: (MushafIntent) -> Unit) {
    val stop = stringResource(Res.string.reader_daily_stop)
    val hizb = format.digits(daily.hizb)
    val quiet = Modifier.pointerInput(Unit) { detectTapGestures { } }
    when {
        daily.finished != null -> ReadingDock(
            title = stringResource(Res.string.reader_daily_finished, format.digits(daily.finished)),
            line = stringResource(Res.string.reader_daily_next, hizb),
            action = stop,
            onAction = { onIntent(MushafIntent.StopDaily) },
            modifier = quiet,
        )
        daily.last -> ReadingDock(
            title = stringResource(Res.string.reader_daily_last, hizb),
            line = stringResource(Res.string.reader_daily_last_note),
            action = stringResource(Res.string.reader_daily_done),
            onAction = { onIntent(MushafIntent.FinishHizb) },
            modifier = quiet,
        )
        else -> ReadingDock(
            title = stringResource(
                Res.string.reader_daily_page,
                hizb,
                format.digits(daily.page),
                format.digits(daily.pages),
            ),
            line = stringResource(Res.string.reader_daily_note),
            action = stop,
            onAction = { onIntent(MushafIntent.StopDaily) },
            modifier = quiet,
        )
    }
}

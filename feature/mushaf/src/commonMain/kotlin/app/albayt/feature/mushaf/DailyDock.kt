package app.albayt.feature.mushaf

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import app.albayt.core.designsystem.component.ReadingDock
import app.albayt.core.designsystem.component.ReadingTopBar
import app.albayt.core.designsystem.component.ReadingTopBarLabels
import app.albayt.core.designsystem.component.SystemLine
import app.albayt.core.domain.DailyKind
import app.albayt.core.localization.AppFormatter
import app.albayt.feature.mushaf.resources.Res
import app.albayt.feature.mushaf.resources.reader_back
import app.albayt.feature.mushaf.resources.reader_daily_any
import app.albayt.feature.mushaf.resources.reader_daily_bar
import app.albayt.feature.mushaf.resources.reader_daily_dawn
import app.albayt.feature.mushaf.resources.reader_daily_done
import app.albayt.feature.mushaf.resources.reader_daily_end
import app.albayt.feature.mushaf.resources.reader_daily_evening
import app.albayt.feature.mushaf.resources.reader_daily_last
import app.albayt.feature.mushaf.resources.reader_daily_last_note
import app.albayt.feature.mushaf.resources.reader_daily_left_few
import app.albayt.feature.mushaf.resources.reader_daily_left_many
import app.albayt.feature.mushaf.resources.reader_daily_left_one
import app.albayt.feature.mushaf.resources.reader_daily_left_two
import app.albayt.feature.mushaf.resources.reader_daily_morning
import app.albayt.feature.mushaf.resources.reader_daily_note
import app.albayt.feature.mushaf.resources.reader_daily_own
import app.albayt.feature.mushaf.resources.reader_daily_stop
import app.albayt.feature.mushaf.resources.reader_daily_whole
import org.jetbrains.compose.resources.stringResource

/**
 * The daily reading's top bar in the reader (ADR 0062; the board's T2), in the place of the reader's own: which
 * recitation it is and the page of the hizb the person is on («تلاوة الصباح ، ٢ من ١٠») over one mark for each
 * page, Back, and the ⋮ that leads to the whole reader at the same page. The search and the reader's settings are
 * not in this mode; they are in the whole reader.
 */
@Composable
internal fun DailyTopBar(daily: DailyOnPage, format: AppFormatter, onIntent: (MushafIntent) -> Unit) {
    val name = when (daily.kind) {
        DailyKind.Dawn -> stringResource(Res.string.reader_daily_dawn)
        DailyKind.Morning -> stringResource(Res.string.reader_daily_morning)
        DailyKind.Evening -> stringResource(Res.string.reader_daily_evening)
        DailyKind.Own -> stringResource(
            Res.string.reader_daily_own,
            format.clock(daily.minute / MINUTES_IN_AN_HOUR, daily.minute % MINUTES_IN_AN_HOUR),
        )
        null -> stringResource(Res.string.reader_daily_any)
    }
    ReadingTopBar(
        title = stringResource(
            Res.string.reader_daily_bar,
            name,
            format.digits(daily.page.coerceAtMost(daily.pages)),
            format.digits(daily.pages),
        ),
        // The marks count the pages that were turned: on the hizb's second page, one.
        read = daily.page - 1,
        pages = daily.pages,
        labels = ReadingTopBarLabels(
            back = stringResource(Res.string.reader_back),
            menu = stringResource(Res.string.reader_daily_whole),
        ),
        onBack = { onIntent(MushafIntent.Back) },
        onMenu = { onIntent(MushafIntent.WholeReader) },
    )
}

/** «نهاية الحزب ٣»: one line under the top bar on the hizb's last page, where the page's own quarter mark ends it. */
@Composable
internal fun DailyEndLine(daily: DailyOnPage, format: AppFormatter) {
    if (daily.last) SystemLine(stringResource(Res.string.reader_daily_end, format.digits(daily.hizb)))
}

/**
 * The daily reading's foot in the reader (ADR 0062, docs/specs/screens/daily-reading.md; T2's `.dock2`), in the
 * player bar's slot.
 *
 * - **While a hizb is read:** how much of it is left after this page («الحزب ٣ ، بقي ٨ صفحات بعد هذه»), «تُحسب
 *   الصفحة حين تقلبها» under it, and «توقّف هنا», which closes the reader. The place is kept as the pages were
 *   turned, so stopping loses nothing.
 * - **On the hizb's last page:** «الحزب ٣ ، الصفحة الأخيرة», and the button is «أتممت الحزب». Turning the page
 *   finishes it as well. Either way the reader closes, and the reading's page says «أتممت الحزب».
 * - **A tap on the foot beside its button does nothing,** as on the player bar: it is not the page's paper.
 */
@Composable
internal fun DailyDock(daily: DailyOnPage, format: AppFormatter, onIntent: (MushafIntent) -> Unit) {
    val hizb = format.digits(daily.hizb)
    val quiet = Modifier.pointerInput(Unit) { detectTapGestures { } }
    if (daily.last) {
        ReadingDock(
            title = stringResource(Res.string.reader_daily_last, hizb),
            line = stringResource(Res.string.reader_daily_last_note),
            action = stringResource(Res.string.reader_daily_done),
            onAction = { onIntent(MushafIntent.FinishHizb) },
            modifier = quiet,
        )
    } else {
        ReadingDock(
            title = when {
                daily.left == 1 -> stringResource(Res.string.reader_daily_left_one, hizb)
                daily.left == 2 -> stringResource(Res.string.reader_daily_left_two, hizb)
                daily.left <= FEW -> stringResource(Res.string.reader_daily_left_few, hizb, format.digits(daily.left))
                else -> stringResource(Res.string.reader_daily_left_many, hizb, format.digits(daily.left))
            },
            line = stringResource(Res.string.reader_daily_note),
            action = stringResource(Res.string.reader_daily_stop),
            onAction = { onIntent(MushafIntent.StopDaily) },
            modifier = quiet,
        )
    }
}

/** To ten the noun after a count is «صفحات». */
private const val FEW = 10
private const val MINUTES_IN_AN_HOUR = 60

package app.albayt.feature.dhikr

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.LocalReducedMotion
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SegmentedControl
import app.albayt.core.designsystem.component.SheetTitle
import app.albayt.core.designsystem.component.Stepper
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.DailyCall
import app.albayt.core.domain.DailyKind
import app.albayt.core.domain.DailyRules
import app.albayt.core.domain.DailySitting
import app.albayt.core.domain.HizbSpan
import app.albayt.core.domain.SunMinutes
import app.albayt.core.localization.AppFormatter
import app.albayt.feature.dhikr.resources.Res
import app.albayt.feature.dhikr.resources.daily_back_to_sun
import app.albayt.feature.dhikr.resources.daily_by_sun
import app.albayt.feature.dhikr.resources.daily_call
import app.albayt.feature.dhikr.resources.daily_delete
import app.albayt.feature.dhikr.resources.daily_hizb
import app.albayt.feature.dhikr.resources.daily_less_hizb
import app.albayt.feature.dhikr.resources.daily_more_hizb
import app.albayt.feature.dhikr.resources.daily_on
import app.albayt.feature.dhikr.resources.daily_start_from
import app.albayt.feature.dhikr.resources.daily_start_here
import app.albayt.feature.dhikr.resources.daily_starts_at
import app.albayt.feature.dhikr.resources.daily_sun_today
import app.albayt.feature.dhikr.resources.daily_time
import app.albayt.feature.dhikr.resources.plan_hour_said
import app.albayt.feature.dhikr.resources.plan_less_hour
import app.albayt.feature.dhikr.resources.plan_less_minute
import app.albayt.feature.dhikr.resources.plan_minute_value
import app.albayt.feature.dhikr.resources.plan_more_hour
import app.albayt.feature.dhikr.resources.plan_more_minute
import app.albayt.feature.dhikr.resources.radio_switch_off
import app.albayt.feature.dhikr.resources.radio_switch_on
import org.jetbrains.compose.resources.stringResource

/**
 * The two sheets of «تلاوة اليوم»: a recitation's, and «ابدأ من حزب آخر». Each keeps what it last showed while it
 * goes away, so its words do not empty as it closes.
 */
@Composable
internal fun DailySheets(
    state: DailyUiState,
    format: AppFormatter,
    alarms: Boolean,
    still: Boolean,
    onIntent: (DailyIntent) -> Unit,
) {
    val calm = still || LocalReducedMotion.current
    var sitting by remember { mutableStateOf<DailySitting?>(null) }
    state.sitting?.let { sitting = it }
    ModalSheet(
        visible = state.sitting != null,
        onDismiss = { onIntent(DailyIntent.CloseSheet) },
        reducedMotion = calm,
    ) {
        sitting?.let { TimeSheet(it, state.day?.sun, format, alarms, onIntent) }
    }
    var hizb by remember { mutableStateOf<HizbSpan?>(null) }
    state.startFrom?.let { hizb = it }
    ModalSheet(
        visible = state.startFrom != null,
        onDismiss = { onIntent(DailyIntent.CloseSheet) },
        reducedMotion = calm,
    ) {
        hizb?.let { HizbSheet(it, format, onIntent) }
    }
}

/**
 * A recitation's sheet: whether it is on, its time by two steppers (the hour, and the minute by fives), the way
 * back to the sun's time where it has one, how it calls, and for a time the person added the way to delete it.
 * Every change is kept at once.
 */
@Composable
private fun TimeSheet(
    sitting: DailySitting,
    sun: SunMinutes?,
    format: AppFormatter,
    alarms: Boolean,
    onIntent: (DailyIntent) -> Unit,
) {
    val time = sitting.time
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.s10)) {
        SheetTitle(stringResource(time.kind.title()))
        RowList(inSheet = true) {
            ListRow(
                stringResource(Res.string.daily_on),
                trailing = RowTrailing.Toggle(
                    checked = time.on,
                    onCheckedChange = { onIntent(DailyIntent.Time.On(it)) },
                    onLabel = stringResource(Res.string.radio_switch_on),
                    offLabel = stringResource(Res.string.radio_switch_off),
                ),
            )
        }
        Label(
            stringResource(Res.string.daily_time),
            stringResource(Res.string.daily_by_sun).takeIf { sitting.bySun },
        )
        Clock(sitting.minute, format, onIntent)
        val bySun = sun?.of(time.kind)
        if (bySun != null && !sitting.bySun) {
            Button(
                stringResource(Res.string.daily_back_to_sun),
                { onIntent(DailyIntent.Time.BySun) },
                Modifier.fillMaxWidth(),
                kind = ButtonKind.Secondary,
            )
            BasicText(
                stringResource(Res.string.daily_sun_today, format.clockAt(bySun)),
                style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted),
            )
        }
        Label(stringResource(Res.string.daily_call), null)
        val calls = DailyCall.entries.filter { alarms || it != DailyCall.Alarm }
        val chosen = if (time.call == DailyCall.Alarm && !alarms) DailyCall.Notice else time.call
        SegmentedControl(
            options = calls.map { stringResource(it.word()) },
            selected = calls.indexOf(chosen),
            onSelect = { onIntent(DailyIntent.Time.Call(calls[it])) },
            modifier = Modifier.fillMaxWidth(),
        )
        if (time.kind == DailyKind.Own) {
            Button(
                stringResource(Res.string.daily_delete),
                { onIntent(DailyIntent.Time.Delete) },
                Modifier.fillMaxWidth().padding(top = Space.s4),
                kind = ButtonKind.Danger,
            )
        }
    }
}

/** A part's label in a sheet, with what it says of itself beside it («مع الشمس»). A heading for a screen reader. */
@Composable
private fun Label(text: String, value: String?) {
    val words = listOfNotNull(text, value)
    BasicText(
        words.first(),
        style = AppTheme.text.label.copy(color = AppTheme.colors.text),
        modifier = Modifier.padding(top = Space.s4).semantics { heading() },
    )
    if (value != null) {
        BasicText(value, style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted))
    }
}

/** The hour and the minute, each a stepper that stops at its ends. */
@Composable
private fun Clock(minute: Int, format: AppFormatter, onIntent: (DailyIntent) -> Unit) {
    val hour = minute / DailyRules.MINUTES_IN_AN_HOUR
    val inHour = minute % DailyRules.MINUTES_IN_AN_HOUR
    val clock = format.clockAt(minute)
    Stepper(
        value = clock,
        onLess = { onIntent(DailyIntent.Time.Hour(-1)) }.takeIf { hour > 0 },
        onMore = { onIntent(DailyIntent.Time.Hour(1)) }.takeIf { hour < DailyViewModel.LAST_HOUR },
        lessLabel = stringResource(Res.string.plan_less_hour),
        moreLabel = stringResource(Res.string.plan_more_hour),
        said = stringResource(Res.string.plan_hour_said, clock),
    )
    Stepper(
        value = stringResource(Res.string.plan_minute_value, format.digits(inHour)),
        onLess = { onIntent(DailyIntent.Time.Minute(-1)) }.takeIf { inHour > 0 },
        onMore = { onIntent(DailyIntent.Time.Minute(1)) }.takeIf { inHour < DailyViewModel.LAST_STEP },
        lessLabel = stringResource(Res.string.plan_less_minute),
        moreLabel = stringResource(Res.string.plan_more_minute),
    )
}

/** «ابدأ من حزب آخر»: a stepper over the Mushaf's hizbs, each with where it begins, and «ابدأ من هنا». */
@Composable
private fun HizbSheet(span: HizbSpan, format: AppFormatter, onIntent: (DailyIntent) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.s10)) {
        SheetTitle(stringResource(Res.string.daily_start_from))
        Stepper(
            value = stringResource(Res.string.daily_hizb, format.digits(span.number)),
            onLess = { onIntent(DailyIntent.Hizb.Step(-1)) }.takeIf { span.number > 1 },
            onMore = { onIntent(DailyIntent.Hizb.Step(1)) }.takeIf { span.number < DailyRules.HIZBS },
            lessLabel = stringResource(Res.string.daily_less_hizb),
            moreLabel = stringResource(Res.string.daily_more_hizb),
            line = stringResource(Res.string.daily_starts_at, span.surahName, format.digits(span.firstPage)),
        )
        Button(
            stringResource(Res.string.daily_start_here),
            { onIntent(DailyIntent.Hizb.Start) },
            Modifier.fillMaxWidth(),
        )
    }
}

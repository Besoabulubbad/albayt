package app.albayt.feature.dhikr

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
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
import app.albayt.core.designsystem.component.OptionBox
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SegmentedControl
import app.albayt.core.designsystem.component.SheetAnswers
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.component.SheetTitle
import app.albayt.core.designsystem.component.Stepper
import app.albayt.core.designsystem.component.WarningNote
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.DailyCall
import app.albayt.core.domain.DailyKind
import app.albayt.core.domain.DailyRules
import app.albayt.core.domain.DailySitting
import app.albayt.core.domain.HizbSpan
import app.albayt.core.localization.AppFormatter
import app.albayt.feature.dhikr.resources.Res
import app.albayt.feature.dhikr.resources.daily_back_to_sun
import app.albayt.feature.dhikr.resources.daily_by_sun
import app.albayt.feature.dhikr.resources.daily_call
import app.albayt.feature.dhikr.resources.daily_delete
import app.albayt.feature.dhikr.resources.daily_exact_action
import app.albayt.feature.dhikr.resources.daily_exact_line
import app.albayt.feature.dhikr.resources.daily_exact_title
import app.albayt.feature.dhikr.resources.daily_leave_text
import app.albayt.feature.dhikr.resources.daily_leave_title
import app.albayt.feature.dhikr.resources.daily_less_hizb
import app.albayt.feature.dhikr.resources.daily_more_hizb
import app.albayt.feature.dhikr.resources.daily_own_time
import app.albayt.feature.dhikr.resources.daily_place_at
import app.albayt.feature.dhikr.resources.daily_start_from
import app.albayt.feature.dhikr.resources.daily_start_here
import app.albayt.feature.dhikr.resources.daily_sun_line
import app.albayt.feature.dhikr.resources.daily_time
import app.albayt.feature.dhikr.resources.live_leave_allow
import app.albayt.feature.dhikr.resources.live_leave_later
import app.albayt.feature.dhikr.resources.plan_hour_said
import app.albayt.feature.dhikr.resources.plan_less_hour
import app.albayt.feature.dhikr.resources.plan_less_minute
import app.albayt.feature.dhikr.resources.plan_minute_value
import app.albayt.feature.dhikr.resources.plan_more_hour
import app.albayt.feature.dhikr.resources.plan_more_minute
import org.jetbrains.compose.resources.stringResource

/**
 * The sheets of «تلاوة اليوم»: one recitation's (the board's T4b), «ابدأ من حزب آخر», and the one that asks before
 * the phone's question about notifications (T7, in the manner of X1). Each keeps what it last showed while it goes
 * away, so its words do not empty as it closes.
 */
@Composable
internal fun DailySheets(
    state: DailyUiState,
    format: AppFormatter,
    leaves: DailyLeaves,
    still: Boolean,
    onIntent: (DailyIntent) -> Unit,
) {
    val calm = still || LocalReducedMotion.current
    var sitting by remember { mutableStateOf<DailySitting?>(null) }
    state.sitting?.let { sitting = it }
    ModalSheet(
        visible = state.sitting != null && !state.asking,
        onDismiss = { onIntent(DailyIntent.CloseSheet) },
        reducedMotion = calm,
    ) {
        sitting?.let { TimeSheet(it, format, leaves, onIntent) }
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
    ModalSheet(
        visible = state.asking,
        onDismiss = { onIntent(DailyIntent.Leave.NotNow) },
        reducedMotion = calm,
        actions = {
            SheetAnswers(
                first = stringResource(Res.string.live_leave_allow),
                onFirst = { onIntent(DailyIntent.Leave.Allow) },
                second = stringResource(Res.string.live_leave_later),
                onSecond = { onIntent(DailyIntent.Leave.NotNow) },
            )
        },
    ) {
        SheetText(
            title = stringResource(Res.string.daily_leave_title),
            text = stringResource(Res.string.daily_leave_text),
        )
    }
}

/**
 * One recitation's sheet (T4b): its time and how it calls. Every change is kept at once.
 *
 * - **«الوقت».** One of the three is «مع الشمس» or «وقت أختاره», which opens the phone's clock; under them the
 *   line says the sun's time today and what it follows, or shows the time the person chose with the way back to
 *   the sun's. One the person added has its time alone, and «احذف هذه التلاوة» at the foot.
 * - **«التذكير».** «إشعار», «منبّه» or «بلا تذكير», each with what it does. Where the phone does not let an alarm
 *   ring at its exact minute, the note under them says so with the way to the phone's settings (T7).
 */
@Composable
private fun TimeSheet(
    sitting: DailySitting,
    format: AppFormatter,
    leaves: DailyLeaves,
    onIntent: (DailyIntent) -> Unit,
) {
    val time = sitting.time
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
        SheetTitle(sitting.title(format))
        Label(stringResource(Res.string.daily_time))
        if (time.kind != DailyKind.Own) {
            SegmentedControl(
                options = listOf(stringResource(Res.string.daily_by_sun), stringResource(Res.string.daily_own_time)),
                selected = if (time.own == null) 0 else 1,
                onSelect = { onIntent(if (it == 0) DailyIntent.Time.BySun else DailyIntent.Time.Choose) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (time.own == null) {
            val follows = time.kind.follows()
            BasicText(
                if (sitting.bySun && follows != null) {
                    stringResource(Res.string.daily_sun_line, format.clockAt(sitting.minute), stringResource(follows))
                } else {
                    format.clockAt(sitting.minute)
                },
                style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
            )
        } else {
            OwnTime(sitting, format, leaves.clock, onIntent)
        }
        Label(stringResource(Res.string.daily_call))
        val chosen = sitting.call(leaves.alarms)
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Space.s8)) {
            DailyViewModel.CALLS.filter { leaves.alarms || it != DailyCall.Alarm }.forEach { call ->
                OptionBox(
                    title = stringResource(call.word()),
                    selected = call == chosen,
                    onSelect = { onIntent(DailyIntent.Time.Call(call, leaves.notifications)) },
                    subtitle = stringResource(call.line()),
                )
            }
        }
        if (chosen == DailyCall.Alarm && !leaves.exact) ExactNote(leaves)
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

/**
 * The time the person chose: a row that opens the phone's clock again, or two steppers on a phone with no clock of
 * its own; and, for one of the three, the way back to the sun's time.
 */
@Composable
private fun OwnTime(sitting: DailySitting, format: AppFormatter, clock: Boolean, onIntent: (DailyIntent) -> Unit) {
    if (clock) {
        RowList(inSheet = true) {
            ListRow(
                title = format.clockAt(sitting.minute),
                trailing = RowTrailing.Chevron,
                onClick = { onIntent(DailyIntent.Time.Choose) },
            )
        }
    } else {
        Steppers(sitting.minute, format, onIntent)
    }
    if (sitting.time.kind != DailyKind.Own) {
        Button(
            stringResource(Res.string.daily_back_to_sun),
            { onIntent(DailyIntent.Time.BySun) },
            kind = ButtonKind.Text,
        )
    }
}

/** T7's note: an alarm needs a leave that is given in the phone's settings; until then a notification comes. */
@Composable
internal fun ExactNote(leaves: DailyLeaves, modifier: Modifier = Modifier) = WarningNote(
    title = stringResource(Res.string.daily_exact_title),
    text = stringResource(Res.string.daily_exact_line),
    action = stringResource(Res.string.daily_exact_action),
    onAction = leaves.allowExact,
    modifier = modifier,
)

/** A part's label in a sheet: a heading for a screen reader. */
@Composable
private fun Label(text: String) = BasicText(
    text,
    style = AppTheme.text.label.copy(color = AppTheme.colors.text),
    modifier = Modifier.padding(top = Space.s4).semantics { heading() },
)

/** The hour and the minute, each a stepper that stops at its ends. */
@Composable
private fun Steppers(minute: Int, format: AppFormatter, onIntent: (DailyIntent) -> Unit) {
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
            value = span.name(format),
            onLess = { onIntent(DailyIntent.Hizb.Step(-1)) }.takeIf { span.number > 1 },
            onMore = { onIntent(DailyIntent.Hizb.Step(1)) }.takeIf { span.number < DailyRules.HIZBS },
            lessLabel = stringResource(Res.string.daily_less_hizb),
            moreLabel = stringResource(Res.string.daily_more_hizb),
            line = stringResource(Res.string.daily_place_at, span.surahName, format.digits(span.firstPage)),
        )
        Button(
            stringResource(Res.string.daily_start_here),
            { onIntent(DailyIntent.Hizb.Start) },
            Modifier.fillMaxWidth(),
        )
    }
}

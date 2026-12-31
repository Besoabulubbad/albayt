package app.albayt.feature.dhikr

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.HizbRing
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.NoticeCard
import app.albayt.core.designsystem.component.ReadingProgress
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarAction
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.DailyCall
import app.albayt.core.domain.DailyDay
import app.albayt.core.domain.DailyKind
import app.albayt.core.domain.DailyRules
import app.albayt.core.domain.DailySitting
import app.albayt.core.domain.HizbSpan
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.localization.place
import app.albayt.core.model.City
import app.albayt.feature.dhikr.resources.Res
import app.albayt.feature.dhikr.resources.daily_begin
import app.albayt.feature.dhikr.resources.daily_call_said
import app.albayt.feature.dhikr.resources.daily_city_choose
import app.albayt.feature.dhikr.resources.daily_city_follows
import app.albayt.feature.dhikr.resources.daily_city_until
import app.albayt.feature.dhikr.resources.daily_failed_title
import app.albayt.feature.dhikr.resources.daily_finished
import app.albayt.feature.dhikr.resources.daily_first_line
import app.albayt.feature.dhikr.resources.daily_first_note
import app.albayt.feature.dhikr.resources.daily_hizb
import app.albayt.feature.dhikr.resources.daily_khatma
import app.albayt.feature.dhikr.resources.daily_next_hizb
import app.albayt.feature.dhikr.resources.daily_next_hizb_alone
import app.albayt.feature.dhikr.resources.daily_next_title
import app.albayt.feature.dhikr.resources.daily_no_count
import app.albayt.feature.dhikr.resources.daily_no_leave
import app.albayt.feature.dhikr.resources.daily_of_all
import app.albayt.feature.dhikr.resources.daily_read_next
import app.albayt.feature.dhikr.resources.daily_recommend
import app.albayt.feature.dhikr.resources.daily_times
import app.albayt.feature.dhikr.resources.daily_title
import app.albayt.feature.dhikr.resources.daily_today
import app.albayt.feature.dhikr.resources.dhikr_back
import app.albayt.feature.dhikr.resources.live_retry
import org.jetbrains.compose.resources.stringResource

/**
 * «تلاوة اليوم» (ADR 0062, docs/specs/screens/daily-reading.md): the board's T0, T1 and T3, which are one page in
 * three moments.
 *
 * - **The first opening (T0)**, until the person's first «ابدأ»: what the reading is, the three recitations with
 *   the time each would be at and how it would call, the city, the recommendation, and «ابدأ» at the foot. Back
 *   sets nothing up.
 * - **The day (T1):** the hizb in hand as a ring of its pages, where it lies, the one filled button, today's
 *   recitations, and «الختمة».
 * - **«أتممت الحزب» (T3)**, after a hizb was finished in the Mushaf: the full ring, what comes next and when, and
 *   the way to read on now.
 *
 * **States:** while the day is read the page is its bar alone; where the Mushaf's parts cannot be read it says so
 * with «أعد المحاولة»; everything else is content. It needs no network, no account and no place.
 *
 * With [still] the sheets come without moving, as with reduced motion.
 */
@Composable
fun DailyScreen(
    state: DailyUiState,
    onIntent: (DailyIntent) -> Unit,
    modifier: Modifier = Modifier,
    leaves: DailyLeaves = DailyLeaves(),
    still: Boolean = false,
) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    val day = state.day
    val settled = day != null && day.begun && !state.failed
    Box(modifier.fillMaxSize().background(AppTheme.colors.bg)) {
        Column {
            TopBar(
                title = stringResource(Res.string.daily_title),
                back = TopBarBack(stringResource(Res.string.dhikr_back)) { onIntent(DailyIntent.Back) },
                actions = listOfNotNull(
                    TopBarAction(
                        icon = AppIcon.Adjust,
                        label = stringResource(Res.string.daily_times),
                        onClick = { onIntent(DailyIntent.OpenTimes) },
                    ).takeIf { settled },
                ),
            )
            when {
                state.failed -> DailyFailed(onIntent)
                day == null -> Unit
                !day.begun -> FirstOpening(state, day, format, leaves, onIntent)
                else -> Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Space.s24),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val finished = state.finished
                    if (finished != null) {
                        Finished(state, finished, day, format, onIntent)
                    } else {
                        Day(day, format, leaves, onIntent)
                    }
                }
            }
        }
        DailySheets(state, format, leaves, still, onIntent)
    }
}

/** The Mushaf's parts could not be read: the one thing the reading cannot do without. */
@Composable
internal fun DailyFailed(onIntent: (DailyIntent) -> Unit) = NoticeCard(
    title = stringResource(Res.string.daily_failed_title),
    text = "",
    modifier = Modifier.padding(horizontal = Space.screenGutter, vertical = Space.s12),
    action = stringResource(Res.string.live_retry),
    onAction = { onIntent(DailyIntent.Retry) },
)

/** T0. The words scroll; «ابدأ» and its line stay at the foot. */
@Composable
private fun ColumnScope.FirstOpening(
    state: DailyUiState,
    day: DailyDay,
    format: AppFormatter,
    leaves: DailyLeaves,
    onIntent: (DailyIntent) -> Unit,
) {
    val body = AppTheme.text.body.copy(color = AppTheme.colors.text)
    val words = Modifier.padding(horizontal = Space.s20)
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        BasicText(stringResource(Res.string.daily_first_line), words.padding(top = Space.s8, bottom = Space.s12), body)
        RowList {
            day.sittings.forEach { sitting ->
                val name = sitting.name(format)
                val call = stringResource(sitting.call(leaves.alarms).word())
                ListRow(
                    title = name,
                    subtitle = format.parts(
                        listOfNotNull(
                            format.clockAt(sitting.minute),
                            sitting.time.kind.follows()?.let { stringResource(it) },
                        ),
                    ),
                    icon = sitting.time.kind.mark(),
                    trailing = RowTrailing.Button(
                        label = call,
                        onClick = {
                            onIntent(DailyIntent.NextCall(sitting.time.id, leaves.alarms, leaves.notifications))
                        },
                        icon = AppIcon.Reminders,
                        said = stringResource(Res.string.daily_call_said, name, call),
                    ),
                    onClick = { onIntent(DailyIntent.OpenTime(sitting.time.id)) },
                )
            }
            CityRow(state.city, day, format, stringResource(Res.string.daily_city_follows), onIntent)
        }
        BasicText(stringResource(Res.string.daily_recommend), words.padding(vertical = Space.s12), body)
    }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter).padding(top = Space.s8, bottom = Space.s16),
        verticalArrangement = Arrangement.spacedBy(Space.s8),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Button(
            stringResource(Res.string.daily_begin),
            { onIntent(DailyIntent.Begin(leaves.notifications)) },
            Modifier.fillMaxWidth(),
        )
        BasicText(
            stringResource(Res.string.daily_first_note),
            style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted, textAlign = TextAlign.Center),
        )
    }
}

/**
 * The city's row: its name over [line], or «اختر مدينتك» over the three fixed times the recitations keep until
 * then. It opens the page where the city is chosen.
 */
@Composable
internal fun CityRow(
    city: City?,
    day: DailyDay,
    format: AppFormatter,
    line: String,
    onIntent: (DailyIntent) -> Unit,
) {
    val fixed = listOf(DailyKind.Dawn, DailyKind.Morning, DailyKind.Evening).map {
        format.clockAt(DailyRules.fixed(it))
    }
    val chosen = city?.takeIf { day.hasCity }?.run { format.place(name, latinName) }
    ListRow(
        title = chosen ?: stringResource(Res.string.daily_city_choose),
        subtitle = if (chosen != null) {
            line
        } else {
            stringResource(Res.string.daily_city_until, fixed[0], fixed[1], fixed[2])
        },
        icon = AppIcon.Location,
        trailing = RowTrailing.Chevron,
        onClick = { onIntent(DailyIntent.OpenCity) },
    )
}

/** T1. */
@Composable
private fun Day(
    day: DailyDay,
    format: AppFormatter,
    leaves: DailyLeaves,
    onIntent: (DailyIntent) -> Unit,
) {
    HizbRing(
        name = day.hizb.name(format),
        progress = day.progress(format),
        read = day.read,
        pages = day.hizb.pages,
        modifier = Modifier.padding(top = Space.s12),
    )
    BasicText(
        day.hizb.where(format),
        Modifier.padding(horizontal = Space.s20).padding(top = Space.s12),
        AppTheme.text.meta.copy(color = AppTheme.colors.textMuted, textAlign = TextAlign.Center),
    )
    Button(
        day.action(format),
        { onIntent(DailyIntent.Read) },
        Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter).padding(top = Space.s16),
    )
    SectionHeader(stringResource(Res.string.daily_today), Modifier.padding(top = Space.s16))
    RowList {
        day.sittings.filter { it.time.on || it.read }.forEach { sitting ->
            ListRow(
                title = sitting.name(format),
                subtitle = format.clockAt(sitting.minute).takeIf { sitting.time.kind != DailyKind.Own },
                icon = sitting.time.kind.mark(),
                trailing = sitting.end(format, leaves),
                onClick = { onIntent(DailyIntent.OpenTime(sitting.time.id)) },
            )
        }
    }
    SectionHeader(
        stringResource(Res.string.daily_khatma),
        Modifier.padding(top = Space.s16),
        value = stringResource(
            Res.string.daily_of_all,
            format.digits(day.hizb.number),
            format.digits(DailyRules.HIZBS),
        ),
    )
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.s20).padding(top = Space.s8)) {
        // Of the sixty, the ones that are behind: the hizb in hand is not one of them yet.
        ReadingProgress((day.hizb.number - 1).toFloat() / DailyRules.HIZBS)
        BasicText(
            stringResource(Res.string.daily_no_count),
            Modifier.padding(top = Space.s8),
            AppTheme.text.caption.copy(color = AppTheme.colors.textMuted),
        )
    }
}

/**
 * A row's end on the day: the tick with the hizb that was read in it; otherwise how it calls, as a mark (a bell,
 * an alarm clock, or nothing), and «بلا إذن الإشعارات» where the phone does not let it. Nothing marks a recitation
 * that was not read.
 */
@Composable
private fun DailySitting.end(format: AppFormatter, leaves: DailyLeaves): RowTrailing {
    val read = hizbRead
    val call = call(leaves.alarms)
    return when {
        read != null -> RowTrailing.Mark(AppIcon.Done, stringResource(Res.string.daily_hizb, format.digits(read)))
        call == DailyCall.None -> RowTrailing.None
        !leaves.notifications -> RowTrailing.Value(stringResource(Res.string.daily_no_leave))
        call == DailyCall.Alarm -> RowTrailing.Mark(AppIcon.Alarm, null)
        else -> RowTrailing.Mark(AppIcon.Reminders, null)
    }
}

/** T3. */
@Composable
private fun Finished(
    state: DailyUiState,
    finished: HizbSpan,
    day: DailyDay,
    format: AppFormatter,
    onIntent: (DailyIntent) -> Unit,
) {
    val colors = AppTheme.colors
    HizbRing(
        name = finished.name(format),
        progress = finished.whole(format),
        read = finished.pages,
        pages = finished.pages,
        modifier = Modifier.padding(top = Space.s12),
    )
    BasicText(
        stringResource(Res.string.daily_finished, format.digits(finished.number)),
        Modifier.padding(horizontal = Space.s20).padding(top = Space.s12).semantics { heading() },
        AppTheme.text.title.copy(color = colors.text, textAlign = TextAlign.Center),
    )
    BasicText(
        finished.ayahs(format),
        Modifier.padding(horizontal = Space.s20).padding(top = Space.s4),
        AppTheme.text.meta.copy(color = colors.textMuted, textAlign = TextAlign.Center),
    )
    val upcoming = state.upcoming
    RowList(Modifier.padding(top = Space.s16)) {
        if (upcoming != null) {
            ListRow(
                title = stringResource(Res.string.daily_next_title),
                subtitle = upcoming.words(format),
                icon = upcoming.sitting.time.kind.mark(),
            )
        }
        ListRow(
            title = day.hizb.name(format),
            subtitle = stringResource(
                if (upcoming != null) Res.string.daily_next_hizb else Res.string.daily_next_hizb_alone,
                format.digits(day.hizb.firstPage),
            ),
            icon = AppIcon.Quran,
        )
    }
    Button(
        stringResource(Res.string.daily_read_next, format.digits(day.hizb.number)),
        { onIntent(DailyIntent.Read) },
        Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter).padding(top = Space.s16),
        kind = ButtonKind.Secondary,
    )
}

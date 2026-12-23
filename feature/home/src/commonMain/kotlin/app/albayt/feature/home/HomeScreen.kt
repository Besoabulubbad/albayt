package app.albayt.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.Card
import app.albayt.core.designsystem.component.DayState
import app.albayt.core.designsystem.component.MoonRow
import app.albayt.core.designsystem.component.MoonRowState
import app.albayt.core.designsystem.component.ScopeTileItem
import app.albayt.core.designsystem.component.SearchEntry
import app.albayt.core.designsystem.component.SectionTiles
import app.albayt.core.designsystem.component.TilawaCard
import app.albayt.core.designsystem.component.TilawaCardState
import app.albayt.core.designsystem.component.WeekDay
import app.albayt.core.designsystem.component.WeekStrip
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Layout
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.MoonToday
import app.albayt.core.domain.ReadingWeek
import app.albayt.core.domain.TilawaToday
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.MoonPhaseName
import app.albayt.core.navigation.LocalScrollToTop
import app.albayt.core.ui.Plural
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.pluralString
import app.albayt.feature.home.resources.Res
import app.albayt.feature.home.resources.home_moon_age_few
import app.albayt.feature.home.resources.home_moon_age_many
import app.albayt.feature.home.resources.home_moon_age_one
import app.albayt.feature.home.resources.home_moon_age_other
import app.albayt.feature.home.resources.home_moon_age_two
import app.albayt.feature.home.resources.home_moon_age_zero
import app.albayt.feature.home.resources.home_moon_lit
import app.albayt.feature.home.resources.home_moon_new_in_few
import app.albayt.feature.home.resources.home_moon_new_in_many
import app.albayt.feature.home.resources.home_moon_new_in_one
import app.albayt.feature.home.resources.home_moon_new_in_other
import app.albayt.feature.home.resources.home_moon_new_in_two
import app.albayt.feature.home.resources.home_moon_new_in_zero
import app.albayt.feature.home.resources.home_moon_title
import app.albayt.feature.home.resources.home_phase_first_quarter
import app.albayt.feature.home.resources.home_phase_full
import app.albayt.feature.home.resources.home_phase_last_quarter
import app.albayt.feature.home.resources.home_phase_new
import app.albayt.feature.home.resources.home_phase_waning_crescent
import app.albayt.feature.home.resources.home_phase_waning_gibbous
import app.albayt.feature.home.resources.home_phase_waxing_crescent
import app.albayt.feature.home.resources.home_phase_waxing_gibbous
import app.albayt.feature.home.resources.home_retry
import app.albayt.feature.home.resources.home_search
import app.albayt.feature.home.resources.home_section_diyaa
import app.albayt.feature.home.resources.home_section_error
import app.albayt.feature.home.resources.home_section_furqan
import app.albayt.feature.home.resources.home_section_study
import app.albayt.feature.home.resources.home_soon
import app.albayt.feature.home.resources.home_tilawa_continue
import app.albayt.feature.home.resources.home_tilawa_finished
import app.albayt.feature.home.resources.home_tilawa_next
import app.albayt.feature.home.resources.home_tilawa_not_started
import app.albayt.feature.home.resources.home_tilawa_overline
import app.albayt.feature.home.resources.home_tilawa_place
import app.albayt.feature.home.resources.home_tilawa_portion
import app.albayt.feature.home.resources.home_tilawa_read_few
import app.albayt.feature.home.resources.home_tilawa_read_many
import app.albayt.feature.home.resources.home_tilawa_read_one
import app.albayt.feature.home.resources.home_tilawa_read_other
import app.albayt.feature.home.resources.home_tilawa_read_two
import app.albayt.feature.home.resources.home_tilawa_read_zero
import app.albayt.feature.home.resources.home_tilawa_start
import app.albayt.feature.home.resources.home_week_days_few
import app.albayt.feature.home.resources.home_week_days_many
import app.albayt.feature.home.resources.home_week_days_one
import app.albayt.feature.home.resources.home_week_days_other
import app.albayt.feature.home.resources.home_week_days_two
import app.albayt.feature.home.resources.home_week_days_zero
import app.albayt.feature.home.resources.home_week_empty
import app.albayt.feature.home.resources.home_week_hours
import app.albayt.feature.home.resources.home_week_letters
import app.albayt.feature.home.resources.home_week_minutes
import app.albayt.feature.home.resources.home_week_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * الذكر, stateless (design v8 A1 as trimmed by the owner on 2026-12-03): the search entry, the moon row, the تلاوة
 * card, the section tiles, and «وقتك مع القرآن». Each part shows its own loading and error.
 */
@Composable
fun HomeScreen(state: HomeUiState, onIntent: (HomeIntent) -> Unit, modifier: Modifier = Modifier) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    val list = rememberLazyListState()
    val scrollToTop = LocalScrollToTop.current
    LaunchedEffect(scrollToTop) { if (scrollToTop > 0) list.animateScrollToItem(0) }
    LazyColumn(
        state = list,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = Space.s16),
        verticalArrangement = Arrangement.spacedBy(Space.s16),
    ) {
        item { Padded { SearchEntry(stringResource(Res.string.home_search), { onIntent(HomeIntent.OpenSearch) }) } }
        state.moon?.let { moon -> item { Padded { MoonCard(moon, format) { onIntent(HomeIntent.OpenMoon) } } } }
        item { Padded { Tilawa(state.tilawa, format, onIntent) } }
        item { Padded { Sections(onIntent) } }
        state.week?.let { week -> item { Padded { Week(week, format) } } }
    }
}

@Composable
private fun Padded(content: @Composable () -> Unit) {
    Box(Modifier.padding(horizontal = Layout.screenPadding)) { content() }
}

@Composable
private fun MoonCard(moon: MoonToday, format: AppFormatter, onClick: () -> Unit) {
    val title = stringResource(Res.string.home_moon_title, stringResource(phaseName(moon.phase)))
    val details = format.parts(
        stringResource(Res.string.home_moon_lit, format.percent(moon.litPercent)),
        pluralString(MoonAge, moon.ageDays, format.digits(moon.ageDays)),
        pluralString(MoonNewIn, moon.nightsToNewMoon, format.digits(moon.nightsToNewMoon)),
    )
    MoonRow(MoonRowState(title, details, moon.litFraction.toFloat(), moon.waxing), onClick)
}

private fun phaseName(phase: MoonPhaseName): StringResource = when (phase) {
    MoonPhaseName.New -> Res.string.home_phase_new
    MoonPhaseName.WaxingCrescent -> Res.string.home_phase_waxing_crescent
    MoonPhaseName.FirstQuarter -> Res.string.home_phase_first_quarter
    MoonPhaseName.WaxingGibbous -> Res.string.home_phase_waxing_gibbous
    MoonPhaseName.Full -> Res.string.home_phase_full
    MoonPhaseName.WaningGibbous -> Res.string.home_phase_waning_gibbous
    MoonPhaseName.LastQuarter -> Res.string.home_phase_last_quarter
    MoonPhaseName.WaningCrescent -> Res.string.home_phase_waning_crescent
}

@Composable
private fun Tilawa(state: ScreenState<TilawaToday>, format: AppFormatter, onIntent: (HomeIntent) -> Unit) {
    when (state) {
        is ScreenState.Content -> TilawaCard(tilawaCardState(state.data, format), { onIntent(HomeIntent.OpenTilawa) })
        is ScreenState.Error, is ScreenState.Offline -> SectionError(onIntent)
        ScreenState.Loading, ScreenState.Empty -> Unit
    }
}

@Composable
private fun tilawaCardState(tilawa: TilawaToday, format: AppFormatter): TilawaCardState {
    val total = format.digits(tilawa.pageCount)
    val progress = when {
        tilawa.finished -> stringResource(Res.string.home_tilawa_finished)
        !tilawa.started -> stringResource(Res.string.home_tilawa_not_started)
        else -> pluralString(
            TilawaRead,
            tilawa.pagesRead,
            format.digits(tilawa.pagesRead),
            total,
        )
    }
    val action = when {
        tilawa.finished -> stringResource(Res.string.home_tilawa_next)
        tilawa.started -> stringResource(
            Res.string.home_tilawa_continue,
            format.digits(tilawa.page ?: tilawa.firstPage),
        )
        else -> stringResource(Res.string.home_tilawa_start, format.digits(tilawa.hizb))
    }
    return TilawaCardState(
        overline = stringResource(Res.string.home_tilawa_overline),
        reminder = null, // the sun-based reminders are off by default; their time shows once one is on (ADR 0018)
        portion = stringResource(Res.string.home_tilawa_portion, format.digits(tilawa.hizb)),
        place = stringResource(
            Res.string.home_tilawa_place,
            tilawa.surahName,
            format.range(tilawa.firstPage, tilawa.lastPage),
        ),
        progress = progress,
        fraction = tilawa.pagesRead.toFloat() / tilawa.pageCount,
        ringLabel = "${format.digits(tilawa.pagesRead)}/$total",
        action = action,
    )
}

@Composable
private fun Sections(onIntent: (HomeIntent) -> Unit) {
    SectionTiles(
        listOf(
            ScopeTileItem(
                icon = AppIcon.SectionStudy,
                name = stringResource(Res.string.home_section_study),
                onClick = { onIntent(HomeIntent.OpenStudy) },
            ),
            ScopeTileItem(
                icon = AppIcon.SectionDiyaa,
                name = stringResource(Res.string.home_section_diyaa),
                onClick = { onIntent(HomeIntent.OpenDiyaa) },
            ),
            // الفرقان has no content yet (plan: out of scope for the first APK): shown as coming.
            ScopeTileItem(
                icon = AppIcon.SectionFurqan,
                name = stringResource(Res.string.home_section_furqan),
                soon = stringResource(Res.string.home_soon),
            ),
        ),
    )
}

@Composable
private fun Week(week: ReadingWeek, format: AppFormatter) = Column {
    val letters = stringResource(Res.string.home_week_letters).split(' ')
    val minutes = week.totalSeconds / SECONDS_PER_MINUTE
    val total = if (minutes < MINUTES_PER_HOUR) {
        stringResource(Res.string.home_week_minutes, format.digits(minutes))
    } else {
        stringResource(
            Res.string.home_week_hours,
            format.digits(minutes / MINUTES_PER_HOUR),
            format.digits(minutes % MINUTES_PER_HOUR),
        )
    }
    val empty = week.totalSeconds == 0L
    WeekStrip(
        title = stringResource(Res.string.home_week_title),
        total = if (empty) "" else total,
        days = week.days.mapIndexed { index, day ->
            val state = when {
                day.finishedHizb -> DayState.Finished
                day.seconds > 0 -> DayState.Started
                else -> DayState.None
            }
            WeekDay(letters[index], state)
        },
        spoken = if (empty) {
            stringResource(Res.string.home_week_empty)
        } else {
            format.parts(pluralString(WeekDays, week.daysRead, format.digits(week.daysRead)), total)
        },
    )
    // design/COPY.md: before any time is counted, say how it will be.
    if (empty) {
        BasicText(
            stringResource(Res.string.home_week_empty),
            style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
            modifier = Modifier.padding(top = Space.s8),
        )
    }
}

@Composable
private fun SectionError(onIntent: (HomeIntent) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        BasicText(
            stringResource(Res.string.home_section_error),
            style = AppTheme.text.bodyS.copy(color = AppTheme.colors.textMuted),
        )
        Button(stringResource(Res.string.home_retry), { onIntent(HomeIntent.Retry) }, kind = ButtonKind.Secondary)
    }
}

private val MoonAge = Plural(
    Res.string.home_moon_age_zero,
    Res.string.home_moon_age_one,
    Res.string.home_moon_age_two,
    Res.string.home_moon_age_few,
    Res.string.home_moon_age_many,
    Res.string.home_moon_age_other,
)

private val MoonNewIn = Plural(
    Res.string.home_moon_new_in_zero,
    Res.string.home_moon_new_in_one,
    Res.string.home_moon_new_in_two,
    Res.string.home_moon_new_in_few,
    Res.string.home_moon_new_in_many,
    Res.string.home_moon_new_in_other,
)

private val TilawaRead = Plural(
    Res.string.home_tilawa_read_zero,
    Res.string.home_tilawa_read_one,
    Res.string.home_tilawa_read_two,
    Res.string.home_tilawa_read_few,
    Res.string.home_tilawa_read_many,
    Res.string.home_tilawa_read_other,
)

private val WeekDays = Plural(
    Res.string.home_week_days_zero,
    Res.string.home_week_days_one,
    Res.string.home_week_days_two,
    Res.string.home_week_days_few,
    Res.string.home_week_days_many,
    Res.string.home_week_days_other,
)

private const val SECONDS_PER_MINUTE = 60L
private const val MINUTES_PER_HOUR = 60L

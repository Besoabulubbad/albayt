package app.albayt.feature.moon

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.ThemeMode
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.MonthCell
import app.albayt.core.designsystem.component.MonthGrid
import app.albayt.core.designsystem.component.NightCard
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarAction
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.MoonMonth
import app.albayt.core.domain.MoonNight
import app.albayt.core.domain.NightName
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.MonthCount
import app.albayt.feature.moon.resources.Res
import app.albayt.feature.moon.resources.moon_back
import app.albayt.feature.moon.resources.moon_door_month
import app.albayt.feature.moon.resources.moon_month_count
import app.albayt.feature.moon.resources.moon_month_count_full
import app.albayt.feature.moon.resources.moon_month_earlier
import app.albayt.feature.moon.resources.moon_month_later
import app.albayt.feature.moon.resources.moon_month_start
import app.albayt.feature.moon.resources.moon_month_start_crescent
import app.albayt.feature.moon.resources.moon_month_start_full
import app.albayt.feature.moon.resources.moon_night_began
import app.albayt.feature.moon.resources.moon_night_begins
import app.albayt.feature.moon.resources.moon_night_crescent
import app.albayt.feature.moon.resources.moon_night_dark
import app.albayt.feature.moon.resources.moon_night_full
import app.albayt.feature.moon.resources.moon_night_lit
import app.albayt.feature.moon.resources.moon_night_number
import app.albayt.feature.moon.resources.moon_night_quarter
import app.albayt.feature.moon.resources.moon_night_rises
import app.albayt.feature.moon.resources.moon_night_sets
import app.albayt.feature.moon.resources.moon_night_unseen
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * The moon's month, night by night, stateless (design v10 H5): every night with its moon, tonight ringed, five
 * nights named; a tap on a night fills the card under them; the arrows on top go to the month before and after.
 * Always dark, like every moon page.
 *
 * - A night begins at sunset: the card says which evening, and when.
 * - A night's rise and set are those of the moon seen in its dark hours; on a night the moon is never up in the
 *   dark the card says «لا يُرى القمر هذه الليلة».
 * - One line under the card says how the count is made, and that it can differ by a day from the official calendar.
 * - Under it the row «بداية الشهر» says which way the month is counted, and opens the Moon's page of settings,
 *   where that is chosen. It is the same page الإعدادات opens.
 */
@Composable
fun MoonMonthScreen(state: MoonMonthUiState, onIntent: (MoonMonthIntent) -> Unit, modifier: Modifier = Modifier) {
    AppTheme(mode = ThemeMode.Dark) {
        val language = LocalAppLanguage.current
        val format = remember(language) { AppFormatter(language) }
        val month = state.month
        Column(modifier.fillMaxSize().background(AppTheme.colors.bg)) {
            TopBar(
                title = stringResource(month?.let { monthName(it) } ?: Res.string.moon_door_month),
                subtitle = month?.let { nights(it.nights.size, format) },
                back = TopBarBack(stringResource(Res.string.moon_back)) { onIntent(MoonMonthIntent.Back) },
                actions = if (month == null) emptyList() else arrows(month, onIntent),
            )
            // Nothing is drawn before the month is computed; where it cannot be, the page says why.
            if (month != null) Nights(month, state.selected, format, onIntent)
            if (state.noNights) NoNights()
            if (state.unavailable && !state.noNights) NoCity({ onIntent(MoonMonthIntent.Back) })
        }
    }
}

/** The arrows between months: in Arabic the one that points right goes back in time. */
@Composable
private fun arrows(month: MoonMonth, onIntent: (MoonMonthIntent) -> Unit): List<TopBarAction> = listOf(
    TopBarAction(
        icon = AppIcon.Earlier,
        label = stringResource(Res.string.moon_month_earlier),
        onClick = { onIntent(MoonMonthIntent.Earlier) },
        outlined = true,
        enabled = month.earlier != null,
    ),
    TopBarAction(
        icon = AppIcon.Later,
        label = stringResource(Res.string.moon_month_later),
        onClick = { onIntent(MoonMonthIntent.Later) },
        outlined = true,
        enabled = month.later != null,
    ),
)

@Composable
private fun Nights(month: MoonMonth, selected: Int, format: AppFormatter, onIntent: (MoonMonthIntent) -> Unit) {
    val cells = month.nights.map { night ->
        MonthCell(
            number = format.digits(night.night.number),
            lit = night.night.litFraction.toFloat(),
            waxing = night.night.phaseAngle < HALF_TURN,
            spoken = nightTitle(night, format),
            label = night.name?.let { stringResource(nightName(it)) },
            tonight = night.night.number == month.tonight,
        )
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = Space.s14)) {
        MonthGrid(
            cells = cells,
            selected = selected,
            onSelect = { onIntent(MoonMonthIntent.Select(it)) },
            southernSky = month.city.place.latitude < 0,
        )
        month.nights.getOrNull(selected)?.let { night ->
            NightCard(
                title = nightTitle(night, format),
                line = nightBegins(night, month, format),
                facts = nightFacts(night, month, format),
                modifier = Modifier.padding(top = Space.s10),
            )
        }
        BasicText(
            stringResource(
                when (month.count) {
                    MonthCount.Crescent -> Res.string.moon_month_count
                    MonthCount.FullMoon -> Res.string.moon_month_count_full
                },
                month.city.namedWithin(format),
            ),
            style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted),
            modifier = Modifier.padding(start = Space.s20, end = Space.s20, top = Space.s6),
        )
        // The way to the Moon's page of settings, from where the count shows (owner, 26 December 2026): the row
        // says how the month is counted now, and opens the page where that is chosen.
        RowList(Modifier.padding(top = Space.s10)) {
            ListRow(
                title = stringResource(Res.string.moon_month_start),
                subtitle = stringResource(
                    when (month.count) {
                        MonthCount.Crescent -> Res.string.moon_month_start_crescent
                        MonthCount.FullMoon -> Res.string.moon_month_start_full
                    },
                ),
                icon = AppIcon.Settings,
                trailing = RowTrailing.Chevron,
                onClick = { onIntent(MoonMonthIntent.OpenSettings) },
            )
        }
    }
}

/** «الليلة ١٥ ، البدر», or «الليلة ١٤» for a night without a name. */
@Composable
private fun nightTitle(night: MoonNight, format: AppFormatter): String {
    val number = stringResource(Res.string.moon_night_number, format.digits(night.night.number))
    return night.name?.let { format.parts(number, stringResource(nightName(it))) } ?: number
}

/** «بدأت مع غروب الأربعاء ٢٣ ديسمبر ، ٥:٣٧ م»; a night still to come «تبدأ». */
@Composable
private fun nightBegins(night: MoonNight, month: MoonMonth, format: AppFormatter): String {
    val began = night.night.began
    return stringResource(
        if (began <= month.asOf) Res.string.moon_night_began else Res.string.moon_night_begins,
        day(began, month.zone, format, month.asOf),
        format.time(began, month.zone),
    )
}

/** The moon of the night's dark hours, and how much of it is lit as the night begins. */
@Composable
private fun nightFacts(night: MoonNight, month: MoonMonth, format: AppFormatter): List<String> {
    val lit = stringResource(
        Res.string.moon_night_lit,
        format.percent((night.night.litFraction * PERCENT).roundToInt()),
    )
    if (!night.moon.seen) return listOf(stringResource(Res.string.moon_night_unseen), lit)
    return listOfNotNull(
        night.moon.rise?.let { stringResource(Res.string.moon_night_rises, format.time(it.time, month.zone)) },
        night.moon.set?.let { stringResource(Res.string.moon_night_sets, format.time(it.time, month.zone)) },
        lit,
    )
}

private fun nightName(name: NightName): StringResource = when (name) {
    NightName.Crescent -> Res.string.moon_night_crescent
    NightName.FirstQuarter, NightName.LastQuarter -> Res.string.moon_night_quarter
    NightName.Full -> Res.string.moon_night_full
    NightName.Dark -> Res.string.moon_night_dark
}

private const val HALF_TURN = 180.0
private const val PERCENT = 100

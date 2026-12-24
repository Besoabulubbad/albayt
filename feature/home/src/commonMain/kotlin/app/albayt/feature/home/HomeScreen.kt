package app.albayt.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.albayt.core.designsystem.component.HeadAccount
import app.albayt.core.designsystem.component.HeadMoon
import app.albayt.core.designsystem.component.MainHead
import app.albayt.core.designsystem.component.MainRow
import app.albayt.core.designsystem.component.MainSquare
import app.albayt.core.designsystem.component.PlaceMark
import app.albayt.core.designsystem.component.Toast
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.MoonToday
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.HijriMonth
import app.albayt.core.model.MoonPhaseName
import app.albayt.feature.home.resources.Res
import app.albayt.feature.home.resources.home_account
import app.albayt.feature.home.resources.home_app_name
import app.albayt.feature.home.resources.home_dhikr
import app.albayt.feature.home.resources.home_diyaa
import app.albayt.feature.home.resources.home_furqan
import app.albayt.feature.home.resources.home_locked
import app.albayt.feature.home.resources.home_month_april
import app.albayt.feature.home.resources.home_month_august
import app.albayt.feature.home.resources.home_month_december
import app.albayt.feature.home.resources.home_month_dhu_al_hijjah
import app.albayt.feature.home.resources.home_month_dhu_al_qadah
import app.albayt.feature.home.resources.home_month_february
import app.albayt.feature.home.resources.home_month_january
import app.albayt.feature.home.resources.home_month_july
import app.albayt.feature.home.resources.home_month_jumada_al_akhira
import app.albayt.feature.home.resources.home_month_jumada_al_ula
import app.albayt.feature.home.resources.home_month_june
import app.albayt.feature.home.resources.home_month_march
import app.albayt.feature.home.resources.home_month_may
import app.albayt.feature.home.resources.home_month_muharram
import app.albayt.feature.home.resources.home_month_november
import app.albayt.feature.home.resources.home_month_october
import app.albayt.feature.home.resources.home_month_rabi_al_awwal
import app.albayt.feature.home.resources.home_month_rabi_al_thani
import app.albayt.feature.home.resources.home_month_rajab
import app.albayt.feature.home.resources.home_month_ramadan
import app.albayt.feature.home.resources.home_month_safar
import app.albayt.feature.home.resources.home_month_september
import app.albayt.feature.home.resources.home_month_shaban
import app.albayt.feature.home.resources.home_month_shawwal
import app.albayt.feature.home.resources.home_moon
import app.albayt.feature.home.resources.home_night
import app.albayt.feature.home.resources.home_phase_first_quarter
import app.albayt.feature.home.resources.home_phase_full
import app.albayt.feature.home.resources.home_phase_last_quarter
import app.albayt.feature.home.resources.home_phase_new
import app.albayt.feature.home.resources.home_phase_waning_crescent
import app.albayt.feature.home.resources.home_phase_waning_gibbous
import app.albayt.feature.home.resources.home_phase_waxing_crescent
import app.albayt.feature.home.resources.home_phase_waxing_gibbous
import app.albayt.feature.home.resources.home_quran
import app.albayt.feature.home.resources.home_soon
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The main page, stateless (design v10 H1 and H1c): the head, then قُرآن as the one square, then ذِكر, ضِياء and
 * فُرقان as rows. Each is an icon in a circle and a name; nothing else.
 *
 * - [line] is the one line under the head, when something wants the place; the app's shell decides which.
 * - There are no accounts yet, so the head is the visitor's (H1c). Its chip says «حسابي»: the board's «دخول» comes
 *   with sign-in (stage 5), since until then nothing signs in.
 * - ذِكر opens with its own stage (plan, stage 4); until then it is closed like ضِياء and فُرقان, and a tap on a
 *   closed place says «قريبًا» for four seconds.
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    onIntent: (HomeIntent) -> Unit,
    modifier: Modifier = Modifier,
    line: @Composable () -> Unit = {},
) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    val closed = PlaceMark.Locked(stringResource(Res.string.home_locked))
    val openClosed = { onIntent(HomeIntent.OpenClosed) }
    Box(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = Space.s16),
            verticalArrangement = Arrangement.spacedBy(Space.s12),
        ) {
            MainHead(
                title = stringResource(Res.string.home_app_name),
                moon = state.moon?.let { moon ->
                    HeadMoon(
                        lit = moon.litFraction.toFloat(),
                        waxing = moon.waxing,
                        label = stringResource(Res.string.home_moon, stringResource(phaseName(moon.phase))),
                        onClick = { onIntent(HomeIntent.OpenMoon) },
                        southernSky = moon.southernSky,
                    )
                },
                account = HeadAccount.SignIn(stringResource(Res.string.home_account)) {
                    onIntent(HomeIntent.OpenAccount)
                },
                line = state.moon?.let { headLine(it, format) },
            )
            // The one line under the head (an update, a role, the word about usage data), when there is one.
            line()
            MainSquare(stringResource(Res.string.home_quran), AppIcon.Quran, { onIntent(HomeIntent.OpenQuran) })
            MainRow(stringResource(Res.string.home_dhikr), AppIcon.OnAir, openClosed, mark = closed)
            MainRow(stringResource(Res.string.home_diyaa), AppIcon.Diyaa, openClosed, mark = closed)
            MainRow(stringResource(Res.string.home_furqan), AppIcon.Furqan, openClosed, mark = closed)
        }
        if (state.soon) {
            LaunchedEffect(Unit) {
                delay(SOON_MS)
                onIntent(HomeIntent.SoonShown)
            }
            Toast(
                text = stringResource(Res.string.home_soon),
                icon = AppIcon.Locked,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(Space.screenGutter)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

/**
 * The line under the app's name: the night of the month with the month's name where the place is known («الليلة ١٥
 * من رجب»); without a place a night cannot be counted, since it starts at sunset, so the line is the phase's name.
 */
@Composable
private fun headLine(moon: MoonToday, format: AppFormatter): String {
    val night = moon.lunarNight
    val month = moon.lunarMonth
    // Counted from the full moon the month goes by the common calendar's name; by the app's own, the lunar year's.
    val name = moon.commonMonth?.let { COMMON_MONTHS[it - 1] } ?: month?.let { monthName(it) }
    return if (night != null && name != null) {
        stringResource(Res.string.home_night, format.digits(night), stringResource(name))
    } else {
        stringResource(phaseName(moon.phase))
    }
}

/** The month by its known name, with no year: the words the Moon page uses. */
private val COMMON_MONTHS = listOf(
    Res.string.home_month_january,
    Res.string.home_month_february,
    Res.string.home_month_march,
    Res.string.home_month_april,
    Res.string.home_month_may,
    Res.string.home_month_june,
    Res.string.home_month_july,
    Res.string.home_month_august,
    Res.string.home_month_september,
    Res.string.home_month_october,
    Res.string.home_month_november,
    Res.string.home_month_december,
)

private fun monthName(month: HijriMonth): StringResource = when (month) {
    HijriMonth.Muharram -> Res.string.home_month_muharram
    HijriMonth.Safar -> Res.string.home_month_safar
    HijriMonth.RabiAlAwwal -> Res.string.home_month_rabi_al_awwal
    HijriMonth.RabiAlThani -> Res.string.home_month_rabi_al_thani
    HijriMonth.JumadaAlUla -> Res.string.home_month_jumada_al_ula
    HijriMonth.JumadaAlAkhira -> Res.string.home_month_jumada_al_akhira
    HijriMonth.Rajab -> Res.string.home_month_rajab
    HijriMonth.Shaban -> Res.string.home_month_shaban
    HijriMonth.Ramadan -> Res.string.home_month_ramadan
    HijriMonth.Shawwal -> Res.string.home_month_shawwal
    HijriMonth.DhuAlQadah -> Res.string.home_month_dhu_al_qadah
    HijriMonth.DhuAlHijjah -> Res.string.home_month_dhu_al_hijjah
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

/** How long the line «قريبًا» stays. */
private const val SOON_MS = 4_000L

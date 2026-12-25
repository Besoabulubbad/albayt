package app.albayt.feature.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.albayt.core.analytics.LockedPlace
import app.albayt.core.designsystem.component.HeadAccount
import app.albayt.core.designsystem.component.HeadMoon
import app.albayt.core.designsystem.component.MainHead
import app.albayt.core.designsystem.component.MainPage
import app.albayt.core.designsystem.component.MainPlace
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
import app.albayt.feature.home.resources.home_head
import app.albayt.feature.home.resources.home_locked
import app.albayt.feature.home.resources.home_month_dhu_al_hijjah
import app.albayt.feature.home.resources.home_month_dhu_al_qadah
import app.albayt.feature.home.resources.home_month_jumada_al_akhira
import app.albayt.feature.home.resources.home_month_jumada_al_ula
import app.albayt.feature.home.resources.home_month_muharram
import app.albayt.feature.home.resources.home_month_rabi_al_awwal
import app.albayt.feature.home.resources.home_month_rabi_al_thani
import app.albayt.feature.home.resources.home_month_rajab
import app.albayt.feature.home.resources.home_month_ramadan
import app.albayt.feature.home.resources.home_month_safar
import app.albayt.feature.home.resources.home_month_shaban
import app.albayt.feature.home.resources.home_month_shawwal
import app.albayt.feature.home.resources.home_moon
import app.albayt.feature.home.resources.home_moon_night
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
 * فُرقان as rows. Each is an icon in a circle and a name; nothing else. On a short screen (a phone on its side) the
 * square stands beside the rows, so the first screen is whole (Z1); the design system's `MainPage` lays it out.
 *
 * - [line] is the one line under the head, when something wants the place; the app's shell decides which.
 * - There are no accounts yet, so the head is the visitor's (H1c). Its chip says «حسابي»: the board's «دخول» comes
 *   with sign-in (stage 5), since until then nothing signs in.
 * - ذِكر is open, as the board's H1 draws it: its name in `text` and nothing at its row's end. It opens the ذِكر page
 *   (W2c).
 * - ضِياء and فُرقان are closed, with a lock, and a tap on either says «قريبًا» for four seconds.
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
    val openClosed = { place: LockedPlace -> { onIntent(HomeIntent.OpenClosed(place)) } }
    val openQuran = { onIntent(HomeIntent.OpenQuran) }
    Box(modifier.fillMaxSize()) {
        MainPage(
            head = {
                MainHead(
                    title = stringResource(Res.string.home_app_name),
                    moon = state.moon?.let { moon ->
                        HeadMoon(
                            lit = moon.litFraction.toFloat(),
                            waxing = moon.waxing,
                            label = headSpoken(moon, format),
                            onClick = { onIntent(HomeIntent.OpenMoon) },
                            southernSky = moon.southernSky,
                        )
                    },
                    account = HeadAccount.SignIn(stringResource(Res.string.home_account)) {
                        onIntent(HomeIntent.OpenAccount)
                    },
                    line = state.moon?.let { headLine(it, format) },
                )
            },
            // The one line under the head (an update, a role, the word about usage data), when there is one.
            line = line,
            first = MainPlace(stringResource(Res.string.home_quran), AppIcon.Quran, openQuran),
            others = listOf(
                MainPlace(stringResource(Res.string.home_dhikr), AppIcon.OnAir, { onIntent(HomeIntent.OpenDhikr) }),
                MainPlace(stringResource(Res.string.home_diyaa), AppIcon.Diyaa, openClosed(LockedPlace.Diyaa), closed),
                MainPlace(
                    stringResource(Res.string.home_furqan),
                    AppIcon.Furqan,
                    openClosed(LockedPlace.Furqan),
                    closed,
                ),
            ),
        )
        if (state.soon) {
            LaunchedEffect(Unit) {
                delay(SOON_MS)
                onIntent(HomeIntent.SoonShown)
            }
            // A page that is left while the line shows takes it down, or the line would be there again on return.
            DisposableEffect(Unit) { onDispose { onIntent(HomeIntent.SoonShown) } }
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
private fun headLine(moon: MoonToday, format: AppFormatter): String =
    nightOfTheMonth(moon, format) ?: stringResource(phaseName(moon.phase))

/** «الليلة ١٥ من رجب», or null where the place is not known. */
@Composable
private fun nightOfTheMonth(moon: MoonToday, format: AppFormatter): String? {
    val night = moon.lunarNight
    val month = moon.lunarMonth
    return if (night != null && month != null) {
        stringResource(Res.string.home_night, format.digits(night), stringResource(monthName(month)))
    } else {
        null
    }
}

/**
 * What the head says aloud. The moon, the app's name and the line under it are one button, so a screen reader is
 * told one thing for them: the name, the phase, the night where it is known, and that the button opens the Moon
 * page («البيت ، القمر: بدر ، الليلة ١٥ من ذو الحجة ، افتح صفحة القمر»).
 */
@Composable
private fun headSpoken(moon: MoonToday, format: AppFormatter): String {
    val phase = stringResource(phaseName(moon.phase))
    val night = nightOfTheMonth(moon, format)
    val tonight = if (night == null) {
        stringResource(Res.string.home_moon, phase)
    } else {
        stringResource(Res.string.home_moon_night, phase, night)
    }
    return stringResource(Res.string.home_head, stringResource(Res.string.home_app_name), tonight)
}

/** The month by its known name, with no year: the words the Moon page uses. */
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

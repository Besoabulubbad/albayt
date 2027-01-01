package app.albayt.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.HeadAccount
import app.albayt.core.designsystem.component.HeadMoon
import app.albayt.core.designsystem.component.MainHead
import app.albayt.core.designsystem.component.MainPage
import app.albayt.core.designsystem.component.MainPlace
import app.albayt.core.designsystem.component.PlaceMark
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.domain.MoonToday
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.HijriMonth
import app.albayt.core.model.MoonPhaseName
import app.albayt.core.ui.turn
import app.albayt.feature.home.resources.Res
import app.albayt.feature.home.resources.home_account
import app.albayt.feature.home.resources.home_app_name
import app.albayt.feature.home.resources.home_dhikr
import app.albayt.feature.home.resources.home_head
import app.albayt.feature.home.resources.home_live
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
import app.albayt.feature.home.resources.home_sign_in
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The main page, stateless (design v10 H1 and H1c): the head, then its two places, قُرآن as the one square and ذِكر
 * as the one row under it. Each is an icon in a circle and a name; nothing else. On a short screen (a phone on its
 * side) the square stands beside the row, so the first screen is whole (Z1); the design system's `MainPage` lays it
 * out.
 *
 * The board draws two more rows, ضِياء and فُرقان, closed with a lock. The owner took them off the main page on
 * 25 December 2026 ("remove فرقان و ضياء tabs please keep quran and ذكر"): they are not in the app, nothing on this
 * page is closed, and so nothing here says «قريبًا».
 *
 * - [line] is the one line under the head, when something wants the place; the app's shell decides which.
 * - The head's way to the account follows who is there ([HomeAccount]). In a build with no way to sign in, which is
 *   every published build until the service exists, its chip says «حسابي»: a chip that said «دخول» would not be
 *   true. With a way in it is the board's «دخول» (H1c), and for a signed-in person their circle (H1), which says
 *   «حسابي» aloud.
 * - ذِكر is open, as the board's H1 draws it: its name in `text` and nothing at its row's end. It opens the ذِكر page
 *   (W2c). While a live is on air the row carries «مباشر» with the on-air dot and a stronger outline (H1b), and a
 *   screen reader hears «مباشر» as the row's state; one tap still opens ذِكر, where the live's card is.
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
                        turn = moon.stand?.turn(),
                    )
                },
                account = headAccount(state.account) { onIntent(HomeIntent.OpenAccount) },
                line = state.moon?.let { headLine(it, format) },
            )
        },
        first = MainPlace(stringResource(Res.string.home_quran), AppIcon.Quran, { onIntent(HomeIntent.OpenQuran) }),
        others = listOf(
            MainPlace(
                name = stringResource(Res.string.home_dhikr),
                icon = AppIcon.OnAir,
                onClick = { onIntent(HomeIntent.OpenDhikr) },
                // A live is on air (H1b): «مباشر» with the on-air dot, and the row's stronger outline.
                mark = if (state.liveOnAir) PlaceMark.OnAir(stringResource(Res.string.home_live)) else PlaceMark.None,
            ),
        ),
        modifier = modifier,
        // The one line under the head (an update, a role, the word about usage data), when there is one.
        line = line,
    )
}

@Composable
private fun headAccount(account: HomeAccount, open: () -> Unit): HeadAccount = when (account) {
    HomeAccount.Visitor -> HeadAccount.SignIn(stringResource(Res.string.home_account), open)
    HomeAccount.MaySignIn -> HeadAccount.SignIn(stringResource(Res.string.home_sign_in), open)
    is HomeAccount.Person -> HeadAccount.Initials(
        initials = account.name.orEmpty(),
        label = stringResource(Res.string.home_account),
        picture = account.picture,
        onClick = open,
    )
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

package app.albayt.feature.moon

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import app.albayt.core.designsystem.component.CrescentHorizon
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.FactRow
import app.albayt.core.designsystem.component.HorizonWords
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.CrescentAhead
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.MonthCount
import app.albayt.feature.moon.resources.Res
import app.albayt.feature.moon.resources.moon_back
import app.albayt.feature.moon.resources.moon_crescent_after
import app.albayt.feature.moon.resources.moon_crescent_before
import app.albayt.feature.moon.resources.moon_crescent_hard
import app.albayt.feature.moon.resources.moon_crescent_of
import app.albayt.feature.moon.resources.moon_crescent_remind
import app.albayt.feature.moon.resources.moon_crescent_remind_about
import app.albayt.feature.moon.resources.moon_crescent_rule
import app.albayt.feature.moon.resources.moon_crescent_rule_full
import app.albayt.feature.moon.resources.moon_degrees
import app.albayt.feature.moon.resources.moon_door_crescent
import app.albayt.feature.moon.resources.moon_fact_height
import app.albayt.feature.moon.resources.moon_fact_left
import app.albayt.feature.moon.resources.moon_fact_lit_age
import app.albayt.feature.moon.resources.moon_fact_moonset
import app.albayt.feature.moon.resources.moon_fact_right
import app.albayt.feature.moon.resources.moon_fact_stays
import app.albayt.feature.moon.resources.moon_fact_sunset
import app.albayt.feature.moon.resources.moon_horizon_crescent
import app.albayt.feature.moon.resources.moon_horizon_sunset
import app.albayt.feature.moon.resources.moon_horizon_title
import app.albayt.feature.moon.resources.moon_no_time
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The next crescent, stateless (design v10 H6): which evening to look, and what to expect. The western horizon at
 * sunset drawn to scale, the facts under it, one honest line about seeing it with the evening after, and the evening
 * before, so a person sees why that one is not night 1. Always dark, like every moon page.
 *
 * The app shows the sky, not a ruling: it never says a month has or has not begun for worship. Its reminder joins
 * the page with the reminders (H4c).
 */
@Composable
fun MoonCrescentScreen(
    state: MoonCrescentUiState,
    onIntent: (MoonCrescentIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    AppTheme(mode = ThemeMode.Dark) {
        val language = LocalAppLanguage.current
        val format = remember(language) { AppFormatter(language) }
        val crescent = state.crescent
        Column(modifier.fillMaxSize().background(AppTheme.colors.bg)) {
            TopBar(
                title = if (crescent != null) {
                    stringResource(Res.string.moon_crescent_of, stringResource(monthName(crescent.month)))
                } else {
                    stringResource(Res.string.moon_door_crescent)
                },
                subtitle = crescent?.let {
                    format.parts(
                        evening(it.first.sunset.time, it.zone, format, it.asOf),
                        nightsAway(it.nightsAway, format),
                    )
                },
                back = TopBarBack(stringResource(Res.string.moon_back)) { onIntent(MoonCrescentIntent.Back) },
            )
            if (crescent != null) Evening(crescent, format, state.remind) { onIntent(MoonCrescentIntent.Remind(it)) }
            if (state.noNights) NoNights()
            if (state.unavailable && !state.noNights) NoCity({ onIntent(MoonCrescentIntent.Back) })
        }
    }
}

@Composable
private fun Evening(crescent: CrescentAhead, format: AppFormatter, remind: Boolean?, onRemind: (Boolean) -> Unit) {
    val first = crescent.first
    val zone = crescent.zone
    val degreeWord = stringResource(Res.string.moon_degrees, DIGITS)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = Space.s14),
        verticalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        CrescentHorizon(
            altitude = first.altitude.toFloat(),
            beside = first.azimuthFromSunset.toFloat(),
            tilt = first.tilt.toFloat(),
            words = HorizonWords(
                title = stringResource(Res.string.moon_horizon_title, format.time(first.sunset.time, zone)),
                sunset = stringResource(Res.string.moon_horizon_sunset, degrees(first.sunset.azimuth, format)),
                crescent = stringResource(Res.string.moon_horizon_crescent),
                degrees = { degreeWord.replace(DIGITS, format.digits(it)) },
            ),
        )
        RowList {
            FactRow(stringResource(Res.string.moon_fact_sunset), format.time(first.sunset.time, zone))
            Divider()
            FactRow(
                stringResource(Res.string.moon_fact_moonset),
                first.moonset?.let { format.time(it.time, zone) } ?: stringResource(Res.string.moon_no_time),
            )
            Divider()
            FactRow(
                stringResource(Res.string.moon_fact_stays),
                first.lagMinutes?.let { span(it, format) } ?: stringResource(Res.string.moon_no_time),
            )
            Divider()
            FactRow(stringResource(Res.string.moon_fact_height), fineDegrees(first.altitude, format))
            Divider()
            FactRow(
                stringResource(
                    if (first.azimuthFromSunset <= 0) Res.string.moon_fact_left else Res.string.moon_fact_right,
                ),
                fineDegrees(abs(first.azimuthFromSunset), format),
            )
            Divider()
            FactRow(
                stringResource(Res.string.moon_fact_lit_age),
                format.parts(finePercent(first.litFraction, format), hours(first.ageHours.roundToInt(), format)),
            )
        }
        Seeing(crescent, format)
        // Its reminder: the same one as «ليلة الهلال» on the sheet «نبّهني». Not drawn where the app cannot remind.
        if (remind != null) {
            RowList {
                ListRow(
                    title = stringResource(Res.string.moon_crescent_remind),
                    subtitle = stringResource(Res.string.moon_crescent_remind_about),
                    trailing = reminderSwitch(remind, onRemind),
                )
            }
        }
    }
}

/**
 * The words under the facts: whether the eye may miss it, what the evening after promises, and why the evening
 * before is not night 1.
 */
@Composable
private fun Seeing(crescent: CrescentAhead, format: AppFormatter) {
    val colors = AppTheme.colors
    val zone = crescent.zone
    val after = crescent.after
    val promise = after.lagMinutes?.let { lag ->
        stringResource(
            Res.string.moon_crescent_after,
            evening(after.sunset.time, zone, format, crescent.asOf),
            span(lag, format),
            degrees(after.altitude, format),
        )
    }
    val seeing = listOfNotNull(
        stringResource(Res.string.moon_crescent_hard).takeIf { crescent.hardToSee },
        promise,
    ).joinToString(" ")
    if (seeing.isNotEmpty()) {
        BasicText(
            seeing,
            style = AppTheme.text.meta.copy(color = colors.textMuted),
            modifier = Modifier.padding(horizontal = Space.s20),
        )
    }
    val before = crescent.before
    // Where the moon set before the sun the evening before, that is said; the rule is said always.
    val why = listOfNotNull(
        before.lagMinutes?.takeIf { it < 0 }?.let { lag ->
            stringResource(
                Res.string.moon_crescent_before,
                evening(before.sunset.time, zone, format, crescent.asOf),
                byMinutes(abs(lag).roundToInt(), format),
            )
        },
        // Counted from the full moon, this evening is not night 1: the sentence then says what the crescent is.
        stringResource(
            when (crescent.count) {
                MonthCount.Crescent -> Res.string.moon_crescent_rule
                MonthCount.FullMoon -> Res.string.moon_crescent_rule_full
            },
        ),
    ).joinToString(" ")
    BasicText(
        why,
        style = AppTheme.text.caption.copy(color = colors.textMuted),
        modifier = Modifier.padding(horizontal = Space.s20),
    )
}

/** Stands for the number in the words of a height, which the drawing fills in for each of its lines. */
private const val DIGITS = "#"

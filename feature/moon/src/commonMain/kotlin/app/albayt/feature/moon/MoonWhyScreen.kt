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
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.DrawingCard
import app.albayt.core.designsystem.component.FactRow
import app.albayt.core.designsystem.component.OrbitFromAbove
import app.albayt.core.designsystem.component.OrbitWords
import app.albayt.core.designsystem.component.RoadPart
import app.albayt.core.designsystem.component.RoadWords
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.StarRoad
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.MoonRoad
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.model.MoonPhaseName
import app.albayt.feature.moon.resources.Res
import app.albayt.feature.moon.resources.moon_back
import app.albayt.feature.moon.resources.moon_door_why
import app.albayt.feature.moon.resources.moon_moment_between
import app.albayt.feature.moon.resources.moon_night
import app.albayt.feature.moon.resources.moon_no_time
import app.albayt.feature.moon.resources.moon_sun_moon
import app.albayt.feature.moon.resources.moon_sun_sun
import app.albayt.feature.moon.resources.moon_why_above_title
import app.albayt.feature.moon.resources.moon_why_crescent
import app.albayt.feature.moon.resources.moon_why_daily
import app.albayt.feature.moon.resources.moon_why_daily_value
import app.albayt.feature.moon.resources.moon_why_earth
import app.albayt.feature.moon.resources.moon_why_full
import app.albayt.feature.moon.resources.moon_why_gibbous
import app.albayt.feature.moon.resources.moon_why_half
import app.albayt.feature.moon.resources.moon_why_later
import app.albayt.feature.moon.resources.moon_why_later_value
import app.albayt.feature.moon.resources.moon_why_names
import app.albayt.feature.moon.resources.moon_why_new
import app.albayt.feature.moon.resources.moon_why_quarter
import app.albayt.feature.moon.resources.moon_why_returns
import app.albayt.feature.moon.resources.moon_why_returns_value
import app.albayt.feature.moon.resources.moon_why_road
import app.albayt.feature.moon.resources.moon_why_road_title
import app.albayt.feature.moon.resources.moon_why_sunlight
import app.albayt.feature.moon.resources.moon_why_year
import app.albayt.feature.moon.resources.moon_why_year_value
import org.jetbrains.compose.resources.stringResource

/**
 * Why the moon changes, stateless (design v10 H9), for the person who wants to understand. Two drawings made from
 * tonight's real positions, so they change every night: the sun's light, the earth and the moon seen from above;
 * and the road the sun and the moon travel among the stars, with where each is on it and the angle between them,
 * which is the phase. Four plain facts close the page. Always dark, like every moon page.
 */
@Composable
fun MoonWhyScreen(state: MoonWhyUiState, onIntent: (MoonPageIntent) -> Unit, modifier: Modifier = Modifier) {
    AppTheme(mode = ThemeMode.Dark) {
        val language = LocalAppLanguage.current
        val format = remember(language) { AppFormatter(language) }
        val road = state.road
        Column(modifier.fillMaxSize().background(AppTheme.colors.bg)) {
            TopBar(
                title = stringResource(Res.string.moon_door_why),
                subtitle = road?.night?.let {
                    stringResource(Res.string.moon_night, format.digits(it.number), stringResource(monthName(it)))
                },
                back = TopBarBack(stringResource(Res.string.moon_back)) { onIntent(MoonPageIntent.Back) },
            )
            if (road != null) {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = Space.s14),
                    verticalArrangement = Arrangement.spacedBy(Space.s8),
                ) {
                    FromAbove(road)
                    AmongTheStars(road, format)
                    Facts(road, format)
                    BasicText(
                        stringResource(Res.string.moon_why_names),
                        style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted),
                        modifier = Modifier.padding(horizontal = Space.s20),
                    )
                }
            }
            if (state.unavailable) NoCity({ onIntent(MoonPageIntent.Back) })
        }
    }
}

/** «كما يُرى من فوق»: the lit half always faces the sun; how much of it is seen follows the angle. */
@Composable
private fun FromAbove(road: MoonRoad) {
    val seen = stringResource(
        when (road.phase) {
            MoonPhaseName.Full -> Res.string.moon_why_full
            MoonPhaseName.WaxingGibbous, MoonPhaseName.WaningGibbous -> Res.string.moon_why_gibbous
            MoonPhaseName.FirstQuarter, MoonPhaseName.LastQuarter -> Res.string.moon_why_quarter
            MoonPhaseName.WaxingCrescent, MoonPhaseName.WaningCrescent -> Res.string.moon_why_crescent
            MoonPhaseName.New -> Res.string.moon_why_new
        },
    )
    DrawingCard(
        title = stringResource(Res.string.moon_why_above_title),
        text = stringResource(Res.string.moon_why_half) + " " + seen,
    ) {
        OrbitFromAbove(
            angle = road.phaseAngle.toFloat(),
            words = OrbitWords(
                sunlight = stringResource(Res.string.moon_why_sunlight),
                earth = stringResource(Res.string.moon_why_earth),
                moon = stringResource(Res.string.moon_sun_moon),
            ),
        )
    }
}

/**
 * «طريقه بين النجوم»: the strip, and the sentence that names the group the moon is over, the bright star nearest
 * it, and the group the sun is in. The moon is named by the stretch of the road it stands over, as the strip draws
 * it, also on the nights it strays into a neighbouring group.
 */
@Composable
private fun AmongTheStars(road: MoonRoad, format: AppFormatter) {
    val sky = road.road
    // The angle from the sun to the moon, the shorter way round: what the bracket spans.
    val between = if (road.phaseAngle > HALF_TURN) FULL_TURN - road.phaseAngle else road.phaseAngle
    val sentence = stringResource(
        Res.string.moon_why_road,
        stringResource(groupName(sky.moon.stretch)),
        stringResource(starName(sky.nearestStar.star)),
        degrees(sky.nearestStar.separation, format),
        stringResource(groupName(sky.sun.stretch)),
    )
    DrawingCard(title = stringResource(Res.string.moon_why_road_title), text = sentence) {
        StarRoad(
            parts = sky.stretches.map { stretch ->
                RoadPart(
                    name = stringResource(groupName(stretch.group)),
                    from = stretch.from.toFloat(),
                    to = stretch.to.toFloat(),
                    held = stretch.group == sky.moon.stretch || stretch.group == sky.sun.stretch,
                )
            },
            stars = sky.stars.map { it.longitude.toFloat() },
            sun = sky.sun.longitude.toFloat(),
            moon = sky.moon.longitude.toFloat(),
            words = RoadWords(
                sun = stringResource(Res.string.moon_sun_sun),
                moon = stringResource(Res.string.moon_sun_moon),
                between = stringResource(Res.string.moon_moment_between, degrees(between, format)),
            ),
        )
    }
}

/** Four plain facts that tie it together. */
@Composable
private fun Facts(road: MoonRoad, format: AppFormatter) {
    RowList {
        FactRow(
            stringResource(Res.string.moon_why_daily),
            stringResource(Res.string.moon_why_daily_value, degrees(DAILY_DEGREES, format)),
        )
        Divider()
        FactRow(
            stringResource(Res.string.moon_why_later),
            road.delayMinutes?.let { stringResource(Res.string.moon_why_later_value, span(it, format)) }
                ?: stringResource(Res.string.moon_no_time),
        )
        Divider()
        FactRow(
            stringResource(Res.string.moon_why_returns),
            stringResource(Res.string.moon_why_returns_value, format.digits(SHORT_MONTH), format.digits(LONG_MONTH)),
        )
        Divider()
        FactRow(stringResource(Res.string.moon_why_year), stringResource(Res.string.moon_why_year_value))
    }
}

private const val HALF_TURN = 180.0
private const val FULL_TURN = 360.0

/** The moon's mean way east in a day: a full turn in 27.3 days. */
private const val DAILY_DEGREES = 13.0
private const val SHORT_MONTH = 29
private const val LONG_MONTH = 30

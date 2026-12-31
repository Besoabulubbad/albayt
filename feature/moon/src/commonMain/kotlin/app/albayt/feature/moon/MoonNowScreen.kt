package app.albayt.feature.moon

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.ThemeMode
import app.albayt.core.designsystem.component.CompassRing
import app.albayt.core.designsystem.component.CompassWords
import app.albayt.core.designsystem.component.DialWords
import app.albayt.core.designsystem.component.HeightDial
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.MoonOverCity
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.feature.moon.resources.Res
import app.albayt.feature.moon.resources.moon_back
import app.albayt.feature.moon.resources.moon_compass_east
import app.albayt.feature.moon.resources.moon_compass_north
import app.albayt.feature.moon.resources.moon_compass_south
import app.albayt.feature.moon.resources.moon_compass_west
import app.albayt.feature.moon.resources.moon_now_no_rise
import app.albayt.feature.moon.resources.moon_now_rises
import app.albayt.feature.moon.resources.moon_where_ahead
import app.albayt.feature.moon.resources.moon_where_compass
import app.albayt.feature.moon.resources.moon_where_height
import app.albayt.feature.moon.resources.moon_where_high
import app.albayt.feature.moon.resources.moon_where_in
import app.albayt.feature.moon.resources.moon_where_low
import app.albayt.feature.moon.resources.moon_where_lower
import app.albayt.feature.moon.resources.moon_where_middle
import app.albayt.feature.moon.resources.moon_where_overhead
import app.albayt.feature.moon.resources.moon_where_rise_arrow
import app.albayt.feature.moon.resources.moon_where_title
import app.albayt.feature.moon.resources.moon_where_turn
import app.albayt.feature.moon.resources.moon_where_under
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

/**
 * Where the moon is now, stateless (design v10 H7): which way to turn, and how high to look.
 *
 * - **Which way:** the ring is a compass that turns with the phone. Its arrow points at the moon, so when the arrow
 *   points up the moon is straight ahead. Under it, the direction in words with its degrees. On a phone with no
 *   compass there is no ring, and the words stand alone.
 * - **How high:** a dial from the horizon to the point overhead, the height in degrees, and one sentence that says
 *   it without degrees, since few people can judge them.
 * - **Below the horizon** the page says so, with when and where the moon rises, and the compass points there.
 *
 * Always dark, like every moon page.
 */
@Composable
fun MoonNowScreen(state: MoonNowUiState, onIntent: (MoonNowIntent) -> Unit, modifier: Modifier = Modifier) {
    AppTheme(mode = ThemeMode.Dark) {
        val language = LocalAppLanguage.current
        val format = remember(language) { AppFormatter(language) }
        val sky = state.sky
        Column(modifier.fillMaxSize().background(AppTheme.colors.bg)) {
            TopBar(
                title = stringResource(Res.string.moon_where_title),
                subtitle = if (sky != null && state.asOf != null) {
                    format.parts(format.time(state.asOf, sky.zone), sky.city.namedWithin(format))
                } else {
                    null
                },
                back = TopBarBack(stringResource(Res.string.moon_back)) { onIntent(MoonNowIntent.Back) },
            )
            if (sky != null) {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = Space.s14),
                    verticalArrangement = Arrangement.spacedBy(Space.s8),
                ) {
                    if (sky.up) {
                        WhichWay(sky, state, format)
                        HowHigh(sky, format)
                    } else {
                        Below(sky, state, format)
                    }
                    BasicText(
                        stringResource(Res.string.moon_where_compass),
                        style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted),
                        modifier = Modifier.padding(horizontal = Space.s20),
                    )
                }
            }
            if (state.unavailable) NoCity({ onIntent(MoonNowIntent.Back) })
        }
    }
}

/** The compass with the direction in words under it, and what to do with the arrow. */
@Composable
private fun WhichWay(sky: MoonOverCity, state: MoonNowUiState, format: AppFormatter) {
    val colors = AppTheme.colors
    val heading = state.heading.takeIf { state.compass }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter, vertical = Space.s4),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (heading != null) {
            CompassRing(
                heading = heading,
                target = sky.now.azimuth.toFloat(),
                words = compassWords(),
            )
        }
        BasicText(
            stringResource(
                Res.string.moon_where_in,
                stringResource(directionName(sky.now.azimuth)),
                degrees(sky.now.azimuth, format),
            ),
            style = AppTheme.text.title.copy(color = colors.text, textAlign = TextAlign.Center),
            modifier = Modifier.padding(top = Space.s6).semantics { heading() },
        )
        if (heading != null) {
            val ahead = away(sky.now.azimuth.toFloat(), heading) <= AHEAD
            BasicText(
                stringResource(if (ahead) Res.string.moon_where_ahead else Res.string.moon_where_turn),
                style = AppTheme.text.meta.copy(color = colors.textMuted, textAlign = TextAlign.Center),
                // Said again when it changes, so a person who cannot see the arrow hears that the moon is ahead.
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

/** How far apart two directions are, in degrees, the shorter way round. */
private fun away(first: Float, second: Float): Float {
    val apart = abs(first - second).mod(FULL_TURN)
    return if (apart > FULL_TURN / 2) FULL_TURN - apart else apart
}

/** The dial, the height in degrees, and the same in words a person can follow with their eyes. */
@Composable
private fun HowHigh(sky: MoonOverCity, format: AppFormatter) {
    val colors = AppTheme.colors
    val altitude = sky.now.altitude.coerceAtLeast(0.0)
    FlowRow(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.screenGutter)
            .background(colors.surface, RoundedCornerShape(Radius.card))
            .padding(Space.cardPadding)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Space.s12),
        verticalArrangement = Arrangement.spacedBy(Space.s8),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        HeightDial(altitude.toFloat(), DialWords(degrees(0.0, format), degrees(QUARTER_TURN, format)))
        Column(Modifier.weight(1f)) {
            BasicText(
                stringResource(Res.string.moon_where_height, degrees(altitude, format)),
                style = AppTheme.text.subhead.copy(color = colors.text),
            )
            BasicText(
                stringResource(
                    when {
                        altitude < NEAR_HORIZON -> Res.string.moon_where_low
                        altitude < BELOW_HALF -> Res.string.moon_where_lower
                        altitude < ABOVE_HALF -> Res.string.moon_where_middle
                        altitude < NEAR_OVERHEAD -> Res.string.moon_where_high
                        else -> Res.string.moon_where_overhead
                    },
                ),
                style = AppTheme.text.meta.copy(color = colors.textMuted),
            )
        }
    }
}

/**
 * «تحت الأفق الآن», with when and where it rises. The compass stays: its arrow points to where the moon will come
 * up, so a person can turn to that side of the sky and wait for it.
 */
@Composable
private fun Below(sky: MoonOverCity, state: MoonNowUiState, format: AppFormatter) {
    val colors = AppTheme.colors
    val rise = sky.rise
    val heading = state.heading.takeIf { state.compass && rise != null }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter, vertical = Space.s4),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (heading != null && rise != null) {
            CompassRing(heading = heading, target = rise.azimuth.toFloat(), words = compassWords())
        }
        BasicText(
            stringResource(Res.string.moon_where_under),
            style = AppTheme.text.title.copy(color = colors.text, textAlign = TextAlign.Center),
            modifier = Modifier.padding(top = Space.s6).semantics { heading() },
        )
        BasicText(
            if (rise != null) {
                stringResource(
                    Res.string.moon_now_rises,
                    format.time(rise.time, sky.zone),
                    stringResource(directionName(rise.azimuth)),
                )
            } else {
                stringResource(Res.string.moon_now_no_rise)
            },
            style = AppTheme.text.meta.copy(color = colors.textMuted, textAlign = TextAlign.Center),
        )
        if (heading != null) {
            BasicText(
                stringResource(Res.string.moon_where_rise_arrow),
                style = AppTheme.text.meta.copy(color = colors.textMuted, textAlign = TextAlign.Center),
            )
        }
    }
}

@Composable
private fun compassWords() = CompassWords(
    north = stringResource(Res.string.moon_compass_north),
    east = stringResource(Res.string.moon_compass_east),
    south = stringResource(Res.string.moon_compass_south),
    west = stringResource(Res.string.moon_compass_west),
)

private const val FULL_TURN = 360f
private const val QUARTER_TURN = 90.0

/** Within this many degrees of the top of the phone, the moon is "ahead". */
private const val AHEAD = 10f

// Where one sentence about the height gives way to the next, in degrees. Half way up is 45.
private const val NEAR_HORIZON = 10.0
private const val BELOW_HALF = 40.0
private const val ABOVE_HALF = 50.0
private const val NEAR_OVERHEAD = 75.0

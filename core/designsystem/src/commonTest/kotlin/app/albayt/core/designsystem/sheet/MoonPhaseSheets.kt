package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import app.albayt.core.designsystem.component.MoonPhase
import app.albayt.core.designsystem.component.MoonTurn
import app.albayt.core.designsystem.tokens.BoardMeasure
import app.albayt.core.designsystem.tokens.Space

/** How much is lit, and whether it grows: dark, crescent, half, gibbous, full, and back. */
private val eightPhases = listOf(
    0f to true,
    0.15f to true,
    0.5f to true,
    0.85f to true,
    1f to true,
    0.85f to false,
    0.5f to false,
    0.15f to false,
)

/**
 * The moon's eight phases at the two small sizes the app draws it in: the main page's head (36) and a night of the
 * month (30, without its light); then the head's again as it is seen from the southern half of the world, and a
 * thin moon as it leans from its rise to its set. In the
 * light look and the dark one: the surface shows in the lit part and, faintly, in the unlit one; the edge between
 * them is soft; the light around the moon is there on the dark ground only. The page reads from the right, and the
 * sky does not: waxing, the light is on the right.
 */
@Composable
internal fun MoonPhasesSheet() = Column(
    Modifier.padding(Space.screenGutter),
    verticalArrangement = Arrangement.spacedBy(Space.s32),
) {
    Moons(BoardMeasure.headMoon)
    Moons(BoardMeasure.monthMoon, light = false)
    Moons(BoardMeasure.headMoon, southernSky = true)
    Leaning(BoardMeasure.headMoon)
}

/** A crescent lit from below in the evening, and the same one turned with the sky. */
@Composable
private fun Leaning(size: Dp) = Row(horizontalArrangement = Arrangement.spacedBy(Space.s20)) {
    listOf(45f, 90f, 135f, 180f).forEach { light ->
        MoonPhase(lit = 0.15f, waxing = true, size = size, turn = MoonTurn(north = light - 95f, light = light))
    }
}

/** The same eight at the size of the moon's own page (150). */
@Composable
internal fun MoonPhasesOnThePageSheet() = Column(Modifier.padding(Space.screenGutter)) {
    Moons(BoardMeasure.pageMoon, between = Space.s40)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Moons(size: Dp, light: Boolean = true, southernSky: Boolean = false, between: Dp = Space.s20) = FlowRow(
    horizontalArrangement = Arrangement.spacedBy(between),
    verticalArrangement = Arrangement.spacedBy(between),
) {
    eightPhases.forEach { (lit, waxing) -> MoonPhase(lit, waxing, size, southernSky = southernSky, light = light) }
}

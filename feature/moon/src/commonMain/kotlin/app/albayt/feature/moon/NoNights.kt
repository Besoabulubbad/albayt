package app.albayt.feature.moon

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.feature.moon.resources.Res
import app.albayt.feature.moon.resources.moon_no_nights
import app.albayt.feature.moon.resources.moon_outside_choose
import app.albayt.feature.moon.resources.moon_page_no_city
import org.jetbrains.compose.resources.stringResource

/**
 * A moon page that cannot be computed for the city, far in the north or the south while the sun does not set there:
 * one sentence that says why, in the place of an empty page (the answers, round 4, point 10). It offers nothing to
 * press, since nothing the person does brings a night; the bar's way back is the way on.
 */
@Composable
internal fun NoNights(modifier: Modifier = Modifier) {
    EmptyState(
        title = stringResource(Res.string.moon_no_nights),
        body = null,
        action = null,
        onAction = {},
        modifier = modifier,
    )
}

/**
 * A moon page that is computed for a city, reached while none is chosen: a history brought back, since the Moon
 * page offers no way here without one (docs/specs/errors.md, I9). It says why it is empty, and [onChoose] leads back
 * to the Moon page, where the city is chosen.
 */
@Composable
internal fun NoCity(onChoose: () -> Unit, modifier: Modifier = Modifier) {
    EmptyState(
        title = stringResource(Res.string.moon_page_no_city),
        body = null,
        action = stringResource(Res.string.moon_outside_choose),
        onAction = onChoose,
        modifier = modifier,
    )
}

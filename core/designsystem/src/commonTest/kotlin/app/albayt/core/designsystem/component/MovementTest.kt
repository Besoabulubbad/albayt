package app.albayt.core.designsystem.component

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.TweenSpec
import app.albayt.core.designsystem.tokens.Durations
import app.albayt.core.designsystem.tokens.Easings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class MovementTest {

    @Test
    fun a_movement_takes_the_tokens_time_and_curve() {
        val spec = assertIs<TweenSpec<Float>>(movement<Float>(Durations.fast, Easings.leaving, still = false))
        assertEquals(Durations.fast, spec.durationMillis)
        assertEquals(Easings.leaving, spec.easing)
    }

    @Test
    fun with_less_motion_asked_for_the_value_is_simply_there() {
        assertIs<SnapSpec<Float>>(movement<Float>(Durations.slow, Easings.standard, still = true))
    }
}

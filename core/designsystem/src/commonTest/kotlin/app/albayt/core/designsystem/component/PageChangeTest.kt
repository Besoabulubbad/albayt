package app.albayt.core.designsystem.component

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.ui.unit.LayoutDirection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class PageChangeTest {

    @Test
    fun a_deeper_page_lies_to_the_left_in_arabic_and_to_the_right_otherwise() {
        assertEquals(-STEP, endwards(STEP, LayoutDirection.Rtl))
        assertEquals(STEP, endwards(STEP, LayoutDirection.Ltr))
    }

    @Test
    fun with_reduced_motion_nothing_moves_and_nothing_fades() {
        val change = PageChange(endwards = -STEP, still = true)
        listOf(change.forward(), change.back(), change.backByHand()).forEach { transform ->
            assertEquals(EnterTransition.None, transform.targetContentEnter)
            assertEquals(ExitTransition.None, transform.initialContentExit)
        }
    }

    @Test
    fun otherwise_each_way_has_a_motion_of_its_own() {
        val change = PageChange(endwards = -STEP, still = false)
        listOf(change.forward(), change.back(), change.backByHand()).forEach { transform ->
            assertNotEquals(EnterTransition.None, transform.targetContentEnter)
            assertNotEquals(ExitTransition.None, transform.initialContentExit)
        }
        // Forward, the arriving page moves; back, the leaving one does.
        assertNotEquals(change.forward().targetContentEnter, change.back().targetContentEnter)
        assertNotEquals(change.forward().initialContentExit, change.back().initialContentExit)
    }

    private companion object {
        const val STEP = 48
    }
}

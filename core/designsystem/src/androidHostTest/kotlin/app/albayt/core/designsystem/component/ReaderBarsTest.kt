package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The reader's bars (the board's Q2): the two ends of the line over the page, and the ⋮ that is not always there. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class ReaderBarsTest {

    @get:Rule
    val compose = createComposeRule()

    private var width by mutableStateOf(390.dp)

    @Test
    fun the_two_ends_share_a_line_while_they_fit_and_the_second_goes_under_the_first_when_they_do_not() {
        compose.setContent {
            AppTheme { Box(Modifier.width(width)) { PageHeadLine(SURAH, PLACE) } }
        }
        val beside = Ends()
        assertEquals(beside.surah.top, beside.place.top, "they share a line")
        assertEquals(390.dp - GUTTER, beside.surah.right, "the surah is at the start")
        assertEquals(GUTTER, beside.place.left, "the place is at the end")

        // Too narrow for the two side by side, wide enough for each by itself.
        width = beside.place.right - beside.place.left + GUTTER * 2
        val under = Ends()
        assertEquals(under.surah.bottom, under.place.top, "the place went under the surah")
        assertEquals(width - GUTTER, under.surah.right, "the surah is still at the start")
        assertEquals(GUTTER, under.place.left, "the place is still at the end")
        assertEquals(beside.place.bottom - beside.place.top, under.place.bottom - under.place.top, "on one line")
    }

    @Test
    fun the_menu_is_drawn_only_when_it_opens_something() {
        var menu by mutableStateOf<(() -> Unit)?>(null)
        var opened = 0
        compose.setContent {
            AppTheme {
                ReaderTopBar(LABELS, onBack = {}, onSearch = {}, onMenu = menu)
            }
        }
        compose.onAllNodes(hasContentDescription("إعدادات القراءة")).assertCountEquals(0)
        menu = { opened++ }
        compose.onNodeWithContentDescription("إعدادات القراءة").performClick()
        assertEquals(1, opened)
    }

    @Test
    fun each_control_of_the_bar_is_a_whole_target_and_the_bar_is_as_tall_as_it_says() {
        compose.setContent {
            AppTheme {
                ReaderTopBar(LABELS, onBack = {}, onSearch = {}, onMenu = {})
            }
        }
        listOf("رجوع", "ابحث", "إعدادات القراءة").forEach { label ->
            val box = compose.onNodeWithContentDescription(label).getBoundsInRoot()
            assertTrue(box.right - box.left >= TARGET && box.bottom - box.top >= TARGET, "$label is a target: $box")
        }
        val back = compose.onNodeWithContentDescription("رجوع").getBoundsInRoot()
        assertEquals(ReaderTopBarHeight, back.top + back.bottom, "the bar is its target and its padding, twice")
    }

    /** Where the two ends are now. */
    private inner class Ends {
        val surah: DpRect
        val place: DpRect

        init {
            compose.waitForIdle()
            surah = compose.onNodeWithText(SURAH).getBoundsInRoot()
            place = compose.onNodeWithText(PLACE).getBoundsInRoot()
        }
    }

    private companion object {
        const val SURAH = "سورة المنافقون"
        const val PLACE = "الجزء ٢٨ ، الحزب ٥٦"
        val LABELS = ReaderTopBarLabels(back = "رجوع", search = "ابحث", menu = "إعدادات القراءة")
        val GUTTER = 16.dp
        val TARGET = 48.dp
    }
}

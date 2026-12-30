package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.printToString
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * The pieces of «تلاوة اليوم» (ADR 0062), laid out for real and read from the semantics tree: what a screen reader
 * meets in the hizb in hand, in the reader's bar and on the alarm's page, what each press asks for, and that the
 * drawings (the page marks, the sun) say nothing by themselves.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class DailyReadingPiecesTest {

    @get:Rule
    val compose = createComposeRule()

    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private val polite = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

    @Test
    fun the_hizb_in_hand_says_its_three_lines_and_has_one_button() {
        var pressed = 0
        compose.setContent {
            AppTheme { HizbInHand(HIZB, PAGE, WHERE, read = 3, pages = 10, action = GO_ON, onAction = { pressed++ }) }
        }
        listOf(HIZB, PAGE, WHERE).forEach { compose.onNodeWithText(it).assertExists() }
        compose.onAllNodes(button).fetchSemanticsNodes().let { assertEquals(1, it.size) }
        compose.onNode(hasText(GO_ON) and button).assertHeightIsAtLeast(TOUCH.dp).performClick()
        assertEquals(1, pressed)
    }

    @Test
    fun the_marks_and_the_sun_are_drawings_and_say_nothing() {
        compose.setContent {
            AppTheme {
                Column {
                    PageMarks(read = 3, pages = 10)
                    SunAt.entries.forEach { SunHorizon(it) }
                }
            }
        }
        val said = compose.onRoot().printToString()
        assertFalse("Text" in said || "ContentDescription" in said, said)
    }

    @Test
    fun the_readers_bar_says_its_two_lines_by_itself_when_they_change_and_has_one_button() {
        var stopped = 0
        compose.setContent { AppTheme { ReadingDock(BAR, COUNTS, STOP, onAction = { stopped++ }) } }
        compose.onNode(hasText(BAR) and hasText(COUNTS) and polite).assertExists()
        compose.onNode(hasText(STOP) and button).assertHeightIsAtLeast(TOUCH.dp).performClick()
        assertEquals(1, stopped)
    }

    @Test
    fun the_alarms_page_says_the_time_and_the_hizb_and_each_of_its_three_presses_asks_for_its_own() {
        val asked = mutableListOf<String>()
        compose.setContent {
            AppTheme {
                AlarmPage(
                    AlarmPageWords(TITLE, TIME, LINE, READ, LATER, NOT_NOW),
                    SunAt.Under,
                    onRead = { asked += READ },
                    onLater = { asked += LATER },
                    onNotNow = { asked += NOT_NOW },
                )
            }
        }
        listOf(TITLE, TIME, LINE).forEach { compose.onNodeWithText(it).assertExists() }
        listOf(READ, LATER, NOT_NOW).forEach {
            compose.onNode(hasText(it) and button).assertHeightIsAtLeast(TOUCH.dp).performClick()
        }
        assertEquals(listOf(READ, LATER, NOT_NOW), asked)
    }

    private companion object {
        const val TOUCH = 44
        const val HIZB = "الحزب ٣"
        const val PAGE = "الصفحة ٤ من ١٠"
        const val WHERE = "البقرة ، من الصفحة ٢٢ إلى ٣١"
        const val GO_ON = "تابع من الصفحة ٢٥"
        const val BAR = "الحزب ٣ ، الصفحة ٤ من ١٠"
        const val COUNTS = "تُحسب الصفحة حين تقلبها"
        const val STOP = "توقّف هنا"
        const val TITLE = "تلاوة الفجر"
        const val TIME = "٦:١٠ ص"
        const val LINE = "الحزب ٣ ، البقرة ، من الصفحة ٢٥"
        const val READ = "اقرأ الآن"
        const val LATER = "بعد عشر دقائق"
        const val NOT_NOW = "ليس الآن"
    }
}

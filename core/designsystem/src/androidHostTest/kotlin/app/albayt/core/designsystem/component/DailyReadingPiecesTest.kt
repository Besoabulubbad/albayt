package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.hasContentDescription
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
 * meets in the hizb's ring, in the reader's two bars and on the alarm's page, what each press asks for, and that the
 * drawings (the page marks, the progress bar, the sun) say nothing by themselves.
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
    fun the_ring_is_a_heading_that_says_the_hizb_and_how_far_and_its_dots_say_nothing() {
        compose.setContent { AppTheme { HizbRing(HIZB, PAGE, read = 3, pages = 10) } }
        val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
        compose.onNode(hasText(HIZB) and hasText(PAGE) and heading).assertExists()
        assertEquals(1, compose.onAllNodes(heading).fetchSemanticsNodes().size)
    }

    @Test
    fun the_readings_top_bar_says_its_title_by_itself_and_its_two_presses_ask_for_their_own() {
        val asked = mutableListOf<String>()
        compose.setContent {
            AppTheme {
                ReadingTopBar(
                    TOP,
                    read = 1,
                    pages = 10,
                    labels = ReadingTopBarLabels(BACK, WHOLE),
                    onBack = { asked += BACK },
                    onMenu = { asked += WHOLE },
                )
            }
        }
        compose.onNode(hasText(TOP) and polite).assertExists()
        listOf(BACK, WHOLE).forEach {
            compose.onNode(hasContentDescription(it) and button).assertHeightIsAtLeast(TOUCH.dp).performClick()
        }
        assertEquals(listOf(BACK, WHOLE), asked)
    }

    @Test
    fun the_marks_the_bar_and_the_sun_are_drawings_and_say_nothing() {
        compose.setContent {
            AppTheme {
                Column {
                    PageMarks(read = 3, pages = 10)
                    ReadingProgress(0.4f)
                    SunAt.entries.forEach { SunHorizon(it) }
                    SunHorizon(null)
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
    fun the_alarms_page_is_heard_as_one_sentence_and_each_of_its_three_presses_asks_for_its_own() {
        val asked = mutableListOf<String>()
        compose.setContent {
            AppTheme {
                AlarmPage(
                    words(LATER),
                    SunAt.Under,
                    onRead = { asked += READ },
                    onLater = { asked += LATER },
                    onNotNow = { asked += NOT_NOW },
                )
            }
        }
        compose.onNode(hasContentDescription(SAID) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
            .assertExists()
        listOf(READ, LATER, NOT_NOW).forEach {
            compose.onNode(hasText(it) and button).assertHeightIsAtLeast(ANSWER.dp).performClick()
        }
        assertEquals(listOf(READ, LATER, NOT_NOW), asked)
    }

    @Test
    fun an_alarm_that_cannot_wait_has_two_answers() {
        compose.setContent { AppTheme { AlarmPage(words(later = null), null, {}, {}, {}) } }
        compose.onNodeWithText(LATER).assertDoesNotExist()
        assertEquals(2, compose.onAllNodes(button).fetchSemanticsNodes().size)
        compose.onNode(hasText(NOT_NOW) and button).assertHeightIsAtLeast(ANSWER.dp)
    }

    private fun words(later: String?) =
        AlarmPageWords(OVER, NAME, CLOCK, HALF, HIZB, FROM, SAID, READ, later, NOT_NOW)

    private companion object {
        const val TOUCH = 44
        const val ANSWER = 56
        const val HIZB = "الحزب ٣"
        const val PAGE = "٣ من ١٠ صفحات"
        const val TOP = "تلاوة الصباح ، ٢ من ١٠"
        const val BACK = "رجوع"
        const val WHOLE = "المصحف كاملًا"
        const val BAR = "الحزب ٣ ، بقي ٨ صفحات بعد هذه"
        const val COUNTS = "تُحسب الصفحة حين تقلبها"
        const val STOP = "توقّف هنا"
        const val OVER = "تلاوة اليوم"
        const val NAME = "الفجر"
        const val CLOCK = "٦:٠٨"
        const val HALF = "ص"
        const val FROM = "البقرة ، من الصفحة ٢٢"
        const val SAID = "تلاوة اليوم ، الفجر ، ٦:٠٨ ص ، الحزب ٣ ، البقرة ، من الصفحة ٢٢"
        const val READ = "اقرأ الآن"
        const val LATER = "بعد عشر دقائق"
        const val NOT_NOW = "ليس الآن"
    }
}

package app.albayt.core.designsystem.component

import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.DpRect
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.Measure
import app.albayt.core.model.TextForm
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The index's pieces (the board's Q1) as a person and a screen reader meet them: what stays in place while the list
 * scrolls, on a phone upright and on its side; what a row and a band say; and that a name drawn with the surah-name
 * font is still given as its letters.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IndexTest {

    @get:Rule
    val compose = createComposeRule()

    private var chosen by mutableIntStateOf(0)
    private val opened = mutableListOf<String>()

    /** A page of sixty rows: more than any of the screens here holds. */
    @Composable
    private fun Page() = AppTheme {
        IndexPage(
            head = { TopBar(HEAD) },
            field = { SearchEntry(FIELD, { }) },
            tabs = { IndexTabs(TABS, chosen, { chosen = it }) },
            listState = rememberLazyListState(),
        ) {
            items(ROWS) { row ->
                IndexRow(row, "سطر $row", "تفاصيل", page = row, pageSpoken = "الصفحة $row", onClick = { })
            }
        }
    }

    private fun DpRect.rect() = Rect(left.value, top.value, right.value, bottom.value)
    private fun bounds(text: String): Rect = compose.onNodeWithText(text).getBoundsInRoot().rect()
    private fun scrollToTheLastRow() =
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("سطر ${ROWS.last()}"))

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
    fun on_a_phone_upright_the_head_the_field_and_the_tabs_stay_while_the_list_scrolls() {
        compose.setContent { Page() }
        val before = listOf(HEAD, FIELD, TABS.first()).map(::bounds)
        scrollToTheLastRow()
        compose.onNodeWithText("سطر ${ROWS.last()}").assertIsDisplayed()
        assertEquals(before, listOf(HEAD, FIELD, TABS.first()).map(::bounds), "nothing over the list moved")
        assertTrue(bounds("سطر ${ROWS.last()}").top >= bounds(TABS.first()).bottom, "the rows are under the tabs")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h360dp-land-xxhdpi")
    fun on_a_phone_on_its_side_the_field_gives_way_and_the_tabs_stop_under_the_head() {
        compose.setContent { Page() }
        val head = bounds(HEAD)
        assertTrue(bounds(FIELD).top >= head.bottom, "the field starts under the head")
        scrollToTheLastRow()
        compose.onNodeWithText("سطر ${ROWS.last()}").assertIsDisplayed()
        assertEquals(head, bounds(HEAD), "the head stays")
        assertEquals(0, compose.onAllNodesWithText(FIELD).fetchSemanticsNodes().size, "the field went with the list")
        val tabs = bounds(TABS.first())
        assertEquals(Measure.topBar.value, tabs.top, HAIR, "the tabs stopped right under the head")
        assertTrue(bounds("سطر ${ROWS.last()}").top >= tabs.bottom - HAIR, "the rows pass under the tabs")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
    fun a_tab_says_whether_it_is_the_chosen_one_and_a_tap_chooses_it() {
        compose.setContent { Page() }
        compose.onNodeWithText(TABS[0]).assertIsSelected()
        compose.onNodeWithText(TABS[1]).assertIsNotSelected().performClick()
        compose.onNodeWithText(TABS[1]).assertIsSelected()
        compose.onNodeWithText(TABS[0]).assertIsNotSelected()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
    fun a_row_is_one_button_that_says_its_name_its_details_and_its_page_and_never_a_code_of_the_font() {
        compose.setContent {
            AppTheme {
                IndexRow(
                    number = "٢",
                    title = NAME,
                    details = "٢٨٦ آية",
                    page = "٢",
                    pageSpoken = "الصفحة ٢",
                    onClick = { opened += NAME },
                    // Any font stands for the surah-name font: what is drawn is its code for surah 2.
                    calligraphy = SurahCalligraphy(surah = 2, family = FontFamily.Default),
                )
            }
        }
        val row = compose.onNodeWithText(NAME).fetchSemanticsNode()
        assertEquals(
            listOf(NAME, "٢٨٦ آية", "الصفحة ٢"),
            row.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text },
            "the number in the circle is not read, and the page is read as a page",
        )
        assertEquals(0, compose.onAllNodes(privateUse, useUnmergedTree = true).fetchSemanticsNodes().size)
        compose.onNodeWithText(NAME).performClick()
        assertEquals(listOf(NAME), opened)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
    fun a_surah_s_name_is_drawn_in_the_form_chosen_for_quran_text_and_reads_the_same_in_each() {
        var form by mutableStateOf(TextForm.Printed)
        compose.setContent {
            AppTheme(textForm = form) {
                IndexRow(
                    number = "٢",
                    title = NAME,
                    details = "٢٨٦ آية",
                    page = "٢",
                    pageSpoken = "الصفحة ٢",
                    onClick = { },
                    calligraphy = SurahCalligraphy(surah = 2, family = FontFamily.Default),
                )
            }
        }
        // A text that is drawn from its own letters can be asked how it laid them out; a font's code cannot.
        fun drawnAsLetters() = compose.onAllNodes(hasText(NAME), useUnmergedTree = true).fetchSemanticsNodes()
            .any { SemanticsActions.GetTextLayoutResult in it.config }
        TextForm.entries.forEach { chosen ->
            form = chosen
            compose.waitForIdle()
            assertEquals(chosen != TextForm.Printed, drawnAsLetters(), "$chosen")
            val read = compose.onNodeWithText(NAME).fetchSemanticsNode().config[SemanticsProperties.Text]
            assertEquals(listOf(NAME, "٢٨٦ آية", "الصفحة ٢"), read.map { it.text }, "$chosen: a screen reader")
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
    fun a_band_is_a_heading_that_says_its_juz_and_its_page() {
        compose.setContent { AppTheme { JuzBand("الجزء ٢", page = "٢٢", pageSpoken = "الصفحة ٢٢") } }
        val band = compose.onNodeWithText("الجزء ٢").fetchSemanticsNode()
        assertTrue(SemanticsProperties.Heading in band.config)
        assertEquals(
            listOf("الجزء ٢", "الصفحة ٢٢"),
            band.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text },
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
    fun a_quarter_s_row_says_its_pie_in_words_then_where_it_begins_and_its_page() {
        compose.setContent {
            AppTheme {
                QuarterRow(
                    part = 1,
                    hizb = "١٩",
                    partSpoken = "ربع الحزب ١٩",
                    title = QUARTER,
                    page = "١٨٤",
                    pageSpoken = "الصفحة ١٨٤",
                    onClick = { opened += QUARTER },
                )
            }
        }
        val row = compose.onNodeWithText(QUARTER).fetchSemanticsNode()
        assertEquals(
            listOf("ربع الحزب ١٩", QUARTER, "الصفحة ١٨٤"),
            row.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text },
        )
        compose.onNodeWithText(QUARTER).performClick()
        assertEquals(listOf(QUARTER), opened)
    }

    /** A node that gives a screen reader a code of the fonts' private block. */
    private val privateUse = SemanticsMatcher("gives a private-use code") { node ->
        val said = node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } +
            node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
        said.any { text -> text.any { it in ''..'' } }
    }

    private companion object {
        const val HEAD = "قُرآن"
        const val FIELD = "ابحث"
        const val NAME = "البقرة"
        const val QUARTER = "الأنفال ، الآية ٦١"
        val TABS = listOf("سورة", "الجزء")
        val ROWS = (1..60).map { it.toString() }
        const val HAIR = 0.5f
    }
}

package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.person.PersonPictures
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Where a person chooses their picture (design v10 A1c), laid out for real on the narrowest phone and read from the
 * semantics tree, against the design's own list (`design/v10/brand/avatars/avatars.json`): the groups by their
 * names and in their order, each picture by the plain name a screen reader says for it, which choice is marked,
 * what a press reports, and how large a cell is to touch.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
class PicturePickerTest {

    @get:Rule
    val compose = createComposeRule()

    private var chosen by mutableStateOf<Int?>(null)
    private var scale by mutableFloatStateOf(1f)
    private val reported = mutableListOf<Int?>()

    /** The design's list: each group's name with its pictures' spoken names, in the file's order. */
    private val design: List<Pair<String, List<String>>> = run {
        val file = generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, "design/v10/brand/avatars/avatars.json") }
            .first { it.exists() }
        val named = Regex("\"id\":\\s*\"([^\"]+)\",\\s*\"ar\":\\s*\"([^\"]+)\"(,\\s*\"pictures\")?")
        val groups = mutableListOf<Pair<String, MutableList<String>>>()
        named.findAll(file.readText()).forEach { match ->
            val (_, spoken, group) = match.destructured
            if (group.isNotEmpty()) groups += spoken to mutableListOf() else groups.last().second += spoken
        }
        groups
    }
    private val names: List<String> = design.flatMap { it.second }

    private fun show() = compose.setContent {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
            AppTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    PicturePicker(SALMA, chosen, { reported += it }, LETTER_TITLE, LETTER_LINE)
                }
            }
        }
    }

    private val radio = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
    private fun choices() = compose.onAllNodes(radio)
    private fun picture(number: Int) = compose.onNode(hasContentDescription(names[number - 1]) and radio)
    private fun letter() = compose.onNode(hasText(LETTER_TITLE) and hasText(LETTER_LINE) and radio)

    /** Where a node is laid out, in dp, also where the page's scroll has it out of sight. */
    private fun SemanticsNode.place(): Rect {
        val pixels = layoutInfo.density.density
        val left = positionInRoot.x / pixels
        val top = positionInRoot.y / pixels
        return Rect(left, top, left + size.width / pixels, top + size.height / pixels)
    }

    @Test
    fun the_designs_list_is_read_whole() {
        assertEquals(listOf("رجال", "نساء", "صغار", "من الطبيعة"), design.map { it.first })
        assertEquals(listOf(8, 12, 4, 12), design.map { it.second.size })
        assertEquals(PersonPictures.COUNT, names.toSet().size, "36 names, no two alike")
    }

    @Test
    fun the_picker_offers_the_letter_then_every_picture_by_the_designs_name_under_its_groups_name() {
        show()
        val nodes = choices().fetchSemanticsNodes()
        assertEquals(1 + PersonPictures.COUNT, nodes.size, "the letter and the 36 pictures")
        val said = nodes.drop(1).map { it.config[SemanticsProperties.ContentDescription].single() }
        assertEquals(names, said, "each picture says the design's name for it, in the design's order")

        val headings = compose.onAllNodes(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading),
        ).fetchSemanticsNodes()
        assertEquals(design.map { it.first }, headings.map { it.config[SemanticsProperties.Text].single().text })
        // Each group's pictures stand under its own name and over the next one's.
        var from = 1
        design.forEachIndexed { index, (_, pictures) ->
            val under = headings[index].place().bottom
            val over = headings.getOrNull(index + 1)?.place()?.top ?: Float.MAX_VALUE
            nodes.subList(from, from + pictures.size).forEach { cell ->
                assertTrue(cell.place().top >= under - HAIR && cell.place().bottom <= over + HAIR, "group ${index + 1}")
            }
            from += pictures.size
        }
        // Nothing is written under a picture: the only words are the letter's row and the four names.
        val words = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
            .fetchSemanticsNodes().flatMap { node -> node.config[SemanticsProperties.Text].map { it.text } }
        assertEquals((listOf("س", LETTER_TITLE, LETTER_LINE) + design.map { it.first }).sorted(), words.sorted())
    }

    @Test
    fun until_a_picture_is_chosen_the_letter_is_the_choice_and_so_it_is_for_a_number_no_picture_has() {
        show()
        for (none in listOf(null, 0, PersonPictures.COUNT + 1)) {
            chosen = none
            compose.onAllNodes(isSelected()).assertCountEquals(1)
            letter().assert(isSelected())
        }
    }

    @Test
    fun the_chosen_picture_is_the_one_marked_and_no_other() {
        show()
        for (number in listOf(1, 14, PersonPictures.COUNT)) {
            chosen = number
            compose.onAllNodes(isSelected()).assertCountEquals(1)
            picture(number).assert(isSelected())
            assertEquals(false, letter().fetchSemanticsNode().config.getOrNull(SemanticsProperties.Selected))
        }
    }

    @Test
    fun a_press_reports_the_pictures_number_and_the_letters_row_gives_the_choice_back() {
        show()
        PersonPictures.numbers.forEach { number ->
            picture(number).performScrollTo().assertHasClickAction().performClick()
        }
        assertEquals(PersonPictures.numbers.toList<Int?>(), reported, "each cell reports its own number")
        reported.clear()
        letter().performScrollTo().performClick()
        assertEquals(listOf<Int?>(null), reported)
    }

    @Test
    fun the_pictures_stand_four_in_a_row_each_in_a_cell_of_64_at_least_at_every_text_size() {
        show()
        for (text in listOf(1f, MID_TEXT, LARGEST_TEXT)) {
            scale = text
            val cells = choices().fetchSemanticsNodes().drop(1).map { it.place() }
            cells.forEachIndexed { index, cell ->
                assertTrue(cell.height >= CELL - HAIR, "at $text, picture ${index + 1}: $cell")
                assertTrue(cell.width >= CELL - HAIR, "at $text, picture ${index + 1} is narrower than 64: $cell")
            }
            // The first group: 8 pictures in two rows of four, from the right in Arabic, 4 between cells, 16 from
            // the screen's sides, and 12 between the rows.
            val first = cells.take(COLUMNS)
            val second = cells.subList(COLUMNS, 2 * COLUMNS)
            assertTrue(first.all { it.top == first[0].top }, "at $text: four in a row")
            assertEquals(SCREEN - GUTTER, first[0].right, HAIR, "at $text")
            assertEquals(GUTTER, first.last().left, HAIR, "at $text")
            first.zipWithNext().forEach { (a, b) -> assertEquals(BETWEEN, a.left - b.right, HAIR, "at $text") }
            assertEquals(ROWS_APART, second[0].top - first[0].bottom, HAIR, "at $text")
            assertEquals(first.map { it.left }, second.map { it.left })
            // A drawing does not grow with the text.
            assertEquals(CELL, first[0].height, HAIR, "at $text")
        }
    }

    private companion object {
        const val SALMA = "سلمى"
        const val LETTER_TITLE = "حرف اسمك"
        const val LETTER_LINE = "يظهر ما لم تختر صورة"
        const val COLUMNS = 4
        const val CELL = 64f
        const val SCREEN = 320f
        const val GUTTER = 16f
        const val BETWEEN = 4f
        const val ROWS_APART = 12f
        const val MID_TEXT = 1.3f
        const val LARGEST_TEXT = 2f

        /** Half a pixel on the test's screen, in dp. */
        const val HAIR = 0.34f
    }
}

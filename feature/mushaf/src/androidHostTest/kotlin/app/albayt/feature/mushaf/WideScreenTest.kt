package app.albayt.feature.mushaf

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.LocalPageProbe
import app.albayt.core.designsystem.component.PageProbe
import app.albayt.core.designsystem.component.printedPageWidth
import app.albayt.core.domain.PageMargins
import app.albayt.core.model.PlayScope
import app.albayt.core.model.PlaybackState
import app.albayt.core.ui.ScreenState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The reader on an upright screen wider than a phone (docs/specs/screens/reader.md, "On a wide screen held upright"):
 * the page keeps the shape it was printed in and stands in the middle, and what stands around it stands with it.
 */
@RunWith(RobolectricTestRunner::class)
class WideScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private var state by mutableStateOf(
        MushafUiState(
            opening = 50,
            look = ReadingLook(),
            current = 50,
            fonts = inDigitalKhatt,
            pages = (49..51).associateWith { ScreenState.Content(samplePage(it)) },
        ),
    )

    /** How wide the page's lines are, in pixels. */
    private var lines = 0
    private val probe = PageProbe { _, _, _, _, at -> lines = at.parentLayoutCoordinates!!.size.width }

    /** An unfolded phone: nearly as wide as it is tall. Its lines were drawn half as wide again as they are printed. */
    @Test
    @Config(sdk = [36], qualifiers = "w690dp-h829dp-420dpi")
    fun an_unfolded_phone_shows_the_page_in_its_printed_shape_in_the_middle() {
        show()
        val page = page()
        assertNear(page.left, UNFOLDED - page.right, "in the middle")
        assertTrue(page.left > 80.dp, "the sides are paper: ${page.left}")
        assertNear(printedPageWidth(page.bottom - page.top), page.right - page.left, "the page's shape")
        assertNear(page.right - page.left, with(compose.density) { lines.toDp() }, "its lines fill it")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w690dp-h829dp-420dpi")
    fun the_page_does_not_move_sideways_when_a_recitation_begins() {
        show()
        val quiet = page()
        state = state.copy(playback = PlaybackState(scope = PlayScope.FromHere(sampleAyah(1)), current = sampleAyah(1)))
        val playing = page()
        assertEquals(quiet.left, playing.left)
        assertEquals(quiet.right, playing.right)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h1140dp-xxhdpi")
    fun a_tablet_keeps_the_printed_shape_too() {
        show()
        val page = page()
        assertNear(printedPageWidth(page.bottom - page.top), page.right - page.left, "the page's shape")
    }

    /** A screen as wide as the app's column, or as narrow as a phone, gives the page all its width as before. */
    @Test
    @Config(sdk = [36], qualifiers = "w560dp-h700dp-xxhdpi")
    fun a_screen_no_wider_than_the_column_keeps_the_margin_the_person_chose() {
        show()
        assertEquals(8.dp, page().left)
        state = state.copy(look = ReadingLook(margins = PageMargins.Normal))
        assertEquals(16.dp, page().left)
    }

    private fun show() = compose.setContent {
        AppTheme { CompositionLocalProvider(LocalPageProbe provides probe) { MushafScreen(state, {}) } }
    }

    /** Where the page's lines are: between the line over them and the page bar, and between those lines' two ends. */
    private fun page(): DpRect {
        compose.waitForIdle()
        val surah = inSight("سورة آل عمران")
        val place = inSight("الجزء ٣ ، الحزب ٥")
        val number = inSight("الصفحة ٥٠")
        val of = inSight("من ٦٠٤")
        assertEquals(surah.right, number.right, "the page bar starts where the line over the page does")
        assertEquals(place.left, of.left, "and ends where it does")
        // The two lines' own space, and the paper under the page's last line.
        return DpRect(place.left, surah.bottom + 2.dp, surah.right, number.top - 12.dp)
    }

    /** The one node that says [text] on the page in sight; the pages beside it are laid out too. */
    private fun inSight(text: String): DpRect {
        val nodes = compose.onAllNodesWithText(text)
        val at = nodes.fetchSemanticsNodes().indices.single { nodes[it].isDisplayed() }
        return nodes[at].getUnclippedBoundsInRoot()
    }

    private fun assertNear(expected: Dp, actual: Dp, what: String) =
        assertTrue((expected - actual).value in -1.5f..1.5f, "$what: expected $expected, was $actual")

    private companion object {
        val UNFOLDED = 690.dp
    }
}

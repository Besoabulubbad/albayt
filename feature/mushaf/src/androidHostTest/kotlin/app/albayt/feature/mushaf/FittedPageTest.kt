package app.albayt.feature.mushaf

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.domain.DailyKind
import app.albayt.core.model.HeardNow
import app.albayt.core.model.HeardPlace
import app.albayt.core.model.PlayScope
import app.albayt.core.model.PlaybackState
import app.albayt.core.ui.ScreenState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The Mushaf page at large text on a short screen (the answers, round 4, point 9): the bars give way, not the page.
 * Under every foot the reader has, the page stands where it stands at 100% and is as large, at every text size.
 *
 * The screen is a short one, where the page is fitted to the height the bars leave it.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w360dp-h560dp-xhdpi")
class FittedPageTest {

    @get:Rule
    val compose = createComposeRule()

    private var text by mutableFloatStateOf(1f)

    private val plain = MushafUiState(
        opening = 50,
        look = ReadingLook(),
        current = 50,
        fonts = inDigitalKhatt,
        pages = mapOf(50 to ScreenState.Content(samplePage(50))),
    )

    private var state by mutableStateOf(plain)

    private val feet: Map<String, MushafUiState> = mapOf(
        "no foot" to plain,
        "a recitation" to plain.copy(playback = PlaybackState(PlayScope.FromHere(sampleAyah(1)), sampleAyah(1))),
        "the radio" to plain.copy(radio = RadioOnPage(heard = true, surah = "آل عمران")),
        "a live" to plain.copy(live = LiveOnPage("تلاوة المساء", HeardNow.Reciting(HeardPlace("البقرة", 152)))),
        "the daily reading" to
            plain.copy(daily = DailyOnPage(hizb = 5, page = 2, pages = 10, kind = DailyKind.Morning)),
        "the daily reading's last page" to
            plain.copy(daily = DailyOnPage(hizb = 5, page = 10, pages = 10, kind = DailyKind.Morning)),
    )

    private fun show() = compose.setContent {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, text)) {
            AppTheme { MushafScreen(state, {}) }
        }
    }

    private fun bounds(matcher: SemanticsMatcher): DpRect {
        compose.waitForIdle()
        return compose.onNode(matcher).getBoundsInRoot()
    }

    /** Where the page's verse stands: the room the page has between its bars. */
    private fun page(): DpRect = bounds(hasContentDescription("آل عمران ، الآية ٥٠", substring = true))

    @Test
    fun under_every_foot_the_page_is_where_it_is_at_100_and_as_large_at_every_text_size() {
        show()
        feet.forEach { (name, foot) ->
            state = foot
            text = 1f
            val at100 = page()
            listOf(1.15f, 1.3f, 1.5f, 2f).forEach { scale ->
                text = scale
                assertEquals(at100, page(), "$name, at $scale")
            }
        }
    }

    @Test
    fun the_page_on_this_screen_is_fitted_to_the_height_its_bars_leave() {
        show()
        val alone = page()
        state = feet.getValue("a recitation")
        val under = page()
        // Were the page fitted to the width, a foot would take nothing from it, and the test above would prove nothing.
        assertTrue(under.bottom - under.top < alone.bottom - alone.top, "the foot takes of the page: $alone, $under")
    }

    @Test
    fun the_bars_words_are_larger_at_large_text_inside_the_same_room() {
        show()
        val small = bounds(hasText("من ٦٠٤"))
        text = 2f
        val large = bounds(hasText("من ٦٠٤"))
        assertTrue(large.bottom - large.top > small.bottom - small.top, "the words grew: $small, $large")
        assertTrue(large.bottom <= 560.dp, "and stay on the screen: $large")
    }
}

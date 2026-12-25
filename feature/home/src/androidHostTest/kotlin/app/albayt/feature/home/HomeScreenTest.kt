package app.albayt.feature.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import app.albayt.core.designsystem.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/** The main page's line «قريبًا», which answers a press on a place that is still closed. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class HomeScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val sent = mutableListOf<HomeIntent>()
    private var onScreen by mutableStateOf(true)

    @Test
    fun a_main_page_left_while_soon_shows_takes_the_line_down_so_it_is_not_there_on_return() {
        compose.setContent { AppTheme { if (onScreen) HomeScreen(HomeUiState(soon = true), { sent += it }) } }
        compose.onNodeWithText(SOON).assertExists()
        assertEquals(emptyList(), sent.filter { it == HomeIntent.SoonShown })

        // The person opens another page before the line's time is over: the timer goes with the page. Before
        // 25 December 2026 nothing told the model, and the line was there again, for its whole time, on return.
        onScreen = false
        compose.waitForIdle()
        assertEquals(listOf<HomeIntent>(HomeIntent.SoonShown), sent.filter { it == HomeIntent.SoonShown })
    }

    private companion object {
        const val SOON = "قريبًا"
    }
}

package app.albayt.feature.mushaf

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.localization.AppLanguage
import app.albayt.core.ui.ScreenState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/** In every language of the app the Mushaf's next page is to the left (docs/research/english.md). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class PageTurnInEnglishTest {

    @get:Rule
    val compose = createComposeRule()

    private var language by mutableStateOf(AppLanguage.Arabic)
    private var state by mutableStateOf(
        MushafUiState(
            opening = 50,
            look = ReadingLook(),
            current = 50,
            fonts = inDigitalKhatt,
            pages = (49..52).associateWith { ScreenState.Content(samplePage(it)) },
        ),
    )

    private fun turns() {
        compose.setContent {
            AppTheme(language = language) { MushafScreen(state, { state = state.after(it) }) }
        }
        compose.onAllNodes(isRoot())[0].performTouchInput { swipeRight() }
        compose.waitForIdle()
        assertEquals(51, state.current)
        compose.onAllNodes(isRoot())[0].performTouchInput { swipeLeft() }
        compose.waitForIdle()
        assertEquals(50, state.current)
    }

    @Test
    fun in_arabic() = turns()

    @Test
    fun in_english() {
        language = AppLanguage.English
        turns()
    }
}

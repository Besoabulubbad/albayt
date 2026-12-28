package app.albayt.feature.account

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.domain.Look
import app.albayt.core.model.SleepTimer
import app.albayt.core.platform.AppVersion
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

/**
 * The row «الإذاعة» of الإعدادات (docs/specs/screens/account.md), laid out in the real page and read as a screen
 * reader and an eye do: its line in each state of the radio's two choices, that it is one button with both its
 * lines, where it stands among the rows, and what a press asks for.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class SettingsRadioRowTest {

    @get:Rule
    val compose = createComposeRule()

    private val sent = mutableListOf<SettingsIntent>()
    private val read = SettingsUiState(Look(), UpdateRow(AppVersion(1000, "1.0"), selfUpdating = true))
    private var state by mutableStateOf(read)

    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

    private fun show(timer: SleepTimer = SleepTimer.Off, autoplay: Boolean = false) {
        state = read.copy(radioTimer = timer, radioAutoplay = autoplay)
        compose.setContent { AppTheme { SettingsScreen(state, { sent += it }) } }
        compose.waitForIdle()
    }

    private fun row() = compose.onNode(hasText(RADIO) and button)

    @Test
    fun the_line_says_the_timers_choice_and_whether_the_radio_starts_when_dhikr_is_opened_in_each_state() {
        show()
        val lines = mapOf(
            (SleepTimer.Off to false) to "مؤقت النوم مطفأ ، لا تبدأ عند فتح ذِكر",
            (SleepTimer.Fifteen to false) to "مؤقت النوم ١٥ دقيقة ، لا تبدأ عند فتح ذِكر",
            (SleepTimer.Thirty to false) to "مؤقت النوم ٣٠ دقيقة ، لا تبدأ عند فتح ذِكر",
            (SleepTimer.Sixty to false) to "مؤقت النوم ساعة ، لا تبدأ عند فتح ذِكر",
            (SleepTimer.Off to true) to "مؤقت النوم مطفأ ، تبدأ عند فتح ذِكر",
            (SleepTimer.Fifteen to true) to "مؤقت النوم ١٥ دقيقة ، تبدأ عند فتح ذِكر",
            (SleepTimer.Thirty to true) to "مؤقت النوم ٣٠ دقيقة ، تبدأ عند فتح ذِكر",
            (SleepTimer.Sixty to true) to "مؤقت النوم ساعة ، تبدأ عند فتح ذِكر",
        )
        assertEquals(SleepTimer.entries.size * 2, lines.size, "every state of the two choices")
        lines.forEach { (choices, line) ->
            state = read.copy(radioTimer = choices.first, radioAutoplay = choices.second)
            compose.waitForIdle()
            // One button, heard with both its lines.
            row().assert(hasText(line))
        }
    }

    @Test
    fun the_row_stands_after_the_moons_is_a_whole_target_and_a_press_asks_for_the_radios_settings() {
        show()
        val moon = compose.onNode(hasText("القمر") and button).fetchSemanticsNode().boundsInRoot
        val radio = row().fetchSemanticsNode().boundsInRoot
        val privacy = compose.onNode(hasText("ما نحفظه عنك") and button).fetchSemanticsNode().boundsInRoot
        assertEquals(true, moon.bottom <= radio.top && radio.bottom <= privacy.top, "$moon, $radio, $privacy")
        row().performScrollTo().assertHeightIsAtLeast(TARGET).performClick()
        assertEquals(listOf<SettingsIntent>(SettingsIntent.OpenRadio), sent)
    }

    @Test
    fun the_row_is_not_drawn_before_the_settings_are_read() {
        state = SettingsUiState(update = read.update)
        compose.setContent { AppTheme { SettingsScreen(state, { sent += it }) } }
        compose.waitForIdle()
        assertEquals(0, compose.onAllNodes(hasText(RADIO)).fetchSemanticsNodes().size)
    }

    private companion object {
        const val RADIO = "الإذاعة"
        val TARGET = 48.dp
    }
}

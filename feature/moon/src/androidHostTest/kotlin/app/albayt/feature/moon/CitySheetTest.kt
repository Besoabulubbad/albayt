package app.albayt.feature.moon

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.LocalShortScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/**
 * The sheet «مدينتك» while a city's name is typed. The keyboard makes an upright phone short the moment the search is
 * pressed (the room over the keyboard is what counts), and the sheet then lets all of it scroll together. From
 * version 0.9.0 to 0.12.1 that change composed the search anew: the cursor was lost, the keyboard closed at once,
 * and no name could be typed on such a phone (the owner's, 25 December 2026).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xxhdpi")
class CitySheetTest {

    @get:Rule
    val compose = createComposeRule()

    private var short by mutableStateOf(false)
    private var sheet by mutableStateOf(CitySheet(searching = false))
    private val typed = mutableListOf<String>()

    private fun show() {
        compose.setContent {
            AppTheme {
                CompositionLocalProvider(LocalShortScreen provides short) {
                    Column(Modifier.fillMaxSize()) {
                        CitySheetContent(
                            sheet = sheet,
                            onIntent = { intent ->
                                if (intent is MoonIntent.Search) {
                                    typed += intent.query
                                    sheet = sheet.copy(query = intent.query)
                                }
                            },
                            reducedMotion = true,
                        )
                    }
                }
            }
        }
    }

    private fun search() = compose.onNode(hasSetTextAction())

    @Test
    fun the_search_keeps_its_cursor_when_the_keyboard_makes_the_screen_short_and_when_it_is_tall_again() {
        show()
        search().performClick()
        search().assertIsFocused()

        // The keyboard is up: the screen is short.
        short = true
        compose.waitForIdle()
        search().assertIsFocused()
        search().performTextInput(NAME)
        assertEquals(listOf(NAME), typed, "what is typed reaches the search while the screen is short")

        // The keyboard is put away by the person: the screen is tall again, and the cursor is where it was.
        short = false
        compose.waitForIdle()
        search().assertIsFocused()
    }

    private companion object {
        const val NAME = "عمّان"
    }
}

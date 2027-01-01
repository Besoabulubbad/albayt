package app.albayt.core.designsystem.component

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import app.albayt.core.designsystem.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

/** The search's field when its words come from outside it: a recent search that was pressed (owner, 1 January 2027). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class SearchFieldTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun a_recent_search_has_the_caret_after_its_last_letter() {
        var words by mutableStateOf("")
        compose.setContent {
            AppTheme {
                SearchField(words, { words = it }, "ابحث", SearchFieldLabels(clear = "امسح", options = ""))
            }
        }
        val field = compose.onNode(hasSetTextAction())
        field.performClick()
        words = "كتاب"
        compose.waitForIdle()
        field.performTextInput(" الله")
        assertEquals("كتاب الله", words)
    }
}

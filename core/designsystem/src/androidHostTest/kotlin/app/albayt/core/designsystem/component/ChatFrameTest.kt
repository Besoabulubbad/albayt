package app.albayt.core.designsystem.component

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/** Where what stands over a chat, the chat and its field are, in pages with more and with less room for them. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-mdpi")
class ChatFrameTest {

    @get:Rule
    val compose = createComposeRule()

    private var room by mutableStateOf(0.dp)
    private var stage by mutableStateOf<Dp?>(200.dp)

    private fun show(room: Dp, stage: Dp) {
        this.room = room
        this.stage = stage
        compose.setContent {
            AppTheme(reducedMotion = true) {
                Box(Modifier.size(300.dp, this.room).testTag("page")) {
                    val tall = this@ChatFrameTest.stage
                    val over = @Composable { Box(Modifier.fillMaxWidth().height(tall ?: 0.dp).testTag("stage")) }
                    ChatFrame(
                        over.takeIf { tall != null },
                        field = { Box(Modifier.fillMaxWidth().height(60.dp).testTag("field").focusable()) },
                    ) { Box(Modifier.fillMaxSize().testTag("chat")) }
                }
            }
        }
    }

    private fun part(name: String) = compose.onNodeWithTag(name)

    /** From where to where [name] stands, in dp from the page's top, whether it is in sight or not. */
    private fun at(name: String): List<Int> {
        compose.waitForIdle()
        return part(name).getUnclippedBoundsInRoot().let { listOf(it.top.value.toInt(), it.bottom.value.toInt()) }
    }

    @Test
    fun the_chat_has_what_the_others_leave_it() {
        show(room = 600.dp, stage = 200.dp)
        assertEquals(listOf(0, 200), at("stage"))
        assertEquals(listOf(200, 540), at("chat"))
        assertEquals(listOf(540, 600), at("field"))
        part("page").performTouchInput { swipeUp() }
        assertEquals(listOf(0, 200), at("stage"), "there is nothing to scroll to")
    }

    @Test
    fun with_little_left_for_the_chat_the_page_is_scrolled_under_a_field_that_stands() {
        show(room = 400.dp, stage = 300.dp)
        // Seven tenths of the 340 over the field.
        assertEquals(listOf(300, 538), at("chat"))
        assertEquals(listOf(340, 400), at("field"))
        part("page").performTouchInput { swipeUp(startY = 300f, endY = 0f) }
        assertEquals(listOf(102, 340), at("chat"))
        assertEquals(listOf(340, 400), at("field"))
        // While a person writes the chat has all of it, and what was scrolled to is there again after.
        stage = null
        assertEquals(listOf(0, 340), at("chat"))
        stage = 300.dp
        assertEquals(listOf(102, 340), at("chat"))
    }

    @Test
    fun with_less_still_the_field_is_the_end_of_what_is_scrolled() {
        show(room = 160.dp, stage = 200.dp)
        assertEquals(listOf(200, 312), at("chat"))
        part("field").assertIsNotDisplayed()
        part("page").performTouchInput { swipeUp() }
        part("page").performTouchInput { swipeUp() }
        assertEquals(listOf(100, 160), at("field"))
        assertEquals(listOf(-12, 100), at("chat"))
        // A finger on the field draws the page too.
        part("field").performTouchInput { swipeDown(startY = 0f, endY = 60f) }
        part("stage").assertIsDisplayed()
        repeat(4) { part("page").performTouchInput { swipeDown() } }
        assertEquals(listOf(0, 200), at("stage"))
        // The focus of a keyboard, or of a switch, never stands out of sight.
        part("field").requestFocus()
        assertEquals(listOf(100, 160), at("field"))
        // While a person writes it is under the chat, and stands.
        stage = null
        assertEquals(listOf(0, 100), at("chat"))
        assertEquals(listOf(100, 160), at("field"))
    }
}

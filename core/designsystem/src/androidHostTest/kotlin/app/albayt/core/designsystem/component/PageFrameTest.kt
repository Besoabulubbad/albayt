package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Runnable
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.coroutines.CoroutineContext
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The frame of pages 1 and 2 takes time to draw, and is of one size. A page whose size changes shows its words on bare
 * paper until the frame of its new size is made: the frame of the old one stood elsewhere, and its bands ran over the
 * words (a live's first page, 27 December 2026).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class PageFrameTest {

    @get:Rule
    val compose = createComposeRule()

    /** A place to draw frames that can be told to wait: what it is given then is drawn when it is let go. */
    private class Drawing : CoroutineDispatcher() {
        var waits = false
        private val waiting = mutableListOf<Runnable>()

        override fun isDispatchNeeded(context: CoroutineContext) = waits
        override fun dispatch(context: CoroutineContext, block: Runnable) {
            waiting += block
        }

        fun letGo() {
            waits = false
            waiting.toList().also { waiting.clear() }.forEach(Runnable::run)
        }
    }

    @Test
    fun a_frame_of_another_size_is_never_behind_the_words() {
        val drawing = Drawing()
        var height by mutableStateOf(600.dp)
        compose.setContent {
            CompositionLocalProvider(LocalFrameDrawing provides drawing) {
                AppTheme {
                    Box(Modifier.size(width = 390.dp, height = height)) {
                        PrintedPage(
                            List(7) { PrintedLine.Words(listOf(PrintedWord("كلمة", spoken = null)), centered = true) },
                            framed = true,
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        assertTrue(coloured() > 0, "the frame is behind the words")
        drawing.waits = true
        height = 500.dp
        compose.waitForIdle()
        assertEquals(0, coloured(), "the old frame is behind the new size's words")
        compose.runOnIdle { drawing.letGo() }
        compose.waitForIdle()
        assertTrue(coloured() > 0, "the new size's frame is there once it is made")
    }

    /** How many of the page's pixels are the frame's blue: the paper and the ink have none. */
    private fun coloured(): Int {
        val picture = compose.onRoot().captureToImage().toPixelMap()
        return (0 until picture.height step STEP).sumOf { y ->
            (0 until picture.width step STEP).count { x -> picture[x, y].let { it.blue - it.red > BLUE } }
        }
    }

    private companion object {
        const val STEP = 4
        const val BLUE = 0.2f
    }
}

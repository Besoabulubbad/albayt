package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.ThemeMode
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Durations
import app.albayt.core.designsystem.tokens.Size
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * How many listen, in the bar over the reciter's page (design v10 S3; docs/specs/screens/live.md, "The reciter's
 * page"): nobody is said in words where the bar has room for them, the bar is as tall and the count as wide whoever
 * comes and goes and whatever the chat's button says, and a count that changes is lit for one beat.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w800dp-h844dp-xxhdpi")
class ReciterBarTest {

    @get:Rule
    val compose = createComposeRule()

    private var listening by mutableStateOf(0)
    private var width by mutableStateOf(0.dp)
    private var chat by mutableStateOf(BarChat(CHAT, "مغلقة", isOpen = false, hasNew = false, onClick = {}))
    private var textScale = 1f

    private fun show(at: Dp, still: Boolean = false) {
        width = at
        compose.setContent {
            AppTheme(ThemeMode.Dark, textScale = textScale, reducedMotion = still) {
                ReciterTopBar(
                    pill = { OnAirPill("مباشر ، تلاوة", still = true) },
                    pills = listOf("مباشر ، تلاوة", "مباشر ، استراحة"),
                    clock = BarFact("٠٠:١٢:٤٠", "مدة البث: ١٢ دقيقة"),
                    listeners = BarFact(
                        text = "٠١٢٣"[listening].toString(),
                        said = COUNT,
                        icon = AppIcon.Listeners,
                        room = "٩٬٩٩٩",
                        words = "لا أحد يستمع بعد".takeIf { listening == 0 },
                        wordsRoom = listOf("لا أحد يستمع بعد", "لا أحد يستمع الآن"),
                    ),
                    chat = chat,
                    more = TopBarBack("أنهِ البث") { },
                    modifier = Modifier.width(width).testTag(BAR),
                )
            }
        }
        compose.waitForIdle()
    }

    private fun tall() = compose.onNodeWithTag(BAR).getBoundsInRoot().run { bottom - top }
    private fun wide() = compose.onNode(hasContentDescription(COUNT)).getBoundsInRoot().run { right - left }

    /** The brightest the count is drawn now, from 0 to 1. */
    private fun brightest(): Float {
        val picture = compose.onNode(hasContentDescription(COUNT)).captureToImage().toPixelMap()
        // The count begins, at the right, with its icon, which keeps its colour: only what is after it is read.
        val icon = with(compose.density) { Size.iconSmall.roundToPx() }
        return (0 until picture.width - icon).maxOf { x -> (0 until picture.height).maxOf { picture[x, it].green } }
    }

    /** One more listens, and a tenth of a second passes with it on the screen. */
    private fun anotherCame() {
        compose.runOnUiThread { listening++ }
        repeat(FRAMES) {
            compose.mainClock.advanceTimeByFrame()
            compose.waitForIdle()
        }
    }

    @Test
    fun nobody_is_said_in_words_where_there_is_room_and_the_bar_is_the_same_for_whoever_comes() {
        show(384.dp)
        var words = 0
        for (at in 300..700 step 4) {
            width = at.dp
            listening = 0
            compose.waitForIdle()
            val (tall, wide) = tall() to wide()
            if (wide > ROOM_OF_A_NUMBER) words++
            for (count in 1..3) {
                listening = count
                compose.waitForIdle()
                assertEquals(tall to wide, tall() to wide(), "$at dp wide, $count listening")
            }
        }
        assertTrue(words in 1..100, "the words are there on wide phones and not on narrow ones: $words of 101")
        // The owner's own phone (384 dp) has them, with the chat's button beside them.
        width = 384.dp
        listening = 0
        compose.waitForIdle()
        assertTrue(wide() > ROOM_OF_A_NUMBER, "${wide()}")
    }

    @Test
    fun the_chats_button_moves_nothing_of_the_bar_whatever_it_says() {
        show(384.dp)
        val (tall, wide) = tall() to wide()
        val button = compose.onNode(hasContentDescription(CHAT))
        val at = button.getBoundsInRoot()
        assertTrue(at.right - at.left >= 48.dp && at.bottom - at.top >= 48.dp, "a whole target: $at")
        for ((isOpen, hasNew) in listOf(false to true, true to true, true to false)) {
            chat = BarChat(CHAT, "مفتوحة للجميع", isOpen, hasNew, onClick = {})
            compose.waitForIdle()
            assertEquals(tall to wide, tall() to wide(), "open $isOpen, new $hasNew")
            assertEquals(at, button.getBoundsInRoot(), "open $isOpen, new $hasNew")
        }
    }

    @Test
    fun at_a_large_text_the_count_has_a_line_of_its_own_and_nobody_is_in_words_on_it() {
        textScale = 2f
        show(390.dp)
        assertTrue(wide() > ROOM_OF_A_NUMBER * 2, "${wide()}")
        val tall = tall()
        listening = 1
        compose.waitForIdle()
        assertEquals(tall, tall())
    }

    @Test
    fun a_count_that_changes_is_lit_for_a_beat_and_rests() {
        compose.mainClock.autoAdvance = false
        listening = 1
        show(384.dp)
        compose.mainClock.advanceTimeBy(100)
        val resting = brightest()
        anotherCame()
        val lit = brightest()
        assertTrue(lit > resting + 0.1f, "lit $lit, resting $resting")
        compose.mainClock.advanceTimeBy(Durations.onAirPulse.toLong())
        assertEquals(resting, brightest(), 0.02f)
    }

    @Test
    fun with_less_motion_asked_for_it_only_changes() {
        compose.mainClock.autoAdvance = false
        listening = 1
        show(384.dp, still = true)
        compose.mainClock.advanceTimeBy(100)
        val resting = brightest()
        anotherCame()
        assertEquals(resting, brightest(), 0.02f)
    }

    private companion object {
        const val BAR = "bar"
        const val COUNT = "كم يستمعون"
        const val CHAT = "المحادثة"
        const val FRAMES = 6

        /** The icon, its gap and four digits. */
        val ROOM_OF_A_NUMBER = 70.dp
    }
}

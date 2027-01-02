package app.albayt.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.Size
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The player bar (design v10 Q4, Z2, Z10, as ADR 0051 changed them), laid out for real and read from the semantics
 * tree: five controls along one line with play in the middle; close apart from them, at the end of the caption's
 * line; every one of the six a whole 48 target that shares its room with no other, on the narrowest phone and at the
 * largest text; a caption that never runs under the close and is still heard whole; the caption beside the controls
 * from 420 of width, with close last on that row; and close alone closes.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PlayerBarTest {

    @get:Rule
    val compose = createComposeRule()

    private val pressed = mutableListOf<String>()
    private val actions = PlayerBarActions(
        onPlayPause = { pressed += PAUSE },
        onPrevious = { pressed += PREVIOUS },
        onNext = { pressed += NEXT },
        onRepeat = { pressed += REPEAT },
        onSpeed = { pressed += SPEED },
        onClose = { pressed += CLOSE },
        onReciter = { pressed += WHO },
    )
    private val labels = PlayerBarLabels(
        play = "شغّل",
        pause = PAUSE,
        loading = "يُحمَّل الصوت",
        previous = PREVIOUS,
        next = NEXT,
        repeat = REPEAT,
        repeatOff = "بلا تكرار",
        repeatAyah = "تكرار الآية",
        repeatSurah = "تكرار السورة",
        speed = SPEED,
        close = CLOSE,
        reciter = WHO,
    )

    /** The longest speed there is, so the widest the speed's control can ask to be. */
    private fun state(title: String = TITLE, problem: String? = null, reciter: String = RECITER) =
        PlayerBarState(title, reciter, playing = true, RepeatMode.Off, speed = LONGEST_SPEED, problem = problem)

    /** The text size the bar is shown at: changed, the same bar is laid out again. */
    private var scale by mutableFloatStateOf(1f)

    private fun show(textScale: Float = 1f, title: String = TITLE, problem: String? = null) {
        scale = textScale
        compose.setContent { Scaled(scale) { AppTheme { PlayerBar(state(title, problem), actions, labels) } } }
    }

    /** [why] as the text engine laid it out. */
    private fun laidOut(why: String): TextLayoutResult {
        val layout = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(why).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layout) }
        return layout.single()
    }

    /**
     * Nothing of it is cut: no line ends in an ellipsis, none is left out below, and the last line ends where the
     * words end. (The widths of this result are not asked: it is laid out anew for the question, at the widest the
     * words were allowed, so a line of Arabic stands further right in it than it is drawn.)
     */
    private fun TextLayoutResult.isWhole(): Boolean = !didOverflowHeight &&
        (0 until lineCount).none { isLineEllipsized(it) } &&
        getLineEnd(lineCount - 1) == layoutInput.text.length

    /** The design's answers of 30 December 2026, "A failure in the dock and in the player bar". */
    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
    fun a_sound_that_failed_says_why_under_the_title_whole_and_every_target_holds_on_the_narrowest_phone() {
        show(problem = WHY)
        listOf(1f, 1.3f, 2f).forEach { size ->
            scale = size
            compose.waitForIdle()
            compose.onAllNodesWithText(RECITER).assertCountEquals(0)
            val title = compose.onNodeWithText(TITLE).place()
            val why = compose.onNodeWithText(WHY).place()
            assertTrue(why.top >= title.bottom - HAIR, "at $size why is under the title: $title $why")
            val laid = laidOut(WHY)
            assertTrue(laid.isWhole(), "at $size why leaves its room: ${laid.size}, ${laid.lineCount} lines")
            assertTrue(why.left >= close().place().right - HAIR, "at $size why runs under the close")
            assertWholeTargetsThatShareWithNone()
        }
        assertEquals(
            LiveRegionMode.Polite,
            compose.onNodeWithText(WHY).fetchSemanticsNode().config.getOrNull(SemanticsProperties.LiveRegion),
            "it is said by itself when it comes",
        )
    }

    /** The page over the bar does not move when a sound fails: a sentence of one line takes no more height. */
    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
    fun a_bar_that_says_why_in_one_line_is_as_tall_as_it_was() {
        var why by mutableStateOf<String?>(null)
        compose.setContent { AppTheme { PlayerBar(state(problem = why), actions, labels) } }
        val before = compose.onRoot().place().height
        why = LOST
        compose.waitForIdle()
        assertEquals(1, laidOut(LOST).lineCount)
        assertEquals(before, compose.onRoot().place().height, "the bar's height with the line")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-land-xxhdpi")
    fun on_one_row_a_sound_that_failed_says_why_under_the_title_too() {
        show(problem = WHY)
        compose.onAllNodesWithText(RECITER).assertCountEquals(0)
        val title = compose.onNodeWithText(TITLE).place()
        val why = compose.onNodeWithText(WHY).place()
        assertTrue(why.top >= title.bottom - HAIR, "why is under the title: $title $why")
        assertTrue(laidOut(WHY).isWhole())
        assertWholeTargetsThatShareWithNone()
    }

    @Composable
    private fun Scaled(textScale: Float, content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, textScale), content = content)
    }

    /** The recitation's five controls in their order along the line: by what they say, or by the speed's own text. */
    private fun controls(): List<SemanticsNodeInteraction> = listOf(
        compose.onNodeWithContentDescription(REPEAT),
        compose.onNodeWithContentDescription(PREVIOUS),
        compose.onNodeWithContentDescription(PAUSE),
        compose.onNodeWithContentDescription(NEXT),
        compose.onNodeWithText(LONGEST_SPEED),
    )

    private fun close(): SemanticsNodeInteraction = compose.onNodeWithContentDescription(CLOSE)

    private fun SemanticsNodeInteraction.place(): Rect = getBoundsInRoot().rect()

    private fun DpRect.rect() = Rect(left.value, top.value, right.value, bottom.value)

    /** The five controls and close: each a whole 48 target, inside the screen, and no two share a point. */
    private fun assertWholeTargetsThatShareWithNone() {
        val screen = compose.onRoot().place()
        val targets = (controls() + close()).map { it.place() }
        targets.forEachIndexed { index, target ->
            assertTrue(target.width >= WHOLE && target.height >= WHOLE, "target $index is $target")
            assertTrue(target.left >= screen.left && target.right <= screen.right, "target $index leaves the screen")
        }
        for (a in targets.indices) {
            for (b in a + 1 until targets.size) {
                assertTrue(
                    !targets[a].overlaps(targets[b]),
                    "targets $a and $b share room: ${targets[a]} ${targets[b]}",
                )
            }
        }
    }

    /**
     * Five controls on one line, in their order from the start of the line (the right, in Arabic) to its end, the
     * same room between each two, and play in the middle of the bar.
     */
    private fun assertFiveInOrderAroundPlay(spreadOverTheBar: Boolean) {
        val five = controls().map { it.place() }
        assertEquals(1, five.map { it.center.y }.distinct().size, "one line: $five")
        val fromTheStart = five.map { it.center.x }
        assertEquals(fromTheStart.sortedDescending(), fromTheStart, "repeat, previous, play, next, the speed")
        val gaps = five.zipWithNext { nearer, further -> nearer.left - further.right }
        assertTrue(gaps.all { abs(it - gaps.first()) <= PIXEL }, "the same room between each two: $gaps")
        if (spreadOverTheBar) {
            val screen = compose.onRoot().place()
            assertTrue(gaps.first() >= COMFORTABLE, "the controls do not touch: $gaps")
            assertEquals(screen.center.x, five[2].center.x, PIXEL, "play is the middle of the bar")
        }
    }

    /** The caption's words end before the close begins, and all of the title is given to a screen reader. */
    private fun assertTheCaptionKeepsClearOfTheClose(title: String) {
        val close = close().place()
        val words = listOf(title, RECITER).map { compose.onNodeWithText(it, useUnmergedTree = true) }
        words.forEach { word ->
            val place = word.place()
            // Arabic: the line runs from the right, and the close is at its end, on the left.
            assertTrue(place.left >= close.right, "the caption runs under the close: $place, close $close")
        }
        val heard = compose.onNodeWithText(title).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text)
        assertEquals(listOf(title, RECITER), heard?.map { it.text }, "the title is heard whole, and the reciter")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
    fun on_the_narrowest_phone_five_controls_sit_under_the_caption_and_close_is_at_the_end_of_its_line() {
        show()
        assertWholeTargetsThatShareWithNone()
        assertFiveInOrderAroundPlay(spreadOverTheBar = true)
        val title = compose.onNodeWithText(TITLE).place()
        val row = controls().first().place()
        val close = close().place()
        assertTrue(title.bottom <= row.top, "the caption has its own line above the controls")
        assertTrue(close.bottom <= row.top, "close is not in the row of controls: $close over $row")
        assertTrue(title.top >= close.top && title.bottom <= close.bottom, "close is on the caption's line")
        // The end of the line: nothing of the bar is further that way than the close's target.
        val furthest = controls().minOf { it.place().left }
        assertEquals(furthest, close.left, PIXEL, "close is at the bar's end")
        compose.onNodeWithText(RECITER).assertExists()
        assertTheCaptionKeepsClearOfTheClose(TITLE)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
    fun at_the_largest_text_the_targets_still_fit_the_narrowest_phone() {
        show(textScale = 2f)
        assertWholeTargetsThatShareWithNone()
        assertFiveInOrderAroundPlay(spreadOverTheBar = true)
        // The speed's text stopped growing where its target ends: it is not wider than 48.
        val speed = compose.onNodeWithText(LONGEST_SPEED).place()
        assertEquals(TARGET, speed.width, HAIR, "the speed keeps to one target")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
    fun one_of_the_widest_captions_there_are_fits_the_narrowest_phone_whole_at_every_text_size() {
        show(title = LONGEST_TITLE)
        listOf(1f, 1.3f, 2f).forEach { size ->
            scale = size
            compose.waitForIdle()
            assertWholeTargetsThatShareWithNone()
            assertTheCaptionKeepsClearOfTheClose(LONGEST_TITLE)
            assertFalse(isCut(LONGEST_TITLE), "at $size the title is drawn whole")
        }
    }

    /** What is heard comes before who is heard: the name gives way, and the ayah is never the one that is cut. */
    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
    fun beside_the_longest_name_the_surah_and_the_ayah_are_whole_at_every_text_size() {
        compose.setContent {
            Scaled(scale) { AppTheme { PlayerBar(state(LONGEST_TITLE, reciter = LONGEST_NAME), actions, labels) } }
        }
        listOf(1f, 1.3f, 2f).forEach { size ->
            scale = size
            compose.waitForIdle()
            assertWholeTargetsThatShareWithNone()
            assertFalse(isCut(LONGEST_TITLE), "at $size the title is drawn whole")
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
    fun a_caption_too_long_for_its_line_ends_in_an_ellipsis_before_the_close_and_is_heard_whole() {
        show(title = TOO_LONG_TITLE)
        listOf(1f, 1.3f, 2f).forEach { size ->
            scale = size
            compose.waitForIdle()
            assertWholeTargetsThatShareWithNone()
            assertTheCaptionKeepsClearOfTheClose(TOO_LONG_TITLE)
            // The line cannot hold these words at any size: they were cut, which is what this test is about.
            assertTrue(isCut(TOO_LONG_TITLE), "at $size the title ends in an ellipsis")
        }
    }

    /** Whether the one line of [title] ends in an ellipsis, as the text engine laid it out. */
    private fun isCut(title: String): Boolean {
        val layout = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(title).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layout) }
        return layout.single().isLineEllipsized(0)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-land-xxhdpi")
    fun from_420_of_width_the_caption_sits_beside_the_controls_and_close_is_last_on_the_row() {
        show()
        assertWholeTargetsThatShareWithNone()
        assertFiveInOrderAroundPlay(spreadOverTheBar = false)
        val title = compose.onNodeWithText(TITLE).place()
        val row = controls().first().place()
        val close = close().place()
        assertTrue(title.top >= row.top && title.bottom <= row.bottom, "one row: $title beside $row")
        assertEquals(row.center.y, close.center.y, PIXEL, "close is on that row")
        assertTrue(controls().all { it.place().left >= close.right }, "and is the last thing on it")
        assertTheCaptionKeepsClearOfTheClose(TITLE)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
    fun each_control_does_its_own_thing_and_close_alone_closes() {
        show()
        controls().forEach { it.performClick() }
        assertEquals(listOf(REPEAT, PREVIOUS, PAUSE, NEXT, SPEED), pressed)
        close().performClick()
        assertEquals(CLOSE, pressed.last())
        assertEquals(1, pressed.count { it == CLOSE })
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
    fun the_caption_is_a_whole_target_that_asks_for_another_reciter_and_shares_its_room_with_none() {
        show()
        val caption = compose.onNode(hasText(RECITER) and hasClickAction())
        listOf(1f, 1.3f, 2f).forEach { size ->
            scale = size
            compose.waitForIdle()
            val place = caption.place()
            assertTrue(place.height >= Size.tapTarget.value - HAIR, "at $size the caption is $place")
            assertTrue(place.left >= close().place().right - HAIR, "at $size the caption runs under the close")
        }
        caption.performClick()
        assertEquals(listOf(WHO), pressed)
        assertEquals(WHO, caption.fetchSemanticsNode().config[SemanticsActions.OnClick].label)
    }

    @Test
    fun beside_the_controls_the_caption_is_the_same_button_and_why_a_sound_failed_is_none() {
        show()
        compose.onNode(hasText(RECITER) and hasClickAction()).performClick()
        assertEquals(listOf(WHO), pressed)
    }

    @Test
    fun where_the_bar_says_why_a_sound_failed_there_is_no_reciter_to_press() {
        show(problem = WHY)
        compose.onNode(hasText(WHY) and hasClickAction()).assertDoesNotExist()
    }

    private companion object {
        const val WHO = "غيّر القارئ"
        const val TARGET = 48f

        /** Bounds are read back from whole pixels, so a 48 target may read a hair under 48. */
        const val HAIR = 0.01f
        const val WHOLE = TARGET - HAIR

        /** A pixel, at 3 pixels a dp, and a little for rounding. */
        const val PIXEL = 0.4f

        /** The least room between two controls for them to sit comfortably: the bar's own gap in its one-row form. */
        const val COMFORTABLE = 8f
        const val TITLE = "البقرة ١٥٢"

        /** One of the widest captions the app has: a long surah name with an ayah of three digits. */
        const val LONGEST_TITLE = "المؤمنون ١١٨"

        /** A caption longer than any the app has, so that the line cannot hold it: the bar takes any words. */
        const val TOO_LONG_TITLE = "البقرة ١٥٢ ، آل عمران ٢٠٠ ، المؤمنون ١١٨"
        const val RECITER = "علي جابر"

        /** The longest name of a reciter there is. */
        const val LONGEST_NAME = "محمود خليل الحصري"

        const val LOST = "انقطع الاتصال ، فتوقفت التلاوة."

        /** The longest sentence a cause has. */
        const val WHY = "ملف التلاوة على هاتفك تالف ، احذفه ونزّله من جديد."
        const val LONGEST_SPEED = "١٫٢٥×"
        const val PAUSE = "أوقف"
        const val PREVIOUS = "الآية السابقة"
        const val NEXT = "الآية التالية"
        const val REPEAT = "التكرار"
        const val SPEED = "السرعة"
        const val CLOSE = "أغلق المشغّل"
    }
}

package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.model.AyahKey
import app.albayt.core.model.PageFont
import app.albayt.core.model.QuranWord
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.abs
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * The verse wheel as it moves (design v10 L3a, L3d; docs/specs/screens/live.md, "The listener's page"), laid out for
 * real and moved as a finger, the recitation and a screen reader move it. Its ayahs are made up, a few words each
 * and one long one: no verse is written here.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class VerseWheelTest {

    @get:Rule
    val compose = createComposeRule()

    private var reciter by mutableStateOf(START)
    private var browsed by mutableStateOf<Int?>(null)
    private var fonts by mutableStateOf(emptyMap<Int, PageFont>())
    private var onHand by mutableStateOf(0..LAST)
    private var reduced by mutableStateOf(false)
    private var holds by mutableStateOf(true)

    /** The place of the word that is marked in the reciter's ayah, for whoever may nudge him, and what they pressed. */
    private var marks by mutableStateOf(false)
    private var marked by mutableStateOf<Int?>(null)
    private val pressedWords = mutableListOf<Int?>()

    /** What the page was told of the person's hand, in order: the ayah, and whether the wheel was moving. */
    private val told = mutableListOf<Pair<Int, Boolean>>()

    /** Every verse as it was drawn, the latest last. */
    private val drawn = mutableListOf<DrawnVerse>()

    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

    /** Ayah [at] of a made-up run: from three words to twenty, and one of three hundred. */
    private fun ayah(at: Int): List<QuranWord> = words.getOrPut(at) {
        val count = if (at == LONG) 300 else 3 + at * 7 % 18
        List(count) { i -> QuranWord(at * 1000 + i, AyahKey(2, at + 1), i + 1, "", "كلمة$at", i == count - 1) }
    }
    private val words = HashMap<Int, List<QuranWord>>()

    private fun said(at: Int) = "آية $at"

    @Composable
    private fun Wheel() {
        val given = fonts
        val there = onHand
        val run = remember(given, there) {
            WheelRun(LAST) { at ->
                val font = given[at] ?: PageFont.Fallback
                if (at in there) WheelVerse(ayah(at), page = 3, font, said(at)) else null
            }
        }
        Box(Modifier.size(390.dp, 520.dp)) {
            VerseWheel(
                run = run,
                reciter = reciter,
                browsed = browsed,
                head = { at, browses -> WheelHead(if (browses) BROWSES else FOLLOWS, WheelLook.Held, "$at") },
                onHeld = { at: Int, moving: Boolean ->
                    told += at to moving
                    browsed = at.takeIf { moving || it != reciter }
                }.takeIf { holds },
                words = WheelWords(NEXT, PREVIOUS, PICK),
                here = HERE,
                word = WheelWord(
                    marked = marked,
                    onPress = { at: Int? -> pressedWords += at }.takeIf { holds },
                    next = NEXT_WORD,
                    none = NO_WORD,
                    state = marked?.let { "$MARKED $it" },
                ).takeIf { marks },
                back = LiveAct(BACK, { browsed = null }),
            )
        }
    }

    private fun show() {
        compose.setContent {
            CompositionLocalProvider(LocalVerseProbe provides VerseProbe { drawn += it }) {
                // The theme reads the phone's own answer: the test's stands inside it.
                AppTheme { CompositionLocalProvider(LocalReducedMotion provides reduced) { Wheel() } }
            }
        }
        stands(reciter)
    }

    /** Waits for the wheel to rest with the ayah [at] in its band: the ayahs are laid out on a thread of their own. */
    private fun stands(at: Int) {
        compose.waitUntil(WAIT) {
            compose.waitForIdle()
            compose.onAllNodes(hasContentDescription(said(at))).fetchSemanticsNodes().size == 1 && isBand(at)
        }
    }

    /** What is around the wheel is laid out one ayah after another on a thread of its own: each is waited for. */
    private fun laidOut() = repeat(150) {
        Thread.sleep(10)
        // An answer from another thread is taken up when the test's clock moves, and not by waiting for idle.
        compose.mainClock.advanceTimeByFrame()
    }

    /** Everywhere the ayah [at] was drawn whole, which is in the band alone, in order: the top of its first word. */
    private fun placesOf(at: Int): List<Float> = drawn.filter { it.words.size == ayah(at).size }
        .map { it.words.first() }.filter { it.drawn == "كلمة$at" }.map { it.box.top }

    /** The reciter comes to [at], told to a page whose clock the test moves by hand. */
    private fun comesTo(at: Int) {
        reciter = at
        Snapshot.sendApplyNotifications()
    }

    private fun isBand(at: Int): Boolean =
        compose.onNodeWithContentDescription(said(at)).fetchSemanticsNode().config
            .getOrNull(SemanticsActions.CustomActions) != null

    private fun band(): Rect = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions))
        .fetchSemanticsNode().boundsInRoot

    /** Where the ayah [at] was last drawn whole. */
    private fun wordsOf(at: Int): DrawnVerse =
        drawn.last { verse -> verse.words.size == ayah(at).size && verse.words.first().drawn == "كلمة$at" }

    /** A finger that goes down in the band, moves by [by] px in small steps after leaving its touch slop, and waits. */
    private fun drag(by: Float, thenLift: Boolean = true) {
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions)).performTouchInput {
            down(center)
            moveBy(Offset(0f, if (by < 0) -viewConfiguration.touchSlop else viewConfiguration.touchSlop))
            repeat(STEPS) { moveBy(Offset(0f, by / STEPS), delayMillis = 40) }
            if (thenLift) {
                advanceEventTime(300)
                up()
            }
        }
        compose.waitForIdle()
    }

    // ---- Under a finger

    @Test
    fun a_drag_that_begins_on_the_band_moves_the_verse_by_what_the_finger_moved() {
        show()
        val before = wordsOf(START).words.first().box.top
        drag(by = -30f, thenLift = false)
        val moved = wordsOf(START).words.first().box.top - before
        assertEquals(-30f, moved, 6f, "under the finger, to the rounding and the band's own move")
        assertTrue(told.last().second, "the page knows that the person has it")
        assertEquals(START, told.last().first)
    }

    @Test
    fun a_finger_that_lets_go_leaves_an_ayah_in_the_band_the_nearest_one() {
        show()
        val home = band()
        drag(by = -20f)
        stands(START)
        assertEquals(home, band(), "a little is not enough: it goes back")
        assertEquals(START to false, told.last())
        compose.onNodeWithText(FOLLOWS).assertExists()

        drag(by = -(band().height * 0.8f))
        stands(START + 1)
        assertEquals(START + 1 to false, told.last())
        compose.onNodeWithText(BROWSES).assertExists()
        // The reciter's ayah has its mark, and the way back is offered.
        compose.onNodeWithContentDescription("$HERE ، ${said(START)}").assertExists()
        compose.onNodeWithText(BACK).assertExists()
    }

    @Test
    fun a_throw_passes_many_ayahs_and_ends_with_a_whole_one_in_the_band() {
        show()
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions)).performTouchInput {
            down(center)
            repeat(6) { moveBy(Offset(0f, -90f), delayMillis = 10) }
            up()
        }
        compose.waitUntil(WAIT) { told.isNotEmpty() && !told.last().second }
        val (at, _) = told.last()
        assertTrue(at >= START + 3, "a hard throw passes more than an ayah or two: from $START to $at")
        stands(at)
        val whole = wordsOf(at)
        assertEquals(ayah(at).size, whole.words.size)
        val inside = band()
        assertTrue(whole.words.all { it.box.top >= inside.top && it.box.bottom <= inside.bottom }, "whole, in the band")
        assertTrue(told.zipWithNext().all { (a, b) -> b.first >= a.first }, "it never went back on its way: $told")
    }

    @Test
    fun a_long_ayah_scrolls_inside_the_band_and_then_gives_it_to_the_next() {
        reciter = LONG
        show()
        val top = wordsOf(LONG).words.first().box.top
        drag(by = -400f)
        stands(LONG)
        assertEquals(-400f, wordsOf(LONG).words.first().box.top - top, 6f, "left where the finger left it")
        assertTrue(LONG to true in told)
        assertEquals(LONG to false, told.last())
        // The page says it is the reciter's still, and the wheel does not run back to its beginning.
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals(-400f, wordsOf(LONG).words.first().box.top - top, 6f)
        repeat(12) { if (isBand(LONG)) drag(by = -900f) }
        compose.waitUntil(WAIT) { told.last().first > LONG && !told.last().second }
    }

    @Test
    fun the_wheel_stops_at_the_ends_and_where_nothing_more_is_on_hand() {
        reciter = 0
        onHand = 0..2
        show()
        drag(by = 200f)
        stands(0)
        drag(by = -1500f)
        stands(2)
        // More comes on hand, and it rolls on.
        onHand = 0..LAST
        compose.waitForIdle()
        drag(by = -(band().height * 0.9f))
        compose.waitUntil(WAIT) { told.last().first > 2 && !told.last().second }
    }

    // ---- With the recitation

    @Test
    fun it_rolls_with_the_reciter_in_the_designs_time_and_with_reduced_motion_is_there_at_once() {
        show()
        laidOut()
        compose.mainClock.autoAdvance = false
        drawn.clear()
        comesTo(START + 1)
        // The wheel's 320 ms, and the frames before it begins and after it ends.
        repeat(FRAMES) { compose.mainClock.advanceTimeByFrame() }
        val ways = placesOf(START + 1)
        compose.mainClock.autoAdvance = true
        stands(START + 1)
        val there = wordsOf(START + 1).words.first().box.top
        assertTrue(ways.distinct().size >= 5, "it rolls, and does not jump: $ways")
        assertEquals(there, ways.last(), "and is there in its time")
        assertTrue(told.isEmpty(), "nobody touched it")

        reduced = true
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        drawn.clear()
        comesTo(START + 2)
        repeat(FRAMES) { compose.mainClock.advanceTimeByFrame() }
        val places = placesOf(START + 2)
        assertEquals(1, places.distinct().size, "in one place, and nowhere on the way: $places, after $there")
        compose.mainClock.autoAdvance = true
        stands(START + 2)
    }

    @Test
    fun what_the_person_holds_is_theirs_until_they_let_go_and_the_way_back_rolls() {
        show()
        drag(by = -(band().height * 0.8f))
        stands(START + 1)
        reciter = START + 3
        compose.waitForIdle()
        stands(START + 1)
        compose.onNodeWithText(BROWSES).assertExists()
        compose.runOnIdle { browsed = null }
        stands(START + 3)
        compose.onNodeWithText(FOLLOWS).assertExists()
        compose.onAllNodes(hasContentDescription(HERE, substring = true)).assertCountEquals(0)

        // From far away too: the way back does not run through all that is between.
        reciter = START + 40
        stands(START + 40)
        reciter = START
        stands(START)
    }

    @Test
    fun a_wheel_that_is_held_still_does_not_move_under_a_finger() {
        show()
        holds = false
        compose.waitForIdle()
        val home = compose.onNodeWithContentDescription(said(START)).fetchSemanticsNode().boundsInRoot
        compose.onNodeWithContentDescription(said(START)).performTouchInput {
            down(center)
            repeat(6) { moveBy(Offset(0f, -90f), delayMillis = 10) }
            up()
        }
        compose.waitForIdle()
        assertEquals(home, compose.onNodeWithContentDescription(said(START)).fetchSemanticsNode().boundsInRoot)
        compose.onAllNodes(button).assertCountEquals(0)
        assertTrue(told.isEmpty())
    }

    // ---- A word of the ayah the wheel holds, for whoever may nudge the reciter (M2b)

    private fun tap(at: Offset) {
        compose.onRoot().performTouchInput { click(at) }
        compose.waitForIdle()
    }

    @Test
    fun a_press_on_each_word_of_the_recited_ayah_gives_its_place_and_beside_them_none() {
        marks = true
        show()
        val words = wordsOf(START).words
        words.dropLast(1).forEachIndexed { i, word ->
            tap(word.box.center)
            assertEquals(i + 1, pressedWords.last(), "word $i of ${words.size}")
        }
        val before = pressedWords.size
        // The ayah's own mark is no word of it, and neither is the room at the end of its last line.
        tap(words.last().box.center)
        tap(Offset(words.last().box.left - 60f, words.last().box.center.y))
        assertEquals(listOf<Int?>(null, null), pressedWords.drop(before))
        assertTrue(told.isEmpty(), "the wheel was not taken hold of")
    }

    @Test
    fun the_ayah_the_wheel_holds_has_words_to_press_and_a_drag_is_no_press() {
        marks = true
        show()
        drag(by = -(band().height * 0.8f))
        stands(START + 1)
        assertEquals(emptyList(), pressedWords, "the drag is no press")
        tap(wordsOf(START + 1).words.first().box.center)
        assertEquals(listOf<Int?>(1), pressedWords, "a mistake may be in the ayah before the recited one")
        pressedWords.clear()
        browsed = null
        stands(START)
        tap(wordsOf(START).words[1].box.center)
        assertEquals(listOf<Int?>(2), pressedWords)
        holds = false
        compose.waitForIdle()
        tap(wordsOf(START).words[1].box.center)
        assertEquals(1, pressedWords.size, "a phone that lost the live marks nothing")
    }

    /** The word under the finger, wherever a long ayah was left in its band. */
    @Test
    fun a_long_ayah_that_was_rolled_has_its_words_where_they_are_seen() {
        marks = true
        reciter = LONG
        show()
        drag(by = -400f)
        stands(LONG)
        val inside = band()
        val seen = wordsOf(LONG).words.withIndex()
            .filter { (_, word) -> word.box.top > inside.top && word.box.bottom < inside.bottom }
        assertTrue(seen.first().index > 0, "it was rolled past its first line")
        for ((i, word) in listOf(seen.first(), seen[seen.size / 2])) {
            tap(word.box.center)
            assertEquals(i + 1, pressedWords.last())
        }
    }

    /**
     * The wavy line stands under its own word: only there does a marked ayah differ from the same one unmarked. And it
     * runs through no letter and no mark.
     */
    @Test
    fun the_marked_word_and_no_other_has_the_line_under_it() {
        marks = true
        show()
        val plain = compose.onRoot().captureToImage().toPixelMap()
        val words = wordsOf(START).words
        for (place in listOf(1, 2, words.size - 1)) {
            marked = place
            compose.waitForIdle()
            val now = compose.onRoot().captureToImage().toPixelMap()
            val changed = (0 until plain.height).flatMap { y ->
                (0 until plain.width).filter { x -> plain[x, y] != now[x, y] }.map { x -> x to y }
            }
            val box = words[place - 1].box
            assertTrue(changed.isNotEmpty(), "word $place has a line")
            assertTrue(changed.all { (x, _) -> x + HAIR >= box.left && x - HAIR <= box.right }, "word $place: across")
            assertTrue(changed.all { (_, y) -> y >= box.center.y && y <= box.bottom + HAIR }, "word $place: under it")
            assertEquals(0, changed.count { (x, y) -> plain[x, y].luminance() < DARK }, "word $place: of the ink")
            val reach = changed.maxOf { it.first } - changed.minOf { it.first }
            assertEquals(box.width, reach.toFloat(), 3 * HAIR, "as long as the word")
        }
    }

    @Test
    fun a_screen_reader_marks_the_word_after_and_takes_the_mark_away() {
        marks = true
        show()
        fun node() = compose.onNodeWithContentDescription(said(START)).fetchSemanticsNode().config
        fun offered() = node().getOrNull(SemanticsActions.CustomActions).orEmpty()
        fun does(label: String) = compose.runOnUiThread { offered().first { it.label == label }.action() }
        assertEquals(listOf(NEXT, PREVIOUS, NEXT_WORD), offered().map { it.label })
        does(NEXT_WORD)
        assertEquals(listOf<Int?>(1), pressedWords)
        marked = 1
        compose.waitForIdle()
        assertEquals("$MARKED 1", node().getOrNull(SemanticsProperties.StateDescription))
        does(NEXT_WORD)
        does(NO_WORD)
        assertEquals(listOf<Int?>(1, 2, null), pressedWords)
        // After the last word there is none.
        marked = ayah(START).size - 1
        compose.waitForIdle()
        assertEquals(listOf(NEXT, PREVIOUS, NO_WORD), offered().map { it.label })
        // The ayah it is moved to has words of its own to mark, and no mark yet.
        marked = null
        compose.waitForIdle()
        does(NEXT)
        stands(START + 1)
        val beside = compose.onNodeWithContentDescription(said(START + 1)).fetchSemanticsNode().config
        assertEquals(
            listOf(NEXT, PREVIOUS, NEXT_WORD),
            beside.getOrNull(SemanticsActions.CustomActions).orEmpty().map { it.label },
        )
        assertEquals(null, beside.getOrNull(SemanticsProperties.StateDescription))
    }

    // ---- The font

    @Test
    fun a_font_that_arrives_is_not_put_on_a_verse_that_is_being_read_but_on_one_out_of_sight() {
        show()
        val stoodIn = assertNotNull(wordsOf(START).words.first().font)
        val file = File("src/commonMain/composeResources/font/ibm_plex_sans_arabic_regular.ttf")
        val seen = drawn.size
        fonts = (0..LAST).associateWith { PageFont.Exact(it + 1, file.path) }
        laidOut()
        listOf(START - 1, START, START + 1, START + 2).forEach { at ->
            drawn.drop(seen).filter { it.words.firstOrNull()?.drawn == "كلمة$at" }.forEach { verse ->
                assertEquals(stoodIn, verse.words.first().font, "ayah $at keeps the font it was read in")
            }
        }

        // Rolled away and back: it is in its page's own font, laid out while nobody saw it.
        reciter = START + 6
        stands(START + 6)
        laidOut()
        reciter = START
        stands(START)
        val now = drawn.last { it.words.size == ayah(START).size && it.words.first().drawn == "" }
        assertNotEquals(stoodIn, now.words.first().font)
    }

    // ---- What a screen reader does

    @Test
    fun a_screen_reader_moves_the_band_by_name_and_presses_an_ayah_beside_it() {
        show()
        compose.onNode(hasContentDescription(said(START + 1)) and button).assertExists()
        compose.onNode(hasContentDescription(said(START + 2)) and button).assertExists()
        compose.onNode(hasContentDescription(said(START - 1)) and button).assertExists()
        compose.runOnIdle { }
        val actions = compose.onNodeWithContentDescription(said(START)).fetchSemanticsNode().config
            .getOrNull(SemanticsActions.CustomActions).orEmpty()
        assertEquals(listOf(NEXT, PREVIOUS), actions.map { it.label })
        compose.runOnUiThread { actions.first().action() }
        stands(START + 1)
        assertEquals(START + 1 to false, told.last())
        assertTrue(abs(band().width - 338 * 3) <= 3, "the band is as wide as the card's inside: ${band().width}")
    }

    private companion object {
        const val START = 20
        const val LONG = 30
        const val LAST = 99
        const val STEPS = 10
        const val FRAMES = 30
        const val WAIT = 20_000L
        const val FOLLOWS = "يتبع"
        const val BROWSES = "تتصفح"
        const val HERE = "هنا"
        const val BACK = "عد"
        const val NEXT = "التالية"
        const val PREVIOUS = "السابقة"
        const val PICK = "اختر"
        const val NEXT_WORD = "علّم الكلمة التالية"
        const val NO_WORD = "أزل العلامة"
        const val MARKED = "معلّمة"
        const val HAIR = 4f
        const val DARK = 0.5f
    }
}

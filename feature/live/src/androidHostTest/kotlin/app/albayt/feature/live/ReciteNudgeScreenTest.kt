package app.albayt.feature.live

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.PersonId
import app.albayt.core.model.AyahKey
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A moderator's nudge on the reciter's page, laid out and read (design v10 S3c). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReciteNudgeScreenTest : ReciteScreenCheck() {

    private fun nudged(nudge: HisNudge? = NUDGE, live: RecitedLive = reciting()) = live(live).copy(nudge = nudge)

    /** Where the first words of [ayah] in the page stand: its words of the line they begin in. */
    private fun firstOf(ayah: String): DpRect {
        val stop = compose.onAllNodes(hasContentDescription("البقرة ، الآية $ayah", substring = true))
        return (0 until stop.fetchSemanticsNodes().size).map { stop[it].getBoundsInRoot() }.minBy { it.top }
    }

    /** The whole dark line, from its words and its act. */
    private fun line(words: String): DpRect {
        val said = compose.onNode(hasText(words)).getBoundsInRoot()
        val act = compose.onNode(hasText("تمّ") and button).getBoundsInRoot()
        return DpRect(minOf(said.left, act.left), minOf(said.top, act.top), said.right, maxOf(said.bottom, act.bottom))
    }

    @Test
    fun one_line_says_whose_it_is_and_where_by_itself_and_goes_when_he_says_that_he_saw_it() {
        show(nudged())
        see(AT_THE_WORD)
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)).assertExists()
        press("تمّ")
        assertEquals(listOf<ReciteIntent>(ReciteIntent.NudgeSeen), asked)
        state = nudged(null)
        compose.waitForIdle()
        gone(AT_THE_WORD, "تمّ")
    }

    @Test
    fun without_a_word_or_a_name_or_the_word_in_front_of_him_it_says_what_there_is_to_say() {
        show(nudged(NUDGE.copy(word = null)))
        see("\u2068ليلى\u2069 ، مشرف: نكزة عند الآية ١٤٣.")
        for ((nudge, words) in listOf(
            NUDGE.copy(name = null) to "نكزة من المشرف عند هذه الكلمة.",
            NUDGE.copy(name = null, word = null) to "نكزة من المشرف عند الآية ١٤٣.",
            // He has turned the page already: the word is not in front of him.
            NUDGE.copy(ayah = AyahKey(2, 141)) to "\u2068ليلى\u2069 ، مشرف: نكزة عند الآية ١٤١.",
        )) {
            state = nudged(nudge)
            compose.waitForIdle()
            see(words)
        }
    }

    @Test
    fun it_stands_beside_what_his_own_press_came_to_and_over_the_sheet_of_the_chat() {
        show(nudged().copy(said = ReciteSaid.NotDone(Problem.of(Cause.Service)), chat = aChat(), chatSheet = true))
        see(AT_THE_WORD, "تعذّر ذلك ، الخدمة لا تستجيب الآن ، حاول بعد قليل.")
        asked.clear()
        press("تمّ")
        assertEquals(listOf<ReciteIntent>(ReciteIntent.NudgeSeen), asked, "and it is pressed there")
    }

    @Test
    fun a_break_has_none() {
        show(nudged(live = aBreak()))
        gone(AT_THE_WORD)
    }

    // The word is never under the line that speaks of it.

    private fun theWordIsFree() {
        val word = firstOf("١٤٣")
        assertTrue(line(AT_THE_WORD).bottom <= word.top, "the line ends at ${line(AT_THE_WORD)}, the word is at $word")
    }

    @Test
    fun on_a_phone_the_word_is_free_of_it() {
        show(nudged())
        theWordIsFree()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
    fun on_the_narrowest_phone_at_the_largest_text_the_word_is_free_of_it() {
        show(nudged(), textScale = 2f)
        theWordIsFree()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w640dp-h360dp-land-xxhdpi")
    fun on_its_side_at_the_largest_text_the_page_comes_to_the_word_and_it_is_free_of_it() {
        show(nudged(null), textScale = 2f)
        val before = firstOf("١٤٣").top
        state = nudged()
        compose.waitForIdle()
        theWordIsFree()
        assertTrue(firstOf("١٤٣").bottom <= 360.dp)
        // «تمّ», and he reads on from where he is: the page does not move under him.
        val now = firstOf("١٤٣").top
        state = nudged(null)
        compose.waitForIdle()
        assertEquals(now, firstOf("١٤٣").top)
        assertTrue(now != before, "it had moved to give the word its room")
    }

    private companion object {
        val NUDGE = HisNudge(AyahKey(2, 143), word = 4, PersonId("layla"), "ليلى")
        const val AT_THE_WORD = "\u2068ليلى\u2069 ، مشرف: نكزة عند هذه الكلمة."
    }
}

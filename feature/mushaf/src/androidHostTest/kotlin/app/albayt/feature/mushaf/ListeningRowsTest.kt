package app.albayt.feature.mushaf

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.FontsProgress
import app.albayt.core.model.AyahKey
import app.albayt.core.model.ListenUntil
import app.albayt.core.model.PlayScope
import app.albayt.core.model.PlaybackState
import app.albayt.core.model.Reciter
import app.albayt.core.model.SleepTimer
import app.albayt.core.ui.ScreenState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The two listening rows of «إعدادات القراءة» on the real screen (design v10 Q5; docs/specs/screens.md, «إعدادات
 * القراءة»), with real presses: where they stand, what each says of the player's choice and what a screen reader
 * hears of it, the choices each opens in the settings' place with the one that holds marked, the time left on a
 * timer that counts, and that a long value at the largest text on the narrowest phone cuts nothing.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class ListeningRowsTest {

    @get:Rule
    val compose = createComposeRule()

    private val intents = mutableListOf<MushafIntent>()

    /** «إعدادات القراءة» open over page 50, with nothing chosen for listening yet. */
    private var state by mutableStateOf(
        MushafUiState(
            opening = 50,
            look = ReadingLook(),
            current = 50,
            fonts = inDigitalKhatt,
            pages = mapOf(50 to ScreenState.Content(samplePage(50))),
            fontsProgress = FontsProgress(present = 604, running = false),
            settingsOpen = true,
            listening = ListeningRows(),
        ),
    )

    @Test
    fun the_three_rows_stand_first_in_the_list_and_say_what_is_chosen_under_their_names() {
        show()
        val tops = listOf(
            "لون الصفحة",
            "الهوامش",
            WHO,
            UNTIL,
            SLEEP,
            "أبقِ الشاشة مضيئة",
            "أخفِ الأشرطة وحدها",
            "التنزيلات",
        )
            .map { compose.onNodeWithText(it).assertIsDisplayed().getBoundsInRoot().top }
        assertEquals(tops.sorted(), tops, "the page's look, the three listening rows, the switches, the downloads")

        // A screen reader hears the row's name, then what is chosen, and that a press changes the choice.
        compose.onNode(row(WHO)).assert(says(WHO, "علي جابر")).assert(changesTheChoice())
        compose.onNode(row(UNTIL)).assert(says(UNTIL, WHOLE)).assert(changesTheChoice())
        compose.onNode(row(SLEEP)).assert(says(SLEEP, "متوقف")).assert(changesTheChoice())

        state = state.copy(listening = ListeningRows(ListenUntil.QuarterEnd, sleepTimer = SleepTimer.Sixty))
        compose.onNode(row(UNTIL)).assert(says(UNTIL, "نهاية الربع"))
        compose.onNode(row(SLEEP)).assert(says(SLEEP, "٦٠ دقيقة"))
    }

    @Test
    fun until_the_player_s_choices_are_read_their_rows_are_not_drawn() {
        state = state.copy(listening = null)
        show()
        compose.onNodeWithText("أبقِ الشاشة مضيئة").assertIsDisplayed()
        listOf(
            WHO,
            UNTIL,
            SLEEP,
            WHOLE,
            "متوقف",
        ).forEach { compose.onAllNodesWithText(it).assertCountEquals(0) }
    }

    @Test
    fun a_press_on_a_row_asks_for_its_choices() {
        show()
        compose.onNode(row(UNTIL)).performClick()
        assertEquals(MushafIntent.ListeningChoices(ListeningRow.Until), intents.last())
        compose.onNode(row(SLEEP)).performClick()
        assertEquals(MushafIntent.ListeningChoices(ListeningRow.SleepTimer), intents.last())
    }

    @Test
    fun the_reciters_are_offered_by_name_with_the_one_who_is_heard_marked_and_a_press_chooses() {
        show()
        compose.onNode(row(WHO)).performClick()
        assertEquals(MushafIntent.ListeningChoices(ListeningRow.Reciter), intents.last())
        state = state.copy(choosing = ListeningRow.Reciter)
        compose.onNodeWithText(WHO).assert(isHeading())
        compose.onNode(choice("علي جابر")).assertIsSelected()
        compose.onNode(choice("محمد أيوب")).assertIsNotSelected().performClick()
        assertEquals(MushafIntent.Choose(ReadingChoice.Who(Reciter.MuhammadAyyub)), intents.last())
        state = state.copy(choosing = null, listening = ListeningRows(reciter = Reciter.MuhammadAyyub))
        compose.onNode(row(WHO)).assert(says(WHO, "محمد أيوب"))
    }

    @Test
    fun the_player_bar_s_caption_asks_for_the_reciter_whose_choices_stand_over_the_page() {
        val ayah = AyahKey(2, 1)
        state = state.copy(
            settingsOpen = false,
            playback = PlaybackState(PlayScope.FromHere(ayah), ayah, playing = true),
            playingSurah = "البقرة",
        )
        show()
        compose.onNode(hasText("علي جابر") and hasClickAction()).performClick()
        assertEquals(MushafIntent.AskReciter, intents.last())
        state = state.copy(choosing = ListeningRow.Reciter)
        compose.onNode(choice("محمد أيوب")).performClick()
        assertEquals(MushafIntent.Choose(ReadingChoice.Who(Reciter.MuhammadAyyub)), intents.last())
    }

    @Test
    fun the_ends_take_the_settings_place_with_the_one_that_holds_marked_and_a_press_chooses() {
        state = state.copy(choosing = ListeningRow.Until)
        show()
        // The settings are not under the choices on the screen: their place is taken.
        listOf("إعدادات القراءة", "لون الصفحة", SLEEP, "التنزيلات")
            .forEach { compose.onAllNodesWithText(it).assertCountEquals(0) }
        compose.onNodeWithText(UNTIL).assert(isHeading())
        val tops = ENDS.map { compose.onNode(choice(it)).assertIsDisplayed().getBoundsInRoot().top }
        assertEquals(tops.sorted(), tops, "the whole Quran, then the parts in the brief's order")
        // An ayah is picked on the page, which is not built: nothing here offers one.
        compose.onAllNodesWithText("آية أختارها").assertCountEquals(0)

        compose.onNode(choice(WHOLE)).assertIsSelected()
        compose.onNode(choice("نهاية الحزب")).assertIsNotSelected().performClick()
        assertEquals(MushafIntent.Choose(ReadingChoice.Until(ListenEnd.Hizb)), intents.last())
        compose.onNode(choice("نهاية الربع")).assertIsNotSelected().performClick()
        assertEquals(MushafIntent.Choose(ReadingChoice.Until(ListenEnd.Quarter)), intents.last())
        // The one that holds is a way back: it asks for itself, which changes nothing.
        compose.onNode(choice(WHOLE)).performClick()
        assertEquals(MushafIntent.Choose(ReadingChoice.Until(ListenEnd.Quran)), intents.last())
        compose.onNode(choice("نهاية السورة")).performClick()
        assertEquals(MushafIntent.Choose(ReadingChoice.Until(ListenEnd.Surah)), intents.last())

        state = state.copy(listening = ListeningRows(ListenUntil.HizbEnd))
        compose.onNode(choice("نهاية الحزب")).assertIsSelected()
        compose.onNode(choice(WHOLE)).assertIsNotSelected()
    }

    @Test
    fun a_chosen_ayah_the_player_holds_is_named_in_the_row_and_is_the_marked_choice() {
        state = state.copy(listening = ListeningRows(ListenUntil.Ayah(AyahKey(3, 200)), untilSurah = "آل عمران"))
        show()
        compose.onNode(row(UNTIL)).assert(says(UNTIL, AYAH))

        state = state.copy(choosing = ListeningRow.Until)
        ENDS.forEach { compose.onNode(choice(it)).assertIsNotSelected() }
        compose.onNode(choice("آية أختارها")).assertIsSelected().assert(says("آية أختارها", AYAH)).performClick()
        assertEquals(MushafIntent.ListeningChoices(row = null), intents.last(), "it only goes back: nothing is asked")
    }

    @Test
    fun the_timer_s_choices_are_the_design_s_four_with_the_one_that_holds_marked() {
        val thirty = ListeningRows(sleepTimer = SleepTimer.Thirty)
        state = state.copy(choosing = ListeningRow.SleepTimer, listening = thirty)
        show()
        compose.onAllNodesWithText("إعدادات القراءة").assertCountEquals(0)
        compose.onNodeWithText(SLEEP).assert(isHeading())
        val times = listOf("متوقف", "١٥ دقيقة", "٣٠ دقيقة", "٦٠ دقيقة")
        val tops = times.map { compose.onNode(choice(it)).assertIsDisplayed().getBoundsInRoot().top }
        assertEquals(tops.sorted(), tops)
        times.forEach { time ->
            val row = compose.onNode(choice(time))
            if (time == "٣٠ دقيقة") row.assertIsSelected() else row.assertIsNotSelected()
        }

        SleepTimer.entries.zip(times).forEach { (timer, words) ->
            compose.onNode(choice(words)).performClick()
            assertEquals(MushafIntent.Choose(ReadingChoice.Sleep(timer)), intents.last())
        }
    }

    @Test
    fun while_a_timer_counts_its_row_says_the_time_left_and_is_not_announced_as_it_changes() {
        show()
        val left = mapOf(
            15 to "بقيت ١٥ دقيقة",
            11 to "بقيت ١١ دقيقة",
            5 to "بقيت ٥ دقائق",
            2 to "بقيت دقيقتان",
            1 to "بقيت دقيقة واحدة",
            0 to "حتى نهاية الآية",
        )
        left.forEach { (minutes, words) ->
            state = state.copy(listening = ListeningRows(sleepTimer = SleepTimer.Fifteen, sleepMinutesLeft = minutes))
            compose.onNode(row(SLEEP)).assert(says(SLEEP, words))
        }
        // The row changes by itself once a minute: a screen reader says it when asked, not each time.
        val row = compose.onNode(row(SLEEP)).fetchSemanticsNode()
        assertFalse(SemanticsProperties.LiveRegion in row.config, "not a live region")

        state = state.copy(listening = ListeningRows(sleepTimer = SleepTimer.Fifteen))
        compose.onNode(row(SLEEP)).assert(says(SLEEP, "١٥ دقيقة"))
    }

    @Test
    @Config(qualifiers = "w320dp-h480dp-xxhdpi")
    fun at_the_largest_text_on_a_small_phone_a_long_value_cuts_nothing_and_leaves_the_arrow_its_room() {
        state = state.copy(
            listening = ListeningRows(ListenUntil.Ayah(AyahKey(3, 200)), "آل عمران", SleepTimer.Sixty, 12),
        )
        show(fontScale = 2f)
        val screen = compose.onNode(isRoot()).getBoundsInRoot()
        val arrow = Space.rowPaddingH + Space.rowPartsGap + Size.iconMedium
        listOf(UNTIL to AYAH, SLEEP to "بقيت ١٢ دقيقة").forEach { (title, value) ->
            val row = compose.onNode(row(title)).performScrollTo().assertIsDisplayed().getBoundsInRoot()
            assertTrue(row.left >= screen.left && row.right <= screen.right, "$title is inside the screen: $row")
            listOf(title, value).forEach { words ->
                val text = compose.onNodeWithText(words, useUnmergedTree = true)
                assertWhole(words)
                // Right to left: the words start at the right, and the arrow is at the row's left end.
                val bounds = text.getBoundsInRoot()
                assertTrue(bounds.left >= row.left + arrow, "«$words» keeps clear of the arrow: $bounds in $row")
                assertTrue(bounds.right <= row.right, "«$words» is inside its row: $bounds in $row")
            }
            compose.onNode(row(title)).performClick()
        }
        assertEquals(MushafIntent.ListeningChoices(ListeningRow.SleepTimer), intents.last())

        // The choices at the same size: each is whole, inside the screen, and can be reached and pressed.
        state = state.copy(choosing = ListeningRow.Until)
        (ENDS + "آية أختارها").forEach { words ->
            val row = compose.onNode(choice(words)).performScrollTo().assertIsDisplayed().getBoundsInRoot()
            assertTrue(row.left >= screen.left && row.right <= screen.right && row.bottom <= screen.bottom, "$row")
            assertWhole(words)
        }
    }

    private fun show(fontScale: Float = 1f) = compose.setContent {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
            AppTheme { MushafScreen(state, { intents += it }) }
        }
    }

    /**
     * The words [text] are drawn whole, as the text itself reports its layout: no line is wider than the room the
     * text took, and none is cut below. (Its own word for a cut width does not hold for right-to-left words that
     * take less than the room offered, so the lines are measured.)
     */
    private fun assertWhole(text: String) {
        val node = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        val layout = results.single()
        val widest = (0 until layout.lineCount).maxOf { layout.getLineRight(it) - layout.getLineLeft(it) }
        assertTrue(widest <= layout.size.width + 1f, "«$text» is $widest wide in ${layout.size}")
        assertFalse(layout.didOverflowHeight, "«$text» is cut below")
    }

    /** A row of the settings' list, which is pressed as a whole, by its name. */
    private fun row(title: String) =
        SemanticsMatcher.keyIsDefined(SemanticsProperties.Role) and (hasText(title) or hasAnyDescendant(hasText(title)))

    /** One choice of a row's sheet, by its words. */
    private fun choice(text: String) = hasText(text) and hasClickAction()

    /** What a screen reader is given for the row, in order: its name, then what is chosen. */
    private fun says(title: String, value: String) = SemanticsMatcher("says «$title», then «$value»") { node ->
        node.config.getOrNull(SemanticsProperties.Text)?.map { it.text } == listOf(title, value)
    }

    private fun changesTheChoice() = SemanticsMatcher("says a press changes the choice") { node ->
        val press = node.config.getOrNull(SemanticsActions.OnClick)
        press != null && press.label == "تغيير الاختيار" && press.action != null
    }

    private fun isHeading() = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

    private companion object {
        const val WHO = "القارئ"
        const val UNTIL = "استمع حتى"
        const val SLEEP = "مؤقت النوم"

        /** What holds until the person chooses. */
        const val WHOLE = "القرآن كله ، ويتكرر"
        val ENDS = listOf(WHOLE, "نهاية السورة", "نهاية الحزب", "نهاية الربع")

        /** The last ayah of آل عمران, as a chosen ayah is named. */
        const val AYAH = "آل عمران ، الآية ٢٠٠"
    }
}

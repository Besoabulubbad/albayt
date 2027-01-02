package app.albayt.feature.dhikr

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.domain.StationNow
import app.albayt.core.model.Reciter
import app.albayt.core.model.SleepTimer
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * «إذاعة القرآن» (design v10 R1; docs/specs/screens/dhikr.md, "The radio's own page"), read and pressed as a screen
 * reader and a finger do: what the head says and offers in each state of the radio, the gear, what each of the
 * three rows says and does, and that everything is reached at the largest text on a phone on its side. The sheet
 * the gear opens is read in [RadioSettingsTest].
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class RadioScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val sent = mutableListOf<RadioIntent>()
    private var state by mutableStateOf(RadioUiState(sleepTimer = SleepTimer.Off, autoplay = false))
    private var textScale by mutableStateOf(1f)

    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private val quiet = SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription)
    private val saidByItself = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

    private val onAir = RadioAir.Playing(surah = "البقرة", next = "آل عمران")

    private fun DpRect.rect() = Rect(left.value, top.value, right.value, bottom.value)

    @Composable
    private fun Scaled(content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, textScale), content = content)
    }

    private fun show(
        air: RadioAir = RadioAir.Stopped,
        timer: SleepTimer? = SleepTimer.Off,
        left: Int? = null,
        autoplay: Boolean? = false,
        settings: Boolean = false,
    ) {
        state = RadioUiState(air, timer, left, autoplay, settings)
        compose.setContent { Scaled { AppTheme { RadioScreen(state, { sent += it }, still = true) } } }
        compose.waitForIdle()
    }

    private fun says(word: String) = compose.onAllNodes(hasText(word, substring = true)).fetchSemanticsNodes().size

    private fun row(title: String) = compose.onNode(hasText(title) and button)

    /**
     * The reciter's name in the page's head. The row «المحطة» says the same name and nothing else, since the app
     * names no riwayah, so the name is on the page twice: here, and in that row.
     */
    private val inTheHead = hasText(STATION) and !hasText("المحطة")

    // The top bar

    @Test
    fun the_top_bar_names_the_radio_back_leaves_it_and_its_gear_opens_the_settings() {
        show()
        compose.onNodeWithText(TITLE).assertExists()
        compose.onNodeWithContentDescription(BACK).performClick()
        compose.onNodeWithContentDescription(SETTINGS)
            .assert(button)
            .assertWidthIsAtLeast(TARGET)
            .assertHeightIsAtLeast(TARGET)
            .performClick()
        assertEquals(listOf(RadioIntent.Back, RadioIntent.Settings(open = true)), sent)
        // The sheet is not there until it is asked for.
        assertEquals(0, says(AUTOPLAY))
    }

    @Test
    fun the_gear_is_there_in_every_state_of_the_radio() {
        show()
        listOf(RadioAir.Stopped, RadioAir.Loading, onAir, RadioAir.NoConnection, RadioAir.Failed).forEach { air ->
            state = state.copy(air = air)
            compose.waitForIdle()
            compose.onNodeWithContentDescription(SETTINGS).assertIsEnabled()
        }
    }

    // The head, state by state

    @Test
    fun stopped_it_names_the_reciter_says_press_to_listen_and_its_dial_is_the_play() {
        show()
        compose.onNode(inTheHead).assertExists()
        compose.onNodeWithText(PRESS).assertExists()
        listOf("الآن", "على الهواء", "بعدها", NEEDS, FAILED, LOADING, RETRY).forEach { assertEquals(0, says(it), it) }
        compose.onNodeWithContentDescription(PLAY).assert(button and quiet).assertIsEnabled().performClick()
        assertEquals(listOf<RadioIntent>(RadioIntent.Dial), sent)
    }

    @Test
    fun on_air_it_says_the_surah_and_the_one_after_it_and_its_dial_stops_the_radio() {
        show(onAir)
        compose.onNodeWithText("على الهواء ، الآن: سورة البقرة").assertExists()
        compose.onNodeWithText("بعدها: سورة آل عمران").assertExists()
        assertEquals(0, says(PRESS))
        assertEquals(0, says(RETRY))
        // What is on air is not said by itself: it would be spoken over the recitation.
        compose.onAllNodes(saidByItself).assertCountEquals(0)
        // A radio has no pause: the two bars are heard as the stop.
        compose.onNodeWithContentDescription(STOP).assert(button and quiet).assertIsEnabled().performClick()
        compose.onAllNodesWithContentDescription(PLAY).assertCountEquals(0)
        assertEquals(listOf<RadioIntent>(RadioIntent.Dial), sent)
    }

    @Test
    fun on_air_with_names_that_cannot_be_read_it_says_only_that_it_is_on_air() {
        show(RadioAir.Playing(surah = null, next = null))
        compose.onNodeWithText("على الهواء").assertExists()
        assertEquals(0, says("الآن"))
        assertEquals(0, says("بعدها"))
    }

    @Test
    fun while_the_sound_is_on_its_way_it_says_so_and_the_dial_is_the_stop_with_its_state() {
        show(RadioAir.Loading)
        compose.onNodeWithText(LOADING).assertExists()
        assertEquals(0, says("بعدها"))
        compose.onNodeWithContentDescription(STOP)
            .assert(button)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, LOADING))
            .performClick()
        assertEquals(listOf<RadioIntent>(RadioIntent.Dial), sent)
    }

    @Test
    fun without_a_connection_the_dial_is_off_the_words_are_said_by_themselves_and_retry_is_offered() {
        show(RadioAir.NoConnection)
        compose.onNode(hasText(NEEDS) and saidByItself).assertExists()
        assertEquals(0, says("بعدها"))
        // The dial cannot be pressed, and says why.
        compose.onNodeWithContentDescription(PLAY)
            .assertIsNotEnabled()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "تحتاج اتصالًا"))
        val retry = compose.onNode(hasText(RETRY) and button)
        retry.assertIsEnabled().performClick()
        assertEquals(listOf<RadioIntent>(RadioIntent.Retry), sent)
    }

    @Test
    fun after_another_failure_it_says_that_it_failed_and_both_the_dial_and_retry_try_again() {
        show(RadioAir.Failed)
        compose.onNode(hasText(FAILED) and saidByItself).assertExists()
        assertEquals(0, says(NEEDS))
        compose.onNodeWithContentDescription(PLAY).assert(button and quiet).assertIsEnabled().performClick()
        compose.onNode(hasText(RETRY) and button).performClick()
        assertEquals(listOf(RadioIntent.Dial, RadioIntent.Retry), sent)
    }

    @Test
    fun the_dial_is_a_whole_target_in_every_state() {
        show()
        val states = listOf(RadioAir.Stopped to PLAY, RadioAir.Loading to STOP, onAir to STOP, RadioAir.Failed to PLAY)
        states.forEach { (air, label) ->
            state = state.copy(air = air)
            compose.waitForIdle()
            compose.onNodeWithContentDescription(label).assertWidthIsAtLeast(TARGET).assertHeightIsAtLeast(TARGET)
        }
    }

    // The three rows

    @Test
    fun the_stations_row_says_the_station_and_opens_the_stations() {
        show(onAir)
        val station = row("المحطة")
        // The reciter's name and nothing else: the app names no riwayah (the owner, 26 December 2026).
        val words = station.fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }
        assertEquals(listOf("المحطة", STATION), words)
        station.performClick()
        assertEquals(listOf<RadioIntent>(RadioIntent.Stations(open = true)), sent)
    }

    @Test
    fun the_stations_are_named_by_their_reciters_say_what_each_is_on_and_a_press_chooses() {
        show(onAir)
        state = state.copy(
            stationsOpen = true,
            stations = listOf(
                StationNow(Reciter.AliJaber, "البقرة"),
                StationNow(Reciter.MuhammadAyyub, "يس"),
            ),
        )
        compose.waitForIdle()
        compose.onNodeWithText("المحطات").assertExists()
        compose.onNode(hasText(STATION) and hasText("الآن: سورة البقرة") and isSelectable()).assertIsSelected()
        val other = compose.onNode(hasText("محمد أيوب") and hasText("الآن: سورة يس") and isSelectable())
        other.assertIsNotSelected().performClick()
        assertEquals(listOf<RadioIntent>(RadioIntent.ChooseStation(Reciter.MuhammadAyyub)), sent)
        state = state.copy(station = Reciter.MuhammadAyyub, stationsOpen = false)
        compose.waitForIdle()
        assertEquals(0, says(STATION))
        assertEquals(2, says("محمد أيوب"), "in the head and in the row")
    }

    @Test
    fun the_timers_row_says_what_is_chosen_in_the_radios_words_and_a_press_opens_the_settings() {
        show()
        val timer = row("مؤقت النوم")
        timer.assert(hasText("مطفأ")).assertHasClickAction().assertHeightIsAtLeast(TARGET)
        val press = timer.fetchSemanticsNode().config.getOrNull(SemanticsActions.OnClick)?.label
        assertEquals("تغيير الاختيار", press)
        timer.performClick()
        assertEquals(listOf<RadioIntent>(RadioIntent.Settings(open = true)), sent)

        listOf(SleepTimer.Fifteen to "١٥ د", SleepTimer.Thirty to "٣٠ د", SleepTimer.Sixty to "ساعة").forEach {
            state = state.copy(sleepTimer = it.first)
            compose.waitForIdle()
            row("مؤقت النوم").assert(hasText(it.second))
        }
    }

    @Test
    fun while_a_timer_counts_its_row_says_the_time_left_and_at_the_end_that_the_ayah_is_heard_out() {
        show(onAir, SleepTimer.Thirty, left = 12)
        row("مؤقت النوم").assert(hasText("بقيت ١٢ دقيقة"))
        val words = listOf(1 to "بقيت دقيقة واحدة", 2 to "بقيت دقيقتان", 5 to "بقيت ٥ دقائق", 0 to "حتى نهاية الآية")
        words.forEach { (left, said) ->
            state = state.copy(sleepMinutesLeft = left)
            compose.waitForIdle()
            row("مؤقت النوم").assert(hasText(said))
        }
        // The row is not announced as it changes: it would be read out over the recitation.
        compose.onAllNodes(saidByItself).assertCountEquals(0)
    }

    @Test
    fun the_timers_row_is_not_drawn_until_its_choice_is_read_and_the_other_two_are() {
        show(timer = null)
        assertEquals(0, says("مؤقت النوم"))
        compose.onNodeWithText("المحطة").assertExists()
        row(OPEN_SURAH).assertExists()
    }

    @Test
    fun open_the_surah_says_where_and_asks_for_it_in_every_state() {
        show()
        listOf(RadioAir.Stopped, RadioAir.Loading, onAir, RadioAir.NoConnection, RadioAir.Failed).forEach { air ->
            state = state.copy(air = air)
            compose.waitForIdle()
            row(OPEN_SURAH).assert(hasText("في المصحف ، لتتابع بعينك")).assertHeightIsAtLeast(TARGET).performClick()
        }
        assertEquals<List<RadioIntent>>(List(STATES) { RadioIntent.OpenSurah }, sent)
    }

    @Test
    fun no_number_of_an_ayah_is_on_the_page_and_the_line_about_a_station_is() {
        show(onAir)
        assertEquals(0, says("الآية"))
        assertEquals(0, says("آية"))
        compose.onNodeWithText(ABOUT).assertExists()
    }

    // Every size

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h360dp-land-xxhdpi")
    fun on_a_phone_on_its_side_at_the_largest_text_every_row_is_reached_by_scrolling_under_the_top_bar() {
        textScale = LARGEST
        show(onAir, SleepTimer.Thirty, left = 12)
        val screen = compose.onRoot().getBoundsInRoot().rect()
        assertTrue(screen.height <= SHORT, "the screen is short: $screen")
        val last = row(OPEN_SURAH)
        assertNotEquals(whole(last), last.getBoundsInRoot().rect(), "the last row is not all on screen")

        last.performScrollTo()
        compose.waitForIdle()
        assertEquals(whole(last), last.getBoundsInRoot().rect(), "all of it is on the screen now")
        val bar = compose.onNodeWithText(TITLE).getBoundsInRoot().rect()
        assertTrue(bar.top >= 0f && bar.bottom <= last.getBoundsInRoot().rect().top, "the top bar stays over it")
        last.performClick()
        compose.onNode(hasText(ABOUT)).performScrollTo().assertExists()
        assertEquals(listOf<RadioIntent>(RadioIntent.OpenSurah), sent)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h568dp-xhdpi")
    fun at_320_and_the_largest_text_the_words_of_the_head_are_all_inside_the_screen() {
        textScale = LARGEST
        show(onAir)
        val screen = compose.onRoot().getBoundsInRoot().rect()
        val head = listOf(hasText("على الهواء ، الآن: سورة البقرة"), hasText("بعدها: سورة آل عمران"), inTheHead)
        head.forEach { words ->
            val at = compose.onNode(words).getBoundsInRoot().rect()
            assertTrue(at.left >= 0f && at.right <= screen.right, "${words.description} at $at is inside $screen")
        }
    }

    /** Where all of [node] is, also the part that the edge of the page cuts. */
    private fun whole(node: SemanticsNodeInteraction) = node.getUnclippedBoundsInRoot().rect()

    private companion object {
        const val TITLE = "إذاعة القرآن"
        const val BACK = "رجوع"
        const val STATION = "علي جابر"
        const val PRESS = "اضغط للاستماع"
        const val LOADING = "يُحمَّل الصوت"
        const val NEEDS = "الإذاعة تحتاج اتصالًا"
        const val FAILED = "تعذّر تشغيل الإذاعة"
        const val RETRY = "أعد المحاولة"
        const val PLAY = "شغّل الإذاعة"
        const val STOP = "أوقف الإذاعة"
        const val OPEN_SURAH = "افتح السورة التي تُتلى"
        const val SETTINGS = "إعدادات الإذاعة"
        const val AUTOPLAY = "شغّلها عند فتح ذِكر"
        const val ABOUT = "كل محطة تقرأ القرآن من أوله إلى آخره ، والجميع يسمع اللحظة نفسها. لا تقديم ولا ترجيع."

        val TARGET = 48.dp
        const val STATES = 5
        const val LARGEST = 2f
        const val SHORT = 360f
    }
}

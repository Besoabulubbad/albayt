package app.albayt.feature.mushaf

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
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
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.domain.FontsProgress
import app.albayt.core.domain.MobileData
import app.albayt.core.domain.PageMargins
import app.albayt.core.domain.PageTheme
import app.albayt.core.ui.ScreenState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * «إعدادات القراءة» on the real screen (design v10 Q5; docs/specs/screens.md, «إعدادات القراءة»), with real presses:
 * what the sheet holds and in which order, what it no longer holds, what each control asks for, what a screen reader
 * hears of the switches, the one line under «التنزيلات», and that a sheet taller than its room scrolls inside it.
 * Its two listening rows are in `ListeningRowsTest`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class ReadingSettingsTest {

    @get:Rule
    val compose = createComposeRule()

    private val intents = mutableListOf<MushafIntent>()

    private var state by mutableStateOf(
        MushafUiState(
            opening = 50,
            look = ReadingLook(),
            current = 50,
            fonts = inDigitalKhatt,
            pages = mapOf(50 to ScreenState.Content(samplePage(50))),
            fontsProgress = FontsProgress(present = 604, running = false),
        ),
    )

    @Test
    fun the_reader_s_menu_asks_for_the_sheet_and_the_sheet_holds_what_q5_draws_in_its_order() {
        show()
        compose.onAllNodesWithText(TITLE).assertCountEquals(0)
        compose.onNodeWithContentDescription(TITLE).performClick()
        assertEquals(MushafIntent.Settings(open = true), intents.last())

        state = state.copy(settingsOpen = true)
        val tops = listOf(TITLE, PAGE_COLOUR, MARGINS, KEEP_ON, HIDE_BARS, DOWNLOADS)
            .map { compose.onNodeWithText(it).assertIsDisplayed().getBoundsInRoot().top }
        assertEquals(tops.sorted(), tops, "the title, the page's look, the two switches, then the downloads")
        listOf(TITLE, PAGE_COLOUR, MARGINS).forEach { compose.onNodeWithText(it).assert(isHeading()) }
        compose.onNodeWithText("بعد ٤ ثوانٍ").assertIsDisplayed()
    }

    @Test
    fun what_left_the_sheet_and_what_is_not_built_yet_is_not_drawn() {
        state = state.copy(settingsOpen = true, fontsProgress = FontsProgress(present = 120, running = false))
        show()
        // The fonts' download and its choice of networks live in «التنزيلات» now.
        listOf("تنزيل الخط", "Wi-Fi فقط", "أي شبكة").forEach { compose.onAllNodesWithText(it).assertCountEquals(0) }
        // Where «دراسة» is closed no control leads to it. The two listening rows have their own test.
        listOf("الضغط على آية يفتح", "أدوات الآية", "الدراسة مباشرة")
            .forEach { compose.onAllNodesWithText(it).assertCountEquals(0) }
    }

    @Test
    fun what_a_tap_opens_is_chosen_first_of_all_where_the_study_is_open() {
        state = state.copy(settingsOpen = true, studyOpen = true)
        show()
        val first = compose.onNodeWithText("الضغط على آية يفتح").assertIsDisplayed().getBoundsInRoot().top
        assertTrue(first < compose.onNodeWithText(PAGE_COLOUR).getBoundsInRoot().top)
        compose.onNode(choice("أدوات الآية")).assertIsSelected()
        compose.onNode(choice("الدراسة مباشرة")).performClick()
        assertEquals(MushafIntent.Choose(ReadingChoice.TapOpens(study = true)), intents.last())
        state = state.copy(look = ReadingLook(tapOpensStudy = true))
        compose.onNode(choice("الدراسة مباشرة")).assertIsSelected()
    }

    @Test
    fun each_choice_of_the_page_s_look_asks_for_itself_and_the_one_chosen_is_said_to_be() {
        state = state.copy(settingsOpen = true)
        show()
        compose.onNode(choice("كالتطبيق")).assertIsSelected()
        compose.onNode(choice("داكن")).assertIsNotSelected().performClick()
        assertEquals(MushafIntent.Choose(ReadingChoice.Theme(PageTheme.Dark)), intents.last())
        compose.onNode(choice("فاتح")).performClick()
        assertEquals(MushafIntent.Choose(ReadingChoice.Theme(PageTheme.Light)), intents.last())

        compose.onNode(choice("ضيقة")).assertIsSelected()
        compose.onNode(choice("عادية")).performClick()
        assertEquals(MushafIntent.Choose(ReadingChoice.Margins(PageMargins.Normal)), intents.last())

        state = state.copy(look = ReadingLook(PageMargins.Normal, PageTheme.Dark))
        compose.onNode(choice("داكن")).assertIsSelected()
        compose.onNode(choice("كالتطبيق")).assertIsNotSelected()
        compose.onNode(choice("عادية")).assertIsSelected()
    }

    @Test
    fun a_switch_is_its_whole_row_and_says_whether_it_is_on() {
        state = state.copy(settingsOpen = true)
        show()
        compose.onNode(row(KEEP_ON)).assert(says("مفعّل")).performClick()
        assertEquals(MushafIntent.Choose(ReadingChoice.KeepScreenOn(on = false)), intents.last())
        compose.onNode(row(HIDE_BARS)).assert(says("مفعّل")).performClick()
        assertEquals(MushafIntent.Choose(ReadingChoice.HideBars(on = false)), intents.last())

        state = state.copy(look = ReadingLook(hideBars = false, keepScreenOn = false))
        compose.onNode(row(KEEP_ON)).assert(says("مغلق")).performClick()
        assertEquals(MushafIntent.Choose(ReadingChoice.KeepScreenOn(on = true)), intents.last())
        compose.onNode(row(HIDE_BARS)).assert(says("مغلق")).performClick()
        assertEquals(MushafIntent.Choose(ReadingChoice.HideBars(on = true)), intents.last())
    }

    @Test
    fun the_downloads_row_says_where_the_pages_are_and_opens_the_downloads() {
        state = state.copy(settingsOpen = true)
        show()
        compose.onNodeWithText("الصفحات كلها على جهازك").assertIsDisplayed()

        state = state.copy(fontsProgress = FontsProgress(present = 120, running = true))
        compose.onNodeWithText("يُنزَّل ، ١٢٠ من ٦٠٤").assertIsDisplayed()
        state = state.copy(fontsProgress = FontsProgress(present = 120, running = false))
        compose.onNodeWithText("ينتظر Wi-Fi ، ١٢٠ من ٦٠٤").assertIsDisplayed()
        state = state.copy(mobileData = MobileData.Allowed)
        compose.onNodeWithText("ينتظر الاتصال ، ١٢٠ من ٦٠٤").assertIsDisplayed()
        // Until the phone has said how many pages it holds, the row says nothing of them.
        state = state.copy(fontsProgress = null)
        compose.onAllNodes(hasText("ينتظر", substring = true)).assertCountEquals(0)

        compose.onNode(row(DOWNLOADS)).performClick()
        assertEquals(MushafIntent.OpenDownloads, intents.last())
    }

    @Test
    @Config(qualifiers = "w320dp-h480dp-xxhdpi")
    fun at_the_largest_text_on_a_small_phone_the_sheet_keeps_to_nine_tenths_and_scrolls_inside() {
        state = state.copy(settingsOpen = true)
        show(fontScale = 2f)
        val screen = compose.onNode(isRoot()).getBoundsInRoot()
        val title = compose.onNodeWithText(TITLE).getBoundsInRoot()
        assertTrue(title.top >= screen.bottom * TENTH, "the page still shows over the sheet: $title of $screen")

        // The last row is under the fold; it is reached by scrolling the sheet, and then it can be pressed.
        compose.onNode(row(DOWNLOADS)).performScrollTo().assertIsDisplayed()
        val last = compose.onNode(row(DOWNLOADS)).getBoundsInRoot()
        assertTrue(last.bottom <= screen.bottom, "inside the screen: $last of $screen")
        compose.onNode(row(DOWNLOADS)).performClick()
        assertEquals(MushafIntent.OpenDownloads, intents.last())
    }

    private fun show(fontScale: Float = 1f) = compose.setContent {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
            AppTheme { MushafScreen(state, { intents += it }) }
        }
    }

    /** One choice of a segmented control, by its words. */
    private fun choice(text: String) = hasText(text) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)

    /** A row of the sheet's list, which is pressed as a whole, by its name. */
    private fun row(title: String) =
        SemanticsMatcher.keyIsDefined(SemanticsProperties.Role) and (hasText(title) or hasAnyDescendant(hasText(title)))

    private fun says(state: String) = SemanticsMatcher("says $state") {
        it.config.getOrNull(SemanticsProperties.StateDescription) == state
    }

    private fun isHeading() = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

    private companion object {
        const val TITLE = "إعدادات القراءة"
        const val PAGE_COLOUR = "لون الصفحة"
        const val MARGINS = "الهوامش"
        const val KEEP_ON = "أبقِ الشاشة مضيئة"
        const val HIDE_BARS = "أخفِ الأشرطة وحدها"
        const val DOWNLOADS = "التنزيلات"

        /** What a sheet always leaves of the screen over it (`share.sheetMaxHeight`). */
        const val TENTH = 0.1f
    }
}

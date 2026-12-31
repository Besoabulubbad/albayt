package app.albayt.feature.home

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.domain.MoonToday
import app.albayt.core.model.HijriMonth
import app.albayt.core.model.MoonPhaseName
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

/**
 * The head of the main page as one button (owner, 25 December 2026): a press on the app's name, on the line under
 * it or on the moon opens the Moon page, and a screen reader is told one thing for the three: the name, what the
 * moon is tonight, and that the button opens the Moon page.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class HomeHeadTest {

    @get:Rule
    val compose = createComposeRule()

    private val sent = mutableListOf<HomeIntent>()

    private val full = MoonToday(
        phase = MoonPhaseName.Full,
        litPercent = 100,
        waxing = true,
        litFraction = 0.997,
        ageDays = 15,
        nightsToNewMoon = 15,
        lunarNight = null,
    )

    private fun show(moon: MoonToday) = compose.setContent {
        AppTheme { HomeScreen(HomeUiState(moon), { sent += it }) }
    }

    @Test
    fun with_a_city_the_head_says_the_name_the_phase_the_night_and_that_it_opens_the_moon_page() {
        show(full.copy(lunarNight = 15, lunarMonth = HijriMonth.DhuAlHijjah))
        val said = "البيت ، القمر: بدر ، الليلة ١٥ من ذو الحجة ، افتح صفحة القمر"
        compose.onNodeWithContentDescription(said).assertExists()
    }

    @Test
    fun without_a_city_it_says_the_phase_once() {
        show(full)
        compose.onNodeWithContentDescription("البيت ، القمر: بدر ، افتح صفحة القمر").assertExists()
    }

    @Test
    fun a_press_on_the_apps_name_or_on_the_line_under_it_opens_the_moon_page() {
        show(full.copy(lunarNight = 15, lunarMonth = HijriMonth.DhuAlHijjah))
        compose.onNodeWithText("البيت", useUnmergedTree = true).performClick()
        compose.onNodeWithText("الليلة ١٥ من ذو الحجة", useUnmergedTree = true).performClick()
        assertEquals(listOf<HomeIntent>(HomeIntent.OpenMoon, HomeIntent.OpenMoon), sent)
    }

    @Test
    fun the_account_is_still_its_own_button() {
        show(full)
        compose.onNodeWithText("حسابي").performClick()
        assertEquals(listOf<HomeIntent>(HomeIntent.OpenAccount), sent)
    }

    @Test
    fun in_a_build_with_a_way_in_the_chip_says_so_and_is_the_same_button() {
        compose.setContent { AppTheme { HomeScreen(HomeUiState(full, HomeAccount.MaySignIn), { sent += it }) } }
        compose.onNodeWithText("حسابي").assertDoesNotExist()
        compose.onNodeWithText("دخول").performClick()
        assertEquals(listOf<HomeIntent>(HomeIntent.OpenAccount), sent)
    }

    @Test
    fun a_signed_in_persons_circle_says_where_it_leads_and_never_reads_out_its_letter() {
        val person = HomeAccount.Person("سلمى", picture = null)
        compose.setContent { AppTheme { HomeScreen(HomeUiState(full, person), { sent += it }) } }
        compose.onNodeWithText("دخول").assertDoesNotExist()
        // As a screen reader reads the page: the circle's letter is a drawing, not the person's name.
        compose.onNodeWithText("س").assertDoesNotExist()
        compose.onNodeWithContentDescription("حسابي").performClick()
        assertEquals(listOf<HomeIntent>(HomeIntent.OpenAccount), sent)
    }
}

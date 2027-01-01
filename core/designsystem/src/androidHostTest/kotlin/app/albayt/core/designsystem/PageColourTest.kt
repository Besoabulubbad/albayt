package app.albayt.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import app.albayt.core.designsystem.component.LocalReducedMotion
import app.albayt.core.designsystem.tokens.AppPalette
import app.albayt.core.designsystem.tokens.DarkPalette
import app.albayt.core.designsystem.tokens.LightPalette
import app.albayt.core.designsystem.tokens.MushafPaper
import app.albayt.core.designsystem.tokens.MushafPapers
import app.albayt.core.model.TextForm
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/**
 * «لون الصفحة» (design v10 Q5; design answers, "The page at night"): the Mushaf page follows the app until it is given
 * a colour of its own, and then only the page's own colours change. What the app's components draw straight on the
 * paper takes the page's side ([OnPaper]).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PageColourTest {

    @get:Rule
    val compose = createComposeRule()

    /** What the theme gave, read inside it. */
    private data class Seen(val palette: AppPalette, val page: MushafPaper, val dark: Boolean, val darkPage: Boolean)

    private var seen: Seen? = null
    private var onPaper: Seen? = null

    @Test
    fun the_page_follows_the_app_until_it_is_given_a_colour() {
        show(ThemeMode.Light, PageColor.AsApp)
        assertEquals(Seen(LightPalette, MushafPapers.light, dark = false, darkPage = false), seen)
        assertEquals(seen, onPaper, "one side: nothing to change on the paper")
    }

    @Test
    fun a_dark_app_has_a_dark_page_as_the_app() {
        show(ThemeMode.Dark, PageColor.AsApp)
        assertEquals(Seen(DarkPalette, MushafPapers.dark, dark = true, darkPage = true), seen)
        assertEquals(seen, onPaper)
    }

    @Test
    fun a_dark_page_in_a_light_app_changes_the_page_s_colours_alone() {
        show(ThemeMode.Light, PageColor.Dark)
        assertEquals(Seen(LightPalette, MushafPapers.dark, dark = false, darkPage = true), seen)
        // On the dark paper the app's own words and outlines are the dark side's, and the paper is still that paper.
        assertEquals(Seen(DarkPalette, MushafPapers.dark, dark = true, darkPage = true), onPaper)
    }

    @Test
    fun a_light_page_in_a_dark_app_changes_the_page_s_colours_alone() {
        show(ThemeMode.Dark, PageColor.Light)
        assertEquals(Seen(DarkPalette, MushafPapers.light, dark = true, darkPage = false), seen)
        assertEquals(Seen(LightPalette, MushafPapers.light, dark = false, darkPage = false), onPaper)
    }

    @Test
    fun what_is_on_the_paper_changes_its_side_and_keeps_what_the_person_asked_for() {
        var kept: Pair<TextForm, Boolean>? = null
        compose.setContent {
            AppTheme(ThemeMode.Light, pageColor = PageColor.Dark, textForm = TextForm.Bare, reducedMotion = true) {
                OnPaper { kept = AppTheme.textForm to LocalReducedMotion.current }
            }
        }
        compose.waitForIdle()
        assertEquals(TextForm.Bare to true, kept, "the form of Quran text, and less motion")
    }

    private fun show(mode: ThemeMode, page: PageColor) {
        compose.setContent {
            AppTheme(mode = mode, pageColor = page) {
                seen = read()
                OnPaper { onPaper = read() }
            }
        }
        compose.waitForIdle()
    }

    @Composable
    private fun read() = Seen(AppTheme.colors, AppTheme.page, AppTheme.dark, AppTheme.darkPage)
}

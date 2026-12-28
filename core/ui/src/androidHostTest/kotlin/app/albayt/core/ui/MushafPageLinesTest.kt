package app.albayt.core.ui

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.LocalPageProbe
import app.albayt.core.designsystem.component.PageProbe
import app.albayt.core.designsystem.component.ScrolledPage
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.AppLanguage
import app.albayt.core.model.AyahKey
import app.albayt.core.model.MushafLine
import app.albayt.core.model.MushafPage
import app.albayt.core.model.PageFont
import app.albayt.core.model.QuranWord
import app.albayt.core.model.ReaderPage
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.Surah
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

/**
 * A page is shown only once it is known what draws it: until then its paper waits, and never is a word of it laid out
 * in letters it will not keep, nor its codes given to a font that is not its own. What was laid out is read from the
 * page's probe, which is told of every word each time it is placed. The words here are no verse's.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w384dp-h780dp-450dpi")
class MushafPageLinesTest {

    @get:Rule
    val compose = createComposeRule()

    private val drawn = mutableListOf<String>()
    private val probe = PageProbe { _, _, text, _, _ -> drawn += text }
    private var own by mutableStateOf<PageFont?>(null)
    private var basmala by mutableStateOf<PageFont?>(null)

    private fun word(text: String, code: String) = QuranWord(0, AyahKey(3, 1), 1, code, text, isAyahEnd = false)

    /** A page that opens a surah: its band, its basmala and a line of words. */
    private val page = surah().let { surah ->
        ReaderPage(
            page = MushafPage(
                number = 50,
                lines = listOf(
                    MushafLine.SurahTitle(1, surah.number),
                    MushafLine.Basmala(2),
                    MushafLine.Words(3, centered = false, listOf(word("كلمة", "ﭑ"), word("أخرى", "ﭒ"))),
                ),
            ),
            surah = surah,
            juz = 3,
            hizb = 5,
            quarter = 4,
            bands = mapOf(surah.number to surah),
            basmala = listOf(word("أول", "ﭓ")),
        )
    }

    private fun surah() = Surah(3, "آل عمران", 200, RevelationPlace.Medinan, 89, 50)

    private fun show() = compose.setContent {
        CompositionLocalProvider(LocalPageProbe provides probe) {
            AppTheme {
                MushafPageLines(
                    page = page,
                    fonts = PageFonts(own, basmala, names = null),
                    lights = PageLights(),
                    touch = PageTouch(onTap = { _, _ -> }),
                    format = AppFormatter(AppLanguage.Arabic),
                    scrolled = ScrolledPage(top = 0.dp, head = { BasicText(HEAD) }, upright = true) { BasicText(FOOT) },
                )
            }
        }
    }

    @Test
    fun a_page_waits_until_its_font_and_its_basmala_s_are_known() {
        show()
        compose.waitForIdle()
        assertEquals(emptyList(), drawn, "its font is not told yet")
        own = PageFont.Fallback
        compose.waitForIdle()
        assertEquals(emptyList(), drawn, "nor is the font of its basmala")
        // What stands around the page is there meanwhile, where it will stay.
        compose.onAllNodes(hasText(HEAD)).assertCountEquals(1)
        compose.onAllNodes(hasText(FOOT)).assertCountEquals(1)
        basmala = PageFont.Fallback
        compose.waitForIdle()
        assertEquals(setOf("كلمة", "أخرى", "أول"), drawn.toSet())
    }

    @Test
    fun a_font_whose_file_is_gone_never_has_its_codes_drawn() {
        own = PageFont.Exact(50, file = "/nowhere/p50.ttf")
        basmala = PageFont.Exact(1, file = "/nowhere/p1.ttf")
        show()
        compose.waitForIdle()
        // The words' own letters, in the bundled font: right, if not as the page prints them.
        assertEquals(setOf("كلمة", "أخرى", "أول"), drawn.toSet())
    }

    private companion object {
        const val HEAD = "أول الصفحة"
        const val FOOT = "آخر الصفحة"
    }
}

package app.albayt.core.designsystem

import androidx.compose.ui.text.font.LoadedFontFamily
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * A font's file is made a family once (docs/specs/screens.md, "One page gives way to the next"): a screen that
 * arrives again draws with the family the last one drew with, so the file is not read as a font again. Only so many
 * pages' fonts are kept, and a file that changed is read anew. A file that is not there gives no family, never one
 * that draws in the phone's own font. The files here are the app's own two fonts, under the names of downloaded ones.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class KeptFamiliesTest {

    @get:Rule
    val folder = TemporaryFolder()

    private fun font(name: String, from: File = REGULAR): File = folder.newFile(name).also { from.copyTo(it, true) }

    @Test
    fun the_surahs_names_are_one_family_however_often_they_are_asked_for() {
        val names = font("sura_names.font")
        assertSame(KeptFamilies.always(names), KeptFamilies.always(File(names.path)))
    }

    @Test
    fun a_page_asked_for_again_is_the_same_family() {
        val page = font("p50.ttf")
        assertSame(KeptFamilies.lately(page), KeptFamilies.lately(File(page.path)))
    }

    @Test
    fun a_file_that_changed_is_another_family() {
        val page = font("p51.ttf")
        val before = KeptFamilies.lately(page)
        MEDIUM.copyTo(page, overwrite = true)
        assertNotSame(before, KeptFamilies.lately(page))
    }

    @Test
    fun only_the_pages_asked_for_lately_are_kept() {
        val first = font("p1.ttf")
        val kept = KeptFamilies.lately(first)
        // As many other pages as are kept, with the first page asked for among them: it stays, the eldest goes.
        val others = List(KeptFamilies.PAGES) { font("p${it + 100}.ttf") }
        val eldest = KeptFamilies.lately(others.first())
        others.drop(1).forEach {
            KeptFamilies.lately(it)
            KeptFamilies.lately(first)
        }
        assertSame(kept, KeptFamilies.lately(first))
        assertNotSame(eldest, KeptFamilies.lately(others.first()))
    }

    @Test
    fun a_font_whose_file_is_not_there_is_no_family_and_is_read_once_it_is() {
        val gone = File(folder.root, "p7.ttf")
        assertNull(KeptFamilies.lately(gone))
        assertNull(KeptFamilies.always(gone))
        gone.writeText("no font")
        assertNull(KeptFamilies.lately(gone))
        REGULAR.copyTo(gone, overwrite = true)
        assertNotNull(KeptFamilies.lately(gone))
    }

    @Test
    fun a_family_draws_with_what_was_read_when_it_was_made() {
        val page = font("p52.ttf")
        val kept = assertNotNull(KeptFamilies.lately(page))
        assertTrue(page.delete())
        // Its font is in it: nothing of it goes back to the file.
        assertIs<LoadedFontFamily>(kept)
    }

    private companion object {
        /** The tests run in the module's own folder. */
        val REGULAR = File("src/commonMain/composeResources/font/ibm_plex_sans_arabic_regular.ttf")
        val MEDIUM = File("src/commonMain/composeResources/font/ibm_plex_sans_arabic_medium.ttf")
    }
}

package app.albayt.core.designsystem

import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.test.assertNotSame
import kotlin.test.assertSame

/**
 * A font's file is made a family once (docs/specs/screens.md, "One page gives way to the next"): a screen that
 * arrives again draws with the family the last one drew with, so the file is not read as a font again. Only so many
 * pages' fonts are kept, and a file that changed is read anew.
 */
class KeptFamiliesTest {

    @get:Rule
    val folder = TemporaryFolder()

    private fun font(name: String, bytes: Int = 4): File = folder.newFile(name).apply { writeBytes(ByteArray(bytes)) }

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
        page.writeBytes(ByteArray(9))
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
}

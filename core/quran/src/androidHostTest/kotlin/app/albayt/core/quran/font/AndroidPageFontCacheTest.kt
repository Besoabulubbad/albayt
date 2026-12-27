package app.albayt.core.quran.font

import app.albayt.core.testing.runAppTest
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class AndroidPageFontCacheTest {

    private val dir = Files.createTempDirectory("fonts").toFile().goesWithTheTests()
    private val woff = TestFonts.woff(TestFonts.tables(listOf(0xFC41)))
    private val files = AndroidFontFiles(dir.resolve("store/qpc-v1"))
    private val store = testStore(files)

    private fun cache(keep: Int = 3) = AndroidPageFontCache(store, dir.resolve("ttf"), keep)

    private fun kept() = dir.resolve("ttf").listFiles()!!.map { it.name }.filter { it.endsWith(".ttf") }.toSet()

    @Test
    fun a_stored_page_becomes_a_ttf_and_the_next_start_keeps_the_newest() = runAppTest {
        val before = cache()
        assertNull(before.ttf(1)) // not downloaded: the fallback is drawn
        for (page in 1..6) store.save(page, woff)
        for (page in 1..5) {
            val ttf = before.ttf(page)!!
            assertContentEquals(Woff.decode(woff).bytes, ttf.readBytes())
            ttf.setLastModified(page * 1_000L)
        }
        // The app starts again, and makes a page's font ready: of what the last start left, the newest stay.
        cache().ttf(6)
        assertEquals(setOf("p4.ttf", "p5.ttf", "p6.ttf"), kept())
    }

    @Test
    fun a_font_given_out_is_there_for_as_long_as_the_app_runs() = runAppTest {
        // A long sitting: the first page's font is asked for once, and drawn with again many pages later.
        for (page in 1..9) store.save(page, woff)
        val cache = cache()
        val given = (1..9).map { cache.ttf(it)!! }
        assertEquals(emptyList(), given.filterNot { it.isFile }.map { it.name })
    }

    @Test
    fun a_font_damaged_in_storage_is_dropped_so_it_downloads_again() = runAppTest {
        store.save(7, woff)
        dir.resolve("store/qpc-v1/p7.woff").writeBytes(woff.copyOf(woff.size - 8))
        assertNull(AndroidPageFontCache(store, dir.resolve("ttf")).ttf(7))
        assertFalse(store.has(7))
    }

    @Test
    fun the_fonts_of_other_prints_are_removed_and_this_one_s_stay() = runAppTest {
        store.save(7, woff)
        listOf("qpc-v2/p7.woff", "qpc-v2/style", "qpc-v4/p7.ttf").forEach {
            dir.resolve("store/$it").apply { parentFile.mkdirs() }.writeText("old")
        }
        store.removeOtherPrints()
        assertEquals(listOf("qpc-v1"), dir.resolve("store").list()!!.toList())
        assertEquals(setOf(7), store.present())
    }
}

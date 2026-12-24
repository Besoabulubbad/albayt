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

    @Test
    fun a_stored_page_becomes_a_ttf_and_the_cache_keeps_the_newest() = runAppTest {
        val cache = AndroidPageFontCache(store, dir.resolve("ttf"), keep = 3)
        assertNull(cache.ttf(1)) // not downloaded: the fallback is drawn
        for (page in 1..5) store.save(page, woff)
        for (page in 1..5) {
            val ttf = cache.ttf(page)!!
            assertContentEquals(Woff.decode(woff).bytes, ttf.readBytes())
            ttf.setLastModified(page * 1_000L)
        }
        assertEquals(3, dir.resolve("ttf").listFiles()!!.count { it.name.endsWith(".ttf") })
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

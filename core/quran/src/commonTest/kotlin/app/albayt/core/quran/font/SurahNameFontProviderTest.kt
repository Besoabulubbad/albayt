package app.albayt.core.quran.font

import app.albayt.core.model.SurahNameFont
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

/** The surah names' font as a screen is given it: not yet, then the moment it is saved, then at once. */
class SurahNameFontProviderTest {

    private val names = TestFonts.woff(TestFonts.tables(PageFontStore.SURAH_NAME_CODES.sorted()))
    private val store = PageFontStore(MemoryFontFiles()) { emptySet() }
    private var reads = 0
    private val provider = StoreSurahNameFontProvider(store) {
        reads++
        store.readSurahNames()?.let { SurahNameFont(bytes = it) }
    }

    @Test
    fun until_the_font_is_saved_there_is_none_and_then_it_comes_by_itself() = runTest {
        val seen = mutableListOf<SurahNameFont?>()
        val watching = launch { provider.font().toList(seen) }
        testScheduler.runCurrent()
        assertEquals(1, seen.size)
        assertNull(seen.single(), "the names are drawn as text meanwhile")

        store.saveSurahNames(names)
        testScheduler.runCurrent()
        assertEquals(2, seen.size, "the screen that waits is given the font the moment it is saved")
        watching.join()
    }

    @Test
    fun once_read_the_font_is_given_at_once_without_reading_the_file_again() = runTest {
        store.saveSurahNames(names)
        val first = provider.font().first()
        assertEquals(1, reads)
        val later = provider.font().first()
        assertSame(first, later, "a screen that opens later has it for its first frame")
        assertEquals(1, reads)
    }
}

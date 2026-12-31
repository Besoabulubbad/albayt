package app.albayt.app.shared

import android.content.Context
import app.albayt.core.common.AppResult
import app.albayt.core.domain.AyahByName
import app.albayt.core.domain.PlaceWords
import app.albayt.core.model.AyahKey
import app.albayt.core.model.MushafLine
import app.albayt.core.model.MushafPage
import app.albayt.core.model.Surah
import app.albayt.core.quran.QuranReader
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * «اذهب إلى آية» over the whole Quran (docs/specs/screens/live.md, "Going to an ayah"; docs/testing/live.md): a live's
 * place is moved to what a moderator typed, for everyone in it, so every place there is to type is typed here, and is
 * the ayah it says. The real verse data and the search's own reading of a place.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AyahByNameOverTheQuranTest {

    private val koin get() = GlobalContext.get()
    private val words = PlaceWords(setOf("ص", "صفحة"), setOf("جزء", "الجزء"), setOf("حزب", "الحزب"), setOf("سورة"))
    private val find: AyahByName by lazy { koin.get { parametersOf(words) } }
    private val quran: QuranReader by lazy { koin.get() }
    private val surahs: List<Surah> by lazy { runBlocking { (quran.surahs() as AppResult.Success).value } }

    @Before
    fun open() {
        startKoin { modules(appModules + module { single<Context> { RuntimeEnvironment.getApplication() } }) }
    }

    @After
    fun close() = stopKoin()

    private suspend fun named(text: String, inSurah: Int? = null): AyahKey? =
        (find(text, inSurah) as AppResult.Success).value

    private fun digits(number: Int): String = "$number".map { '٠' + (it - '0') }.joinToString("")

    @Test
    fun every_ayah_is_itself_by_its_numbers_by_the_name_of_its_surah_and_in_it_by_its_number(): Unit = runBlocking {
        var ayahs = 0
        for (surah in surahs) {
            for (ayah in 1..surah.ayahCount) {
                val key = AyahKey(surah.number, ayah)
                assertEquals(key, named("${digits(surah.number)}:${digits(ayah)}"))
                assertEquals(key, named("سورة ${surah.name} ${digits(ayah)}"))
                assertEquals(key, named(digits(ayah), inSurah = surah.number))
                ayahs++
            }
            assertNull(named("${surah.number}:${surah.ayahCount + 1}"), "past the end of ${surah.name}")
            assertNull(named("${surah.ayahCount + 1}", inSurah = surah.number), "past the end of ${surah.name}")
        }
        assertEquals(6236, ayahs)
    }

    @Test
    fun every_surah_by_its_name_alone_is_its_first_ayah(): Unit = runBlocking {
        assertEquals(114, surahs.size)
        for (surah in surahs) assertEquals(AyahKey(surah.number, 1), named("سورة ${surah.name}"))
    }

    /** A page begins with an ayah and never in the middle of one: that is what lets a page name an ayah. */
    @Test
    fun every_page_is_the_ayah_it_begins_with_and_begins_with_a_whole_one(): Unit = runBlocking {
        for (number in 1..MushafPage.COUNT) {
            val page = (quran.page(number) as AppResult.Success).value
            val first = page.lines.filterIsInstance<MushafLine.Words>().first().words.first()
            assertEquals(1, first.position, "page $number begins with an ayah's first word")
            assertEquals(first.ayah, named("صفحة ${digits(number)}"))
            assertEquals(first.ayah, named("ص $number"))
        }
        assertNull(named("صفحة ٦٠٥"))
    }

    @Test
    fun every_juz_and_every_hizb_is_the_ayah_after_the_one_before_it_ends(): Unit = runBlocking {
        val inOrder = surahs.flatMap { surah -> (1..surah.ayahCount).map { AyahKey(surah.number, it) } }
        val positions = inOrder.map { (quran.position(it) as AppResult.Success).value }
        for (juz in 1..30) {
            assertEquals(positions.first { it.juz == juz }.key, named("الجزء ${digits(juz)}"))
        }
        for (hizb in 1..60) {
            assertEquals(positions.first { it.hizb == hizb }.key, named("حزب ${digits(hizb)}"))
        }
        assertNull(named("جزء ٣١"))
        assertNull(named("حزب ٦١"))
    }

    @Test
    fun words_that_name_no_place_are_no_ayah(): Unit = runBlocking {
        val none = listOf("", "  ", "واشكروا لي", "البقرة ٢٨٧", "١١٥:١", "٢:١٥٣-١٠٠", "١٥٣")
        for (text in none) assertNull(named(text), "«$text»")
    }
}

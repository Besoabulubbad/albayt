package app.albayt.app.shared

import android.content.Context
import app.albayt.core.common.AppResult
import app.albayt.core.domain.GetQuranIndex
import app.albayt.core.domain.JuzListEntry
import app.albayt.core.domain.QuranIndex
import app.albayt.core.domain.SurahListEntry
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.AppLanguage
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The index over the app's own Quran (the board's Q1 and Q1b): what the two lists say is what the 1405H Mushaf
 * prints. The lines the board draws are read here from the real data, and every line of both lists is checked for
 * its order and its page.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuranIndexDataTest {

    @Before
    fun open() {
        startKoin { modules(appModules + module { single<Context> { RuntimeEnvironment.getApplication() } }) }
    }

    @After
    fun close() = stopKoin()

    private fun index(): QuranIndex =
        runBlocking { (GlobalContext.get().get<GetQuranIndex>()() as AppResult.Success).value }

    private fun SurahListEntry.line() = when (this) {
        is SurahListEntry.JuzStart -> "الجزء ${juz.number} ، ${juz.firstPage}"
        is SurahListEntry.Chapter -> "${surah.name} ، ${surah.ayahCount} ، ${surah.firstPage}"
    }

    private fun JuzListEntry.line() = when (this) {
        is JuzListEntry.Band -> "الجزء ${juz.number} ، ${juz.firstPage}"
        is JuzListEntry.Quarter -> "${quarter.surahName} ، الآية ${quarter.ayah} ، ${quarter.firstPage}"
    }

    /** The Latin letters are kept by the names the app has: none is left in Arabic, and none is another's. */
    @Test
    fun every_surah_has_its_name_in_latin_letters() {
        val names = index().surahList.filterIsInstance<SurahListEntry.Chapter>().map { it.surah.name }
        val english = names.map(AppFormatter(AppLanguage.English)::surah)
        assertEquals(114, english.toSet().size)
        assertEquals(emptyList(), english.filter { name -> name.any { it in '\u0600'..'\u06FF' } })
    }

    @Test
    fun the_surah_list_begins_as_the_board_draws_it_and_holds_every_surah_and_every_juz() {
        val list = index().surahList
        // Q1: a band over the surah a juz opens with, and after the surah a juz starts inside.
        assertEquals(
            listOf(
                "الجزء 1 ، 1",
                "الفاتحة ، 7 ، 1",
                "البقرة ، 286 ، 2",
                "الجزء 2 ، 22",
                "الجزء 3 ، 42",
                "آل عمران ، 200 ، 50",
                "الجزء 4 ، 62",
                "النساء ، 176 ، 77",
                "الجزء 5 ، 82",
                "الجزء 6 ، 102",
                "المائدة ، 120 ، 106",
                "الجزء 7 ، 121",
                "الأنعام ، 165 ، 128",
            ),
            list.take(BOARD_LINES).map { it.line() },
        )
        val surahs = list.filterIsInstance<SurahListEntry.Chapter>().map { it.surah.number }
        val juz = list.filterIsInstance<SurahListEntry.JuzStart>().map { it.juz.number }
        assertEquals((1..SURAHS).toList(), surahs)
        assertEquals((1..JUZ).toList(), juz)
        // A band is where its juz starts: over the surah the juz opens with, on that surah's first page; or under
        // the surah the juz starts inside, on one of that surah's pages.
        list.forEachIndexed { at, entry ->
            if (entry !is SurahListEntry.JuzStart) return@forEachIndexed
            val juz = entry.juz
            if (juz.ayah == 1) {
                val opened = (list[at + 1] as SurahListEntry.Chapter).surah
                assertEquals(juz.surah, opened.number, entry.line())
                assertEquals(opened.firstPage, juz.firstPage, entry.line())
            } else {
                val over = list.take(at).filterIsInstance<SurahListEntry.Chapter>().last().surah
                assertEquals(juz.surah, over.number, entry.line())
                assertTrue(juz.firstPage >= over.firstPage, entry.line())
                assertTrue(juz.ayah <= over.ayahCount, entry.line())
            }
        }
        val pages = list.map {
            when (it) {
                is SurahListEntry.JuzStart -> it.juz.firstPage
                is SurahListEntry.Chapter -> it.surah.firstPage
            }
        }
        assertEquals(pages.sorted(), pages, "down the list the pages never go back")
    }

    @Test
    fun the_juz_list_has_thirty_juz_of_eight_quarters_and_the_tenth_is_as_the_board_draws_it() {
        val index = index()
        val list = index.juzList
        assertEquals(JUZ + QUARTERS, list.size)
        // Q1b: the tenth juz, hizbs 19 and 20.
        val tenth = list.indexOfFirst { it is JuzListEntry.Band && it.juz.number == TENTH }
        assertEquals(
            listOf(
                "الجزء 10 ، 182",
                "الأنفال ، الآية 41 ، 182",
                "الأنفال ، الآية 61 ، 184",
                "التوبة ، الآية 1 ، 187",
                "التوبة ، الآية 19 ، 189",
                "التوبة ، الآية 34 ، 192",
                "التوبة ، الآية 46 ، 194",
                "التوبة ، الآية 60 ، 196",
                "التوبة ، الآية 75 ، 199",
                "الجزء 11 ، 201",
            ),
            list.subList(tenth, tenth + QUARTERS_IN_JUZ + 2).map { it.line() },
        )
        val quarters = index.quarters
        assertEquals(QUARTERS, quarters.size)
        assertEquals((1..HIZBS).flatMap { hizb -> List(QUARTERS_IN_HIZB) { hizb } }, quarters.map { it.hizb })
        assertEquals(List(HIZBS) { listOf(0, 1, 2, 3) }.flatten(), quarters.map { it.part })
        assertEquals(quarters.map { it.firstPage }.sorted(), quarters.map { it.firstPage }, "pages never go back")
        assertEquals(1, quarters.first().firstPage)
        // Each juz's band, and each hizb, opens on the page of its first quarter.
        index.juz.forEach { juz ->
            assertEquals(juz.firstPage, quarters.first { it.hizb == juz.number * 2 - 1 }.firstPage)
        }
        index.hizbs.forEach { hizb ->
            assertEquals(hizb.firstPage, quarters.first { it.hizb == hizb.number }.firstPage)
        }
    }

    private companion object {
        const val SURAHS = 114
        const val JUZ = 30
        const val HIZBS = 60
        const val QUARTERS = 240
        const val QUARTERS_IN_HIZB = 4
        const val QUARTERS_IN_JUZ = 8
        const val TENTH = 10
        const val BOARD_LINES = 13
    }
}

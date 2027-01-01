package app.albayt.feature.quran

import app.albayt.core.analytics.Analytics
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.data.SearchHistoryRepository
import app.albayt.core.domain.FontsProgress
import app.albayt.core.domain.GetQuranIndex
import app.albayt.core.domain.JuzListEntry
import app.albayt.core.domain.MobileData
import app.albayt.core.domain.MushafFonts
import app.albayt.core.domain.SearchQuranText
import app.albayt.core.domain.SurahListEntry
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahPosition
import app.albayt.core.model.Hizb
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.Surah
import app.albayt.core.model.SurahNameFont
import app.albayt.core.navigation.DownloadsKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.MushafSearchKey
import app.albayt.core.navigation.SearchDoor
import app.albayt.core.navigation.SettingsTextFormKey
import app.albayt.core.quran.ContentReader
import app.albayt.core.quran.ManualQuery
import app.albayt.core.quran.QuranReader
import app.albayt.core.quran.QuranSearch
import app.albayt.core.quran.ReferenceWords
import app.albayt.core.quran.SearchQuery
import app.albayt.core.quran.SearchScope
import app.albayt.core.quran.SearchStep
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.dataOrNull
import app.cash.turbine.test
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** قُرآن's index (Q1) over the real index use case and a small Quran of three surahs and two juz. */
class QuranIndexViewModelTest {

    private val surahs = listOf(
        Surah(1, "الفاتحة", 7, RevelationPlace.Meccan, 5, 1),
        Surah(2, "البقرة", 286, RevelationPlace.Medinan, 87, 2),
        Surah(3, "آل عمران", 200, RevelationPlace.Medinan, 89, 50),
    )

    private class Quran(private val surahs: List<Surah>) : QuranReader {
        var broken = false
        override suspend fun surahs(): AppResult<List<Surah>> =
            if (broken) AppResult.Failure(AppError.Unexpected()) else AppResult.Success(surahs)

        /** An ayah of البقرة is on the page of its number, to tell the pages apart. */
        override suspend fun position(key: AyahKey) =
            AppResult.Success(AyahPosition(key, if (key.surah == 1) 1 else key.ayah, 1, 1, 1, false))
        override suspend fun page(number: Int) = error("unused")
        override suspend fun ayah(key: AyahKey) = error("unused")
    }

    /** Four hizbs: الجزء ١ opens with الفاتحة, الجزء ٢ starts inside البقرة. */
    private val content = object : ContentReader {
        override suspend fun doors() = error("unused")
        override suspend fun slides() = error("unused")
        override suspend fun diyaa() = error("unused")
        override suspend fun hizbs() = AppResult.Success(
            listOf(AyahKey(1, 1), AyahKey(2, 75), AyahKey(2, 142), AyahKey(2, 203)).mapIndexed { i, start ->
                Hizb(i + 1, i / 2 + 1, start, start, listOf(start))
            },
        )
    }

    private class Search : QuranSearch {
        var prepared = 0
        override suspend fun prepare() {
            prepared++
        }
        override suspend fun words(query: String, limit: Int) = error("unused")
        override suspend fun jump(text: String, pageWords: Set<String>, surahWords: Set<String>) = error("unused")
        override suspend fun advanced(query: SearchQuery, limit: Int) = error("unused")
        override suspend fun surahs(query: String) = error("unused")
        override suspend fun smart(
            text: String,
            scope: SearchScope,
            typing: Boolean,
            everyCount: Boolean,
            at: SearchStep?,
        ) = error("unused")
        override suspend fun manual(query: ManualQuery) = error("unused")
        override suspend fun reference(text: String, words: ReferenceWords) = error("unused")
    }

    private val history = object : SearchHistoryRepository {
        override fun recent(): Flow<List<SearchQuery>> = emptyFlow()
        override suspend fun record(query: SearchQuery) = Unit
        override suspend fun remove(query: SearchQuery) = Unit
        override suspend fun clear() = Unit
    }

    private class Fonts : MushafFonts {
        val names = MutableStateFlow<SurahNameFont?>(null)
        override fun surahNames(): Flow<SurahNameFont?> = names
        override val progress: Flow<FontsProgress> = emptyFlow()
        override val network: Flow<MobileData> = emptyFlow()
        override fun font(page: Int) = error("unused")
        override suspend fun mobileData() = error("unused")
        override suspend fun begin() = error("the index starts no download")
        override suspend fun answer(allow: Boolean) = error("unused")
    }

    private val quran = Quran(surahs)
    private val search = Search()
    private val fonts = Fonts()
    private val sent = RecordingSink()

    private fun model(opensAt: IndexTab = IndexTab.Surahs) = QuranIndexViewModel(
        GetQuranIndex(quran, content),
        SearchQuranText(search, quran, history, TestDispatcherProvider()),
        fonts,
        Analytics(sent),
        opensAt,
    )

    @Test
    fun a_door_from_outside_opens_it_at_its_own_tab_which_is_not_counted_as_a_choice() = runAppTest {
        IndexTab.entries.forEach { tab -> assertEquals(tab, model(tab).state.value.tab) }
        testScheduler.advanceUntilIdle()
        assertTrue(sent.events.none { "index_tab" in it }, "nobody chose a tab: ${sent.events}")
    }

    @Test
    fun it_opens_on_the_surahs_with_a_band_where_each_juz_starts_and_gets_the_search_ready() = runAppTest {
        val model = model()
        testScheduler.advanceUntilIdle()
        val state = model.state.value
        assertEquals(IndexTab.Surahs, state.tab)
        assertFalse(state.menu)
        assertEquals(
            listOf("juz 1", "الفاتحة", "البقرة", "juz 2", "آل عمران"),
            state.index.dataOrNull?.surahList?.map { entry ->
                when (entry) {
                    is SurahListEntry.JuzStart -> "juz ${entry.juz.number}"
                    is SurahListEntry.Chapter -> entry.surah.name
                }
            },
        )
        assertEquals(1, search.prepared, "the field is on this screen: its search is ready before the first letter")
        assertEquals(emptyList(), sent.events, "opening the index chooses no tab")
    }

    @Test
    fun a_chosen_tab_is_shown_and_counted_once() = runAppTest {
        val model = model()
        testScheduler.advanceUntilIdle()
        model.onIntent(QuranIndexIntent.SelectTab(IndexTab.Juz))
        assertEquals(IndexTab.Juz, model.state.value.tab)
        model.onIntent(QuranIndexIntent.SelectTab(IndexTab.Juz))
        model.onIntent(QuranIndexIntent.SelectTab(IndexTab.Surahs))
        assertEquals(listOf("index_tab{tab=juz}", "index_tab{tab=surah}"), sent.events)
    }

    @Test
    fun the_shelf_s_tab_is_chosen_and_counted_like_the_others() = runAppTest {
        val model = model()
        testScheduler.advanceUntilIdle()
        model.onIntent(QuranIndexIntent.SelectTab(IndexTab.Shelf))
        assertEquals(IndexTab.Shelf, model.state.value.tab)
        model.onIntent(QuranIndexIntent.SelectTab(IndexTab.Shelf))
        assertEquals(listOf("index_tab{tab=shelf}"), sent.events)
    }

    @Test
    fun the_juz_tab_lists_each_juz_with_its_quarters() = runAppTest {
        val model = model()
        testScheduler.advanceUntilIdle()
        assertEquals(
            listOf("juz 1", "الفاتحة 1", "البقرة 75", "juz 2", "البقرة 142", "البقرة 203"),
            model.state.value.index.dataOrNull?.juzList?.map { entry ->
                when (entry) {
                    is JuzListEntry.Band -> "juz ${entry.juz.number}"
                    is JuzListEntry.Quarter -> "${entry.quarter.surahName} ${entry.quarter.ayah}"
                }
            },
        )
    }

    @Test
    fun the_menu_opens_and_closes_and_its_row_leads_to_the_downloads() = runAppTest {
        val model = model()
        testScheduler.advanceUntilIdle()
        model.onIntent(QuranIndexIntent.OpenMenu)
        assertTrue(model.state.value.menu)
        model.onIntent(QuranIndexIntent.CloseMenu)
        assertFalse(model.state.value.menu)

        model.effects.test {
            model.onIntent(QuranIndexIntent.OpenMenu)
            model.onIntent(QuranIndexIntent.OpenDownloads)
            assertEquals(QuranIndexEffect.Navigate(DownloadsKey), awaitItem())
            assertFalse(model.state.value.menu, "the menu is closed behind the page it opened")
        }
    }

    @Test
    fun the_menu_leads_to_the_page_of_how_verses_and_surah_names_are_shown() = runAppTest {
        val model = model()
        testScheduler.advanceUntilIdle()
        model.effects.test {
            model.onIntent(QuranIndexIntent.OpenMenu)
            model.onIntent(QuranIndexIntent.OpenTextForm)
            // The same page الإعدادات opens: the setting has one page, reached from both.
            assertEquals(QuranIndexEffect.Navigate(SettingsTextFormKey), awaitItem())
            assertFalse(model.state.value.menu, "the menu is closed behind the page it opened")
        }
    }

    @Test
    fun a_row_opens_its_page_the_field_opens_the_search_and_back_leaves() = runAppTest {
        val model = model()
        testScheduler.advanceUntilIdle()
        model.effects.test {
            model.onIntent(QuranIndexIntent.OpenPage(50))
            assertEquals(QuranIndexEffect.Navigate(MushafKey(page = 50)), awaitItem())
            model.onIntent(QuranIndexIntent.OpenSearch)
            assertEquals(QuranIndexEffect.Navigate(MushafSearchKey(from = SearchDoor.Index)), awaitItem())
            model.onIntent(QuranIndexIntent.Back)
            assertEquals(QuranIndexEffect.Back, awaitItem())
        }
    }

    @Test
    fun the_names_take_the_mushaf_font_the_moment_it_is_on_the_device() = runAppTest {
        val model = model()
        testScheduler.advanceUntilIdle()
        assertNull(model.state.value.surahNames, "until then the names are in the app's font")
        val font = SurahNameFont(file = "names.ttf")
        fonts.names.value = font
        testScheduler.advanceUntilIdle()
        assertSame(font, model.state.value.surahNames)
    }

    @Test
    fun an_index_that_cannot_be_read_says_so_is_counted_once_and_trying_again_reads_it() = runAppTest {
        quran.broken = true
        val model = model()
        testScheduler.advanceUntilIdle()
        assertIs<ScreenState.Error>(model.state.value.index)
        model.onIntent(QuranIndexIntent.Retry)
        testScheduler.advanceUntilIdle()
        assertIs<ScreenState.Error>(model.state.value.index)
        assertEquals(listOf("screen_state{screen_name=index, state=error}"), sent.events, "once in a visit")

        quran.broken = false
        model.onIntent(QuranIndexIntent.Retry)
        testScheduler.advanceUntilIdle()
        assertIs<ScreenState.Content<*>>(model.state.value.index)
    }
}

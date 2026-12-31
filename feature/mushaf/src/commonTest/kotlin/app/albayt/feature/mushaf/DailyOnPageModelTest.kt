package app.albayt.feature.mushaf

import app.albayt.core.analytics.Analytics
import app.albayt.core.audio.RecitationPlayer
import app.albayt.core.common.AppClock
import app.albayt.core.common.AppResult
import app.albayt.core.data.CityRepository
import app.albayt.core.data.SunTimesRepository
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.CityChoice
import app.albayt.core.domain.DailyHizbs
import app.albayt.core.domain.DailyKind
import app.albayt.core.domain.DailyPlace
import app.albayt.core.domain.DailyReading
import app.albayt.core.domain.DailyReadingStore
import app.albayt.core.domain.Listening
import app.albayt.core.domain.ReadMushaf
import app.albayt.core.domain.ReaderSettings
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahPosition
import app.albayt.core.model.City
import app.albayt.core.model.Diyaa
import app.albayt.core.model.Door
import app.albayt.core.model.Hizb
import app.albayt.core.model.MushafPage
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.Slide
import app.albayt.core.model.Surah
import app.albayt.core.navigation.MushafKey
import app.albayt.core.quran.ContentReader
import app.albayt.core.quran.QuranReader
import app.albayt.core.testing.FakeScreenReader
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

/**
 * The reader in the daily reading's mode (ADR 0062; docs/specs/screens/daily-reading.md, "In the Mushaf"), over the
 * real rules: the bars say the recitation, the hizb in hand and the page, a page counts when it is turned, the last
 * page's turn or its button finishes the hizb and closes the reader, and a reader opened any other way keeps no place
 * of the reading.
 */
class DailyOnPageModelTest {

    private val quran = readerQuran()
    private val sent = RecordingSink()
    private val prefs = Prefs()
    private val store = DailyReadingStore(prefs)

    /** A Mushaf of sixty hizbs of ten pages: hizb n is pages 10n − 9 to 10n. */
    private val parts = object : QuranReader {
        override suspend fun page(number: Int): AppResult<MushafPage> = error("unused")
        override suspend fun ayah(key: AyahKey): AppResult<Ayah> = error("unused")
        override suspend fun surahs() =
            AppResult.Success(listOf(Surah(2, "البقرة", 286, RevelationPlace.Medinan, 87, 2)))
        override suspend fun position(key: AyahKey): AppResult<AyahPosition> {
            val hizb = (key.ayah + 1) / 2
            val page = if (key.ayah % 2 == 1) hizb * PAGES - (PAGES - 1) else hizb * PAGES
            return AppResult.Success(AyahPosition(key, page, 1, hizb, 1, false))
        }
    }

    private val content = object : ContentReader {
        override suspend fun doors(): AppResult<List<Door>> = error("unused")
        override suspend fun slides(): AppResult<List<Slide>> = error("unused")
        override suspend fun diyaa(): AppResult<Diyaa> = error("unused")
        override suspend fun hizbs(): AppResult<List<Hizb>> = AppResult.Success(
            (1..HIZBS).map { n ->
                val start = AyahKey(2, n * 2 - 1)
                Hizb(n, (n + 1) / 2, start, AyahKey(2, n * 2), listOf(start))
            },
        )
    }

    private val noCity = object : CityRepository {
        override suspend fun search(query: String, limit: Int): List<City> = emptyList()
        override suspend fun largest(timeZone: String?, limit: Int): List<City> = emptyList()
        override suspend fun nearest(latitude: Double, longitude: Double): City = error("unused")
        override suspend fun byId(id: Long): City? = null
    }

    private val clock = object : AppClock {
        override val timeZone: TimeZone = TimeZone.UTC
        override fun now(): Instant = Instant.parse("2027-01-10T04:00:00Z")
    }

    private fun reading(dispatchers: TestDispatcherProvider) = DailyReading(
        store,
        DailyHizbs(parts, content),
        SunTimesRepository { _, _, _ -> error("no city: the sun is not asked") },
        CityChoice(prefs, noCity, clock),
        clock,
        dispatchers,
    )

    private fun TestScope.model(
        dispatchers: TestDispatcherProvider,
        page: Int,
        daily: Boolean = true,
        reading: DailyReading = reading(dispatchers),
    ) = MushafViewModel(
        MushafKey(page = page, daily = daily),
        ReadMushaf(quran, Reading()),
        AyahActions(quran, Collections()),
        Network(metered = false),
        ReaderSettings(Prefs()),
        Listening(RecitationPlayer(Recitations(), Engine(), backgroundScope, tickMs = 100), quran),
        listeningSettings(),
        Kept(Fonts(present = 604)),
        FakeScreenReader(),
        notes(quran, Written()),
        Analytics(sent),
        silentRadio(),
        noLive(),
        daily = reading,
    )

    private suspend fun place() = store.kept.first().place

    @Test
    fun the_bar_says_the_hizb_in_hand_and_a_page_counts_when_it_is_turned() = runAppTest { dispatchers ->
        store.update { it.copy(begun = true, place = DailyPlace(hizb = 3, page = 24)) }
        val model = model(dispatchers, page = 24)
        model.onIntent(MushafIntent.Shown(page = 24, turned = false))
        runCurrent()
        assertEquals(DailyOnPage(hizb = 3, page = 4, pages = PAGES, DailyKind.Dawn, DAWN), model.state.value.daily)

        model.onIntent(MushafIntent.Shown(page = 25, turned = true))
        runCurrent()
        assertEquals(DailyOnPage(hizb = 3, page = 5, pages = PAGES, DailyKind.Dawn, DAWN), model.state.value.daily)
        // The reading's bar is its own: a page turn does not take it, nor does a tap outside the words.
        model.onIntent(MushafIntent.TapOutside)
        runCurrent()
        assertEquals(true, model.state.value.barShown)
        assertEquals(DailyPlace(hizb = 3, page = 25), place())

        // A look back keeps the furthest page.
        model.onIntent(MushafIntent.Shown(page = 23, turned = true))
        runCurrent()
        assertEquals(DailyPlace(hizb = 3, page = 25), place())
    }

    @Test
    fun the_turn_past_the_last_page_finishes_the_hizb_and_the_reader_closes() = runAppTest { dispatchers ->
        store.update { it.copy(begun = true, place = DailyPlace(hizb = 3, page = 30)) }
        val daily = reading(dispatchers)
        val model = model(dispatchers, page = 30, reading = daily)
        val effects = mutableListOf<MushafEffect>()
        backgroundScope.launch { model.effects.collect(effects::add) }
        model.onIntent(MushafIntent.Shown(page = 30, turned = false))
        runCurrent()
        assertEquals(true, model.state.value.daily?.last)
        assertEquals(0, model.state.value.daily?.left)

        model.onIntent(MushafIntent.Shown(page = 31, turned = true))
        runCurrent()
        assertEquals(DailyPlace(hizb = 4, page = 31), place())
        assertEquals(listOf(3), store.kept.first().done.map { it.hizb })
        // Back is the reading's page, which says «أتممت الحزب ٣» once.
        assertEquals(listOf<MushafEffect>(MushafEffect.Back), effects)
        assertEquals(3, daily.takeFinished())
        assertNull(daily.takeFinished())
    }

    @Test
    fun the_button_finishes_the_hizb_where_the_person_stands_and_the_reader_closes() = runAppTest { dispatchers ->
        store.update { it.copy(begun = true, place = DailyPlace(hizb = 60, page = 600)) }
        val daily = reading(dispatchers)
        val model = model(dispatchers, page = 600, reading = daily)
        val effects = mutableListOf<MushafEffect>()
        backgroundScope.launch { model.effects.collect(effects::add) }
        model.onIntent(MushafIntent.Shown(page = 600, turned = false))
        runCurrent()

        model.onIntent(MushafIntent.FinishHizb)
        runCurrent()
        // After the Mushaf's last hizb comes its first.
        assertEquals(DailyPlace(hizb = 1), place())
        assertEquals(listOf<MushafEffect>(MushafEffect.Back), effects)
        assertEquals(60, daily.takeFinished())
    }

    @Test
    fun stopping_goes_back_with_the_place_kept_and_the_menu_opens_the_whole_reader_at_the_same_page() =
        runAppTest { dispatchers ->
            store.update { it.copy(begun = true, place = DailyPlace(hizb = 3, page = 24)) }
            val daily = reading(dispatchers)
            val model = model(dispatchers, page = 24, reading = daily)
            val effects = mutableListOf<MushafEffect>()
            backgroundScope.launch { model.effects.collect(effects::add) }
            model.onIntent(MushafIntent.Shown(page = 24, turned = false))
            runCurrent()

            model.onIntent(MushafIntent.WholeReader)
            model.onIntent(MushafIntent.StopDaily)
            runCurrent()
            assertEquals(listOf(MushafEffect.Open(MushafKey(page = 24)), MushafEffect.Back), effects)
            assertEquals(DailyPlace(hizb = 3, page = 24), place())
            assertNull(daily.takeFinished(), "nothing was finished")
        }

    @Test
    fun the_bar_names_the_recitation_the_reading_belongs_to_now() = runAppTest { dispatchers ->
        store.update { it.copy(begun = true, place = DailyPlace(hizb = 3, page = 24)) }
        // 04:00 with no city: none of the three has come yet, so it is the day's first, الفجر at its fixed 05:00.
        val model = model(dispatchers, page = 24)
        runCurrent()
        assertEquals(DailyKind.Dawn, model.state.value.daily?.kind)
        assertEquals(DAWN, model.state.value.daily?.minute)

        // With every recitation off the bar has no name to say.
        store.update { kept -> kept.copy(times = kept.times.map { it.copy(on = false) }) }
        runCurrent()
        assertNull(model.state.value.daily?.kind)
    }

    @Test
    fun a_jump_elsewhere_in_the_mushaf_changes_nothing_of_the_reading() = runAppTest { dispatchers ->
        store.update { it.copy(begun = true, place = DailyPlace(hizb = 3, page = 24)) }
        val model = model(dispatchers, page = 24)
        model.onIntent(MushafIntent.Shown(page = 300, turned = true))
        runCurrent()
        assertEquals(DailyPlace(hizb = 3, page = 24), place())
        assertEquals(emptyList(), store.kept.first().done)
    }

    @Test
    fun a_reader_opened_any_other_way_has_no_bar_and_keeps_no_place_of_the_reading() = runAppTest { dispatchers ->
        store.update { it.copy(begun = true, place = DailyPlace(hizb = 3, page = 24)) }
        val model = model(dispatchers, page = 24, daily = false)
        model.onIntent(MushafIntent.Shown(page = 25, turned = true))
        model.onIntent(MushafIntent.FinishHizb)
        runCurrent()
        assertNull(model.state.value.daily)
        assertEquals(DailyPlace(hizb = 3, page = 24), place())
    }

    @Test
    fun nothing_of_the_reading_is_counted() = runAppTest { dispatchers ->
        store.update { it.copy(begun = true, place = DailyPlace(hizb = 3, page = 30)) }
        val model = model(dispatchers, page = 30)
        model.onIntent(MushafIntent.Shown(page = 31, turned = true))
        model.onIntent(MushafIntent.FinishHizb)
        runCurrent()
        assertEquals(emptyList(), sent.events.filter { "daily" in it || "hizb" in it })
    }

    private companion object {
        const val HIZBS = 60
        const val PAGES = 10

        /** الفجر with no city: 05:00, as a minute of the day. */
        const val DAWN = 5 * 60
    }
}

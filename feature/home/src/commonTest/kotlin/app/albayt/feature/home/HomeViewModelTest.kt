package app.albayt.feature.home

import app.cash.turbine.test
import app.albayt.core.common.AppClock
import app.albayt.core.common.AppResult
import app.albayt.core.data.ReadingRepository
import app.albayt.core.data.ReadingTimeRepository
import app.albayt.core.data.SkyRepository
import app.albayt.core.domain.GetMoonToday
import app.albayt.core.domain.GetReadingWeek
import app.albayt.core.domain.GetTilawaToday
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahPosition
import app.albayt.core.model.Diyaa
import app.albayt.core.model.Door
import app.albayt.core.model.DoorEntry
import app.albayt.core.model.Hizb
import app.albayt.core.model.HizbPosition
import app.albayt.core.model.LunarNight
import app.albayt.core.model.MoonPhaseName
import app.albayt.core.model.MoonState
import app.albayt.core.model.MushafPage
import app.albayt.core.model.MushafPosition
import app.albayt.core.model.Place
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.Slide
import app.albayt.core.model.Surah
import app.albayt.core.navigation.DoorsKey
import app.albayt.core.navigation.HizbKey
import app.albayt.core.navigation.MushafSearchKey
import app.albayt.core.quran.ContentReader
import app.albayt.core.quran.QuranReader
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class HomeViewModelTest {

    private val now = Instant.parse("2026-12-02T10:00:00Z")

    private val clock = object : AppClock {
        override val timeZone: TimeZone = TimeZone.UTC
        override fun now(): Instant = now
    }

    private val sky = object : SkyRepository {
        override fun moon(at: Instant) = MoonState(at, 270.0, MoonPhaseName.LastQuarter, 0.46, 384_000.0)
        override fun nextNewMoon(after: Instant): Instant {
            var next = now - 22.days
            while (next <= after) next += 29.days
            return next
        }
        override fun lunarNight(place: Place, at: Instant) = LunarNight(23, at, at, at)
    }

    private val firstHizb = Hizb(1, 1, AyahKey(1, 1), AyahKey(2, 74), emptyList())
    private val lastHizb = Hizb(60, 30, AyahKey(100, 9), AyahKey(114, 6), emptyList())
    private val pages = mapOf(1 to 1, 2 to 11, 100 to 599, 114 to 604)

    private val content = object : ContentReader {
        override suspend fun doors(): AppResult<List<Door>> = AppResult.Success(
            listOf(
                Door(
                    "d", 1, "باب", "كلمة", "", emptyList(),
                    listOf(DoorEntry("e", "13:21-22", listOf(AyahKey(13, 21), AyahKey(13, 22)), "", emptyList(), true)),
                    emptyList(), null, true, null,
                ),
            ),
        )
        override suspend fun slides(): AppResult<List<Slide>> = error("unused")
        override suspend fun hizbs() = AppResult.Success(listOf(firstHizb, lastHizb))
        override suspend fun diyaa(): AppResult<Diyaa> = error("unused")
    }

    private val quran = object : QuranReader {
        override suspend fun page(number: Int): AppResult<MushafPage> = error("unused")
        override suspend fun ayah(key: AyahKey) = AppResult.Success(Ayah(key, 1, emptyList(), ""))
        override suspend fun surahs() = AppResult.Success(
            listOf(1, 2, 13, 100, 114).map { Surah(it, "سورة $it", 10, RevelationPlace.Meccan, 1, 1) },
        )
        override suspend fun position(key: AyahKey) =
            AppResult.Success(AyahPosition(key, pages.getValue(key.surah), 1, 1, 1, false))
    }

    private class Reading(position: HizbPosition?) : ReadingRepository {
        private val hizb = MutableStateFlow(position)
        override fun mushafPosition(): Flow<MushafPosition?> = emptyFlow()
        override fun hizbPosition(): Flow<HizbPosition?> = hizb
        override suspend fun saveMushafPosition(position: MushafPosition) = Unit
        override suspend fun saveHizbPosition(position: HizbPosition) = Unit
        override fun recentPages(): Flow<List<Int>> = flowOf(emptyList())
        override suspend fun pageOpened(page: Int) = Unit
    }

    private val time = object : ReadingTimeRepository {
        override fun days(from: LocalDate, to: LocalDate): Flow<Map<LocalDate, Long>> = flowOf(emptyMap())
        override suspend fun add(day: LocalDate, seconds: Long) = Unit
    }

    private fun viewModel(dispatchers: TestDispatcherProvider, position: HizbPosition? = null) = HomeViewModel(
        getMoon = GetMoonToday(sky, clock),
        getTilawa = GetTilawaToday(Reading(position), content, quran),
        getWeek = GetReadingWeek(time, clock),
        dispatchers = dispatchers,
    )

    @Test
    fun the_moon_row_needs_no_place() = runAppTest { dispatchers ->
        val home = viewModel(dispatchers)
        testScheduler.advanceUntilIdle()
        assertEquals(22, home.state.value.moon?.ageDays)
        assertEquals(46, home.state.value.moon?.litPercent)
    }

    @Test
    fun search_opens_in_quran_and_the_sections_open_on_dhikr() = runAppTest { dispatchers ->
        val home = viewModel(dispatchers)
        home.effects.test {
            home.onIntent(HomeIntent.OpenSearch)
            assertEquals(HomeEffect.OpenElsewhere(listOf(MushafSearchKey())), awaitItem())
            home.onIntent(HomeIntent.OpenStudy)
            assertEquals(HomeEffect.Navigate(DoorsKey), awaitItem())
        }
    }

    @Test
    fun a_finished_last_hizb_offers_the_first_again() = runAppTest { dispatchers ->
        val home = viewModel(dispatchers, position = HizbPosition(60, 604, AyahKey(114, 6)))
        testScheduler.advanceUntilIdle()
        home.effects.test {
            home.onIntent(HomeIntent.OpenTilawa)
            assertEquals(HomeEffect.Navigate(HizbKey(1)), awaitItem())
        }
    }
}

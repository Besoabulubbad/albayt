package app.albayt.feature.live

import app.albayt.core.common.AppClock
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.data.ReadingRepository
import app.albayt.core.domain.AyahByName
import app.albayt.core.domain.FontsProgress
import app.albayt.core.domain.MobileData
import app.albayt.core.domain.MushafFonts
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahPosition
import app.albayt.core.model.Diyaa
import app.albayt.core.model.Door
import app.albayt.core.model.Hizb
import app.albayt.core.model.MushafLine
import app.albayt.core.model.MushafPage
import app.albayt.core.model.MushafPosition
import app.albayt.core.model.PageFont
import app.albayt.core.model.QuranWord
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.Slide
import app.albayt.core.model.Surah
import app.albayt.core.model.SurahNameFont
import app.albayt.core.quran.ContentReader
import app.albayt.core.quran.QuranReader
import app.albayt.core.realtime.standin.StandInHouse
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.TimeZone
import kotlin.time.Duration
import kotlin.time.Instant

/** A phone whose clock keeps the stand-in service's time. */
internal class HouseClock(private val house: StandInHouse) : AppClock {
    override val timeZone: TimeZone = TimeZone.UTC
    override fun now(): Instant = Instant.fromEpochMilliseconds(house.now.ms)
}

/**
 * A small Mushaf for the reciter's page: الفاتحة and البقرة by their counts, ayah n of البقرة alone on page n, its
 * words made up and no verse's; and the hizbs whose ends the tests recite. It can be made unreadable, and it counts
 * nothing: what the page shows is what is asserted.
 */
internal class PagedQuran : QuranReader, ContentReader {
    var broken = false

    override suspend fun page(number: Int): AppResult<MushafPage> {
        if (broken) return AppResult.Failure(AppError.Unexpected())
        val key = AyahKey(2, number.coerceIn(1, BAQARA))
        return AppResult.Success(MushafPage(number, listOf(MushafLine.Words(1, false, words(key)))))
    }

    override suspend fun ayah(key: AyahKey): AppResult<Ayah> =
        if (broken) {
            AppResult.Failure(AppError.Unexpected())
        } else {
            AppResult.Success(Ayah(key, key.ayah, words(key), "كلمة من الآية"))
        }

    override suspend fun surahs(): AppResult<List<Surah>> = AppResult.Success(
        listOf(
            Surah(1, "الفاتحة", 7, RevelationPlace.Meccan, 5, 1),
            Surah(2, "البقرة", BAQARA, RevelationPlace.Medinan, 87, 2),
        ),
    )

    override suspend fun position(key: AyahKey): AppResult<AyahPosition> =
        AppResult.Success(AyahPosition(key, key.ayah, 2, 3, 1, false))

    override suspend fun hizbs(): AppResult<List<Hizb>> = AppResult.Success(
        listOf(
            Hizb(3, 2, AyahKey(2, 142), AyahKey(2, 202), listOf(AyahKey(2, 142))),
            Hizb(4, 2, AyahKey(2, 203), AyahKey(2, 252), listOf(AyahKey(2, 203))),
        ),
    )

    override suspend fun doors(): AppResult<List<Door>> = error("unused")
    override suspend fun slides(): AppResult<List<Slide>> = error("unused")
    override suspend fun diyaa(): AppResult<Diyaa> = error("unused")

    private fun words(key: AyahKey) = listOf("كلمة", "من", "الآية", "${key.ayah}").mapIndexed { i, word ->
        QuranWord(i, key, i + 1, "", word, isAyahEnd = i == LAST_WORD)
    }

    private companion object {
        const val BAQARA = 286
        const val LAST_WORD = 3
    }
}

/**
 * A place as these tests type one: «153» is an ayah of the surah that is recited, «1:3» that ayah, and anything else
 * names nothing. How the app reads what a person types is `core:domain`'s, and tested there.
 */
internal class TypedPlaces : AyahByName {
    var broken = false

    /** How long it takes to read one. */
    var slow = Duration.ZERO

    override suspend fun invoke(text: String, inSurah: Int?): AppResult<AyahKey?> {
        delay(slow)
        if (broken) return AppResult.Failure(AppError.Unexpected())
        val numbers = text.split(':').map { it.toIntOrNull() ?: return AppResult.Success(null) }
        val surah = if (numbers.size > 1) numbers.first() else inSurah
        return AppResult.Success(surah?.let { AyahKey(it, numbers.last()) })
    }
}

/** A reading that is never moved: the reciter's page is not the person's own place in the Mushaf. */
internal class StillReading : ReadingRepository {
    var moved = 0
    override fun mushafPosition(): Flow<MushafPosition?> = flowOf(null)
    override suspend fun saveMushafPosition(position: MushafPosition) {
        moved++
    }
    override fun recentPages(): Flow<List<Int>> = flowOf(emptyList())
    override suspend fun pageOpened(page: Int) {
        moved++
    }
}

/** No page's own font is on this phone. */
internal class NoPageFonts : MushafFonts {
    override fun font(page: Int): Flow<PageFont> = flowOf(PageFont.Fallback)
    override val progress: Flow<FontsProgress> = flowOf(FontsProgress(0, running = false))
    override fun surahNames(): Flow<SurahNameFont?> = flowOf(null)
    override suspend fun mobileData(): MobileData = MobileData.NotAsked
    override val network: Flow<MobileData> = flowOf(MobileData.NotAsked)
    override suspend fun begin() = Unit
    override suspend fun answer(allow: Boolean) = Unit
}

package app.albayt.feature.quran

import app.albayt.core.analytics.Analytics
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.domain.Downloads
import app.albayt.core.domain.FontsProgress
import app.albayt.core.domain.GetQuranIndex
import app.albayt.core.domain.MobileData
import app.albayt.core.domain.MushafFonts
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahPosition
import app.albayt.core.model.Hizb
import app.albayt.core.model.RecitationDownloads
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.Surah
import app.albayt.core.platform.NetworkInfo
import app.albayt.core.quran.ContentReader
import app.albayt.core.quran.QuranReader
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.runAppTest
import app.albayt.core.ui.ScreenState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** «التنزيلات»: what each button asks for, when mobile data is asked about, and what each row says. */
class DownloadsViewModelTest {

    private val quran = object : QuranReader {
        override suspend fun surahs() = AppResult.Success(
            (1..3).map { Surah(it, "سورة $it", 7, RevelationPlace.Meccan, it, it) },
        )
        override suspend fun position(key: AyahKey) = AppResult.Success(AyahPosition(key, 1, 1, 1, 1, false))
        override suspend fun page(number: Int) = error("unused")
        override suspend fun ayah(key: AyahKey) = error("unused")
    }

    private val content = object : ContentReader {
        override suspend fun doors() = error("unused")
        override suspend fun slides() = error("unused")
        override suspend fun hizbs() = AppResult.Success(emptyList<Hizb>())
        override suspend fun diyaa() = error("unused")
    }

    private class Kept(answer: MobileData, present: Map<Int, Long> = emptyMap()) : Downloads {
        val did = mutableListOf<String>()
        override val recitation = MutableStateFlow(RecitationDownloads(present = present))
        override val network = MutableStateFlow(answer)
        override val fonts = object : MushafFonts {
            override val progress: Flow<FontsProgress> = flowOf(FontsProgress(present = 10, running = false))
            override val network: Flow<MobileData> = flowOf(answer)
            override fun font(page: Int) = error("unused")
            override fun surahNames() = error("unused")
            override suspend fun mobileData() = answer
            override suspend fun begin() = Unit
            override suspend fun answer(allow: Boolean) = Unit
        }
        override suspend fun begin() = Unit
        override suspend fun downloadPages() {
            did += "pages"
        }
        override suspend fun download(surahs: List<Int>) {
            did += "download $surahs"
            recitation.value = recitation.value.copy(queue = surahs)
        }
        override suspend fun cancel(surahs: List<Int>) {
            did += "cancel $surahs"
        }
        override suspend fun delete(surah: Int) {
            did += "delete $surah"
        }
        override suspend fun allowMobileData(allow: Boolean) {
            did += "mobile data $allow"
            network.value = if (allow) MobileData.Allowed else MobileData.WifiOnly
        }
    }

    private val sent = RecordingSink()

    private fun model(kept: Kept, metered: Boolean = false, reader: QuranReader = quran) = DownloadsViewModel(
        kept,
        GetQuranIndex(reader, content),
        object : NetworkInfo {
            override fun metered() = metered
        },
        Analytics(sent),
    )

    @Test
    fun the_whole_quran_asks_only_for_what_is_not_here() = runAppTest {
        val kept = Kept(MobileData.WifiOnly, present = mapOf(2 to 5L))
        val model = model(kept)
        testScheduler.advanceUntilIdle()
        model.onIntent(DownloadsIntent.DownloadAll)
        testScheduler.advanceUntilIdle()
        assertEquals(listOf("download [1, 3]"), kept.did)
        assertNull(model.state.value.question, "on Wi-Fi there is nothing to ask")

        model.onIntent(DownloadsIntent.StopAll)
        testScheduler.advanceUntilIdle()
        assertEquals("cancel [1, 3]", kept.did.last())
    }

    @Test
    fun on_mobile_data_it_asks_with_the_size_and_the_answer_is_kept() = runAppTest {
        val kept = Kept(MobileData.NotAsked)
        val model = model(kept, metered = true)
        testScheduler.advanceUntilIdle()
        model.onIntent(DownloadsIntent.Download(2))
        testScheduler.advanceUntilIdle()
        assertEquals(listOf("download [2]"), kept.did, "asked for at once: it waits for Wi-Fi meanwhile")
        assertEquals(Downloads.bytes(2), assertNotNull(model.state.value.question).bytes)

        model.onIntent(DownloadsIntent.AnswerNetwork(now = true))
        testScheduler.advanceUntilIdle()
        assertEquals("mobile data true", kept.did.last())
        assertNull(model.state.value.question)
        model.onIntent(DownloadsIntent.Download(3))
        testScheduler.advanceUntilIdle()
        assertNull(model.state.value.question, "mobile data is allowed now")
    }

    @Test
    fun closing_the_question_without_an_answer_remembers_nothing() = runAppTest {
        val kept = Kept(MobileData.NotAsked)
        val model = model(kept, metered = true)
        testScheduler.advanceUntilIdle()
        model.onIntent(DownloadsIntent.DownloadPages)
        testScheduler.advanceUntilIdle()
        assertEquals(true, assertNotNull(model.state.value.question).pages)

        model.onIntent(DownloadsIntent.CloseQuestion)
        testScheduler.advanceUntilIdle()
        assertNull(model.state.value.question)
        assertEquals(listOf("pages"), kept.did, "no answer was given, so none is kept")
        assertEquals(MobileData.NotAsked, model.state.value.network)

        model.onIntent(DownloadsIntent.DownloadPages)
        testScheduler.advanceUntilIdle()
        assertNotNull(model.state.value.question, "asked again the next time")
    }

    @Test
    fun what_is_asked_for_and_what_is_stopped_are_counted() = runAppTest {
        val kept = Kept(MobileData.WifiOnly, present = mapOf(2 to 5L))
        val model = model(kept)
        testScheduler.advanceUntilIdle()
        model.onIntent(DownloadsIntent.DownloadPages)
        model.onIntent(DownloadsIntent.Download(1))
        model.onIntent(DownloadsIntent.Cancel(1))
        model.onIntent(DownloadsIntent.DownloadAll)
        testScheduler.advanceUntilIdle()
        model.onIntent(DownloadsIntent.StopAll)
        testScheduler.advanceUntilIdle()
        assertEquals(
            listOf(
                "download{what=pages, result=started}",
                "download{what=surah, result=started}",
                "download{what=surah, result=stopped}",
                "download{what=all_surahs, result=started}",
                "download{what=all_surahs, result=stopped}",
            ),
            sent.events,
        )

        // Deleting, the choice of networks and the two questions are not in the plan, and send nothing.
        model.onIntent(DownloadsIntent.AskDelete(Surah(2, "البقرة", 286, RevelationPlace.Medinan, 87, 2)))
        model.onIntent(DownloadsIntent.AnswerDelete(delete = true))
        model.onIntent(DownloadsIntent.ChooseNetwork(mobileData = true))
        model.onIntent(DownloadsIntent.CloseQuestion)
        testScheduler.advanceUntilIdle()
        assertEquals(5, sent.events.size)
    }

    @Test
    fun a_list_that_cannot_be_read_is_a_dead_end_counted_once_a_visit() = runAppTest {
        val broken = object : QuranReader by quran {
            override suspend fun surahs() = AppResult.Failure(AppError.NotFound("quran"))
        }
        val model = model(Kept(MobileData.WifiOnly), reader = broken)
        testScheduler.advanceUntilIdle()
        assertIs<ScreenState.Error>(model.state.value.surahs)
        model.onIntent(DownloadsIntent.Retry)
        testScheduler.advanceUntilIdle()
        assertEquals(listOf("screen_state{screen_name=downloads, state=error}"), sent.events)
    }

    @Test
    fun a_surah_is_deleted_only_after_the_question() = runAppTest {
        val kept = Kept(MobileData.WifiOnly, present = mapOf(2 to 5L))
        val model = model(kept)
        testScheduler.advanceUntilIdle()
        val surah = Surah(2, "البقرة", 286, RevelationPlace.Medinan, 87, 2)
        model.onIntent(DownloadsIntent.AskDelete(surah))
        model.onIntent(DownloadsIntent.AnswerDelete(delete = false))
        testScheduler.advanceUntilIdle()
        assertEquals(emptyList(), kept.did)
        model.onIntent(DownloadsIntent.AskDelete(surah))
        model.onIntent(DownloadsIntent.AnswerDelete(delete = true))
        testScheduler.advanceUntilIdle()
        assertEquals(listOf("delete 2"), kept.did)
    }

    @Test
    fun each_row_says_where_its_surah_is() {
        val now = RecitationDownloads(
            present = mapOf(1 to 9L),
            queue = listOf(2, 3),
            running = true,
            fraction = 0.5f,
            failed = setOf(4),
        )
        val wifi = MobileData.WifiOnly
        assertEquals(SurahStatus.Here(9), now.status(1, wifi))
        assertEquals(SurahStatus.Coming(50), now.status(2, wifi))
        assertEquals(SurahStatus.Waiting(SurahStatus.Reason.Turn), now.status(3, wifi))
        assertEquals(SurahStatus.Failed, now.status(4, wifi))
        assertEquals(SurahStatus.Absent(Downloads.bytes(5)), now.status(5, wifi))

        val stopped = now.copy(running = false)
        assertEquals(SurahStatus.Waiting(SurahStatus.Reason.Wifi), stopped.status(2, wifi))
        assertEquals(SurahStatus.Waiting(SurahStatus.Reason.Connection), stopped.status(2, MobileData.Allowed))
        assertEquals(SurahStatus.Waiting(SurahStatus.Reason.Space), stopped.copy(noSpace = true).status(2, wifi))
    }
}

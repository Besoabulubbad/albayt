package app.albayt.feature.quran

import app.albayt.core.common.Problem
import app.albayt.core.domain.FontsProgress
import app.albayt.core.domain.MobileData
import app.albayt.core.model.RecitationDownloads
import app.albayt.core.model.Reciter
import app.albayt.core.model.Surah
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/** What a question on mobile data is about: what was asked for, and its size. */
data class NetworkQuestion(val surahs: List<Int>, val pages: Boolean, val bytes: Long)

/**
 * «التنزيلات» (design v10 Q10): the Mushaf's pages, the recitation surah by surah, and the networks both may use.
 * [pages] is null until it is read from the device. [deleting] is the surah whose deletion waits to be confirmed;
 * [choosingReciter] while «القارئ» is open. [question] is open when something was asked for on mobile data that only
 * Wi-Fi may bring. [problem] is what the page says, in the cause's own words, when its surahs cannot be shown.
 */
data class DownloadsUiState(
    val surahs: ScreenState<List<Surah>> = ScreenState.Loading,
    val recitation: RecitationDownloads = RecitationDownloads(),
    val pages: FontsProgress? = null,
    val network: MobileData = MobileData.NotAsked,
    val deleting: Surah? = null,
    val question: NetworkQuestion? = null,
    val problem: Problem? = null,
    val choosingReciter: Boolean = false,
) : UiState

/** Where a surah's recitation is. */
sealed interface SurahStatus {
    data class Absent(val bytes: Long) : SurahStatus
    data class Waiting(val reason: Reason) : SurahStatus
    data class Coming(val percent: Int) : SurahStatus
    data class Here(val bytes: Long) : SurahStatus

    /** It is here, and its file did not play: it is deleted, and downloaded anew. */
    data object Damaged : SurahStatus
    data object Failed : SurahStatus

    /** What a surah that was asked for waits for: the ones before it, Wi-Fi, any connection, or room. */
    enum class Reason { Turn, Wifi, Connection, Space }
}

sealed interface DownloadsIntent : UiIntent {
    data class Download(val surah: Int) : DownloadsIntent
    data class Cancel(val surah: Int) : DownloadsIntent
    data object DownloadAll : DownloadsIntent
    data object StopAll : DownloadsIntent
    data object DownloadPages : DownloadsIntent

    /** The trash was tapped: the question opens. */
    data class AskDelete(val surah: Surah) : DownloadsIntent
    data class AnswerDelete(val delete: Boolean) : DownloadsIntent

    /** What is done with «القارئ». */
    sealed interface OfReciter : DownloadsIntent

    /** «القارئ» was pressed, or closed without a choice. */
    data class AskReciter(val open: Boolean) : OfReciter

    /** Another reciter: they are heard from now on, and the page shows their surahs. */
    data class ChooseReciter(val reciter: Reciter) : OfReciter

    data class ChooseNetwork(val mobileData: Boolean) : DownloadsIntent

    /** The question on mobile data: now on any network, or later on Wi-Fi. */
    data class AnswerNetwork(val now: Boolean) : DownloadsIntent

    /** The question was closed without an answer: nothing is remembered (Q10b). */
    data object CloseQuestion : DownloadsIntent
    data object Retry : DownloadsIntent
    data object Back : DownloadsIntent
}

sealed interface DownloadsEffect : UiEffect {
    data object Back : DownloadsEffect
}

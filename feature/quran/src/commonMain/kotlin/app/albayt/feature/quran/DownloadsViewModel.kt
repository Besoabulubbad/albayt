package app.albayt.feature.quran

import androidx.lifecycle.viewModelScope
import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsEvent
import app.albayt.core.analytics.DownloadResult
import app.albayt.core.analytics.DownloadWhat
import app.albayt.core.analytics.ScreenName
import app.albayt.core.analytics.ScreenStateCode
import app.albayt.core.common.AppResult
import app.albayt.core.domain.Downloads
import app.albayt.core.domain.GetQuranIndex
import app.albayt.core.domain.MobileData
import app.albayt.core.domain.MushafFonts
import app.albayt.core.model.RecitationDownloads
import app.albayt.core.model.Surah
import app.albayt.core.platform.NetworkInfo
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * «التنزيلات». It counts what the person asks for and stops here (the tracking plan's `download`, `started` and
 * `stopped`); how a download ends is the downloader's to tell, also while this page is closed, and is not counted
 * from here.
 */
class DownloadsViewModel(
    private val downloads: Downloads,
    private val getIndex: GetQuranIndex,
    private val networkInfo: NetworkInfo,
    private val analytics: Analytics,
) : ScreenViewModel<DownloadsUiState, DownloadsIntent, DownloadsEffect>(DownloadsUiState()) {

    /** The page's dead end is counted once for each visit (tracking plan, Q13). */
    private var deadEndCounted = false

    init {
        load()
        viewModelScope.launch {
            // Whole percents: the page is not drawn again for every piece of a file.
            downloads.recitation.map { it.copy(fraction = (it.fraction * PERCENT).toInt() / PERCENT) }
                .distinctUntilChanged()
                .collect { setState { copy(recitation = it) } }
        }
        viewModelScope.launch { downloads.fonts.progress.collect { setState { copy(pages = it) } } }
        viewModelScope.launch { downloads.network.collect { setState { copy(network = it) } } }
    }

    override fun handle(intent: DownloadsIntent) = when (intent) {
        is DownloadsIntent.Download -> download(listOf(intent.surah), DownloadWhat.Surah)
        is DownloadsIntent.Cancel -> stop(listOf(intent.surah), DownloadWhat.Surah)
        DownloadsIntent.DownloadAll -> download(absent(), DownloadWhat.AllSurahs)
        DownloadsIntent.StopAll -> stop(currentState.recitation.queue, DownloadWhat.AllSurahs)
        DownloadsIntent.DownloadPages -> downloadPages()
        is DownloadsIntent.AskDelete -> setState { copy(deleting = intent.surah) }
        is DownloadsIntent.AnswerDelete -> answerDelete(intent.delete)
        is DownloadsIntent.ChooseNetwork -> launch { downloads.allowMobileData(intent.mobileData) }
        is DownloadsIntent.AnswerNetwork -> answerNetwork(intent.now)
        DownloadsIntent.CloseQuestion -> setState { copy(question = null) }
        DownloadsIntent.Retry -> load()
        DownloadsIntent.Back -> sendEffect(DownloadsEffect.Back)
    }

    private fun load() {
        setState { copy(surahs = ScreenState.Loading) }
        launch {
            val surahs = when (val index = getIndex()) {
                is AppResult.Success -> ScreenState.Content(index.value.surahs)
                is AppResult.Failure -> ScreenState.fromError(index.error)
            }
            setState { copy(surahs = surahs) }
            countDeadEnd(surahs)
        }
    }

    private fun countDeadEnd(surahs: ScreenState<List<Surah>>) {
        val state = when (surahs) {
            is ScreenState.Error -> ScreenStateCode.Error
            is ScreenState.Offline -> ScreenStateCode.Offline
            else -> return
        }
        if (deadEndCounted) return
        deadEndCounted = true
        analytics.log(AnalyticsEvent.ScreenState(ScreenName.Downloads, state))
    }

    /** Asks for [surahs] at once: they wait for Wi-Fi if that is the choice, and the question offers not to wait. */
    private fun download(surahs: List<Int>, what: DownloadWhat) {
        analytics.log(AnalyticsEvent.Download(what, DownloadResult.Started))
        launch { downloads.download(surahs) }
        askIfWaiting(NetworkQuestion(surahs, pages = false, bytes = surahs.sumOf(Downloads::bytes)))
    }

    private fun stop(surahs: List<Int>, what: DownloadWhat) {
        analytics.log(AnalyticsEvent.Download(what, DownloadResult.Stopped))
        launch { downloads.cancel(surahs) }
    }

    private fun downloadPages() {
        analytics.log(AnalyticsEvent.Download(DownloadWhat.Pages, DownloadResult.Started))
        launch { downloads.downloadPages() }
        askIfWaiting(NetworkQuestion(emptyList(), pages = true, bytes = MushafFonts.TOTAL_BYTES))
    }

    private fun askIfWaiting(question: NetworkQuestion) {
        val waits = currentState.network != MobileData.Allowed && networkInfo.metered()
        if (waits) setState { copy(question = question) }
    }

    private fun answerNetwork(now: Boolean) {
        setState { copy(question = null) }
        launch { downloads.allowMobileData(now) }
    }

    private fun answerDelete(delete: Boolean) {
        val surah = currentState.deleting ?: return
        setState { copy(deleting = null) }
        if (delete) launch { downloads.delete(surah.number) }
    }

    private fun absent(): List<Int> {
        val surahs = (currentState.surahs as? ScreenState.Content)?.data.orEmpty().map { it.number }
        return surahs.filter { it !in currentState.recitation.present }
    }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    private companion object {
        const val PERCENT = 100f
    }
}

/** Where [surah]'s recitation is, for its row; [network] says what a waiting one waits for. */
internal fun RecitationDownloads.status(surah: Int, network: MobileData): SurahStatus = when (surah) {
    in present -> SurahStatus.Here(present.getValue(surah))
    current -> SurahStatus.Coming((fraction * WHOLE).toInt())
    in queue -> SurahStatus.Waiting(
        when {
            noSpace -> SurahStatus.Reason.Space
            running -> SurahStatus.Reason.Turn
            network == MobileData.Allowed -> SurahStatus.Reason.Connection
            else -> SurahStatus.Reason.Wifi
        },
    )
    in failed -> SurahStatus.Failed
    else -> SurahStatus.Absent(Downloads.bytes(surah))
}

private const val WHOLE = 100

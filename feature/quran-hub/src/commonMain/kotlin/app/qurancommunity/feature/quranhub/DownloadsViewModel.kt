package app.qurancommunity.feature.quranhub

import androidx.lifecycle.viewModelScope
import app.qurancommunity.core.common.AppResult
import app.qurancommunity.core.domain.Downloads
import app.qurancommunity.core.domain.GetQuranIndex
import app.qurancommunity.core.domain.MobileData
import app.qurancommunity.core.domain.MushafFonts
import app.qurancommunity.core.model.RecitationDownloads
import app.qurancommunity.core.platform.NetworkInfo
import app.qurancommunity.core.ui.ScreenState
import app.qurancommunity.core.ui.ScreenViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class DownloadsViewModel(
    private val downloads: Downloads,
    private val getIndex: GetQuranIndex,
    private val networkInfo: NetworkInfo,
) : ScreenViewModel<DownloadsUiState, DownloadsIntent, DownloadsEffect>(DownloadsUiState()) {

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
        is DownloadsIntent.Download -> download(listOf(intent.surah))
        is DownloadsIntent.Cancel -> launch { downloads.cancel(listOf(intent.surah)) }
        DownloadsIntent.DownloadAll -> download(absent())
        DownloadsIntent.StopAll -> launch { downloads.cancel(currentState.recitation.queue) }
        DownloadsIntent.DownloadPages -> downloadPages()
        is DownloadsIntent.AskDelete -> setState { copy(deleting = intent.surah) }
        is DownloadsIntent.AnswerDelete -> answerDelete(intent.delete)
        is DownloadsIntent.ChooseNetwork -> launch { downloads.allowMobileData(intent.mobileData) }
        is DownloadsIntent.AnswerNetwork -> answerNetwork(intent.now)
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
        }
    }

    /** Asks for [surahs] at once: they wait for Wi-Fi if that is the choice, and the question offers not to wait. */
    private fun download(surahs: List<Int>) {
        launch { downloads.download(surahs) }
        askIfWaiting(NetworkQuestion(surahs, pages = false, bytes = surahs.sumOf(Downloads::bytes)))
    }

    private fun downloadPages() {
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

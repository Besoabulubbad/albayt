package app.albayt.feature.quran

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsEvent
import app.albayt.core.analytics.ProblemPart
import app.albayt.core.analytics.ScreenName
import app.albayt.core.analytics.ScreenStateCode
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.Downloads
import app.albayt.core.domain.GetQuranIndex
import app.albayt.core.domain.MobileData
import app.albayt.core.domain.MushafFonts
import app.albayt.core.model.RecitationDownloads
import app.albayt.core.model.Surah
import app.albayt.core.platform.NetworkInfo
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * «التنزيلات». It counts what the person asks for and stops here (the tracking plan's `download`, `started` and
 * `stopped`); how a download ends is the downloader's to tell, also while this page is closed, and is not counted
 * from here.
 *
 * What goes wrong (docs/specs/errors.md, version 1). The list of surahs that cannot be read is said with its cause's
 * line and «أعد المحاولة». Work of this page that throws what nothing caught ends the page the same way, as
 * something the app did not expect, and «أعد المحاولة» starts the page's work anew: the list, and what it follows.
 * Each time the page says a cause's line, the `problem` is said too, once in a run for each different one.
 */
class DownloadsViewModel(
    private val downloads: Downloads,
    private val getIndex: GetQuranIndex,
    private val networkInfo: NetworkInfo,
    private val analytics: Analytics,
) : ScreenViewModel<DownloadsUiState, DownloadsIntent, DownloadsEffect>(DownloadsUiState()) {

    /** The page's dead end is counted once for each visit (tracking plan, Q13). */
    private var deadEndCounted = false

    /** What the page reads and follows, so that «أعد المحاولة» can start all of it anew. */
    private var work: List<Job> = emptyList()

    /** How many times in a row the page has failed: the second says more than the first. */
    private var failures = 0

    init {
        start()
    }

    override fun handle(intent: DownloadsIntent) {
        when (intent) {
            is DownloadsIntent.Download -> download(listOf(intent.surah), all = false)
            is DownloadsIntent.Cancel -> stop(listOf(intent.surah))
            DownloadsIntent.DownloadAll -> download(absent(), all = true)
            DownloadsIntent.StopAll -> stop(currentState.recitation.queue)
            DownloadsIntent.DownloadPages -> downloadPages()
            is DownloadsIntent.AskDelete -> setState { copy(deleting = intent.surah) }
            is DownloadsIntent.AnswerDelete -> answerDelete(intent.delete)
            is DownloadsIntent.OfReciter -> reciter(intent)
            is DownloadsIntent.ChooseNetwork -> write { downloads.allowMobileData(intent.mobileData) }
            is DownloadsIntent.AnswerNetwork -> answerNetwork(intent.now)
            DownloadsIntent.CloseQuestion -> setState { copy(question = null) }
            DownloadsIntent.Retry -> start()
            DownloadsIntent.Back -> sendEffect(DownloadsEffect.Back)
        }
    }

    private fun reciter(intent: DownloadsIntent.OfReciter) = when (intent) {
        is DownloadsIntent.AskReciter -> setState { copy(choosingReciter = intent.open) }
        is DownloadsIntent.ChooseReciter -> {
            setState { copy(choosingReciter = false) }
            write { downloads.choose(intent.reciter) }
        }
    }

    /**
     * Reads the list and follows the downloads. All of it is reading, which can be done twice with no harm, so each
     * part is tried once more by itself before the page says that it failed.
     */
    private fun start() {
        work.forEach(Job::cancel)
        setState { copy(surahs = ScreenState.Loading, problem = null) }
        work = listOf(
            launch(twiceIsSafe = true) { load() },
            launch(twiceIsSafe = true) {
                // Whole percents: the page is not drawn again for every piece of a file.
                downloads.recitation.map { it.copy(fraction = (it.fraction * PERCENT).toInt() / PERCENT) }
                    .distinctUntilChanged()
                    .collect { setState { copy(recitation = it) } }
            },
            launch(twiceIsSafe = true) { downloads.fonts.progress.collect { setState { copy(pages = it) } } },
            launch(twiceIsSafe = true) { downloads.network.collect { setState { copy(network = it) } } },
        )
    }

    private suspend fun load() {
        when (val index = getIndex()) {
            is AppResult.Success -> {
                failures = 0
                setState { copy(surahs = ScreenState.Content(index.value.surahs), problem = null) }
            }
            is AppResult.Failure -> fail(index.error)
        }
    }

    /**
     * The page cannot show its surahs: it says why, in the cause's own line, and counts the dead end. The list is
     * the Quran's own data, so that is whose problem it is (tracking plan, "When a problem is counted").
     */
    private fun fail(error: AppError) {
        val surahs = ScreenState.fromError<List<Surah>>(error)
        setState { copy(surahs = surahs, problem = Problem.of(error, again = failures > 0)) }
        failures++
        countDeadEnd(surahs)
        analytics.problem(error, ProblemPart.QuranData)
    }

    /**
     * What nothing caught, in any work of this page: the page says so, and «أعد المحاولة» starts it anew. The work
     * of this page is the recitation's downloads, so the problem is theirs.
     */
    override fun failed(cause: Cause) {
        val surahs = ScreenState.Error(AppError.Unexpected())
        setState { copy(surahs = surahs, problem = Problem.of(cause, again = failures > 0)) }
        failures++
        countDeadEnd(surahs)
        analytics.problem(cause, ProblemPart.RecitationDownload)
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
    private fun download(surahs: List<Int>, all: Boolean) {
        val reciter = currentState.recitation.reciter
        write { downloads.download(surahs, all) }
        askIfWaiting(NetworkQuestion(surahs, pages = false, bytes = surahs.sumOf { Downloads.bytes(it, reciter) }))
    }

    private fun stop(surahs: List<Int>) {
        write { downloads.cancel(surahs) }
    }

    private fun downloadPages() {
        write { downloads.downloadPages() }
        askIfWaiting(NetworkQuestion(emptyList(), pages = true, bytes = MushafFonts.TOTAL_BYTES))
    }

    private fun askIfWaiting(question: NetworkQuestion) {
        val waits = currentState.network != MobileData.Allowed && networkInfo.metered()
        if (waits) setState { copy(question = question) }
    }

    private fun answerNetwork(now: Boolean) {
        setState { copy(question = null) }
        write { downloads.allowMobileData(now) }
    }

    private fun answerDelete(delete: Boolean) {
        val surah = currentState.deleting ?: return
        setState { copy(deleting = null) }
        if (delete) write { downloads.delete(surah.number) }
    }

    private fun absent(): List<Int> {
        val surahs = (currentState.surahs as? ScreenState.Content)?.data.orEmpty().map { it.number }
        return surahs.filter { it !in currentState.recitation.present }
    }

    private companion object {
        const val PERCENT = 100f
    }
}

/** Where [surah]'s recitation is, for its row; [network] says what a waiting one waits for. */
internal fun RecitationDownloads.status(surah: Int, network: MobileData): SurahStatus = when (surah) {
    in damaged -> SurahStatus.Damaged
    in present -> SurahStatus.Here(present.getValue(surah))
    current -> SurahStatus.Coming((fraction * WHOLE).toInt())
    in queue -> SurahStatus.Waiting(
        when {
            noSpace -> SurahStatus.Reason.Space
            running || behind -> SurahStatus.Reason.Turn
            network == MobileData.Allowed -> SurahStatus.Reason.Connection
            else -> SurahStatus.Reason.Wifi
        },
    )
    in failed -> SurahStatus.Failed
    else -> SurahStatus.Absent(Downloads.bytes(surah, reciter))
}

private const val WHOLE = 100

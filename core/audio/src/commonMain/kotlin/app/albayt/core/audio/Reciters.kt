package app.albayt.core.audio

import app.albayt.core.audio.download.RecitationDownloader
import app.albayt.core.audio.download.RecitationOutcome
import app.albayt.core.audio.download.RecitationStorage
import app.albayt.core.audio.download.RecitationStore
import app.albayt.core.common.AppClock
import app.albayt.core.common.AppResult
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.model.RecitationDownloads
import app.albayt.core.model.Reciter
import app.albayt.core.model.SurahRecitation
import io.ktor.client.HttpClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/**
 * The recitation of the reciter the person chose (ADR 0076): each reciter's surahs are had from their own [sources],
 * and which of them is [chosen] is asked for at every surah.
 */
internal class ChosenRecitationSource(
    private val sources: Map<Reciter, RecitationSource>,
    private val chosen: suspend () -> Reciter,
) : RecitationSource {
    /** Whose surah was given last: what is said of a surah after that is said of that reciter's. */
    private var given = Reciter.Default

    override suspend fun surah(surah: Int): AppResult<SurahRecitation> {
        given = chosen()
        return of(given).surah(surah)
    }

    override suspend fun damaged(surah: Int) = of(given).damaged(surah)

    override suspend fun elsewhere(surah: Int): Boolean = of(given).elsewhere(surah)

    private fun of(reciter: Reciter) = sources.getValue(reciter)
}

/** The reciters whose times are a table in the app: for each their source, and their downloads. */
internal class OtherReciters(
    storage: RecitationStorage,
    client: HttpClient,
    clock: AppClock,
    dispatchers: DispatcherProvider,
) {
    /** When each of their ayahs is heard: what their recitation is followed by, and their station's table. */
    val times: Map<Reciter, ReciterTimes> =
        Reciter.entries.filter { ReciterPlaces.of(it) != null }.associateWith { ReciterTimes(it) }

    private val parts = times.mapNotNull { (reciter, times) ->
        val remote = TabledRecitationSource(reciter, ReciterPlaces.of(reciter) ?: return@mapNotNull null, times)
        val store = RecitationStore(storage, reciter)
        val downloader = RecitationDownloader(store, remote, client, clock, dispatchers, reciter)
        reciter to (DeviceFirstRecitationSource(store, remote, remote, downloader, dispatchers) to downloader)
    }.toMap()

    val sources: Map<Reciter, RecitationSource> = parts.mapValues { it.value.first }
    val downloaders: Map<Reciter, RecitationDownloader> = parts.mapValues { it.value.second }
}

/**
 * The downloads of every reciter: each has a queue, a folder and a downloader of their own, and one run goes through
 * all that was asked for, a reciter after another.
 */
class RecitationDownloaders(private val all: Map<Reciter, RecitationDownloader>) {

    val each: Collection<RecitationDownloader> get() = all.values

    fun of(reciter: Reciter): RecitationDownloader = all.getValue(reciter)

    /**
     * [reciter]'s downloads, and whether they wait for another's that are coming now. Read from the device first:
     * «nothing is here» is never said before it is known.
     */
    fun downloads(reciter: Reciter): Flow<RecitationDownloads> = flow {
        each.forEach { it.load() }
        emitAll(
            combine(each.map { it.downloads }) { all ->
                val own = all.first { it.reciter == reciter }
                own.copy(behind = !own.running && own.queue.isNotEmpty() && all.any { it.running })
            },
        )
    }

    /** Whether anything asked for is still to come. */
    suspend fun waiting(): Boolean = next() != null

    /** Whether a run is under way. */
    suspend fun running(): Boolean = each.any { it.load().running }

    /** Everything still asked for is let go, whoever recites it. */
    suspend fun letGo() = each.forEach { it.cancel(it.load().queue) }

    /**
     * Fetches what was asked for until nothing is left, or until what stopped one reciter's surahs would stop the
     * next one's too. [run] is given each downloader in turn, to run it and to show it.
     */
    suspend fun run(run: suspend (RecitationDownloader) -> RecitationOutcome): RecitationOutcome {
        var outcome = RecitationOutcome.Done
        while (true) {
            val next = next() ?: return outcome
            outcome = run(next)
            if (outcome == RecitationOutcome.NoConnection || outcome == RecitationOutcome.NoSpace) return outcome
        }
    }

    private suspend fun next() = each.firstOrNull { it.load().queue.isNotEmpty() }
}

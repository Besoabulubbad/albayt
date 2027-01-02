package app.albayt.core.audio.download

import app.albayt.core.audio.FunctionRecitationSource
import app.albayt.core.audio.RecitationRecords
import app.albayt.core.common.AppClock
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.model.RecitationDownloads
import app.albayt.core.model.Reciter
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentLength
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.io.Buffer
import kotlinx.io.IOException
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds

/** How a run of the queue ended. */
enum class RecitationOutcome {
    /** Nothing is left to fetch (some surahs may have failed; they are marked, and wait to be asked for again). */
    Done,

    /** The reader let go of everything that was left. */
    Stopped,

    /** The connection dropped; the system runs the queue again when it returns, from where it stopped. */
    NoConnection,

    /** The device is full; the queue waits for the reader to make room. */
    NoSpace,
}

/** Runs the queue in the background, on the networks allowed. */
interface RecitationDownloadScheduler {
    /** Runs the queue: on any connection if [allowMobileData], otherwise only on Wi-Fi. */
    fun start(allowMobileData: Boolean)

    fun stop()
}

/**
 * Downloads the recitation of one [reciter] surah by surah, as the reader asks (ADR 0007, 0034): one file at a time,
 * in order, carrying on from where an interrupted file stopped. [run] works through the queue; the platform's scheduler
 * calls it.
 */
class RecitationDownloader internal constructor(
    private val store: RecitationStore,
    private val records: RecitationRecords,
    private val client: HttpClient,
    private val clock: AppClock,
    private val dispatchers: DispatcherProvider,
    val reciter: Reciter = Reciter.Default,
) {
    private val state = MutableStateFlow(RecitationDownloads(reciter = reciter))
    private val changing = Mutex()
    private val runs = Mutex()
    private var loaded = false

    /** The queue is empty because the reader emptied it, not because everything came. */
    private var letGo = false

    val downloads: StateFlow<RecitationDownloads> = state.asStateFlow()

    /** Reads what is on the device and what was still asked for. */
    suspend fun load(): RecitationDownloads = change { it }

    /** Adds [surahs] to the end of the queue; those here or already asked for stay as they are. */
    suspend fun ask(surahs: List<Int>): RecitationDownloads = change { now ->
        letGo = false
        now.copy(
            queue = now.queue + surahs.filter { it !in now.present && it !in now.queue },
            failed = now.failed - surahs.toSet(),
            noSpace = false,
        )
    }

    /** Takes [surahs] out of the queue; the file in progress stops and its part is deleted. */
    suspend fun cancel(surahs: List<Int>) {
        change { now ->
            val left = now.queue - surahs.toSet()
            letGo = left.isEmpty() && now.queue.isNotEmpty()
            now.copy(queue = left, noSpace = false)
        }
        withContext(dispatchers.io) { surahs.forEach(store::deletePartial) }
    }

    suspend fun delete(surah: Int) {
        change { it.copy(present = it.present - surah, queue = it.queue - surah, damaged = it.damaged - surah) }
        withContext(dispatchers.io) { store.delete(surah) }
    }

    /** [surah]'s file on the device did not play: it is said in its row until the person deletes it. */
    suspend fun damaged(surah: Int) {
        change { now ->
            if (surah !in now.present) return@change now
            store.markDamaged(surah)
            now.copy(damaged = now.damaged + surah)
        }
    }

    /** Fetches the queue until it is empty, the connection drops or the device is full. */
    suspend fun run(): RecitationOutcome = runs.withLock {
        try {
            var outcome: RecitationOutcome? = null
            while (outcome == null) outcome = fetchNext()
            outcome
        } finally {
            withContext(NonCancellable) { change { it.copy(running = false) } }
        }
    }

    /** Fetches the queue's first surah; how the run ends, or null to go on with the next. */
    private suspend fun fetchNext(): RecitationOutcome? {
        val surah = change { it.copy(running = it.queue.isNotEmpty(), fraction = here(it.queue.firstOrNull())) }
            .queue.firstOrNull()
            ?: return if (letGo) RecitationOutcome.Stopped else RecitationOutcome.Done
        val fetched = fetch(surah)
        when (fetched) {
            Fetched.Whole -> kept(surah)
            Fetched.Cancelled -> withContext(dispatchers.io) { store.deletePartial(surah) }
            Fetched.Failed -> change { it.copy(queue = it.queue - surah, failed = it.failed + surah) }
            Fetched.NoSpace -> change { it.copy(noSpace = true) }
            Fetched.NoConnection -> Unit
        }
        return when (fetched) {
            Fetched.NoConnection -> RecitationOutcome.NoConnection
            Fetched.NoSpace -> RecitationOutcome.NoSpace
            Fetched.Whole, Fetched.Cancelled, Fetched.Failed -> null
        }
    }

    /** How much of [surah] is on the device before the rest of it comes: going on does not look like starting over. */
    private fun here(surah: Int?): Float =
        if (surah == null) 0f else (store.partialBytes(surah).toFloat() / bytes(surah)).coerceAtMost(1f)

    private fun bytes(surah: Int) = RecitationFiles.bytes(surah, reciter)

    /**
     * Compares the kept records with the source once a week, as Quran Foundation's terms ask (ADR 0007): new timings
     * replace the old; a file that moved is fetched again; one that was withdrawn is deleted. Without a connection it
     * waits for the next time. Returns whether something is to be fetched.
     */
    suspend fun refresh(): Boolean {
        val here = load().present.keys
        val checked = withContext(dispatchers.io) { store.checkedAt() }
        val now = clock.now()
        if (here.isEmpty() || checked != null && now.toEpochMilliseconds() - checked < WEEK.inWholeMilliseconds) {
            return false
        }
        val moved = mutableListOf<Int>()
        for (surah in here) {
            when (val answer = records.record(surah)) {
                is AppResult.Success -> if (!renew(surah, answer.value)) moved += surah
                is AppResult.Failure -> when (answer.error) {
                    AppError.Remote(GONE), AppError.Remote(NOT_FOUND) -> delete(surah)
                    else -> return false
                }
            }
            delay(REFRESH_PAUSE)
        }
        withContext(dispatchers.io) { store.saveCheckedAt(now.toEpochMilliseconds()) }
        moved.forEach { delete(it) }
        ask(moved)
        return moved.isNotEmpty()
    }

    /** Keeps [answer] for [surah] if its file is still the one here; false when the file is another now. */
    private suspend fun renew(surah: Int, answer: String): Boolean = withContext(dispatchers.io) {
        val same = FunctionRecitationSource.parse(answer).audioUrl == store.savedRecord(surah)?.audioUrl
        if (same) store.saveRecord(surah, answer)
        same
    }

    private enum class Fetched { Whole, Cancelled, Failed, NoConnection, NoSpace }

    /** The surah is whole: it is on the device now, unless it was cancelled at the last moment. */
    private suspend fun kept(surah: Int) {
        val bytes = withContext(dispatchers.io) { store.keep(surah) }
        val after = change {
            if (surah in it.queue) it.copy(queue = it.queue - surah, present = it.present + (surah to bytes)) else it
        }
        if (surah !in after.present) withContext(dispatchers.io) { store.delete(surah) }
        withContext(dispatchers.io) {
            if (store.checkedAt() == null) store.saveCheckedAt(clock.now().toEpochMilliseconds())
        }
    }

    /** One surah, with a few attempts at a server that answers badly, and then from [another] place that holds it. */
    private suspend fun fetch(surah: Int): Fetched {
        var result = fetchOnce(surah)
        var attempt = 1
        while (result == Fetched.Failed && attempt < ATTEMPTS) {
            delay(PAUSE * attempt++)
            result = fetchOnce(surah)
        }
        return if (result == Fetched.Failed || result == Fetched.NoConnection) another(surah) ?: result else result
    }

    /** The same file from the other place that holds it; null where there is none. */
    private suspend fun another(surah: Int): Fetched? = records.another(surah)?.let { fetchFile(surah, it) }

    /** The surah's record, then its file. */
    private suspend fun fetchOnce(surah: Int): Fetched = when (val answer = records.record(surah)) {
        is AppResult.Success -> fetchFile(surah, url = remember(surah, answer.value))
        is AppResult.Failure -> if (answer.error == AppError.Offline) Fetched.NoConnection else Fetched.Failed
    }

    /** Keeps [surah]'s record and returns its file's address. */
    private suspend fun remember(surah: Int, answer: String): String = withContext(dispatchers.io) {
        val url = FunctionRecitationSource.parse(answer).audioUrl
        // A part of another file is no start for this one.
        if (store.savedRecord(surah)?.audioUrl != url) store.deletePartial(surah)
        store.saveRecord(surah, answer)
        url
    }

    @Suppress("SwallowedException") // no connection is an outcome here, not a fault
    private suspend fun fetchFile(surah: Int, url: String): Fetched = withContext(dispatchers.io) {
        val have = store.partialBytes(surah)
        if (store.freeBytes() < bytes(surah) - have + MARGIN_BYTES) return@withContext Fetched.NoSpace
        try {
            client.prepareGet(url) {
                if (have > 0) header(HttpHeaders.Range, "bytes=$have-")
            }.execute { response ->
                when (response.status) {
                    HttpStatusCode.OK -> receive(surah, response, have = 0)
                    HttpStatusCode.PartialContent -> receive(surah, response, have)
                    else -> {
                        // The part does not fit the file (416), or the server is unwell: start over next time.
                        store.deletePartial(surah)
                        Fetched.Failed
                    }
                }
            }
        } catch (e: DeviceFullException) {
            Fetched.NoSpace
        } catch (e: IOException) {
            Fetched.NoConnection
        }
    }

    /** Writes the answer after the [have] bytes already here, until it is whole or no longer wanted. */
    private suspend fun receive(surah: Int, response: HttpResponse, have: Long): Fetched {
        // With no length there is no telling whether it is whole. Where the size is known to the byte, a file of
        // another is not the one its ayahs' times were made from.
        val total = response.contentLength()?.let { have + it }
            ?.takeIf { records.another(surah) == null || it == bytes(surah) }
            ?: return Fetched.Failed
        val channel = response.bodyAsChannel()
        val bytes = ByteArray(CHUNK)
        var written = have
        store.openPartial(surah, append = have > 0).use { file ->
            while (written < total) {
                if (surah !in state.value.queue) return Fetched.Cancelled
                val read = channel.readAvailable(bytes)
                if (read < 0) break
                deviceWrite { file.write(Buffer().apply { write(bytes, 0, read) }, read.toLong()) }
                written += read
                state.update { it.copy(fraction = written.toFloat() / total) }
            }
        }
        return if (written == total) Fetched.Whole else Fetched.NoConnection
    }

    private class DeviceFullException(cause: IOException) : Exception(cause)

    /** A failure to write is the device's, not the network's: both are IOExceptions. */
    private inline fun deviceWrite(write: () -> Unit) = try {
        write()
    } catch (e: IOException) {
        throw DeviceFullException(e)
    }

    /** Changes the state one at a time, and keeps the queue on the device. */
    private suspend fun change(block: (RecitationDownloads) -> RecitationDownloads): RecitationDownloads =
        withContext(dispatchers.io) {
            changing.withLock {
                if (!loaded) {
                    val present = store.present()
                    state.value = RecitationDownloads(
                        present = present,
                        queue = store.queue() - present.keys,
                        damaged = store.damaged(),
                        reciter = reciter,
                    )
                    loaded = true
                }
                val before = state.value
                val after = block(before)
                if (after.queue != before.queue) store.saveQueue(after.queue)
                // The fraction moves outside this lock, with every chunk.
                state.update { if (after.fraction == before.fraction) after.copy(fraction = it.fraction) else after }
                state.value
            }
        }

    private companion object {
        const val ATTEMPTS = 3
        const val CHUNK = 64 * 1024
        const val NOT_FOUND = 404
        const val GONE = 410

        /** Room kept free beyond the file itself. */
        const val MARGIN_BYTES = 50L * 1024 * 1024
        val PAUSE = 2.seconds
        val WEEK = 7.days

        /** The recitation function answers at most 60 questions a minute. */
        val REFRESH_PAUSE = 1.seconds
    }
}

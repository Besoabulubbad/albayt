package app.albayt.core.clip

import app.albayt.core.common.AppError
import app.albayt.core.common.AppFailure
import app.albayt.core.common.AppResult
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.common.runCatchingApp
import app.albayt.core.model.ClipRun
import app.albayt.core.model.ClipScore
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.withContext
import kotlinx.io.Buffer
import kotlinx.io.IOException
import kotlinx.io.files.FileSystem
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

/** Where the phone keeps what clips need: a folder it may empty by itself, and never in a backup. */
internal interface ClipStorage {
    val directory: String

    fun freeBytes(): Long
}

/** A part of the recitation on the phone: the file at [path]; the clip's own sound begins [startMs] into it. */
data class ClipPiece(val path: String, val startMs: Long, val lengthMs: Long)

/**
 * The recitation a clip is made from (docs/specs/screens/clip.md, "The sound"): علي جابر's at mp3quran.net, whose terms
 * let it be copied.
 */
interface ClipSounds {
    /** What is heard in [run], and when. */
    suspend fun score(run: ClipRun): ClipScore

    /** How much there is to fetch for [run]. */
    suspend fun bytes(run: ClipRun): Long

    /** The sound of [run], when it is on the phone. */
    suspend fun here(run: ClipRun): ClipPiece?

    /** Fetches the sound of [run]; [onPart] is told how much of it has come. */
    suspend fun fetch(run: ClipRun, onPart: (Float) -> Unit): AppResult<ClipPiece>
}

/**
 * The sound as its maker serves it. Only the clip's own part of the surah's file is asked for, and only when the
 * person says so. It stays on the phone for the next clip of the same ayahs until the phone, or a newer part, needs
 * the room.
 */
internal class ServedClipSounds(
    private val times: ClipTimes,
    private val client: HttpClient,
    private val storage: ClipStorage,
    private val dispatchers: DispatcherProvider,
    private val files: FileSystem = SystemFileSystem,
) : ClipSounds {
    private val folder = Path(storage.directory, "sound")

    override suspend fun score(run: ClipRun): ClipScore = withContext(dispatchers.default) {
        times.surah(run.surah).score(run)
    }

    override suspend fun bytes(run: ClipRun): Long = withContext(dispatchers.default) {
        part(run).let { it.last - it.first + 1 }
    }

    override suspend fun here(run: ClipRun): ClipPiece? = withContext(dispatchers.io) {
        val needs = needs(run)
        kept().firstOrNull { it.surah == run.surah && it.from <= needs.first && it.to >= needs.last }
            ?.let { piece(run, it) }
    }

    override suspend fun fetch(run: ClipRun, onPart: (Float) -> Unit): AppResult<ClipPiece> = withContext(
        dispatchers.io,
    ) {
        runCatchingApp {
            val part = part(run)
            if (storage.freeBytes() < part.last - part.first + MARGIN) throw AppFailure(AppError.NoRoom)
            val bytes = try {
                ask(run.surah, part, onPart)
            } catch (_: IOException) {
                throw AppFailure(AppError.Offline)
            }
            piece(run, keep(run.surah, part, bytes))
        }
    }

    private suspend fun ask(surah: Int, part: LongRange, onPart: (Float) -> Unit): ByteArray =
        client.prepareGet(address(surah)) {
            header(HttpHeaders.Range, "bytes=${part.first}-${part.last}")
        }.execute { response ->
            // Another length is another file, and the times are not its times.
            val whole = response.headers[HttpHeaders.ContentRange]?.substringAfterLast('/')?.toLongOrNull()
            if (response.status != HttpStatusCode.PartialContent || whole != times.surah(surah).bytes) {
                throw AppFailure(AppError.Remote(response.status.value))
            }
            receive(response, (part.last - part.first + 1).toInt(), onPart)
        }

    private suspend fun receive(response: HttpResponse, size: Int, onPart: (Float) -> Unit): ByteArray {
        val bytes = ByteArray(size)
        val channel = response.bodyAsChannel()
        var have = 0
        while (have < size) {
            val more = channel.readAvailable(bytes, have, size - have)
            if (more < 0) throw IOException("The sound was cut short")
            have += more
            onPart(have.toFloat() / size)
        }
        return bytes
    }

    /** Keeps the whole frames of [bytes], which are [part] of [surah]'s file. */
    private suspend fun keep(surah: Int, part: LongRange, bytes: ByteArray): Kept {
        val frame = Mp3Frames.first(bytes) ?: throw AppFailure(AppError.Validation("no frame of sound"))
        val kept = Kept(surah, part.first + frame, part.last)
        files.createDirectories(folder)
        makeRoom()
        val target = Path(folder, kept.name)
        val coming = Path(folder, kept.name + COMING)
        files.sink(coming).use { sink ->
            val buffer = Buffer().apply { write(bytes, frame, bytes.size) }
            sink.write(buffer, buffer.size)
        }
        files.delete(target, mustExist = false)
        files.atomicMove(coming, target)
        return kept
    }

    private fun makeRoom() {
        val all = files.list(folder)
        if (all.sumOf { files.metadataOrNull(it)?.size ?: 0 } > MOST) all.forEach { files.delete(it, false) }
    }

    private suspend fun piece(run: ClipRun, kept: Kept): ClipPiece {
        val sound = times.surah(run.surah)
        val ayahs = sound.of(run)
        return ClipPiece(
            path = Path(folder, kept.name).toString(),
            startMs = ayahs.first().startMs - sound.msAt(kept.from),
            lengthMs = ayahs.last().endMs - ayahs.first().startMs,
        )
    }

    /** What is asked for: the run, and a moment before it, since a frame of this sound leans on those before it. */
    private suspend fun part(run: ClipRun): LongRange = bytesOf(run, LEAD, TAIL)

    /** What a file must hold to be [run]'s. */
    private suspend fun needs(run: ClipRun): LongRange = bytesOf(run, LEAD / 2, TAIL / 2)

    private suspend fun bytesOf(run: ClipRun, lead: Long, tail: Long): LongRange {
        val sound = times.surah(run.surah)
        val ayahs = sound.of(run)
        val from = sound.byteAt(ayahs.first().startMs - lead)
        return from until sound.byteAt(ayahs.last().endMs + tail)
    }

    private fun kept(): List<Kept> =
        if (files.exists(folder)) files.list(folder).mapNotNull { Kept.of(it.name) } else emptyList()

    /** A file on the phone: the bytes [from] to [to] of [surah]'s file, which its name says. */
    private data class Kept(val surah: Int, val from: Long, val to: Long) {
        val name get() = "$surah-$from-$to$SOUND"

        companion object {
            fun of(name: String): Kept? {
                val parts = name.takeIf { it.endsWith(SOUND) }?.removeSuffix(SOUND)?.split('-').orEmpty()
                val numbers = parts.mapNotNull { it.toLongOrNull() }.takeIf { it.size == PARTS } ?: return null
                val (surah, from, to) = numbers
                return Kept(surah.toInt(), from, to)
            }
        }
    }

    internal companion object {
        /** The reciter's recitation at mp3quran.net. */
        fun address(surah: Int) = "https://server11.mp3quran.net/a_jbr/${surah.toString().padStart(DIGITS, '0')}.mp3"

        private const val DIGITS = 3
        private const val PARTS = 3
        private const val SOUND = ".mp3"
        private const val COMING = ".part"
        private const val LEAD = 600L
        private const val TAIL = 400L
        private const val MARGIN = 20_000_000L
        private const val MOST = 40_000_000L
    }
}

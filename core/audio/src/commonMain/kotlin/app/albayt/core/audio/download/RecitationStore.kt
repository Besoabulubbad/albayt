package app.albayt.core.audio.download

import app.albayt.core.audio.FunctionRecitationSource
import app.albayt.core.model.Reciter
import app.albayt.core.model.SurahRecitation
import kotlinx.io.RawSink
import kotlinx.io.buffered
import kotlinx.io.files.FileSystem
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString

/** The platform's private storage for the recitation: never backed up, and how much room is left. */
interface RecitationStorage {
    /** The recitation's folder; it may not exist yet. */
    val directory: String

    fun freeBytes(): Long
}

/**
 * The downloaded recitation of one [reciter], in a folder of their own (ADR 0007, 0034, 0076): per surah, its file, and
 * its record (the recitation function's answer: where the file came from and the ayahs' timings), so it plays and
 * follows the ayahs with no connection. A file in progress has another name and is never played.
 */
class RecitationStore internal constructor(
    private val storage: RecitationStorage,
    private val reciter: Reciter = Reciter.Default,
    private val files: FileSystem = SystemFileSystem,
) {
    private val directory = Path(storage.directory, reciter.code)

    /** The surahs on the device, with their files' sizes. */
    fun present(): Map<Int, Long> = SURAHS.mapNotNull { surah ->
        size(audio(surah))?.takeIf { files.exists(record(surah)) }?.let { surah to it }
    }.toMap()

    /** The surahs on the device whose file did not play. */
    fun damaged(): Set<Int> = SURAHS.filterTo(mutableSetOf()) { files.exists(mark(it)) && files.exists(audio(it)) }

    /** [surah]'s file did not play: it is marked, and not played again. It goes when the person deletes it. */
    fun markDamaged(surah: Int) = write(mark(surah), "")

    /** [surah]'s whole file is here, and only what says where its ayahs begin does not read. */
    fun lacksRecord(surah: Int): Boolean =
        !files.exists(mark(surah)) &&
            size(audio(surah)) == RecitationFiles.bytes(surah, reciter) &&
            savedRecord(surah) == null

    /** [surah]'s recitation played from the device, or null when it is not on it, or did not play. */
    fun recitation(surah: Int): SurahRecitation? {
        if (!files.exists(audio(surah)) || files.exists(mark(surah))) return null
        val record = savedRecord(surah) ?: return null
        return record.copy(audioUrl = "file://" + audio(surah).toString().replace(" ", "%20"))
    }

    /** The record kept for [surah], with the address its file came from; null when missing or unreadable. */
    fun savedRecord(surah: Int): SurahRecitation? =
        read(record(surah))?.let { runCatching { FunctionRecitationSource.parse(it) }.getOrNull() }

    fun saveRecord(surah: Int, answer: String) = write(record(surah), answer)

    /** How much of [surah]'s file is here from a download that was interrupted. */
    fun partialBytes(surah: Int): Long = size(partial(surah)) ?: 0

    /** Opens [surah]'s file in progress, to add to it or to start it again. */
    fun openPartial(surah: Int, append: Boolean): RawSink {
        files.createDirectories(directory)
        return files.sink(partial(surah), append)
    }

    /** The file in progress is whole: it becomes the surah's recitation. Returns its size. */
    fun keep(surah: Int): Long {
        files.delete(audio(surah), mustExist = false)
        files.atomicMove(partial(surah), audio(surah))
        files.delete(mark(surah), mustExist = false)
        return checkNotNull(size(audio(surah)))
    }

    fun deletePartial(surah: Int) {
        files.delete(partial(surah), mustExist = false)
        if (!files.exists(audio(surah))) files.delete(record(surah), mustExist = false)
    }

    fun delete(surah: Int) {
        listOf(audio(surah), partial(surah), record(surah), mark(surah)).forEach { files.delete(it, mustExist = false) }
    }

    fun freeBytes(): Long = storage.freeBytes()

    /** The surahs asked for and not here yet, in order; kept, so the system can carry on after closing the app. */
    fun queue(): List<Int> = read(Path(directory, QUEUE)).orEmpty().split(' ').mapNotNull { it.toIntOrNull() }
        .filter { it in SURAHS }

    fun saveQueue(queue: List<Int>) = write(Path(directory, QUEUE), queue.joinToString(" "))

    /** When the records were last compared with the source, in epoch milliseconds. */
    fun checkedAt(): Long? = read(Path(directory, CHECKED))?.toLongOrNull()

    fun saveCheckedAt(ms: Long) = write(Path(directory, CHECKED), ms.toString())

    private fun audio(surah: Int) = Path(directory, "$surah.mp3")
    private fun partial(surah: Int) = Path(directory, "$surah.mp3.partial")
    private fun record(surah: Int) = Path(directory, "$surah.json")
    private fun mark(surah: Int) = Path(directory, "$surah.damaged")

    private fun size(path: Path): Long? = files.metadataOrNull(path)?.takeIf { it.isRegularFile }?.size

    private fun read(path: Path): String? =
        if (files.exists(path)) files.source(path).buffered().use { it.readString() } else null

    /** Whole or not at all: a temporary file, then a rename. */
    private fun write(path: Path, text: String) {
        files.createDirectories(directory)
        val temporary = Path("$path.new")
        files.sink(temporary).buffered().use { it.writeString(text) }
        files.atomicMove(temporary, path)
    }

    private companion object {
        val SURAHS = 1..114
        const val QUEUE = "queue"
        const val CHECKED = "checked"
    }
}

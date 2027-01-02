package app.albayt.core.clip

import app.albayt.core.clip.resources.Res
import app.albayt.core.model.AyahKey
import app.albayt.core.model.ClipRun
import app.albayt.core.model.ClipScore
import app.albayt.core.model.SaidWord
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.jetbrains.compose.resources.ExperimentalResourceApi

/** One ayah as it is heard once: its bounds in the surah's sound, and its words as they are said. */
internal class HeardAyah(
    val ayah: Int,
    val startMs: Long,
    val endMs: Long,
    val joinedBefore: Boolean,
    val joinedAfter: Boolean,
    val places: IntArray,
    val times: LongArray,
)

/**
 * A surah's recitation: its file as its maker serves it, which is [bytes] long, begins with a tag of [tag] bytes and
 * has [kbps] in every second of it; and what is heard in it, in order.
 */
internal class SurahSound(val surah: Int, val bytes: Long, val tag: Int, val kbps: Int, val heard: List<HeardAyah>) {

    /** The ayahs heard from the beginning of [run] to its end, by the shortest way where an ayah is said twice. */
    fun of(run: ClipRun): List<HeardAyah> {
        val ends = heard.indices.filter { heard[it].ayah == run.to }
        val ways = ends.mapNotNull { end ->
            (end downTo 0).firstOrNull { heard[it].ayah == run.from }?.let { it..end }
        }
        val best = checkNotNull(ways.minByOrNull { it.last - it.first }) { "$run is not in the recitation" }
        return heard.slice(best)
    }

    fun score(run: ClipRun): ClipScore {
        val ayahs = of(run)
        val start = ayahs.first().startMs
        return ClipScore(
            run = run,
            lengthMs = ayahs.last().endMs - start,
            words = ayahs.flatMap { said ->
                said.places.indices.map { SaidWord(said.ayah, said.places[it], said.times[it] - start) }
            },
            joinedBefore = ayahs.first().joinedBefore,
            joinedAfter = ayahs.last().joinedAfter,
        )
    }

    /** Where in the file [ms] of the sound is. Every file is of one rate from its start to its end. */
    fun byteAt(ms: Long): Long = (tag + ms * kbps / BITS).coerceIn(tag.toLong(), bytes)

    /** The moment of the sound that [byte] of the file is at. */
    fun msAt(byte: Long): Long = (byte - tag) * BITS / kbps

    private companion object {
        const val BITS = 8
    }
}

/**
 * The times of علي جابر's recitation at mp3quran.net, ayah by ayah and word by word, from the table in the app
 * (`files/times.bin`; `tooling/clip-times` makes it and says what is in it).
 */
internal class ClipTimes(private val bytes: suspend () -> ByteArray = ::bundled) {
    private val reading = Mutex()
    private var known: List<SurahSound>? = null

    suspend fun surah(number: Int): SurahSound =
        reading.withLock { known ?: TimesReader(bytes()).surahs().also { known = it } }[number - 1]
}

@OptIn(ExperimentalResourceApi::class)
private suspend fun bundled(): ByteArray = Res.readBytes("files/times.bin")

private class TimesReader(private val bytes: ByteArray) {
    private var at = MARK.length

    fun surahs(): List<SurahSound> {
        check(bytes.decodeToString(0, MARK.length) == MARK) { "Not the table of times" }
        return List(AyahKey.SURAH_COUNT) { surah(it + 1) }.also { check(at == bytes.size) { "The table goes on" } }
    }

    private fun surah(number: Int): SurahSound {
        val length = number()
        val tag = number().toInt()
        val kbps = number().toInt()
        var start = 0L
        return SurahSound(
            number,
            length,
            tag,
            kbps,
            List(number().toInt()) {
                val ayah = number().toInt()
                start += number()
                ayah(ayah, start)
            },
        )
    }

    private fun ayah(ayah: Int, start: Long): HeardAyah {
        val end = start + number()
        val joined = number().toInt()
        val places = IntArray(number().toInt())
        val times = LongArray(places.size)
        var said = start
        for (word in places.indices) {
            places[word] = number().toInt()
            said += number()
            times[word] = said
        }
        return HeardAyah(ayah, start, end, joined and BEFORE != 0, joined and AFTER != 0, places, times)
    }

    private fun number(): Long {
        var value = 0L
        var shift = 0
        while (true) {
            val byte = bytes[at++].toInt()
            value = value or ((byte and SEVEN).toLong() shl shift)
            if (byte >= 0) return value
            shift += SEVEN_BITS
        }
    }

    private companion object {
        const val MARK = "ABT1"
        const val BEFORE = 1
        const val AFTER = 2
        const val SEVEN = 127
        const val SEVEN_BITS = 7
    }
}

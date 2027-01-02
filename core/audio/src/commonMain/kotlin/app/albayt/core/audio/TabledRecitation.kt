package app.albayt.core.audio

import app.albayt.core.audio.resources.Res
import app.albayt.core.common.AppResult
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahTiming
import app.albayt.core.model.Reciter
import app.albayt.core.model.SurahRecitation
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.jetbrains.compose.resources.ExperimentalResourceApi

/**
 * Where the files of a reciter at mp3quran.net are (ADR 0076): [online] is the folder of their own host, and [ours]
 * that of the same files in our own copy, byte for byte. Each holds a surah as «001.mp3» to «114.mp3».
 */
internal class ReciterPlaces(private val online: String, private val ours: String) {
    fun online(surah: Int) = online + name(surah)
    fun ours(surah: Int) = ours + name(surah)

    private fun name(surah: Int) = "${surah.toString().padStart(DIGITS, '0')}.mp3"

    companion object {
        private const val DIGITS = 3

        /** Where [reciter]'s files are, or null for the one whose files our `recitation` function names (ADR 0007). */
        fun of(reciter: Reciter): ReciterPlaces? = when (reciter) {
            Reciter.AliJaber -> null
            Reciter.MuhammadAyyub -> at("muhammad-ayyub/r1", "muhammad-ayyub-r1")
            Reciter.MahmoudHusary -> at("mahmoud-husary/r1", "mahmoud-husary-r1")
            Reciter.SaadGhamdi -> at("saad-ghamdi/r1", "saad-ghamdi-r1")
        }

        private fun at(online: String, ours: String) = ReciterPlaces(
            online = "https://cdn.mp3quran.net/audio/$online/",
            ours = "https://github.com/Besoabulubbad/albayt/releases/download/recitation-$ours/",
        )
    }
}

/**
 * A reciter whose ayahs' times are a table in the app (ADR 0076): nothing is asked of a server but the sound itself.
 *
 * A surah is played from its own host. When that does not answer, [elsewhere] turns to our copy of the same file, and
 * back from it the next time it is asked. What is downloaded comes from our copy first ([record]), and from the host
 * when our copy does not answer ([another]).
 */
internal class TabledRecitationSource(
    private val reciter: Reciter,
    private val places: ReciterPlaces,
    private val times: ReciterTimes = ReciterTimes(reciter),
) : RecitationSource, RecitationRecords {
    private var atOurs = false

    override suspend fun surah(surah: Int): AppResult<SurahRecitation> =
        AppResult.Success(at(surah, if (atOurs) places.ours(surah) else places.online(surah)))

    override suspend fun elsewhere(surah: Int): Boolean {
        atOurs = !atOurs
        return true
    }

    override suspend fun record(surah: Int): AppResult<String> =
        AppResult.Success(FunctionRecitationSource.write(at(surah, places.ours(surah))))

    override fun another(surah: Int): String = places.online(surah)

    private suspend fun at(surah: Int, url: String) = SurahRecitation(surah, url, times.surah(surah), reciter)
}

/**
 * When each ayah begins and ends in the files of a reciter, from the table in the app (`files/<code>.bin`, which
 * `tooling/reciter-times` makes from the sound and describes). It is read once, when the reciter is first heard.
 */
internal class ReciterTimes(private val bytes: suspend () -> ByteArray) {
    constructor(reciter: Reciter) : this({ bundled(reciter) })

    private val reading = Mutex()
    private var known: List<List<AyahTiming>>? = null

    suspend fun surah(number: Int): List<AyahTiming> =
        reading.withLock { known ?: TableReader(bytes()).surahs().also { known = it } }[number - 1]
}

@OptIn(ExperimentalResourceApi::class)
private suspend fun bundled(reciter: Reciter): ByteArray = Res.readBytes("files/${reciter.code}.bin")

private class TableReader(private val bytes: ByteArray) {
    private var at = MARK.length

    fun surahs(): List<List<AyahTiming>> {
        check(bytes.decodeToString(0, MARK.length) == MARK) { "Not a reciter's table" }
        return List(AyahKey.SURAH_COUNT) { surah(it + 1) }.also { check(at == bytes.size) { "The table goes on" } }
    }

    private fun surah(number: Int): List<AyahTiming> {
        var from = 0L
        return List(number().toInt()) {
            val key = AyahKey(number, number().toInt())
            from += number()
            AyahTiming(key, from, from + number())
        }
    }

    /** A number in sevens of bits, the lowest first. */
    private fun number(): Long {
        var value = 0L
        var shift = 0
        while (true) {
            val byte = bytes[at++].toInt()
            value = value or ((byte and SEVEN_BITS).toLong() shl shift)
            if (byte >= 0) return value
            shift += Byte.SIZE_BITS - 1
        }
    }

    private companion object {
        const val MARK = "ABR1"
        const val SEVEN_BITS = 0x7F
    }
}

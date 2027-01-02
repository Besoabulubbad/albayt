package app.albayt.app.shared.film

import android.os.SystemClock
import app.albayt.core.audio.AudioEngine
import app.albayt.core.audio.EnginePosition
import app.albayt.core.audio.RecitationSource
import app.albayt.core.common.AppResult
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahTiming
import app.albayt.core.model.Reciter
import app.albayt.core.model.SurahRecitation
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import java.io.File

/** An engine with no sound behind it: it is where it would be if there were one, by the picture's own time. */
internal class Sound : AudioEngine {
    @Volatile private var playing = false
    private var ms = 0L
    private var seen = SystemClock.elapsedRealtime()

    private fun run() {
        val now = SystemClock.elapsedRealtime()
        if (playing) ms += now - seen
        seen = now
    }

    override suspend fun load(url: String, title: String, reciter: Reciter) {
        ms = 0
    }

    override suspend fun play() {
        run()
        playing = true
    }

    override suspend fun pause() {
        run()
        playing = false
    }

    override suspend fun seekTo(ms: Long) {
        run()
        this.ms = ms
    }

    override suspend fun setSpeed(speed: Float) = Unit

    override suspend fun position(): EnginePosition {
        run()
        return EnginePosition(ms, playing, sounding = playing, ended = false)
    }

    override suspend fun stop() {
        run()
        playing = false
    }
}

/** The reciter's own times, the ones the app is served: how long each ayah takes him, and nothing fetched. */
internal class ItsTimes : RecitationSource {
    override suspend fun surah(surah: Int): AppResult<SurahRecitation> {
        val recited = checkNotNull(times[surah.toString()]).jsonObject
        val ayahs = checkNotNull(recited["ayahs"]).jsonArray.mapIndexed { i, ayah ->
            val (from, to) = ayah.jsonArray.map { it.jsonPrimitive.long }
            AyahTiming(AyahKey(surah, i + 1), from, to)
        }
        return AppResult.Success(SurahRecitation(surah, "https://audio.invalid/$surah.mp3", ayahs))
    }

    private companion object {
        val times: JsonObject by lazy {
            val file = generateSequence(File("").absoluteFile) { it.parentFile }
                .map { File(it, "firebase/functions/src/timings/ali-jaber.json") }
                .first { it.exists() }
            Json.parseToJsonElement(file.readText()).jsonObject
        }
    }
}

package app.albayt

import app.albayt.core.common.Cause
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.PassRefusal
import app.albayt.core.realtime.Realtime
import app.albayt.core.realtime.VoiceDoor
import app.albayt.core.realtime.VoicePass
import app.albayt.core.realtime.VoiceRoom
import kotlinx.coroutines.withContext
import org.koin.core.module.Module
import org.koin.dsl.module
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * The way into the voice in a developer's build that has the stand-in for the service and a voice server on this
 * Mac (docs/specs/realtime.md, "The stand-in in a developer's build"). The stand-in's rules say who may enter, as
 * they do for every request; the pass itself comes from a small program on the Mac, `tooling/voice-trial/hear.ts`,
 * which holds the trial's key and makes the live's room. So no key is ever in the app, in this build either.
 *
 * It is of the debug build's own source: a build that is handed out or measured does not compile this file.
 */
private class DeveloperDoor(
    private val standIn: VoiceDoor,
    private val mac: String,
    private val dispatchers: DispatcherProvider,
) : VoiceDoor by standIn {

    override suspend fun ask(room: VoiceRoom): Answer<VoicePass, PassRefusal> {
        val ruled = standIn.ask(room)
        if (ruled !is Answer.Done || room !is VoiceRoom.OfLive) return ruled
        val word = withContext(dispatchers.io) { fetch(room.live.value) } ?: return Answer.Failed(Cause.Service)
        return Answer.Done(VoicePass(room, word, ruled.value.until))
    }

    /** The Mac's pass into [live]'s room, or null when the program on it did not answer with one. */
    private fun fetch(live: String): String? = try {
        val asked = URL("$mac/pass?room=${URLEncoder.encode(live, Charsets.UTF_8.name())}")
        val answer = asked.openConnection() as HttpURLConnection
        answer.connectTimeout = WAIT_MS
        answer.readTimeout = WAIT_MS
        try {
            answer.inputStream.bufferedReader().use { it.readText() }.trim().takeIf { it.isNotEmpty() }
        } finally {
            answer.disconnect()
        }
    } catch (expected: IOException) {
        null
    }

    private companion object {
        const val WAIT_MS = 5_000
    }
}

/** Koin module: the pass from the program at [mac] in place of the stand-in's own word, which opens nothing. */
internal fun developerDoorModule(mac: String): Module = module {
    single<VoiceDoor> { DeveloperDoor(get<Realtime>().voice, mac, get()) }
}

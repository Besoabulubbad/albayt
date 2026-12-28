package app.albayt.core.voice

import android.os.Bundle
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.milliseconds

/**
 * What still comes to a phone in a room in which nobody speaks, as in a break of a live. By it the voice knows that the
 * server is there ([Ways]); a pause of it that is longer than the voice waits would be taken for a cut. Each of the
 * library's counts is read five times a second on the way the phone hears by, and its longest pause is reported.
 *
 * It is run by hand, by `tooling/voice-trial/module.ts silence`, on each new version of the library and of the server.
 */
@RunWith(AndroidJUnit4::class)
class SilenceOnADeviceTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val asked: Bundle = InstrumentationRegistry.getArguments()
    private val address = requireNotNull(VoiceAddress.of(asked.getString("url") ?: error("run it through module.ts")))

    private fun report(what: String, value: Any?) =
        instrumentation.sendStatus(0, Bundle().apply { putString("trial", "$what=$value") })

    @Test
    fun aRoomInWhichNobodySpeaksStillAnswers(): Unit = runBlocking {
        val engine = LiveKitEngine(instrumentation.targetContext)
        assertTrue(engine.join(address, requireNotNull(asked.getString("pass"))) is JoinResult.In)
        // Somebody was heard, and has closed their microphone: the way to hear by is there, and nothing goes over it.
        delay(SILENT_AFTER)
        val began = SystemClock.elapsedRealtime()
        val pauses = COUNTED.associateWith { Pause(began) }
        val lasts = requireNotNull(asked.getString("seconds")).toInt() * ONE_SECOND
        while (SystemClock.elapsedRealtime() - began < lasts) {
            val counts = counts(engine)
            pauses.forEach { (what, pause) -> pause.look(what.sumOf { counts[it] ?: 0L }) }
            delay(LOOKS_EVERY)
        }
        engine.close()
        pauses.forEach { (what, pause) ->
            val name = what.joinToString("_and_") { it.removeSuffix("Received") }
            report(name, "${pause.changes} times, ${pause.longest} ms")
        }
    }

    private suspend fun counts(engine: LiveKitEngine): Map<String, Long> = suspendCancellableCoroutine { waiting ->
        engine.room.getSubscriberRTCStats { report ->
            val pairs = report.statsMap.values.filter { it.type == "candidate-pair" }
            val each = listOf(BYTES, ANSWERS, QUESTIONS)
            waiting.resume(each.associateWith { of -> pairs.sumOf { (it.members[of] as? Number)?.toLong() ?: 0L } })
        }
    }

    /** How often a count rose, and the longest it did not. */
    private class Pause(private var since: Long) {
        private var last = 0L
        var changes = 0
            private set
        var longest = 0L
            private set

        fun look(count: Long) {
            val now = SystemClock.elapsedRealtime()
            longest = maxOf(longest, now - since)
            if (count <= last) return
            last = count
            since = now
            changes++
        }
    }

    private companion object {
        const val BYTES = "bytesReceived"
        const val ANSWERS = "responsesReceived"
        const val QUESTIONS = "requestsReceived"
        const val ONE_SECOND = 1000L
        val COUNTED = listOf(
            listOf(BYTES),
            listOf(ANSWERS),
            listOf(QUESTIONS),
            listOf(BYTES, ANSWERS),
            listOf(BYTES, ANSWERS, QUESTIONS),
        )
        val SILENT_AFTER = 8000.milliseconds
        val LOOKS_EVERY = 200.milliseconds
    }
}

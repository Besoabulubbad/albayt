package app.albayt.core.voice

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import app.albayt.core.realtime.LEVELS_EVERY
import app.albayt.core.realtime.loudnessOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlin.math.sqrt

/**
 * The phone's microphone listened to on the phone alone, before a live (docs/specs/realtime.md, "The microphone
 * before a room"). It takes the sound as the voice library does on air (the phone's source for a voice, one channel
 * at 48,000 a second), keeps the loudness of each [LEVELS_EVERY] and nothing of the sound, and sends nothing.
 */
internal object PhoneMicrophone {

    /**
     * How loud the microphone is, for as long as this is collected; it is let go before the collecting ends. It ends
     * by itself when the phone does not give the microphone or takes it away. The person's leave is asked before.
     */
    fun levels(): Flow<Float> = flow {
        val microphone = opened() ?: return@flow
        val sound = ShortArray(RATE * LEVELS_EVERY.inWholeMilliseconds.toInt() / SECOND)
        try {
            while (true) {
                currentCoroutineContext().ensureActive()
                // Waits until this much of the sound has come. None is the microphone taken away.
                val count = microphone.read(sound, 0, sound.size)
                if (count <= 0) break
                emit(loudness(sound, count))
            }
        } finally {
            microphone.letGo()
            sound.fill(0)
        }
    }.flowOn(Dispatchers.IO)

    /** Null when the phone does not give it: it is another app's now, or it has none. */
    @SuppressLint("MissingPermission") // the voice's rules ask for the person's leave first (RoomVoice)
    private fun opened(): AudioRecord? = try {
        // A phone that has no such microphone answers with a size that the recorder refuses below.
        val least = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val microphone = AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            least * ROOM_TO_SPARE,
        )
        if (microphone.begins()) microphone else notOpened("not started").also { microphone.release() }
    } catch (refused: IllegalArgumentException) {
        notOpened(refused.javaClass.simpleName)
    } catch (refused: SecurityException) {
        notOpened(refused.javaClass.simpleName)
    }

    private fun AudioRecord.begins(): Boolean {
        if (state != AudioRecord.STATE_INITIALIZED) return false
        startRecording()
        return recordingState == AudioRecord.RECORDSTATE_RECORDING
    }

    private fun notOpened(why: String): AudioRecord? {
        Log.i(TAG, "voice: the check's microphone did not open ($why)")
        return null
    }

    private fun AudioRecord.letGo() {
        if (recordingState == AudioRecord.RECORDSTATE_RECORDING) stop()
        release()
    }

    private fun loudness(sound: ShortArray, count: Int): Float {
        var squares = 0.0
        repeat(count) {
            val sample = sound[it] / FULL
            squares += sample * sample
        }
        return loudnessOf(sqrt(squares / count))
    }

    private const val TAG = "albayt"
    private const val RATE = 48_000
    private const val SECOND = 1_000
    private const val FULL = 32_768.0

    /** Twice the least the phone asks for, so that a reading that comes late loses nothing. */
    private const val ROOM_TO_SPARE = 2
}

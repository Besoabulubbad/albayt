package app.albayt.core.voice

import android.media.AudioRecord
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAudioRecord
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The phone's microphone in the check before a live (docs/specs/realtime.md, "The microphone before a room"), over a
 * microphone whose sound the test gives: how loud it is, and that it is let go whenever nobody looks any more.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PhoneMicrophoneTest {

    private var peak = 0.0

    /** What the next readings come to in place of a sound: an error, or a microphone taken away. */
    private var answers: Int? = null
    private val opened = mutableSetOf<AudioRecord>()

    private fun listening() = ShadowAudioRecord.setSourceProvider { record ->
        opened += record
        object : ShadowAudioRecord.AudioRecordSource {
            private var at = 0
            override fun readInShortArray(audioData: ShortArray, offset: Int, size: Int, isBlocking: Boolean): Int {
                answers?.let { return it }
                repeat(size) {
                    val tone = sin(2 * PI * TONE * at++ / RATE)
                    audioData[offset + it] = (peak * Short.MAX_VALUE * tone).toInt().toShort()
                }
                return size
            }
        }
    }

    @After
    fun noSource() = ShadowAudioRecord.clearSource()

    @Test
    fun it_is_as_loud_as_its_level_in_decibels_and_silence_is_nothing() = runBlocking {
        listening()
        assertEquals(0f, PhoneMicrophone.levels().first())
        // A tenth of the loudest is 20 decibels down: three quarters of the way from 50 down to 10 down.
        peak = sqrt(2.0) * 0.1
        PhoneMicrophone.levels().take(5).toList().forEach { assertEquals(0.75f, it, 0.02f) }
    }

    @Test
    fun it_listens_as_the_live_does_and_is_let_go_when_nobody_looks() = runBlocking {
        listening()
        peak = 0.5
        assertTrue(PhoneMicrophone.levels().first() > 0.8f)
        val microphone = opened.single()
        assertEquals(RATE, microphone.sampleRate)
        assertEquals(1, microphone.channelCount)
        assertEquals(AudioRecord.STATE_UNINITIALIZED, microphone.state, "let go before the looking ended")
    }

    @Test
    fun a_microphone_that_is_taken_away_ends_it_and_is_let_go() = runBlocking {
        listening()
        answers = AudioRecord.ERROR_DEAD_OBJECT
        assertEquals(emptyList(), PhoneMicrophone.levels().toList())
        assertEquals(AudioRecord.STATE_UNINITIALIZED, opened.single().state)
    }

    private companion object {
        const val RATE = 48_000
        const val TONE = 440
    }
}

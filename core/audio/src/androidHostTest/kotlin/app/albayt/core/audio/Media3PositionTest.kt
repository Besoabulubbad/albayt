package app.albayt.core.audio

import android.os.Looper
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import app.albayt.core.model.SoundFailure
import com.google.common.collect.ImmutableList
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * What the Android engine says of a Media3 player in each state Media3 documents (`Player`, 1.11). The player here is
 * Media3's own base player given a state, so "is it playing" is answered by Media3's rule and not by this test: ready,
 * wished, and not suppressed. The wish to play is not sound: Media3 keeps it through a call's silence and after an
 * error, and the app once counted that as listening.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Media3PositionTest {

    /** A player in the state Media3 would be in: [wish] is `playWhenReady`. */
    private fun player(
        wish: Boolean,
        state: Int,
        suppressed: Boolean = false,
        error: PlaybackException? = null,
    ): Player = object : SimpleBasePlayer(Looper.getMainLooper()) {
        override fun getState(): State = State.Builder()
            .setPlaylist(ImmutableList.of(MediaItemData.Builder("surah").build()))
            .setContentPositionMs(PLACE_MS)
            .setPlayWhenReady(wish, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            .setPlaybackState(state)
            .setPlaybackSuppressionReason(
                if (suppressed) {
                    Player.PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS
                } else {
                    Player.PLAYBACK_SUPPRESSION_REASON_NONE
                },
            )
            .setPlayerError(error)
            .build()
    }

    private fun said(
        playing: Boolean,
        sounding: Boolean,
        waiting: Boolean = false,
        failed: Boolean = false,
        why: SoundFailure? = null,
    ) = EnginePosition(ms = 0, playing, sounding, ended = false, waiting = waiting, failed = failed, why = why)

    /** What the engine says of this player, without its place, which a player that sounds moves by itself. */
    private fun Player.said() = enginePosition().copy(ms = 0)

    @Test
    fun sound_that_is_heard_is_the_wish_to_play_and_sound() {
        assertEquals(
            said(playing = true, sounding = true),
            player(wish = true, Player.STATE_READY).said(),
        )
    }

    @Test
    fun fetching_to_play_is_the_wish_and_a_wait_and_no_sound() {
        assertEquals(
            said(playing = true, sounding = false, waiting = true),
            player(wish = true, Player.STATE_BUFFERING).said(),
        )
    }

    @Test
    fun paused_is_neither_the_wish_nor_sound_whether_ready_or_fetching() {
        listOf(Player.STATE_READY, Player.STATE_BUFFERING, Player.STATE_IDLE).forEach { state ->
            assertEquals(said(playing = false, sounding = false), player(wish = false, state).said())
        }
        assertEquals(PLACE_MS, player(wish = false, Player.STATE_READY).enginePosition().ms, "and its place is said")
    }

    @Test
    fun silenced_by_a_call_keeps_the_wish_and_is_not_sound() {
        assertEquals(
            said(playing = true, sounding = false),
            player(wish = true, Player.STATE_READY, suppressed = true).said(),
            "ready and wished, and nothing is heard: not waiting for data either",
        )
    }

    @Test
    fun a_file_given_up_on_keeps_the_wish_and_is_failed_and_not_sound() {
        val lost = PlaybackException("lost", null, PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED)
        assertEquals(
            said(playing = true, sounding = false, failed = true, why = SoundFailure.ConnectionLost),
            player(wish = true, Player.STATE_IDLE, error = lost).said(),
            "Media3 goes idle on an error and keeps the wish to play",
        )
    }

    /** Media3's own codes (`PlaybackException`, 1.11), each in the app's words, and nothing said of the rest. */
    @Test
    fun why_media3_gave_up_is_read_from_its_own_code() {
        fun why(code: Int) = whyOf(PlaybackException("planted", null, code))
        listOf(
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
        ).forEach { assertEquals(SoundFailure.ConnectionLost, why(it), "code $it") }
        assertEquals(SoundFailure.Service(), why(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS))
        listOf(
            PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
            PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
            PlaybackException.ERROR_CODE_DECODING_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
        ).forEach { assertEquals(SoundFailure.File, why(it), "code $it") }
        listOf(
            PlaybackException.ERROR_CODE_UNSPECIFIED,
            PlaybackException.ERROR_CODE_REMOTE_ERROR,
            PlaybackException.ERROR_CODE_TIMEOUT,
            PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
            PlaybackException.ERROR_CODE_IO_NO_PERMISSION,
            PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
            // The phone's decoder did not start: that says nothing of the file.
            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
        ).forEach { assertNull(why(it), "code $it") }
    }

    @Test
    fun the_end_of_the_file_is_said_and_is_not_sound() {
        val ended = player(wish = true, Player.STATE_ENDED).enginePosition()
        assertEquals(true, ended.ended)
        assertEquals(false, ended.sounding)
    }

    private companion object {
        const val PLACE_MS = 12_345L
    }
}

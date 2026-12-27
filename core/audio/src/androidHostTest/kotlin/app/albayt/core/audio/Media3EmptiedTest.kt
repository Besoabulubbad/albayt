package app.albayt.core.audio

import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.Util
import androidx.media3.exoplayer.ExoPlayer
import org.junit.After
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals

/**
 * One sound, from outside the app too (ADR 0038): a player that was stopped because another sound began holds no
 * file, so a play pressed on a headset or the lock screen brings nothing back over that sound. What a session does
 * with such a press is Media3's own ([Util.handlePlayButtonAction]): it prepares an idle player and plays it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Media3EmptiedTest {
    private val player: Player = ExoPlayer.Builder(RuntimeEnvironment.getApplication()).build()

    @After
    fun close() = player.release()

    private fun hold() {
        player.setMediaItem(MediaItem.fromUri("https://audio.invalid/2.mp3"))
        player.prepare()
        player.play()
    }

    @Test
    fun stopped_alone_a_press_from_outside_plays_the_old_file_again() {
        hold()
        player.stop()
        Util.handlePlayButtonAction(player)
        assertEquals(1, player.mediaItemCount)
        assertNotEquals(Player.STATE_IDLE, player.playbackState, "this is what the engine must not leave behind")
    }

    @Test
    fun emptied_a_press_from_outside_has_nothing_to_play() {
        hold()
        player.empty()
        assertEquals(0, player.mediaItemCount)
        assertEquals(Player.STATE_IDLE, player.playbackState)
        Util.handlePlayButtonAction(player)
        assertEquals(0, player.mediaItemCount)
        assertNotEquals(Player.STATE_BUFFERING, player.playbackState)
        assertFalse(player.isPlaying)
    }
}

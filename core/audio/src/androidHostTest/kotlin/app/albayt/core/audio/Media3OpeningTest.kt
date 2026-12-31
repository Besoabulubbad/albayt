package app.albayt.core.audio

import android.os.Looper
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import app.albayt.core.testing.runAppTest
import com.google.common.collect.ImmutableList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * How long the Android engine waits for a file to open before the player sends it to its place ([awaitOpen]). The
 * player here is Media3's own base player given a state, as in [Media3PositionTest].
 *
 * Found on an emulator with its connection slowed (31 December 2026): the file was still being fetched after twenty
 * seconds, the wait ended, the seek that followed was lost, and the page went to the surah's first ayah.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Media3OpeningTest {

    /** A player whose state the test sets, as Media3 would while a file opens. */
    private class Opening : SimpleBasePlayer(Looper.getMainLooper()) {
        private var state = Player.STATE_BUFFERING
        private var seekable = false
        private var error: PlaybackException? = null

        fun now(state: Int, seekable: Boolean = false, error: PlaybackException? = null) {
            this.state = state
            this.seekable = seekable
            this.error = error
            invalidateState()
        }

        override fun getState(): State = State.Builder()
            .setPlaylist(ImmutableList.of(MediaItemData.Builder("surah").setIsSeekable(seekable).build()))
            .setPlaybackState(state)
            .setPlayerError(error)
            .build()
    }

    /** Starts the wait, and answers whether it is over. */
    private fun TestScope.waiting(player: Player): () -> Boolean {
        var over = false
        backgroundScope.launch {
            player.awaitOpen()
            over = true
        }
        runCurrent()
        return { over }
    }

    private fun TestScope.pass(ms: Long) {
        advanceTimeBy(ms)
        runCurrent()
    }

    @Test
    fun a_file_that_is_being_fetched_is_waited_for_however_long_it_takes() = runAppTest {
        val player = Opening()
        val over = waiting(player)
        pass(TWO_MINUTES)
        assertFalse(over(), "Media3 still says it is fetching the file")
        player.now(Player.STATE_READY, seekable = true)
        pass(A_LOOK)
        assertTrue(over(), "open: ready, and one that can be moved in")
    }

    @Test
    fun a_file_the_player_gave_up_on_is_not_waited_for() = runAppTest {
        val player = Opening()
        val over = waiting(player)
        pass(TWO_MINUTES)
        val lost = PlaybackException("lost", null, PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED)
        player.now(Player.STATE_IDLE, error = lost)
        pass(A_LOOK)
        assertTrue(over())
    }

    @Test
    fun a_file_that_nothing_is_fetching_is_waited_for_twenty_seconds_and_no_longer() = runAppTest {
        // Ready, and not one that can be moved in: nothing more is on its way.
        val ready = Opening().apply { now(Player.STATE_READY) }
        val readyOver = waiting(ready)
        pass(NEARLY_TWENTY_S)
        assertFalse(readyOver())
        pass(A_SECOND)
        assertTrue(readyOver())

        // Idle with no error, as a player that was emptied meanwhile.
        val idle = Opening().apply { now(Player.STATE_IDLE) }
        val idleOver = waiting(idle)
        pass(NEARLY_TWENTY_S)
        assertFalse(idleOver())
        pass(A_SECOND)
        assertTrue(idleOver())
    }

    @Test
    fun the_time_a_file_was_fetched_does_not_count_against_the_twenty_seconds() = runAppTest {
        val player = Opening()
        val over = waiting(player)
        pass(TWO_MINUTES)
        // Ready, and not yet said to be one that can be moved in: that may still come.
        player.now(Player.STATE_READY)
        pass(NEARLY_TWENTY_S)
        assertFalse(over())
        player.now(Player.STATE_READY, seekable = true)
        pass(A_LOOK)
        assertTrue(over())
    }

    private companion object {
        const val TWO_MINUTES = 120_000L
        const val NEARLY_TWENTY_S = 19_500L
        const val A_SECOND = 1_000L
        const val A_LOOK = 100L
    }
}

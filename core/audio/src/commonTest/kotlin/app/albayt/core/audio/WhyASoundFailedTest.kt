package app.albayt.core.audio

import app.albayt.core.common.AppError
import app.albayt.core.model.AyahKey
import app.albayt.core.model.PlayScope
import app.albayt.core.model.SoundFailure
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Why a recitation failed, as the player says it (docs/specs/errors.md, version 3; docs/specs/screens/listening.md,
 * "A sound that fails"): one planted failure a row. The cause is the source's own answer or the engine's own word,
 * and what neither can tell apart is said as not known, never guessed.
 */
class WhyASoundFailedTest {

    @Test
    fun a_surah_that_cannot_be_had_fails_as_its_source_answered() = runAppTest {
        val answers = listOf(
            AppError.Offline to SoundFailure.NoConnection,
            AppError.Remote(TOO_MANY) to SoundFailure.Service(TOO_MANY),
            AppError.Remote(UNWELL) to SoundFailure.Service(UNWELL),
            AppError.NotFound("recitation") to SoundFailure.Gone,
            AppError.Validation("not a recitation") to SoundFailure.Unknown,
            AppError.PermissionDenied to SoundFailure.Unknown,
            AppError.Unexpected() to SoundFailure.Unknown,
        )
        answers.forEach { (error, why) ->
            val usage = Usage()
            val player = player(Source(failing = true).apply { this.error = error }, Engine(), usage = usage)
            player.playAyah(AyahKey(1, 1))
            runCurrent()
            assertEquals(why, player.state.value.failure, "$error")
            assertTrue(player.state.value.failed)
            assertEquals(listOf("started ayah", "stopped Error 0m"), usage.told, "$error: over, once")
        }
    }

    @Test
    fun a_connection_that_fails_before_any_sound_was_not_there_and_one_that_fails_after_was_lost() = runAppTest {
        // The file never opens: no connection.
        val closed = Engine().apply {
            opens = false
            why = SoundFailure.ConnectionLost
        }
        val never = player(Source(), closed)
        never.playFrom(AyahKey(2, 1))
        runCurrent()
        at(closed, 0)
        assertEquals(SoundFailure.NoConnection, never.state.value.failure)

        // It sounded, and then the engine gave up for want of a connection: lost.
        val engine = Engine()
        val player = player(Source(), engine, Choices { AyahKey(3, 3) })
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        at(engine, ELEVEN_S)
        assertNull(player.state.value.failure)
        engine.why = SoundFailure.ConnectionLost
        engine.broken = true
        at(engine, ELEVEN_S)
        assertEquals(SoundFailure.ConnectionLost, player.state.value.failure)
        assertEquals(AyahKey(2, 2), player.state.value.current, "where it was")
    }

    @Test
    fun a_file_that_cannot_be_played_is_said_of_one_kept_on_the_phone_and_not_known_of_one_fetched() = runAppTest {
        assertEquals(SoundFailure.File, brokenWith(SoundFailure.File, onPhone = true))
        assertEquals(SoundFailure.Unknown, brokenWith(SoundFailure.File, onPhone = false))
    }

    @Test
    fun a_host_that_answers_with_an_error_is_the_service_and_an_engine_that_says_nothing_is_not_known() = runAppTest {
        assertEquals(SoundFailure.Service(), brokenWith(SoundFailure.Service(), onPhone = false))
        assertEquals(SoundFailure.Unknown, brokenWith(null, onPhone = false))
        assertEquals(SoundFailure.Unknown, brokenWith(null, onPhone = true))
    }

    @Test
    fun what_the_net_takes_is_not_known() = runAppTest {
        val engine = Engine()
        val player = player(Source(), engine)
        player.playAyah(AyahKey(1, 1))
        runCurrent()
        player.unexpected()
        runCurrent()
        assertEquals(SoundFailure.Unknown, player.state.value.failure)
    }

    @Test
    fun play_after_a_failure_takes_the_cause_away_and_goes_on_from_the_ayah_where_the_sound_stopped() = runAppTest {
        val engine = Engine()
        val player = player(Source(), engine)
        player.playRange(AyahKey(2, 1), AyahKey(2, 3))
        runCurrent()
        at(engine, ELEVEN_S)
        assertEquals(AyahKey(2, 2), player.state.value.current)
        engine.why = SoundFailure.ConnectionLost
        engine.broken = true
        at(engine, ELEVEN_S)
        assertEquals(SoundFailure.ConnectionLost, player.state.value.failure)
        assertEquals(PlayScope.Range(AyahKey(2, 1), AyahKey(2, 3)), player.state.value.scope, "it stays as it was")

        player.resume()
        runCurrent()
        assertNull(player.state.value.failure)
        assertFalse(player.state.value.failed)
        assertTrue(player.state.value.playing)
        assertEquals(2, engine.loads, "the file is fetched anew")
        assertEquals(
            PlayScope.Range(AyahKey(2, 2), AyahKey(2, 3)),
            player.state.value.scope,
            "the rest of the selection, not the selection from its start",
        )
        assertEquals(TEN_S, engine.ms, "from the ayah it failed in")
    }

    /**
     * Found on an emulator with its network cut (31 December 2026): «استمع» on the eleventh ayah of البقرة said «لا
     * اتصال الآن.» and the page went to the surah's first ayah, and a play pressed again after a connection was lost
     * did the same. The engine had given up on the file while it opened and was still asked to play; Media3 then
     * opens the file again from its start, and that place was taken for the recitation's.
     */
    @Test
    fun a_file_that_cannot_be_opened_fails_at_the_ayah_asked_for_and_the_engine_is_not_asked_to_play() = runAppTest {
        val closed = Engine().apply {
            opens = false
            why = SoundFailure.ConnectionLost
        }
        val player = player(Source(), closed)
        player.playFrom(AyahKey(2, 3))
        repeat(LOOKS) {
            advanceTimeBy(TICK + 1)
            runCurrent()
            assertEquals(AyahKey(2, 3), player.state.value.current, "the place never moves")
        }
        assertEquals(SoundFailure.NoConnection, player.state.value.failure)
        assertFalse(player.state.value.playing)
        assertFalse(player.state.value.loading)
        assertEquals(0, closed.plays, "an engine that gave up opens its file again when it is asked to play")
        assertTrue(closed.seeks.isEmpty(), "nor is it sent to a place")
    }

    @Test
    fun play_pressed_again_while_there_is_still_no_connection_fails_again_at_the_same_ayah() = runAppTest {
        val engine = Engine()
        val player = player(Source(), engine, Choices { AyahKey(2, 3) })
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        at(engine, ELEVEN_S)
        engine.why = SoundFailure.ConnectionLost
        engine.broken = true
        at(engine, ELEVEN_S)
        assertEquals(SoundFailure.ConnectionLost, player.state.value.failure)
        assertEquals(AyahKey(2, 2), player.state.value.current)

        // Play, with the connection still away: the file cannot be opened.
        engine.opens = false
        player.resume()
        repeat(LOOKS) {
            advanceTimeBy(TICK + 1)
            runCurrent()
            assertEquals(AyahKey(2, 2), player.state.value.current, "the place never moves")
        }
        assertEquals(SoundFailure.NoConnection, player.state.value.failure, "nothing of this play was heard")

        // The connection is back: play goes on from the ayah the sound stopped in, not from the surah's start.
        engine.opens = true
        player.resume()
        runCurrent()
        assertNull(player.state.value.failure)
        assertEquals(PlayScope.FromHere(AyahKey(2, 2)), player.state.value.scope)
        assertEquals(TEN_S, engine.ms)
        assertEquals(1, engine.plays - PLAYS_BEFORE, "asked to play once more, when its file was open")
    }

    /** What the player says after the engine gave up in a surah's middle, saying [why]. */
    private fun TestScope.brokenWith(why: SoundFailure?, onPhone: Boolean): SoundFailure? {
        val engine = Engine()
        val player = player(Source().apply { this.onPhone = onPhone }, engine, Choices { AyahKey(3, 3) })
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        at(engine, ELEVEN_S)
        engine.why = why
        engine.broken = true
        at(engine, ELEVEN_S)
        return player.state.value.failure
    }

    private companion object {
        const val ELEVEN_S = 11_000L

        /** Enough looks for an engine that was wrongly asked to play to have opened its file again and given up. */
        const val LOOKS = 40

        /** The one play of the recitation before it failed. */
        const val PLAYS_BEFORE = 1
        const val TOO_MANY = 429
        const val UNWELL = 503
    }
}

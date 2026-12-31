package app.albayt.core.audio

import app.albayt.core.common.AppError
import app.albayt.core.model.AyahKey
import app.albayt.core.model.PlayScope
import app.albayt.core.model.SoundFailure
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.test.TestScope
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
        const val TOO_MANY = 429
        const val UNWELL = 503
    }
}

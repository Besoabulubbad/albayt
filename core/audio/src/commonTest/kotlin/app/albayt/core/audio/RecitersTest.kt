package app.albayt.core.audio

import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahTiming
import app.albayt.core.model.PlayScope
import app.albayt.core.model.Reciter
import app.albayt.core.model.SoundFailure
import app.albayt.core.model.SurahRecitation
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** More than one reciter (ADR 0076): whose surah is asked for, from where, and what a change does to what is heard. */
class RecitersTest {
    private val source = Source()
    private val engine = Engine()
    private val usage = Usage()

    private fun TestScope.reciting(at: Long): RecitationPlayer = player(source, engine, usage = usage).also {
        it.playFrom(AyahKey(2, 1))
        runCurrent()
        at(engine, at)
    }

    private fun TestScope.change(player: RecitationPlayer) {
        source.reciter = Reciter.MuhammadAyyub
        player.reciterChanged()
        runCurrent()
    }

    @Test
    fun what_plays_goes_on_with_the_other_reciter_from_the_start_of_its_ayah() = runAppTest {
        val player = reciting(at = 14_000)
        change(player)
        assertEquals(Reciter.MuhammadAyyub, engine.reciter)
        assertEquals(TEN_S, engine.ms, "the second ayah, from its start")
        assertTrue(player.state.value.playing && engine.playing)
        assertEquals(AyahKey(2, 2), player.state.value.current)
        assertEquals(listOf("started ayah"), usage.told, "still the one recitation")
    }

    @Test
    fun what_is_paused_stays_silent_and_is_the_other_s_when_it_is_played_on() = runAppTest {
        val player = reciting(at = 14_000)
        player.pause()
        runCurrent()
        change(player)
        assertFalse(engine.playing || player.state.value.playing)
        assertEquals(1, engine.loads, "nothing is fetched until it is asked for")
        assertEquals(AyahKey(2, 2), player.state.value.current, "its place stays")

        player.resume()
        runCurrent()
        assertEquals(Reciter.MuhammadAyyub, engine.reciter)
        assertEquals(TEN_S, engine.ms)
        assertTrue(engine.playing)
    }

    @Test
    fun what_had_ended_goes_on_after_its_last_ayah_with_the_other() = runAppTest {
        val player = reciting(at = 24_000)
        at(engine, THIRTY_S)
        assertNotNull(player.state.value.ended)
        change(player)
        assertEquals(1, engine.loads)
        player.resume()
        runCurrent()
        assertEquals(Reciter.MuhammadAyyub, engine.reciter)
        assertEquals(PlayScope.FromHere(AyahKey(3, 1)), player.state.value.scope)
    }

    @Test
    fun a_selection_keeps_its_end_and_nothing_begins_where_nothing_was_asked() = runAppTest {
        val player = player(source, engine)
        change(player)
        assertEquals(0, engine.loads)

        player.playRange(AyahKey(2, 1), AyahKey(2, 3))
        runCurrent()
        at(engine, 14_000)
        source.reciter = Reciter.AliJaber
        player.reciterChanged()
        runCurrent()
        assertEquals(PlayScope.Range(AyahKey(2, 2), AyahKey(2, 3)), player.state.value.scope)
    }

    private fun TestScope.connected(): RecitationPlayer = RecitationPlayer(
        source,
        engine,
        backgroundScope,
        tickMs = TICK,
        clock = Clock(testScheduler),
        connected = MutableStateFlow(true),
    )

    @Test
    fun a_place_that_breaks_off_is_left_at_once_for_the_other_and_the_ayah_is_begun_again() = runAppTest {
        source.otherPlace = "ours"
        val player = connected()
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        at(engine, 14_000)
        engine.why = SoundFailure.ConnectionLost
        engine.broken = true
        at(engine, 14_000)
        assertEquals("https://ours/2.mp3", engine.loaded)
        assertEquals(TEN_S, engine.ms)
        assertNull(player.state.value.held, "nothing is said of it")
        assertTrue(engine.playing)
    }

    @Test
    fun with_no_other_place_it_is_held_as_before() = runAppTest {
        val player = connected()
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        at(engine, 14_000)
        engine.why = SoundFailure.ConnectionLost
        engine.broken = true
        at(engine, 14_000)
        assertEquals(1, engine.loads, "tried again after a moment, not at once")
    }

    private val ours = ReciterPlaces.of(Reciter.MuhammadAyyub)
    private val ayahs = ReciterTimes {
        // «ABR1», then for each surah one ayah: its number, where it begins, and how long it is (300 ms).
        "ABR1".encodeToByteArray() + ByteArray(AyahKey.SURAH_COUNT * ONE.size) { ONE[it % ONE.size] }
    }

    @Test
    fun a_surah_is_played_from_its_own_host_then_from_our_copy_and_back() = runAppTest {
        val tabled = TabledRecitationSource(Reciter.MuhammadAyyub, assertNotNull(ours), ayahs)
        suspend fun surah() = assertIs<AppResult.Success<SurahRecitation>>(tabled.surah(7)).value
        val first = surah()
        assertEquals("https://cdn.mp3quran.net/audio/muhammad-ayyub/r1/007.mp3", first.audioUrl)
        assertEquals(listOf(AyahTiming(AyahKey(7, 1), 5, 305)), first.ayahs)
        assertEquals(Reciter.MuhammadAyyub, first.reciter)
        assertTrue(tabled.elsewhere(7))
        assertEquals(OURS, surah().audioUrl)
        assertTrue(tabled.elsewhere(7))
        assertEquals(first, surah())
    }

    @Test
    fun what_is_kept_beside_a_downloaded_surah_reads_back_as_it_was() = runAppTest {
        val tabled = TabledRecitationSource(Reciter.MuhammadAyyub, assertNotNull(ours), ayahs)
        val kept = assertIs<AppResult.Success<String>>(tabled.record(7)).value
        val read = FunctionRecitationSource.parse(kept)
        assertEquals(SurahRecitation(7, OURS, listOf(AyahTiming(AyahKey(7, 1), 5, 305)), Reciter.MuhammadAyyub), read)
        assertEquals("https://cdn.mp3quran.net/audio/muhammad-ayyub/r1/007.mp3", tabled.another(7))
        assertNull(ReciterPlaces.of(Reciter.AliJaber), "whose files the service names")
    }

    @Test
    fun the_one_who_was_chosen_is_asked_and_what_is_said_of_a_surah_is_said_to_them() = runAppTest {
        var who = Reciter.AliJaber
        val first = Source()
        val second = Source(failing = true).apply { otherPlace = "ours" }
        val chosen = ChosenRecitationSource(mapOf(Reciter.AliJaber to first, Reciter.MuhammadAyyub to second)) { who }
        chosen.surah(2)
        assertFalse(chosen.elsewhere(2))
        who = Reciter.MuhammadAyyub
        chosen.damaged(2)
        assertEquals(listOf(2), first.damaged, "the surah given last was the first one's")
        assertEquals(AppResult.Failure(AppError.Offline), chosen.surah(3))
        assertEquals(listOf(2) to listOf(3), first.asked to second.asked)
        assertTrue(chosen.elsewhere(3))
    }

    private companion object {
        const val OURS =
            "https://github.com/Besoabulubbad/albayt/releases/download/recitation-muhammad-ayyub-r1/007.mp3"

        /** One ayah heard, the first: 5 ms in, 300 ms long (300 is 44 and twice 128). */
        val ONE = byteArrayOf(1, 1, 5, (44 or 0x80).toByte(), 2)
    }
}

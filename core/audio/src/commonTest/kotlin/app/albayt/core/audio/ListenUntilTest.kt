package app.albayt.core.audio

import app.albayt.core.model.AyahKey
import app.albayt.core.model.PlayScope
import app.albayt.core.model.RecitationEnd
import app.albayt.core.model.RecitationRepeat
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * «استمع حتى» (design v10 Q5): where a recitation that runs on from an ayah stops by itself, always after an ayah's
 * last word, and what the player says then.
 */
class ListenUntilTest {

    @Test
    fun from_here_stops_at_the_surahs_end_until_another_limit_is_chosen_and_says_it_finished() = runAppTest {
        val engine = Engine()
        val source = Source()
        val player = player(source, engine)
        player.playFrom(AyahKey(2, 2))
        runCurrent()
        at(engine, 29_900)
        assertEquals(true, engine.playing, "the last ayah is heard to its end")
        assertNull(player.state.value.ended)

        at(engine, THIRTY_S)
        assertEquals(false, engine.playing)
        val state = player.state.value
        assertEquals(RecitationEnd.Finished, state.ended, "it finished: it did not fail and was not stopped")
        assertEquals(false, state.playing)
        assertEquals(false, state.loading)
        assertEquals(false, state.failed)
        assertEquals(true, state.active, "the player stays, to play on from")
        assertEquals(AyahKey(2, 3), state.current, "it waits where it stopped")
        assertEquals(listOf(2), source.asked, "the next surah is not fetched")
    }

    @Test
    fun a_limit_inside_the_surah_stops_after_its_last_ayah_and_never_inside_one() = runAppTest {
        val engine = Engine()
        val player = player(Source(), engine, Choices { AyahKey(2, 2) })
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        at(engine, TEN_S)
        assertEquals(true, engine.playing, "an ayah's end before the limit is passed")
        at(engine, 19_900)
        assertEquals(true, engine.playing, "the limit's own ayah is heard to its end")
        assertEquals(AyahKey(2, 2), player.state.value.current)
        at(engine, TWENTY_S)
        assertEquals(false, engine.playing)
        assertEquals(RecitationEnd.Finished, player.state.value.ended)
        assertEquals(AyahKey(2, 2), player.state.value.current)
    }

    @Test
    fun a_limit_in_the_next_surah_holds_across_the_surahs_end() = runAppTest {
        val engine = Engine()
        val source = Source()
        val player = player(source, engine, Choices { AyahKey(3, 1) })
        player.playFrom(AyahKey(2, 3))
        runCurrent()
        at(engine, THIRTY_S)
        runCurrent()
        assertEquals(listOf(2, 3), source.asked, "the next surah's sound is fetched")
        assertEquals(AyahKey(3, 1), player.state.value.current)
        assertEquals(true, engine.playing)
        assertNull(player.state.value.ended)

        at(engine, TEN_S)
        assertEquals(false, engine.playing, "and the recitation stops inside it, after the limit's ayah")
        assertEquals(RecitationEnd.Finished, player.state.value.ended)
        assertEquals(listOf(2, 3), source.asked)
    }

    @Test
    fun the_stop_is_decided_at_the_ayahs_last_word_and_not_a_look_later() = runAppTest {
        // Ayahs that do not end on a look: 9.95 s each, and a sound that runs by itself.
        val engine = Engine().apply { time = { testScheduler.currentTime } }
        val player = player(Source(ayahMs = 9_950), engine, Choices { AyahKey(2, 1) })
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        advanceTimeBy(9_949)
        runCurrent()
        assertEquals(true, engine.playing, "not before the ayah's end")
        advanceTimeBy(2)
        runCurrent()
        assertEquals(false, engine.playing)
        assertEquals(9_950L, engine.ms, "stopped where the ayah ends, not at the next look 50 ms on")
        assertEquals(RecitationEnd.Finished, player.state.value.ended)
    }

    @Test
    fun one_ayah_and_a_selection_keep_their_own_end_whatever_the_limit() = runAppTest {
        val engine = Engine()
        val source = Source()
        val player = player(source, engine, Choices { AyahKey(3, 3) })
        player.playRange(AyahKey(2, 1), AyahKey(2, 2))
        runCurrent()
        at(engine, 12_000)
        at(engine, TWENTY_S)
        assertEquals(false, engine.playing, "a selection ends with its last ayah, before the limit")
        assertEquals(RecitationEnd.Finished, player.state.value.ended)
        assertEquals(AyahKey(2, 1), player.state.value.current, "and waits at its start, to be heard again")

        // A limit that falls inside the selection does not cut it short.
        val short = player(Source(), engine, Choices { AyahKey(2, 1) })
        short.playRange(AyahKey(2, 1), AyahKey(2, 3))
        runCurrent()
        at(engine, 12_000)
        assertEquals(true, engine.playing, "past the limit, inside the selection")
        assertNull(short.state.value.ended)
        short.stop()

        player.playAyah(AyahKey(2, 1))
        runCurrent()
        at(engine, TEN_S)
        assertEquals(false, engine.playing, "one ayah ends with itself")
        assertEquals(listOf(2), source.asked)
    }

    @Test
    fun a_limit_changed_while_reciting_holds_from_the_ayah_being_recited() = runAppTest {
        val engine = Engine()
        val source = Source()
        val choices = Choices()
        val player = player(source, engine, choices)
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        at(engine, 12_000)

        // Shorter: this ayah's end.
        val asked = mutableListOf<AyahKey>()
        choices.last = { from -> AyahKey(2, 2).also { asked += from } }
        player.untilChanged()
        at(engine, 15_000)
        assertEquals(listOf(AyahKey(2, 2)), asked, "asked from the ayah being recited")
        assertEquals(true, engine.playing)

        // Longer again, before that end is reached: into the next surah.
        choices.last = { AyahKey(3, 1) }
        player.untilChanged()
        at(engine, TWENTY_S)
        assertEquals(true, engine.playing, "the earlier limit no longer holds")
        at(engine, THIRTY_S)
        runCurrent()
        assertEquals(listOf(2, 3), source.asked)
        at(engine, TEN_S)
        assertEquals(false, engine.playing)
        assertEquals(RecitationEnd.Finished, player.state.value.ended)
    }

    @Test
    fun play_after_the_limit_goes_on_from_the_next_ayah_to_the_next_limit() = runAppTest {
        val engine = Engine()
        val source = Source()
        // As quarters would be: one ends at 2:2, the next at 3:1.
        val player = player(source, engine, Choices { if (it <= AyahKey(2, 2)) AyahKey(2, 2) else AyahKey(3, 1) })
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        at(engine, 12_000)
        at(engine, TWENTY_S)
        assertEquals(RecitationEnd.Finished, player.state.value.ended)

        player.resume()
        runCurrent()
        assertEquals(TWENTY_S, engine.ms, "the ayah after the limit, not the limit's ayah again")
        assertEquals(PlayScope.FromHere(AyahKey(2, 3)), player.state.value.scope)
        assertEquals(true, player.state.value.playing)
        assertNull(player.state.value.ended)
        at(engine, THIRTY_S)
        runCurrent()
        assertEquals(AyahKey(3, 1), player.state.value.current)
        at(engine, TEN_S)
        assertEquals(RecitationEnd.Finished, player.state.value.ended, "the next limit")

        // After a surah's last ayah, the next surah's first.
        val whole = player(source, engine)
        whole.playFrom(AyahKey(4, 3))
        runCurrent()
        at(engine, THIRTY_S)
        assertEquals(RecitationEnd.Finished, whole.state.value.ended)
        whole.resume()
        runCurrent()
        assertEquals(AyahKey(5, 1), whole.state.value.current)
        assertEquals("https://audio/5.mp3", engine.loaded)
    }

    @Test
    fun play_from_the_lock_screen_after_the_stop_is_taken_as_the_app_s_own_play() = runAppTest {
        val engine = Engine()
        val usage = Usage()
        val player =
            player(Source(), engine, Choices { if (it <= AyahKey(2, 1)) AyahKey(2, 1) else AyahKey(2, 2) }, usage)
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        at(engine, TEN_S)
        assertEquals(RecitationEnd.Finished, player.state.value.ended)
        at(engine, TEN_S)

        // The system starts the sound, behind the app's back.
        engine.playing = true
        at(engine, 10_050)
        assertNull(player.state.value.ended, "the player knows of it")
        assertEquals(PlayScope.FromHere(AyahKey(2, 2)), player.state.value.scope)
        assertEquals(true, player.state.value.playing)
        assertEquals(true, engine.playing)
        at(engine, TWENTY_S)
        assertEquals(false, engine.playing, "and it has its limit: it does not run on with nobody following")
        assertEquals(RecitationEnd.Finished, player.state.value.ended)
        assertEquals(listOf("started ayah", "stopped Finished 0m", "started ayah", "stopped Finished 0m"), usage.told)
    }

    @Test
    fun the_limit_is_asked_again_from_wherever_the_recitation_is_moved_to() = runAppTest {
        val engine = Engine()
        val source = Source()
        val player = player(source, engine, Choices { if (it <= AyahKey(2, 1)) AyahKey(2, 1) else AyahKey(2, 3) })
        player.playFrom(AyahKey(2, 1))
        runCurrent()

        // «التالي» past the limit: the part the new ayah is in.
        player.skip(forward = true)
        runCurrent()
        at(engine, 12_000)
        at(engine, TWENTY_S)
        assertEquals(true, engine.playing, "the limit that was passed does not stop it, nor is there none")
        at(engine, THIRTY_S)
        assertEquals(RecitationEnd.Finished, player.state.value.ended)
        assertEquals(listOf(2), source.asked, "it did not run on into the next surah")
    }

    @Test
    fun a_place_past_the_limit_reached_from_outside_the_app_takes_its_own_limit() = runAppTest {
        // Five ayahs to a surah, in parts of two: 2:1–2:2, 2:3–2:4, and 2:5.
        val engine = Engine(lengthMs = 50_000)
        val source = Source(ayahs = 5)
        val parts = Choices { AyahKey(it.surah, minOf(5, (it.ayah + 1) / 2 * 2)) }
        val player = player(source, engine, parts)
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        at(engine, 1_000)

        // The lock screen's bar moves the sound over the limit's ayah, into the part after it.
        at(engine, 25_000)
        assertEquals(AyahKey(2, 3), player.state.value.current)
        assertEquals(true, engine.playing, "moving the sound is not the limit's end")
        at(engine, 35_000)
        assertEquals(true, engine.playing)
        at(engine, 40_000)
        assertEquals(false, engine.playing, "it stops at the end of the part it was moved into")
        assertEquals(RecitationEnd.Finished, player.state.value.ended)
        assertEquals(AyahKey(2, 4), player.state.value.current, "and not at the surah's end, nor after it")
    }

    @Test
    fun a_limit_that_cannot_be_told_or_lies_behind_ends_with_the_surah() = runAppTest {
        val engine = Engine()
        val source = Source()
        val player = player(source, engine, Choices { AyahKey(1, 7) })
        player.playFrom(AyahKey(2, 2))
        runCurrent()
        at(engine, 21_000)
        assertEquals(true, engine.playing)
        at(engine, THIRTY_S)
        assertEquals(RecitationEnd.Finished, player.state.value.ended)
        assertEquals(listOf(2), source.asked)
    }

    @Test
    fun a_limit_that_was_reached_is_told_and_a_selection_s_end_is_not() = runAppTest {
        val engine = Engine()
        val choices = Choices { AyahKey(2, 2) }
        val player = player(Source(), engine, choices)
        player.playRange(AyahKey(2, 1), AyahKey(2, 2))
        runCurrent()
        at(engine, 12_000)
        at(engine, TWENTY_S)
        assertEquals(emptyList(), choices.reached)

        player.playFrom(AyahKey(2, 1))
        runCurrent()
        at(engine, 12_000)
        at(engine, TWENTY_S)
        assertEquals(listOf(AyahKey(2, 2)), choices.reached, "a chosen ayah has done its work")
    }

    @Test
    fun a_repeated_surah_starts_over_at_its_end_and_a_limit_before_that_end_still_stops() = runAppTest {
        val engine = Engine()
        val player = player(Source(), engine, Choices { AyahKey(2, 2) })
        player.cycleRepeat()
        player.cycleRepeat()
        assertEquals(RecitationRepeat.Surah, player.state.value.repeat)
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        at(engine, 12_000)
        at(engine, TWENTY_S)
        assertEquals(false, engine.playing)
        assertEquals(RecitationEnd.Finished, player.state.value.ended)

        // The limit is the surah's own end, as it is until the person chooses: the repeat was asked for, and holds.
        val whole = player(Source(), engine)
        whole.cycleRepeat()
        whole.cycleRepeat()
        whole.playFrom(AyahKey(2, 3))
        runCurrent()
        at(engine, 21_000)
        at(engine, THIRTY_S)
        assertEquals(0L, engine.ms, "the surah starts over")
        assertEquals(AyahKey(2, 1), whole.state.value.current)
        assertEquals(true, engine.playing)
        assertNull(whole.state.value.ended)
    }

    /** «القرآن كله»: what holds until the person chooses. */
    @Test
    fun the_whole_quran_runs_on_from_surah_to_surah_and_from_the_last_ayah_to_the_first() = runAppTest {
        val engine = Engine()
        val source = Source()
        val choices = Choices { AyahKey(114, 3) }.apply { round = true }
        val player = player(source, engine, choices)
        player.playFrom(AyahKey(113, 3))
        runCurrent()
        at(engine, THIRTY_S)
        runCurrent()
        assertEquals(AyahKey(114, 1), player.state.value.current, "past the surah's end")
        at(engine, THIRTY_S)
        runCurrent()
        assertEquals(AyahKey(1, 1), player.state.value.current, "after سورة الناس, الفاتحة")
        assertEquals(listOf(113, 114, 1), source.asked)
        assertEquals(true, engine.playing)
        assertNull(player.state.value.ended)
        assertEquals(emptyList(), choices.reached, "nothing was reached: it has no end")

        // «التالي» on the last ayah goes round too, and «السابق» on the first stays on it.
        player.playFrom(AyahKey(114, 3))
        runCurrent()
        player.skip(forward = true)
        runCurrent()
        assertEquals(AyahKey(1, 1), player.state.value.current)
        player.skip(forward = false)
        runCurrent()
        assertEquals(AyahKey(1, 1), player.state.value.current)

        // A surah's end chosen meanwhile holds from the ayah being recited.
        choices.round = false
        choices.last = { null }
        player.untilChanged()
        at(engine, 12_000)
        at(engine, THIRTY_S)
        assertEquals(RecitationEnd.Finished, player.state.value.ended)
    }

    /** A selection that ends with the Mushaf ends there, whatever «استمع حتى» says. */
    @Test
    fun a_selection_at_the_mushaf_s_end_does_not_go_round() = runAppTest {
        val engine = Engine()
        val source = Source()
        val player = player(source, engine, Choices { AyahKey(114, 3) }.apply { round = true })
        player.playRange(AyahKey(114, 2), AyahKey(114, 3))
        runCurrent()
        at(engine, 21_000)
        at(engine, THIRTY_S)
        assertEquals(RecitationEnd.Finished, player.state.value.ended)
        assertEquals(listOf(114), source.asked)
    }

    @Test
    fun the_mushaf_s_last_ayah_ends_the_recitation_and_next_stays_on_it() = runAppTest {
        val engine = Engine()
        val source = Source()
        val player = player(source, engine)
        player.playFrom(AyahKey(114, 3))
        runCurrent()
        player.skip(forward = true)
        runCurrent()
        assertEquals(AyahKey(114, 3), player.state.value.current, "there is nothing after it")
        at(engine, THIRTY_S)
        assertEquals(RecitationEnd.Finished, player.state.value.ended)
        assertEquals(listOf(114), source.asked)

        player.resume()
        runCurrent()
        assertEquals(AyahKey(114, 3), player.state.value.current, "play recites it again")
        assertEquals(TWENTY_S, engine.ms)
    }
}

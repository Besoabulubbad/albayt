package app.albayt.core.domain

import app.albayt.core.audio.RecitationPlayer
import app.albayt.core.model.ListenUntil
import app.albayt.core.model.RecitationEnd
import app.albayt.core.model.Reciter
import app.albayt.core.model.SleepTimer
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes

/**
 * «استمع حتى» and «مؤقت النوم» (design v10 Q5): what is chosen is kept, where a part ends is the Mushaf's own, a
 * chosen ayah is for one listening, and a change reaches the recitation under way.
 */
class ListeningSettingsTest {

    private val preferences = MemoryPreferences()
    private val mushaf = SmallMushaf()
    private val choices = DeviceListeningChoices(preferences, mushaf, mushaf)

    private class Rows(val settings: ListeningSettings, val player: RecitationPlayer, val engine: PlacedEngine)

    /** The rows' settings over a real player, as the app wires them. */
    private fun TestScope.rows(): Rows {
        val engine = PlacedEngine()
        val player = RecitationPlayer(
            TenSecondAyahs(),
            engine,
            backgroundScope,
            tickMs = LOOK_MS,
            choices = choices,
            clock = SchedulerClock(testScheduler),
        )
        return Rows(ListeningSettings(choices, player), player, engine)
    }

    private fun TestScope.at(engine: PlacedEngine, ms: Long) {
        engine.ms = ms
        advanceTimeBy(LOOK_MS + 1)
        runCurrent()
    }

    @Test
    fun before_anything_is_chosen_a_recitation_goes_round_the_whole_quran_and_no_timer_runs() = runAppTest {
        assertEquals(ListenUntil.WholeQuran, choices.until.first())
        assertEquals(SleepTimer.Off, choices.sleepTimer.first())
        assertEquals(key(4, 3), choices.lastAyah(key(2, 1)), "the Mushaf's last")
        assertEquals(true, choices.goesRound())
        assertEquals(SleepTimer.Off, choices.sleepTimer())
    }

    @Test
    fun the_reciter_is_ali_jaber_until_another_is_chosen_who_is_then_kept_and_heard_at_once() = runAppTest {
        val rows = rows()
        assertEquals(Reciter.AliJaber, rows.settings.reciter.first())
        rows.player.playFrom(key(2, 1))
        runCurrent()
        at(rows.engine, 14_000)
        rows.settings.setReciter(Reciter.MuhammadAyyub)
        runCurrent()
        assertEquals(Reciter.MuhammadAyyub, choices.reciter())
        assertEquals(TEN_SECONDS, rows.engine.ms, "the ayah being recited, from its start")

        rows.engine.ms = 14_000
        rows.settings.setReciter(Reciter.MuhammadAyyub)
        runCurrent()
        assertEquals(14_000, rows.engine.ms, "the same one chosen again changes nothing")
        rows.settings.setReciter(Reciter.AliJaber)
        assertEquals(emptyMap(), preferences.kept.value, "the first is what there is with nothing kept")
        preferences.put("listening.reciter", "someone-else")
        assertEquals(Reciter.AliJaber, choices.reciter(), "a name this version does not know")
    }

    @Test
    fun what_is_chosen_is_kept_on_the_device() = runAppTest {
        choices.setUntil(ListenUntil.QuarterEnd)
        choices.setSleepTimer(SleepTimer.Thirty)
        val again = DeviceListeningChoices(preferences, mushaf, mushaf)
        assertEquals(ListenUntil.QuarterEnd, again.until.first())
        assertEquals(SleepTimer.Thirty, again.sleepTimer())

        again.setUntil(ListenUntil.Ayah(key(3, 2)))
        assertEquals(ListenUntil.Ayah(key(3, 2)), choices.until.first())
        again.setUntil(ListenUntil.HizbEnd)
        assertEquals(ListenUntil.HizbEnd, choices.until.first())

        again.setUntil(ListenUntil.SurahEnd)
        assertEquals(ListenUntil.SurahEnd, choices.until.first(), "a choice like the others, and kept")
        assertEquals(false, choices.goesRound())

        again.setUntil(ListenUntil.WholeQuran)
        again.setSleepTimer(SleepTimer.Off)
        assertEquals(emptyMap(), preferences.kept.value, "only a choice is kept")
    }

    @Test
    fun a_kept_value_that_is_not_a_choice_counts_as_never_chosen() = runAppTest {
        listOf("juz_end", "ayah:", "ayah:2", "ayah:0:5", "ayah:115:1", "ayah:2:0", "ayah:two:five").forEach { bad ->
            preferences.put("listening.until", bad)
            assertEquals(ListenUntil.WholeQuran, choices.until.first(), bad)
        }
        preferences.put("listening.sleepTimer", "45")
        assertEquals(SleepTimer.Off, choices.sleepTimer.first())
        preferences.put("listening.sleepTimer", "0")
        assertEquals(SleepTimer.Off, choices.sleepTimer.first())
    }

    @Test
    fun a_part_ends_at_the_ayah_before_the_next_one_starts_also_across_a_surah_s_end() = runAppTest {
        choices.setUntil(ListenUntil.QuarterEnd)
        assertEquals(key(1, 1), choices.lastAyah(key(1, 1)), "a quarter of one ayah")
        assertEquals(key(1, 3), choices.lastAyah(key(1, 2)), "the next quarter starts with the next surah")
        assertEquals(key(2, 2), choices.lastAyah(key(2, 1)))
        assertEquals(key(4, 3), choices.lastAyah(key(4, 2)), "the Mushaf's last quarter")

        choices.setUntil(ListenUntil.HizbEnd)
        assertEquals(key(2, 3), choices.lastAyah(key(1, 2)), "a hizb that ends in the next surah")
        assertEquals(key(4, 3), choices.lastAyah(key(3, 1)))

        choices.setUntil(ListenUntil.SurahEnd)
        assertEquals(key(3, 3), choices.lastAyah(key(3, 2)))
    }

    @Test
    fun a_chosen_ayah_ahead_holds_and_one_behind_is_given_up_for_the_whole_quran() = runAppTest {
        choices.setUntil(ListenUntil.Ayah(key(3, 2)))
        assertEquals(key(3, 2), choices.lastAyah(key(2, 1)), "in a later surah")
        assertEquals(key(3, 2), choices.lastAyah(key(3, 2)), "the chosen ayah itself")
        assertEquals(ListenUntil.Ayah(key(3, 2)), choices.until.first())

        assertEquals(key(4, 3), choices.lastAyah(key(3, 3)), "a recitation that starts past it")
        assertEquals(ListenUntil.WholeQuran, choices.until.first(), "the setting says what the recitation does")

        // What was kept is an address the Mushaf does not have: it is no limit, and is given up too.
        preferences.put("listening.until", "ayah:2:9")
        assertEquals(key(4, 3), choices.lastAyah(key(2, 1)))
        assertEquals(ListenUntil.WholeQuran, choices.until.first())
    }

    @Test
    fun a_chosen_ayah_that_was_reached_is_given_up_and_another_end_reached_changes_nothing() = runAppTest {
        choices.setUntil(ListenUntil.Ayah(key(3, 2)))
        choices.reached(key(2, 3))
        assertEquals(ListenUntil.Ayah(key(3, 2)), choices.until.first())
        choices.reached(key(3, 2))
        assertEquals(ListenUntil.WholeQuran, choices.until.first())

        choices.setUntil(ListenUntil.HizbEnd)
        choices.reached(key(2, 3))
        assertEquals(ListenUntil.HizbEnd, choices.until.first(), "the end of a part is chosen for every listening")
    }

    @Test
    fun when_the_mushaf_s_parts_cannot_be_read_the_end_is_left_to_the_player() = runAppTest {
        val unreadable = SmallMushaf(readable = false)
        val blind = DeviceListeningChoices(preferences, unreadable, unreadable)
        blind.setUntil(ListenUntil.HizbEnd)
        assertNull(blind.lastAyah(key(1, 1)), "the player then ends with the surah")
        blind.setUntil(ListenUntil.Ayah(key(1, 3)))
        assertEquals(key(1, 3), blind.lastAyah(key(1, 1)), "a chosen ayah needs no parts")
    }

    // The rows over the player

    @Test
    fun a_limit_chosen_while_reciting_reaches_that_recitation() = runAppTest {
        val rows = rows()
        rows.player.playFrom(key(2, 1))
        runCurrent()
        at(rows.engine, 12_000)

        assertEquals(UntilAnswer.Kept, rows.settings.setUntil(ListenUntil.Ayah(key(2, 2))))
        assertEquals(ListenUntil.Ayah(key(2, 2)), rows.settings.until.first())
        at(rows.engine, 15_000)
        assertEquals(true, rows.engine.playing)
        at(rows.engine, 2 * TEN_SECONDS)
        assertEquals(false, rows.engine.playing, "it stops after the chosen ayah, not at the surah's end")
        assertEquals(RecitationEnd.Finished, rows.player.state.value.ended)
        assertEquals(ListenUntil.WholeQuran, rows.settings.until.first(), "the chosen ayah has done its work")
    }

    @Test
    fun an_ayah_before_the_one_being_recited_is_refused_and_nothing_changes() = runAppTest {
        val rows = rows()
        rows.settings.setUntil(ListenUntil.QuarterEnd)
        rows.player.playFrom(key(3, 1))
        runCurrent()
        at(rows.engine, 12_000)

        assertEquals(UntilAnswer.Behind(reciting = key(3, 2)), rows.settings.setUntil(ListenUntil.Ayah(key(3, 1))))
        assertEquals(UntilAnswer.Behind(reciting = key(3, 2)), rows.settings.setUntil(ListenUntil.Ayah(key(2, 3))))
        assertEquals(ListenUntil.QuarterEnd, rows.settings.until.first(), "what was chosen before stays")
        assertEquals(UntilAnswer.Kept, rows.settings.setUntil(ListenUntil.Ayah(key(3, 2))), "the ayah being recited")
    }

    @Test
    fun an_ayah_that_is_not_in_the_mushaf_is_refused() = runAppTest {
        val rows = rows()
        assertEquals(UntilAnswer.NotAnAyah, rows.settings.setUntil(ListenUntil.Ayah(key(2, 4))))
        assertEquals(ListenUntil.WholeQuran, rows.settings.until.first())
    }

    @Test
    fun any_ayah_can_be_chosen_while_nothing_or_a_selection_or_an_ended_recitation_is_there() = runAppTest {
        val rows = rows()
        assertEquals(UntilAnswer.Kept, rows.settings.setUntil(ListenUntil.Ayah(key(1, 1))), "nothing is recited")

        rows.player.playRange(key(3, 1), key(3, 3))
        runCurrent()
        at(rows.engine, 12_000)
        assertEquals(
            UntilAnswer.Kept,
            rows.settings.setUntil(ListenUntil.Ayah(key(2, 2))),
            "a selection has its own end",
        )
        at(rows.engine, 2 * TEN_SECONDS)
        assertEquals(true, rows.engine.playing, "and is not changed by the setting")
        rows.player.stop()
        runCurrent()

        rows.settings.setUntil(ListenUntil.SurahEnd)
        rows.player.playFrom(key(3, 3))
        runCurrent()
        at(rows.engine, 3 * TEN_SECONDS)
        assertEquals(RecitationEnd.Finished, rows.player.state.value.ended)
        assertEquals(UntilAnswer.Kept, rows.settings.setUntil(ListenUntil.Ayah(key(3, 2))), "it has ended")
    }

    @Test
    fun the_kept_timer_counts_from_the_start_of_a_recitation_and_a_change_counts_from_then() = runAppTest {
        val rows = rows()
        rows.settings.setSleepTimer(SleepTimer.Thirty)
        assertNull(rows.settings.sleepLeft.value, "nothing is recited: nothing counts")
        rows.player.playFrom(key(2, 1))
        runCurrent()
        assertEquals(30.minutes, rows.settings.sleepLeft.value)

        advanceTimeBy(10.minutes)
        rows.settings.setSleepTimer(SleepTimer.Fifteen)
        runCurrent()
        assertEquals(15.minutes, rows.settings.sleepLeft.value)
        assertEquals(SleepTimer.Fifteen, rows.settings.sleepTimer.first())

        advanceTimeBy(15.minutes)
        at(rows.engine, TEN_SECONDS)
        assertEquals(RecitationEnd.SleepTimer, rows.player.state.value.ended)

        rows.settings.setSleepTimer(SleepTimer.Off)
        rows.player.resume()
        runCurrent()
        assertNull(rows.settings.sleepLeft.value)
    }

    @Test
    fun the_choices_have_the_tracking_plan_s_codes_and_a_chosen_ayah_is_never_in_one() {
        val until = listOf(
            ListenUntil.WholeQuran,
            ListenUntil.SurahEnd,
            ListenUntil.HizbEnd,
            ListenUntil.QuarterEnd,
            ListenUntil.Ayah(key(2, 3)),
        )
        val codes = listOf("whole_quran", "surah_end", "hizb_end", "quarter_end", "chosen_ayah")
        assertEquals(codes, until.map { it.settingValue.code })
        assertEquals(listOf("off", "15", "30", "60"), SleepTimer.entries.map { it.settingValue.code })
    }
}

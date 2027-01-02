package app.albayt.feature.mushaf

import app.albayt.core.analytics.Analytics
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.ReadMushaf
import app.albayt.core.domain.ReaderSettings
import app.albayt.core.domain.UntilAnswer
import app.albayt.core.model.AyahKey
import app.albayt.core.model.ListenUntil
import app.albayt.core.model.RecitationEnd
import app.albayt.core.model.Reciter
import app.albayt.core.model.SleepTimer
import app.albayt.core.navigation.MushafKey
import app.albayt.core.testing.FakeScreenReader
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * The two listening rows of «إعدادات القراءة» in the reader's ViewModel (design v10 Q5; docs/specs/screens.md,
 * «إعدادات القراءة»), over the app's own settings and player: the rows say what the player holds, each choice reaches
 * it and is kept, a timer that counts shows its time left in whole minutes and stops showing it when it ends, none
 * of the ends offered is ever refused, and a setting that changed is counted once (tracking plan, `setting_change`).
 */
class ListeningRowsModelTest {

    /** What the reader would have counted. */
    private val sent = RecordingSink()

    @Test
    fun the_rows_say_what_the_player_holds_and_nothing_before_it_is_read() = runAppTest {
        val prefs = Prefs()
        val fresh = model(ListeningKit(this, prefs))
        assertNull(fresh.state.value.listening, "not read yet: the rows are not drawn")
        testScheduler.advanceUntilIdle()
        assertEquals(
            ListeningRows(ListenUntil.WholeQuran, untilSurah = null, SleepTimer.Off, sleepMinutesLeft = null),
            fresh.state.value.listening,
            "the whole Quran and متوقف, until the person chooses",
        )

        val kit = ListeningKit(this, prefs)
        kit.settings.setUntil(ListenUntil.HizbEnd)
        kit.settings.setSleepTimer(SleepTimer.Thirty)
        val again = model(ListeningKit(this, prefs))
        testScheduler.advanceUntilIdle()
        assertEquals(ListeningRows(ListenUntil.HizbEnd, sleepTimer = SleepTimer.Thirty), again.state.value.listening)
        assertEquals(again.state.value.listening, fresh.state.value.listening, "a reader that is open follows it too")
    }

    @Test
    fun a_row_s_choices_take_the_settings_place_and_closing_them_comes_back_to_the_settings() = runAppTest {
        val model = model(ListeningKit(this))
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.ListeningChoices(ListeningRow.Until))
        assertNull(model.state.value.choosing, "the rows are in the settings: nothing opens without them")

        model.onIntent(MushafIntent.Settings(open = true))
        ListeningRow.entries.forEach { row ->
            model.onIntent(MushafIntent.ListeningChoices(row))
            assertEquals(row, model.state.value.choosing)
            assertEquals(true, model.state.value.settingsOpen, "the settings are under the choices, not closed")
            assertEquals(true, model.state.value.barHeld, "a sheet is open: the top bar stays")
            model.onIntent(MushafIntent.ListeningChoices(row = null))
            assertNull(model.state.value.choosing)
            assertEquals(true, model.state.value.settingsOpen, "closing the choices comes back to the settings")
        }

        model.onIntent(MushafIntent.ListeningChoices(ListeningRow.SleepTimer))
        model.onIntent(MushafIntent.Settings(open = false))
        assertEquals(false, model.state.value.sheetOpen)
        model.onIntent(MushafIntent.Settings(open = true))
        assertNull(model.state.value.choosing, "opened again, the settings show, not the choices left open")
    }

    @Test
    fun the_reciter_is_chosen_straight_over_the_page_and_the_page_is_what_shows_after() = runAppTest {
        val kit = ListeningKit(this)
        val model = model(kit)
        model.onIntent(MushafIntent.AskReciter)
        assertNull(model.state.value.choosing, "not before it is known who is heard")
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.AskReciter)
        assertEquals(ListeningRow.Reciter, model.state.value.choosing)
        assertEquals(true, model.state.value.sheetOpen)
        assertEquals(false, model.state.value.settingsOpen)
        model.onIntent(MushafIntent.Choose(ReadingChoice.Who(Reciter.MuhammadAyyub)))
        runCurrent()
        assertEquals(Reciter.MuhammadAyyub, kit.settings.reciter.first())
        assertEquals(Reciter.MuhammadAyyub, model.state.value.listening?.reciter)
        assertEquals(false, model.state.value.sheetOpen, "the page shows again, and no settings")

        model.onIntent(MushafIntent.AskReciter)
        model.onIntent(MushafIntent.ListeningChoices(row = null))
        assertEquals(false, model.state.value.sheetOpen, "closed without a choice")
    }

    @Test
    fun each_choice_reaches_the_player_is_kept_and_shows_in_the_settings_again() = runAppTest {
        val prefs = Prefs()
        val kit = ListeningKit(this, prefs)
        val model = model(kit)
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.Settings(open = true))

        (ListenEnd.entries + ListenEnd.Surah).forEach { end ->
            model.onIntent(MushafIntent.ListeningChoices(ListeningRow.Until))
            model.onIntent(MushafIntent.Choose(ReadingChoice.Until(end)))
            runCurrent()
            assertEquals(end.until, kit.settings.until.first(), "the player's own settings hold it")
            assertEquals(end.until, model.state.value.listening?.until, "and the row says it")
            assertNull(model.state.value.choosing, "the settings show again")
            assertEquals(true, model.state.value.settingsOpen)
        }
        (SleepTimer.entries + SleepTimer.Off).forEach { timer ->
            model.onIntent(MushafIntent.ListeningChoices(ListeningRow.SleepTimer))
            model.onIntent(MushafIntent.Choose(ReadingChoice.Sleep(timer)))
            runCurrent()
            assertEquals(timer, kit.settings.sleepTimer.first())
            assertEquals(timer, model.state.value.listening?.sleepTimer)
            assertNull(model.state.value.choosing)
        }

        choose(model, ReadingChoice.Until(ListenEnd.Quarter))
        choose(model, ReadingChoice.Sleep(SleepTimer.Sixty))
        val again = model(ListeningKit(this, prefs))
        testScheduler.advanceUntilIdle()
        val kept = ListeningRows(ListenUntil.QuarterEnd, sleepTimer = SleepTimer.Sixty)
        assertEquals(kept, again.state.value.listening, "both are kept on the device")
    }

    @Test
    fun an_end_chosen_while_reciting_is_where_that_recitation_stops() = runAppTest {
        val kit = ListeningKit(this)
        val model = model(kit)
        testScheduler.advanceUntilIdle()
        kit.player.playFrom(AyahKey(2, 40))
        runCurrent()
        at(kit, 5.seconds)

        // The quarter 2:40 is in ends at 2:41; the surah goes on to 2:286.
        choose(model, ReadingChoice.Until(ListenEnd.Quarter))
        at(kit, 15.seconds)
        assertEquals(true, kit.engine.playing)
        at(kit, 20.seconds)
        assertEquals(false, kit.engine.playing, "it stops after the quarter's last ayah")
        assertEquals(RecitationEnd.Finished, model.state.value.playback.ended)
        assertEquals(ListenUntil.QuarterEnd, model.state.value.listening?.until, "an end is kept for the next time")
    }

    @Test
    fun none_of_the_ends_offered_is_ever_refused_whatever_the_player_does() = runAppTest {
        val kit = ListeningKit(this)

        suspend fun everyEndIsKept(situation: String) = ListenEnd.entries.forEach { end ->
            assertEquals(UntilAnswer.Kept, kit.settings.setUntil(end.until), "$end while $situation")
            assertEquals(end.until, kit.settings.until.first())
        }
        everyEndIsKept("nothing is recited")

        kit.player.playFrom(AyahKey(2, 40))
        runCurrent()
        at(kit, 12.seconds)
        everyEndIsKept("a recitation runs on, at its second ayah")
        // The player may hold a chosen ayah, which no screen offers yet: the three ends replace it too.
        assertEquals(UntilAnswer.Kept, kit.settings.setUntil(ListenUntil.Ayah(AyahKey(2, 42))))
        everyEndIsKept("a chosen ayah ahead is held")
        assertEquals(UntilAnswer.Kept, kit.settings.setUntil(ListenUntil.Ayah(AyahKey(2, 41))))
        everyEndIsKept("the ayah being recited is the chosen one")
        kit.player.pause()
        everyEndIsKept("the recitation is paused")

        kit.settings.setUntil(ListenUntil.QuarterEnd)
        kit.player.resume()
        runCurrent()
        at(kit, 20.seconds)
        assertEquals(RecitationEnd.Finished, kit.player.state.value.ended)
        everyEndIsKept("the recitation has ended at its limit")

        kit.player.playRange(AyahKey(2, 40), AyahKey(2, 42))
        runCurrent()
        at(kit, 12.seconds)
        everyEndIsKept("a selection is recited")
        kit.player.stop()
        runCurrent()
        everyEndIsKept("the recitation was stopped")
    }

    @Test
    fun a_chosen_ayah_the_player_holds_is_said_by_its_name_and_an_end_takes_its_place() = runAppTest {
        val kit = ListeningKit(this)
        val model = model(kit)
        kit.settings.setUntil(ListenUntil.Ayah(AyahKey(2, 255)))
        testScheduler.advanceUntilIdle()
        assertEquals(
            ListeningRows(ListenUntil.Ayah(AyahKey(2, 255)), untilSurah = "البقرة"),
            model.state.value.listening,
            "the row says what the recitation will do, though no screen here offers an ayah",
        )

        choose(model, ReadingChoice.Until(ListenEnd.Hizb))
        assertEquals(ListeningRows(ListenUntil.HizbEnd), model.state.value.listening)
        assertEquals(listOf("setting_change{setting=listen_until, value=hizb_end}"), sent.events)
    }

    @Test
    fun a_timer_that_counts_shows_its_time_left_in_whole_minutes_and_no_longer_when_it_ends() = runAppTest {
        val kit = ListeningKit(this)
        val model = model(kit)
        testScheduler.advanceUntilIdle()
        val shown = mutableListOf<Int?>()
        backgroundScope.launch { model.state.collect { shown += it.listening?.sleepMinutesLeft } }

        choose(model, ReadingChoice.Sleep(SleepTimer.Fifteen))
        assertNull(model.state.value.listening?.sleepMinutesLeft, "nothing is recited: the row says what is chosen")
        kit.player.playFrom(AyahKey(2, 40))
        runCurrent()
        assertEquals(15, model.state.value.listening?.sleepMinutesLeft)

        pass(59.seconds)
        assertEquals(15, model.state.value.listening?.sleepMinutesLeft, "the minute under way is counted")
        pass(1.seconds)
        assertEquals(14, model.state.value.listening?.sleepMinutesLeft)
        pass(13.minutes + 30.seconds)
        assertEquals(1, model.state.value.listening?.sleepMinutesLeft, "thirty seconds are left")
        pass(30.seconds)
        assertEquals(0, model.state.value.listening?.sleepMinutesLeft, "the ayah being recited is heard to its end")
        assertEquals(true, kit.engine.playing)

        // The ayah ends: the timer stops the recitation, and the row says what is chosen again.
        at(kit, 10.seconds)
        assertEquals(RecitationEnd.SleepTimer, model.state.value.playback.ended)
        assertNull(model.state.value.listening?.sleepMinutesLeft)
        assertEquals(SleepTimer.Fifteen, model.state.value.listening?.sleepTimer, "the choice is kept")
        assertEquals(
            listOf<Int?>(null) + (15 downTo 0) + null,
            shown.filterIndexed { index, left -> index == 0 || shown[index - 1] != left },
            "one change a minute over the fifteen, never one a second",
        )
    }

    @Test
    fun stopping_the_recitation_or_turning_the_timer_off_ends_what_the_row_counts() = runAppTest {
        val kit = ListeningKit(this)
        val model = model(kit)
        testScheduler.advanceUntilIdle()
        choose(model, ReadingChoice.Sleep(SleepTimer.Thirty))
        kit.player.playFrom(AyahKey(2, 40))
        runCurrent()
        pass(5.minutes)
        assertEquals(25, model.state.value.listening?.sleepMinutesLeft)

        // The timer chosen again while it counts starts its time again; it is no change, and is not counted.
        sent.events.clear()
        choose(model, ReadingChoice.Sleep(SleepTimer.Thirty))
        assertEquals(30, model.state.value.listening?.sleepMinutesLeft)
        assertEquals(emptyList(), sent.events)

        choose(model, ReadingChoice.Sleep(SleepTimer.Off))
        assertEquals(ListeningRows(), model.state.value.listening, "off: nothing counts, and the row says متوقف")
        assertEquals(true, kit.engine.playing, "the recitation goes on")

        choose(model, ReadingChoice.Sleep(SleepTimer.Fifteen))
        assertEquals(15, model.state.value.listening?.sleepMinutesLeft, "chosen while reciting, it counts from then")
        kit.player.stop()
        runCurrent()
        assertEquals(ListeningRows(sleepTimer = SleepTimer.Fifteen), model.state.value.listening)
    }

    @Test
    fun a_listening_setting_that_changed_is_counted_once_and_a_choice_made_again_is_not() = runAppTest {
        val model = model(ListeningKit(this))
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.Settings(open = true))
        model.onIntent(MushafIntent.ListeningChoices(ListeningRow.Until))
        model.onIntent(MushafIntent.ListeningChoices(row = null))
        choose(model, ReadingChoice.Until(ListenEnd.Quran))
        choose(model, ReadingChoice.Sleep(SleepTimer.Off))
        assertEquals(emptyList(), sent.events, "opening the choices and choosing what holds send nothing")

        choose(model, ReadingChoice.Until(ListenEnd.Hizb))
        choose(model, ReadingChoice.Until(ListenEnd.Hizb))
        choose(model, ReadingChoice.Until(ListenEnd.Quarter))
        choose(model, ReadingChoice.Until(ListenEnd.Surah))
        choose(model, ReadingChoice.Until(ListenEnd.Quran))
        choose(model, ReadingChoice.Sleep(SleepTimer.Fifteen))
        choose(model, ReadingChoice.Sleep(SleepTimer.Fifteen))
        choose(model, ReadingChoice.Sleep(SleepTimer.Thirty))
        choose(model, ReadingChoice.Sleep(SleepTimer.Sixty))
        choose(model, ReadingChoice.Sleep(SleepTimer.Off))
        assertEquals(
            listOf(
                "setting_change{setting=listen_until, value=hizb_end}",
                "setting_change{setting=listen_until, value=quarter_end}",
                "setting_change{setting=listen_until, value=surah_end}",
                "setting_change{setting=listen_until, value=whole_quran}",
                "setting_change{setting=sleep_timer, value=15}",
                "setting_change{setting=sleep_timer, value=30}",
                "setting_change{setting=sleep_timer, value=60}",
                "setting_change{setting=sleep_timer, value=off}",
            ),
            sent.events,
        )
    }

    @Test
    fun the_time_left_is_given_in_whole_minutes_with_the_minute_under_way_counted() {
        assertEquals(0, Duration.ZERO.wholeMinutesLeft())
        assertEquals(1, 1.seconds.wholeMinutesLeft())
        assertEquals(1, 60.seconds.wholeMinutesLeft())
        assertEquals(2, 61.seconds.wholeMinutesLeft())
        assertEquals(15, 15.minutes.wholeMinutesLeft())
        assertEquals(60, (59.minutes + 1.seconds).wholeMinutesLeft())
    }

    private fun TestScope.choose(model: MushafViewModel, choice: ReadingChoice) {
        model.onIntent(MushafIntent.Choose(choice))
        runCurrent()
    }

    /** Time passes on the clock; the sound stays where it is. */
    private fun TestScope.pass(time: Duration) {
        advanceTimeBy(time)
        runCurrent()
    }

    /** The sound is [position] into its surah's file, and the player has looked at it. */
    private fun TestScope.at(kit: ListeningKit, position: Duration) {
        kit.engine.ms = position.inWholeMilliseconds
        advanceTimeBy(ListeningKit.LOOK_MS + 1)
        runCurrent()
    }

    private fun TestScope.model(kit: ListeningKit, prefs: PreferencesRepository = Prefs()): MushafViewModel {
        val quran = readerQuran()
        return MushafViewModel(
            MushafKey(page = 40),
            ReadMushaf(quran, Reading()),
            AyahActions(quran, Collections()),
            Network(metered = false),
            ReaderSettings(prefs),
            kit.listening,
            kit.settings,
            Kept(Fonts(present = 604)),
            FakeScreenReader(),
            notes(quran),
            Analytics(sent),
            silentRadio(),
            noLive(),
        )
    }
}

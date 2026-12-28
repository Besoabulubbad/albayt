package app.albayt.feature.mushaf

import app.albayt.core.analytics.Analytics
import app.albayt.core.audio.RecitationPlayer
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.Listening
import app.albayt.core.domain.PageMargins
import app.albayt.core.domain.PageTheme
import app.albayt.core.domain.ReadMushaf
import app.albayt.core.domain.ReaderSettings
import app.albayt.core.navigation.MushafKey
import app.albayt.core.testing.FakeScreenReader
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * «إعدادات القراءة» in the reader's ViewModel (design v10 Q5; docs/specs/screens.md, «إعدادات القراءة»): each choice
 * is kept on the device and followed from there, the look is read before anything is drawn, the switch of the bars
 * does what it says, and a setting that changed is counted once (tracking plan, `setting_change`).
 */
class ReadingSettingsModelTest {

    private val quran = readerQuran()

    /** What the reader would have counted. */
    private val sent = RecordingSink()

    @Test
    fun the_reading_settings_open_and_each_choice_applies_and_is_kept() = runAppTest {
        val prefs = Prefs()
        val model = model(MushafKey(page = 40), Reading(), prefs = prefs)
        testScheduler.advanceUntilIdle()
        assertEquals(
            ReadingLook(PageMargins.Narrow, PageTheme.System, hideBars = true, keepScreenOn = true),
            model.state.value.look,
            "ضيقة، كالتطبيق, and both switches on, as Q5 draws them",
        )

        model.onIntent(MushafIntent.Settings(open = true))
        assertEquals(true, model.state.value.settingsOpen)
        model.onIntent(MushafIntent.Choose(ReadingChoice.Margins(PageMargins.Normal)))
        model.onIntent(MushafIntent.Choose(ReadingChoice.Theme(PageTheme.Dark)))
        model.onIntent(MushafIntent.Choose(ReadingChoice.KeepScreenOn(on = false)))
        model.onIntent(MushafIntent.Choose(ReadingChoice.HideBars(on = false)))
        testScheduler.advanceUntilIdle()
        val chosen = ReadingLook(PageMargins.Normal, PageTheme.Dark, hideBars = false, keepScreenOn = false)
        assertEquals(chosen, model.state.value.look)
        assertEquals(true, model.state.value.settingsOpen, "a choice does not close the sheet")
        model.onIntent(MushafIntent.Settings(open = false))
        assertEquals(false, model.state.value.settingsOpen)

        val again = model(MushafKey(page = 40), Reading(), prefs = prefs)
        testScheduler.advanceUntilIdle()
        assertEquals(chosen, again.state.value.look, "every choice is kept on the device")
    }

    @Test
    fun the_look_kept_on_the_device_is_the_first_the_reader_knows_and_nothing_is_known_before() = runAppTest {
        val prefs = Prefs()
        ReaderSettings(prefs).run {
            setMargins(PageMargins.Normal)
            setTheme(PageTheme.Light)
            setKeepScreenOn(false)
        }
        val model = model(MushafKey(page = 40), Reading(), prefs = prefs)
        assertNull(model.state.value.look, "not read yet: the screen draws nothing")
        val looks = mutableListOf<ReadingLook?>()
        backgroundScope.launch { model.state.collect { looks += it.look } }
        testScheduler.advanceUntilIdle()
        runCurrent()
        val kept = ReadingLook(PageMargins.Normal, PageTheme.Light, hideBars = true, keepScreenOn = false)
        assertEquals(listOf(null, kept), looks.distinct(), "never the look of what was not chosen first")
    }

    @Test
    fun the_wait_before_the_top_bar_leaves_does_not_run_until_the_settings_are_read() = runAppTest {
        val model = model(MushafKey(page = 40), Reading())
        assertEquals(false, model.state.value.barRests, "whether the bars hide by themselves is not known yet")
        testScheduler.advanceUntilIdle()
        assertEquals(true, model.state.value.barRests)
    }

    @Test
    fun turning_the_hiding_off_in_the_settings_keeps_the_top_bar_and_turning_it_on_lets_it_leave() = runAppTest {
        val model = model(MushafKey(page = 40), Reading())
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.Choose(ReadingChoice.HideBars(on = false)))
        testScheduler.advanceUntilIdle()
        assertEquals(false, model.state.value.barRests)
        model.onIntent(MushafIntent.Rested)
        model.onIntent(MushafIntent.Shown(41, turned = true))
        runCurrent()
        assertEquals(true, model.state.value.barShown, "neither the wait nor a page turn hides it")

        model.onIntent(MushafIntent.Choose(ReadingChoice.HideBars(on = true)))
        testScheduler.advanceUntilIdle()
        assertEquals(true, model.state.value.barRests, "it waits again")
        model.onIntent(MushafIntent.Rested)
        assertEquals(false, model.state.value.barShown)
    }

    @Test
    fun a_setting_that_changed_is_counted_once_and_a_choice_made_again_is_not() = runAppTest {
        val model = model(MushafKey(page = 40), Reading())
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.Settings(open = true))
        // What is chosen already, chosen again: nothing changed.
        model.onIntent(MushafIntent.Choose(ReadingChoice.Theme(PageTheme.System)))
        model.onIntent(MushafIntent.Choose(ReadingChoice.KeepScreenOn(on = true)))
        model.onIntent(MushafIntent.Choose(ReadingChoice.HideBars(on = true)))
        testScheduler.advanceUntilIdle()
        assertEquals(emptyList(), sent.events, "opening the sheet and choosing what is chosen send nothing")

        fun choose(choice: ReadingChoice) {
            model.onIntent(MushafIntent.Choose(choice))
            testScheduler.advanceUntilIdle()
        }
        choose(ReadingChoice.Theme(PageTheme.Dark))
        choose(ReadingChoice.Theme(PageTheme.Dark))
        choose(ReadingChoice.Theme(PageTheme.Light))
        choose(ReadingChoice.Theme(PageTheme.System))
        choose(ReadingChoice.KeepScreenOn(on = false))
        choose(ReadingChoice.KeepScreenOn(on = false))
        choose(ReadingChoice.KeepScreenOn(on = true))
        choose(ReadingChoice.HideBars(on = false))
        choose(ReadingChoice.HideBars(on = true))
        assertEquals(
            listOf(
                "setting_change{setting=page_colour, value=dark}",
                "setting_change{setting=page_colour, value=light}",
                "setting_change{setting=page_colour, value=app}",
                "setting_change{setting=keep_screen_on, value=off}",
                "setting_change{setting=keep_screen_on, value=on}",
                "setting_change{setting=hide_bars, value=off}",
                "setting_change{setting=hide_bars, value=on}",
            ),
            sent.events,
        )
        sent.events.clear()

        // «الهوامش» is not in the tracking plan: it is kept, and nothing is sent.
        choose(ReadingChoice.Margins(PageMargins.Normal))
        assertEquals(PageMargins.Normal, model.state.value.look?.margins)
        assertEquals(emptyList(), sent.events)
    }

    @Test
    fun the_downloads_row_closes_the_sheet_and_opens_the_downloads() = runAppTest {
        val model = model(MushafKey(page = 40), Reading())
        val effects = mutableListOf<MushafEffect>()
        backgroundScope.launch { model.effects.collect(effects::add) }
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.Settings(open = true))
        model.onIntent(MushafIntent.OpenDownloads)
        runCurrent()
        assertEquals(false, model.state.value.settingsOpen)
        assertEquals(listOf<MushafEffect>(MushafEffect.OpenDownloads), effects)
    }

    private fun TestScope.model(
        key: MushafKey,
        reading: Reading,
        prefs: PreferencesRepository = Prefs(),
    ) = MushafViewModel(
        key,
        ReadMushaf(quran, reading),
        AyahActions(quran, Collections()),
        Network(metered = false),
        ReaderSettings(prefs),
        Listening(RecitationPlayer(Recitations(), Engine(), backgroundScope, tickMs = 100), quran),
        listeningSettings(),
        Kept(Fonts()),
        FakeScreenReader(),
        notes(quran),
        Analytics(sent),
        silentRadio(),
        noLive(),
    )
}

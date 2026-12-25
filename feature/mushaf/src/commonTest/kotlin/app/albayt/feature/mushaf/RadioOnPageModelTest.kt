package app.albayt.feature.mushaf

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.RadioFrom
import app.albayt.core.common.AppError
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.ReadMushaf
import app.albayt.core.domain.ReaderSettings
import app.albayt.core.model.AyahKey
import app.albayt.core.model.RadioState
import app.albayt.core.navigation.MushafKey
import app.albayt.core.testing.FakeScreenReader
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The radio on the Mushaf page (docs/specs/screens/reader.md, "The radio on the Mushaf page"), over the app's own
 * radio and recitation ([OnAirKit]): the dock in the player bar's slot, the ayah on air lit and the page turning
 * with it by the rule a recitation is followed with, and every state of it. Each ayah is ten seconds long and on a
 * page of its own; a test begins five seconds into البقرة ٤٠ unless it says otherwise.
 */
class RadioOnPageModelTest {

    // ---- Playing, and its place known

    @Test
    fun while_the_radio_plays_its_dock_is_on_the_page_and_the_ayah_on_air_is_lit_and_the_page_turns_with_it() =
        runAppTest {
            val kit = playing()
            val model = model(kit, MushafKey(verseKey = "2:40"))
            pass(SECOND)
            val state = model.state.value
            assertEquals(RadioOnPage(heard = true, surah = "البقرة"), state.radio, "the dock: on air, with the surah")
            assertEquals(AyahKey(2, 40), state.onAirAyah)
            assertEquals(AyahKey(2, 40), state.lit, "the ayah on air is lit")
            assertEquals(40, state.current)
            assertNull(state.follow, "it is on the page that is open")
            assertEquals(false, state.playback.active, "no recitation, so no player bar: the slot is the dock's")

            // The air moves on to the next ayah, which is on the next page: the reader turns with it.
            pass(5 * SECOND)
            assertEquals(AyahKey(2, 41), model.state.value.lit)
            assertEquals(41, model.state.value.follow)
            turned(model, to = 41)
            pass(TEN_SECONDS)
            assertEquals(AyahKey(2, 42), model.state.value.lit)
            assertEquals(42, model.state.value.follow, "and again, page after page")
            assertEquals(listOf("radio_play{from=radio}"), kit.counted, "the reader counts nothing of it")
        }

    @Test
    fun a_reader_turned_away_by_hand_stays_where_it_is_and_follows_again_once_it_is_back_on_the_page_on_air() =
        runAppTest {
            val kit = playing()
            val model = model(kit, MushafKey(verseKey = "2:40"))
            pass(SECOND)
            // The person turns away, to read elsewhere.
            model.onIntent(MushafIntent.Shown(60, turned = true))
            pass(5 * SECOND)
            assertEquals(AyahKey(2, 41), model.state.value.lit, "the ayah on air is lit on its own page")
            assertNull(model.state.value.follow, "turned away: the reader stays where it is")
            pass(TEN_SECONDS)
            assertNull(model.state.value.follow)
            assertEquals(60, model.state.value.current)

            // Back on the page of the ayah on air, by hand: the next ayah turns the reader again.
            model.onIntent(MushafIntent.Shown(42, turned = true))
            pass(TEN_SECONDS)
            assertEquals(AyahKey(2, 43), model.state.value.lit)
            assertEquals(43, model.state.value.follow, "following is taken up again")
        }

    @Test
    fun a_reader_opened_elsewhere_has_the_dock_and_is_not_pulled_to_the_page_on_air() = runAppTest {
        val kit = playing()
        val model = model(kit, MushafKey(page = 90))
        pass(SECOND)
        assertEquals(RadioOnPage(heard = true, surah = "البقرة"), model.state.value.radio)
        assertEquals(AyahKey(2, 40), model.state.value.lit, "lit where it is, on a page that is not open")
        pass(TEN_SECONDS)
        assertNull(model.state.value.follow)
        assertEquals(90, model.state.value.current)
    }

    // ---- Playing, and its place not known

    @Test
    fun while_the_ayah_on_air_is_not_known_the_dock_shows_and_nothing_is_lit_not_the_arrival_verse_either() =
        runAppTest {
            val kit = playing(known = false)
            val model = model(kit, MushafKey(verseKey = "2:40"))
            pass(SECOND)
            val state = model.state.value
            assertIs<RadioState.Playing>(kit.radio.state.value)
            assertEquals(RadioOnPage(heard = true, surah = "البقرة"), state.radio, "the dock still shows")
            assertEquals(AyahKey(2, 40), state.highlight, "the page opened at this verse")
            assertNull(state.onAirAyah)
            assertNull(state.lit, "nothing is lit: a still ayah beside the radio would read as the ayah on air")
            pass(2 * TEN_SECONDS)
            assertNull(model.state.value.lit)
            assertNull(model.state.value.follow, "and the page does not turn")

            // The clock is corrected: the ayah on air is lit from the next look. The page it is on is not the one
            // that is open, so the reader stays, as one that was turned away.
            kit.known = true
            pass(SECOND)
            assertEquals(AyahKey(2, 42), model.state.value.lit)
            pass(TEN_SECONDS)
            assertNull(model.state.value.follow)
            model.onIntent(MushafIntent.Shown(43, turned = true))
            pass(TEN_SECONDS)
            assertEquals(44, model.state.value.follow, "back on the page on air, it follows")
        }

    @Test
    fun while_the_sound_is_on_its_way_the_dock_says_so_nothing_is_lit_and_the_page_turns_when_the_sound_is_back() =
        runAppTest {
            val kit = OnAirKit(this)
            val model = model(kit, MushafKey(verseKey = "2:40"))
            pass(SECOND)
            assertNull(model.state.value.radio, "the radio is off: no dock")
            assertEquals(AyahKey(2, 40), model.state.value.lit, "and the arrival verse is lit, as on any jump")

            kit.engine.stalled = true
            kit.radio.play(RadioFrom.Radio)
            pass(SECOND)
            assertEquals(RadioOnPage(heard = false), model.state.value.radio, "its sound is on its way")
            assertNull(model.state.value.lit, "nothing is heard, so nothing is lit")
            kit.engine.stalled = false
            pass(SECOND)
            assertEquals(RadioOnPage(heard = true, surah = "البقرة"), model.state.value.radio)
            assertEquals(AyahKey(2, 40), model.state.value.lit)

            // The sound stops to fetch more, for long enough that the air is in the next ayah when it is back.
            kit.engine.stalled = true
            pass(6 * SECOND)
            assertEquals(RadioOnPage(heard = false), model.state.value.radio)
            assertNull(model.state.value.lit)
            assertNull(model.state.value.follow)
            kit.engine.stalled = false
            pass(SECOND)
            assertEquals(AyahKey(2, 41), model.state.value.lit, "it joined the present")
            assertEquals(41, model.state.value.follow, "and the reader, which was following, turns to it")
        }

    // ---- The next surah

    @Test
    fun when_the_surah_on_air_changes_the_dock_names_the_next_one_and_the_page_turns_into_it() = runAppTest {
        val kit = playing(intoMs = OnAirKit.LAST_BUT_ONE_MS + 5 * SECOND)
        val model = model(kit, MushafKey(verseKey = "2:285"))
        pass(SECOND)
        assertEquals(AyahKey(2, 285), model.state.value.lit)
        pass(5 * SECOND)
        assertEquals(286, model.state.value.follow)
        turned(model, to = 286)

        // The surah's end on the schedule: آل عمران, whose first ayah is on the next page.
        pass(TEN_SECONDS + SECOND)
        assertEquals(RadioOnPage(heard = true, surah = "آل عمران"), model.state.value.radio)
        assertEquals(AyahKey(3, 1), model.state.value.lit)
        assertEquals(287, model.state.value.follow, "the gap between two surahs does not end the following")
    }

    @Test
    fun when_the_loop_begins_again_the_reader_that_was_following_turns_to_the_first_surah() = runAppTest {
        // The station's last ayah is on air: آل عمران's last, which is on page 486 here.
        val kit = playing(intoMs = OnAirKit.LAST_OF_THE_LOOP_MS + 5 * SECOND)
        val model = model(kit, MushafKey(verseKey = "3:200"))
        pass(SECOND)
        assertEquals(AyahKey(3, 200), model.state.value.lit)
        assertEquals(486, model.state.value.current)
        pass(5 * SECOND + SECOND)
        assertEquals(RadioOnPage(heard = true, surah = "الفاتحة"), model.state.value.radio)
        assertEquals(AyahKey(1, 1), model.state.value.lit)
        assertEquals(1, model.state.value.follow, "round the loop, to the Mushaf's first page")
    }

    // ---- Stopped, and one sound

    @Test
    fun stop_on_the_dock_ends_the_radio_the_dock_goes_and_no_ayah_is_lit_for_it() = runAppTest {
        val kit = playing()
        val model = model(kit, MushafKey(page = 40))
        pass(SECOND)
        assertEquals(AyahKey(2, 40), model.state.value.lit)

        model.onIntent(MushafIntent.StopRadio)
        pass(SECOND)
        assertEquals(RadioState.Off, kit.radio.state.value)
        assertEquals(false, kit.engine.playing)
        assertNull(model.state.value.radio, "the dock goes")
        assertNull(model.state.value.lit, "and nothing is lit: the page was not opened at a verse")
        assertNull(model.state.value.notice, "the person stopped it: there is nothing to say")
        assertEquals(listOf("radio_play{from=radio}", "radio_stop{minutes_bucket=0-1, reason=user}"), kit.counted)
        pass(TEN_SECONDS)
        assertNull(model.state.value.follow, "a stopped radio turns no page")
    }

    @Test
    fun the_radio_stopped_elsewhere_takes_the_dock_away_and_the_arrival_verse_is_lit_again() = runAppTest {
        val kit = playing()
        val model = model(kit, MushafKey(verseKey = "2:40"))
        pass(5 * SECOND + SECOND)
        assertEquals(AyahKey(2, 41), model.state.value.lit)
        kit.radio.stop()
        pass(SECOND)
        assertNull(model.state.value.radio)
        assertEquals(AyahKey(2, 40), model.state.value.lit, "with no sound, the verse the page was opened at")
    }

    @Test
    fun listen_on_an_ayah_starts_a_recitation_which_stops_the_radio_and_its_bar_takes_the_slot() = runAppTest {
        val kit = playing()
        val model = model(kit, MushafKey(page = 40))
        pass(SECOND)
        assertTrue(model.state.value.radio != null)

        model.onIntent(MushafIntent.TapWord(page = 40, line = 0, word = 0))
        model.onIntent(MushafIntent.PlaySelection)
        pass(SECOND)
        val state = model.state.value
        assertEquals(RadioState.Off, kit.radio.state.value, "one sound: the radio is off")
        assertNull(state.radio, "its dock goes")
        assertTrue(state.playback.active, "and the recitation's bar has the slot")
        assertEquals(AyahKey(2, 40), state.lit, "the ayah being recited is the one that is lit")
        assertNull(state.onAirAyah)
        assertNull(state.notice, "it gave way: nothing failed")
        assertEquals(
            listOf("radio_play{from=radio}", "radio_stop{minutes_bucket=0-1, reason=other_sound}"),
            kit.counted,
        )
    }

    // ---- A radio that cannot go on

    @Test
    fun a_radio_that_fails_under_the_page_takes_the_dock_away_and_the_page_says_so_in_the_radios_words() =
        runAppTest {
            val kit = playing()
            val model = model(kit, MushafKey(page = 40))
            pass(SECOND)
            // The phone's player gives up on the file, and on the one that is opened anew.
            kit.engine.opens = false
            kit.engine.broken = true
            pass(SECOND)
            assertEquals(RadioState.Failed("ali_jaber"), kit.radio.state.value)
            assertNull(model.state.value.radio)
            assertNull(model.state.value.lit)
            assertEquals(Notice.RadioFailed, model.state.value.notice)

            // A reader opened after that had no dock to lose, and says nothing.
            val later = model(kit, MushafKey(page = 41))
            pass(SECOND)
            assertNull(later.state.value.notice)
            assertNull(later.state.value.radio)
        }

    @Test
    fun a_next_surah_that_needs_a_connection_ends_the_radio_and_the_page_says_that() = runAppTest {
        // البقرة's last ayah is on air, and آل عمران is not on the phone and cannot be fetched.
        val kit = OnAirKit(this, intoMs = OnAirKit.LAST_BUT_ONE_MS + TEN_SECONDS + 5 * SECOND)
        kit.source.missing = setOf(3)
        kit.source.error = AppError.Offline
        kit.radio.play(RadioFrom.Radio)
        val model = model(kit, MushafKey(verseKey = "2:286"))
        pass(SECOND)
        assertEquals(AyahKey(2, 286), model.state.value.lit)
        pass(TEN_SECONDS)
        assertEquals(RadioState.NoConnection("ali_jaber"), kit.radio.state.value)
        assertNull(model.state.value.radio)
        assertEquals(Notice.RadioNeedsConnection, model.state.value.notice)
        assertEquals(AyahKey(2, 286), model.state.value.lit, "the verse the page was opened at, as with no sound")
    }

    // ---- The dock's words

    @Test
    fun a_tap_on_the_docks_words_asks_for_the_radios_own_page_and_the_radio_plays_on() = runAppTest {
        val kit = playing()
        val model = model(kit, MushafKey(page = 40))
        val effects = mutableListOf<MushafEffect>()
        backgroundScope.launch { model.effects.collect(effects::add) }
        pass(SECOND)
        model.onIntent(MushafIntent.OpenRadio)
        runCurrent()
        assertEquals(listOf<MushafEffect>(MushafEffect.OpenRadio), effects)
        assertIs<RadioState.Playing>(kit.radio.state.value)
    }

    // ---- Helpers

    /** The radio, started as its own page starts it, and heard. */
    private fun TestScope.playing(known: Boolean = true, intoMs: Long? = null): OnAirKit {
        val kit = if (intoMs == null) OnAirKit(this) else OnAirKit(this, intoMs)
        kit.known = known
        kit.radio.play(RadioFrom.Radio)
        return kit
    }

    /** The pager did what the reader asked of it: it turned [to] that page, and said so. */
    private fun TestScope.turned(model: MushafViewModel, to: Int) {
        model.onIntent(MushafIntent.Followed)
        model.onIntent(MushafIntent.Shown(to, turned = true))
        runCurrent()
    }

    /** Lets [ms] of the test's time pass, and everything that falls due in them. */
    private fun TestScope.pass(ms: Long) {
        advanceTimeBy(ms)
        runCurrent()
    }

    private fun TestScope.model(kit: OnAirKit, key: MushafKey) = MushafViewModel(
        key,
        ReadMushaf(kit.quran, Reading()),
        AyahActions(kit.quran, Collections()),
        Network(metered = false),
        ReaderSettings(Prefs()),
        kit.listening,
        listeningSettings(),
        Kept(Fonts(present = 604)),
        FakeScreenReader(),
        notes(kit.quran),
        Analytics(RecordingSink()),
        kit.radio,
    )

    private companion object {
        const val SECOND = 1_000L
        const val TEN_SECONDS = 10_000L
    }
}

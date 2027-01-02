package app.albayt.app.shared

import android.content.Context
import android.os.Looper
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.analytics.AnalyticsSink
import app.albayt.core.audio.AudioEngine
import app.albayt.core.audio.EnginePosition
import app.albayt.core.audio.RecitationSource
import app.albayt.core.audio.radio.LOOP_BEGAN_MS
import app.albayt.core.common.AppClock
import app.albayt.core.common.AppResult
import app.albayt.core.common.CorrectedClock
import app.albayt.core.designsystem.tokens.MushafPapers
import app.albayt.core.domain.Listening
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.domain.Radio
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahTiming
import app.albayt.core.model.RadioOnAir
import app.albayt.core.model.RadioState
import app.albayt.core.model.Reciter
import app.albayt.core.model.SurahRecitation
import app.albayt.core.platform.NetworkInfo
import app.albayt.core.testing.RecordingSink
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * The radio as a person meets it (design v10 R1, W2c; ADR 0052), in the real shell over the real Quran and the
 * app's own station: its real table, made at build time, and the real start of its loop. Only the sound is not
 * real, and the time is the test's.
 *
 * **The time.** The phone's clock here is the phone's own steady time, counted from a moment the test chose, and
 * the sound runs on that same time. Both stand still until the test lets time pass: a twentieth of a second at each
 * look of a wait, or as much as a step says. So what is on air does not depend on how fast the machine is: the
 * journey begins 75 minutes into سورة البقرة, the second surah of the loop, with آل عمران after it. No connection is
 * used, and the phone's clock is never corrected, unless a journey says that an answer of the server corrected it
 * ([theClockWasCorrected]): until then the radio plays and the Mushaf page lights no ayah.
 *
 * **The sound** is every surah as ayahs of ten minutes, so the ayah on air is البقرة ٨ from the 70th minute to the
 * 80th, and the ninth after it. Both are on the Mushaf's third page; the surah begins on the second. The journey
 * that turns pages with the air makes its ayahs five minutes long, so that the ends of the third and the fourth
 * page (the surah's ayahs 16 and 24) are on air inside البقرة's own 130 minutes.
 *
 * **The lit ayah** is read from the picture of the screen itself: the band behind a recited ayah has a colour of
 * its own on the page ([litBand]).
 *
 * **What is counted** is read with the minutes left out where a slow machine could change them: a wait lets time
 * pass, so a listening of a few seconds may be counted as longer than a minute. The timer's journey, whose minutes
 * are far from a bucket's edge, reads them.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE) // the frame of the Mushaf's pages is drawn into a picture
class RadioJourneyTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val sound = Sound()
    private val recitations = Recitations()
    private val sent = RecordingSink()

    private val clock = object : AppClock {
        private val began = SystemClock.elapsedRealtime()
        override val timeZone: TimeZone = TimeZone.of("Asia/Amman")
        override fun now(): Instant = Instant.fromEpochMilliseconds(ON_AIR_MS + SystemClock.elapsedRealtime() - began)
    }

    /** A phone on mobile data, and connected. */
    private val connected = object : NetworkInfo {
        override fun metered() = true
    }

    private val radio: Radio get() = GlobalContext.get().get()
    private val listening: Listening get() = GlobalContext.get().get()

    /** What was counted for the radio, in order, with the minutes of a stop left out. */
    private val counted: List<String>
        get() = sent.events.filter { it.startsWith("radio_") }.map { it.replace(MINUTES, "minutes_bucket=…") }

    @Before
    fun open() {
        val app = RuntimeEnvironment.getApplication()
        startKoin {
            modules(
                appModules + module {
                    single<Context> { app }
                    single<AppClock> { clock }
                    single<AnalyticsSink> { sent }
                    // The app's own players, over a sound that needs no connection and an engine that makes none.
                    single<RecitationSource> { recitations }
                    single<AudioEngine> { sound }
                    single<NetworkInfo> { connected }
                },
            )
        }
        WorkManagerTestInitHelper.initializeTestWorkManager(app, WorkManagerSetup.configuration())
        compose.setContent { App() }
        runBlocking { GlobalContext.get().get<PrepareQuran>()() }
    }

    @After
    fun close() = stopKoin()

    // ---- The journey the task names

    @Test
    fun the_radio_is_played_on_its_card_opened_stopped_played_again_and_the_mushaf_opens_at_the_ayah_on_air() {
        dhikrOpensFromTheMainPage()
        theDialOnTheCardPlaysInPlace()
        theCardsWordsOpenTheRadiosPage()
        stopEndsItAndPlayJoinsThePresent()
        theMushafOpensAtTheAyahOnAirAndTheRadioPlaysOn()

        // Back: the radio's page again, still on air; and on the main page its dock.
        back()
        see(RADIO_PAGE)
        see(PAGE_ON_AIR)
        assertFalse(radioDockShows(), "the radio's page holds the dial: no dock")
        home()
        wait { radioDockShows() }
        assertEquals(
            listOf("radio_play{from=dhikr}", STOPPED_BY_THE_PERSON, "radio_play{from=radio}", "radio_open_surah{}"),
            counted,
            "each sent once, and nothing of the surah, the ayah or the station in any",
        )
    }

    /** The main page's row is open: it has no lock, says no «قريبًا», and opens ذِكر, where nothing plays yet. */
    private fun dhikrOpensFromTheMainPage() {
        see(DHIKR)
        // A screen reader is told the row's name and nothing of its state: nothing on the main page is closed.
        compose.onNode(hasText(DHIKR)).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))
        tap(DHIKR)
        see(DHIKR_PAGE)
        see(PRESS_TO_LISTEN)
        assertEquals(RadioState.Off, radio.state.value)
        assertFalse(radioDockShows(), "nothing plays: no dock")
        assertEquals(emptyList(), counted)
    }

    /** The dial on the card plays in place: the card says what is on air, and the page stays. */
    private fun theDialOnTheCardPlaysInPlace() {
        tapSaid(PLAY)
        see(CARD_ON_AIR)
        see(DHIKR_PAGE)
        assertEquals(RadioState.Playing(STATION_ID, RadioOnAir(surah = 2, next = 3)), radio.state.value)
        assertTrue(sound.playing)
        assertEquals("https://audio.invalid/2.mp3", sound.loaded, "the surah on air, not the first")
        assertTrue(sound.at() in MINUTE * 75..MINUTE * 80, "joined where the air is: ${sound.at()} ms in")
        assertEquals(listOf("radio_play{from=dhikr}"), counted)
        assertFalse(radioDockShows(), "the card's dial is the page's control: no dock on ذِكر")
        assertEquals(1, compose.onAllNodes(hasContentDescription(STOP)).fetchSemanticsNodes().size, "one stop")
    }

    /** A press on the card's words opens the radio's own page, with the line on air and the one after it. */
    private fun theCardsWordsOpenTheRadiosPage() {
        compose.onNode(hasText(RADIO_CARD) and hasText(STATION_NAME)).performSemanticsAction(SemanticsActions.OnClick)
        see(RADIO_PAGE)
        see(PAGE_ON_AIR)
        see(NEXT)
        listOf("المحطة", STATION_NAME, "مؤقت النوم", "مطفأ", OPEN_SURAH).forEach(::see)
        assertTrue(sound.playing, "opening the page does not touch the sound")
        assertFalse(radioDockShows(), "the radio's page holds the dial: no dock")
        assertEquals(1, compose.onAllNodes(hasContentDescription(STOP)).fetchSemanticsNodes().size, "one stop")
    }

    /**
     * Stop. A radio has no pause: the engine is emptied and the lines go. Three minutes of silence, then play: it
     * joins the present, not the place where it stopped.
     */
    private fun stopEndsItAndPlayJoinsThePresent() {
        stopOnThePage()
        see(PRESS_TO_LISTEN)
        gone(PAGE_ON_AIR)
        gone(NEXT)
        assertEquals(RadioState.Off, radio.state.value)
        wait { sound.stops == 1 && !sound.playing }
        assertEquals(listOf("radio_play{from=dhikr}", STOPPED_BY_THE_PERSON), counted)

        val stoppedAt = sound.at()
        letPass(3 * MINUTE)
        tapSaid(PLAY)
        see(PAGE_ON_AIR)
        assertTrue(sound.at() >= stoppedAt + 3 * MINUTE, "it joined the present: ${sound.at()} after $stoppedAt")
        assertEquals("radio_play{from=radio}", counted.last(), "counted from the page that started it")
    }

    /**
     * «افتح السورة التي تُتلى»: the Mushaf opens at the ayah on air, in البقرة's eighth or ninth ayah, which is on
     * the third page; the surah's own beginning is on the second. The radio plays on: the reader started no
     * recitation by being opened. The slot of its player bar holds the radio's dock, the page's one control of the
     * radio. This phone's clock was never corrected, and the page still lights the ayah this phone sounds.
     */
    private fun theMushafOpensAtTheAyahOnAirAndTheRadioPlaysOn() {
        tap(OPEN_SURAH)
        // The test phone is on mobile data, so the reader asks once about the Mushaf's own fonts.
        tap(WIFI_ONLY)
        gone(WIFI_ONLY)
        see(OF_ALL)
        see("سورة البقرة")
        see(THIRD_PAGE)
        assertFalse(shows("الصفحة ٢"), "at the ayah on air, not at the surah's beginning")
        assertTrue(radio.state.value is RadioState.Playing && sound.playing)
        assertFalse(listening.state.value.active)
        assertFalse(shows(CLOSE_PLAYER), "the reader has no player bar for the radio")
        wait { radioDockShows() }
        assertEquals(1, compose.onAllNodes(hasContentDescription(STOP)).fetchSemanticsNodes().size, "one stop")
        // This phone's clock was never corrected by a server. The ayah it sounds is lit all the same: it is what the
        // person hears (0.14.0 lit nothing here, which is what the owner saw on his phone on 26 December 2026).
        wait { runBlocking { radio.ayahOnAir.first() } != null }
        wait { litBand() != null }
        assertEquals(1, counted.count { it == "radio_open_surah{}" })
    }

    // ---- The radio on the Mushaf page

    @Test
    fun in_the_reader_the_ayah_on_air_is_lit_moves_with_the_air_and_turns_the_page_and_listen_stops_the_radio() {
        // Ayahs of five minutes here, so that the ends of two pages are on air inside البقرة's own time: its ayah
        // 16, the last of the Mushaf's third page, from the 75th minute to the 80th.
        recitations.ayahMs = 5 * MINUTE
        assertEquals(
            listOf(3, 4, 4, 5),
            listOf(16, 17, 24, 25).map { runBlocking { listening.pageOf(AyahKey(2, it)) } },
            "the Mushaf's own pages, which this journey stands on",
        )
        theClockWasCorrected()
        playOnTheCard()
        theMushafOpensWithTheDockAndTheAyahOnAirLit()
        theLightMovesWithTheAirAndThePageTurnsAtItsEnd()
        aPageTurnedByHandStaysAndFollowingIsTakenUpAgain()
        listenOnAnAyahStopsTheRadio()
    }

    /** «افتح السورة التي تُتلى»: the radio's dock has the player bar's slot, and the ayah on air is lit: البقرة ١٦. */
    private fun theMushafOpensWithTheDockAndTheAyahOnAirLit() {
        compose.onNode(hasText(RADIO_CARD) and hasText(STATION_NAME)).performSemanticsAction(SemanticsActions.OnClick)
        tap(OPEN_SURAH)
        tap(WIFI_ONLY)
        gone(WIFI_ONLY)
        see(THIRD_PAGE)
        wait { radioDockShows() }
        assertFalse(shows(CLOSE_PLAYER), "no player bar: the slot is the dock's")
        assertEquals(1, compose.onAllNodes(hasContentDescription(STOP)).fetchSemanticsNodes().size, "one stop")
        wait { onAir() == AyahKey(2, 16) }
        theLitBand("the ayah on air is lit")
    }

    /**
     * Six minutes on, the air is in ayah 17, which opens the next page: the reader turns with it. Five minutes
     * more, the next ayah, further down the same page: the light moved with the air.
     */
    private fun theLightMovesWithTheAirAndThePageTurnsAtItsEnd() {
        letPass(6 * MINUTE)
        assertEquals(AyahKey(2, 17), onAir())
        see(FOURTH_PAGE)
        gone(THIRD_PAGE)
        val first = theLitBand("lit on the page the reader turned to")
        assertTrue(radioDockShows(), "the dock stays under every page")

        letPass(5 * MINUTE)
        assertEquals(AyahKey(2, 18), onAir())
        val second = theLitBand()
        assertTrue(second.first > first.first, "ayah 18 begins under ayah 17: $second, $first")
        see(FOURTH_PAGE)
    }

    /**
     * The person turns the page by hand, to read on: the reader stays there, whatever is on air, and nothing on
     * that page is lit. Back on the page of the ayah on air, the reader follows again: at the page's end it turns
     * by itself.
     */
    private fun aPageTurnedByHandStaysAndFollowingIsTakenUpAgain() {
        turnThePage(forward = true)
        see(FIFTH_PAGE)
        letPass(5 * MINUTE)
        assertEquals(AyahKey(2, 19), onAir())
        see(FIFTH_PAGE)
        noBandIsLit("the ayah on air is on the page before")
        assertTrue(radio.state.value is RadioState.Playing && sound.playing)

        turnThePage(forward = false)
        see(FOURTH_PAGE)
        theLitBand()
        letPass(25 * MINUTE)
        assertEquals(AyahKey(2, 24), onAir(), "the last ayah of the fourth page")
        see(FOURTH_PAGE)
        letPass(5 * MINUTE)
        assertEquals(AyahKey(2, 25), onAir())
        see(FIFTH_PAGE)
        gone(FOURTH_PAGE)
        theLitBand()
    }

    /** «استمع» on an ayah of the page: a recitation, which stops the radio. Its bar takes the slot. */
    private fun listenOnAnAyahStopsTheRadio() {
        val ayah = hasContentDescription("البقرة ، الآية ٢٦،", substring = true)
        wait { compose.onAllNodes(ayah).fetchSemanticsNodes().size == 1 }
        compose.onNode(ayah).performSemanticsAction(SemanticsActions.OnClick)
        tap("استمع")
        see(CLOSE_PLAYER)
        assertEquals(RadioState.Off, radio.state.value)
        assertFalse(radioDockShows(), "the radio's dock went with it")
        assertFalse(shows(STOP))
        wait { listening.state.value.active && sound.playing }
        assertEquals(AyahKey(2, 26), listening.state.value.current)
        assertNull(onAir(), "a radio that is off has no ayah on air here")
        assertEquals(listOf("radio_play{from=dhikr}", "radio_open_surah{}", GAVE_WAY), counted)
    }

    @Test
    fun the_radios_dock_in_a_reader_opened_elsewhere_opens_the_radios_page_and_its_stop_ends_the_radio() {
        theClockWasCorrected()
        playOnTheCard()
        home()
        tap(QURAN)
        tap(FIRST_SURAH)
        tap(WIFI_ONLY)
        gone(WIFI_ONLY)
        see(OF_ALL)
        see(FIRST_PAGE)

        // The dock is the reader's own here, in its player bar's slot; the shell draws none under it.
        wait { radioDockShows() }
        assertEquals(1, compose.onAllNodes(dockWords).fetchSemanticsNodes().size, "one dock")
        assertEquals(1, compose.onAllNodes(hasContentDescription(STOP)).fetchSemanticsNodes().size, "one stop")
        // The air is on the third page. A reader opened elsewhere lights nothing here and is not pulled there.
        noBandIsLit()
        letPass(6 * MINUTE)
        assertEquals(AyahKey(2, 9), onAir())
        see(FIRST_PAGE)

        // A tap on its words opens the radio's own page over the reader, counted as reached through the dock;
        // Back returns to the page.
        compose.onNode(dockWords).performClick()
        see(RADIO_PAGE)
        assertEquals("screen_view{screen_name=radio, from=dock}", sent.events.last { it.startsWith("screen_view") })
        assertFalse(radioDockShows(), "the radio's page holds the dial: no dock")
        back()
        see(FIRST_PAGE)
        wait { radioDockShows() }

        // Its stop ends the radio. The dock goes, and the page stays.
        tapSaid(STOP)
        wait { !radioDockShows() }
        gone(STOP)
        assertEquals(RadioState.Off, radio.state.value)
        wait { sound.stops == 1 && !sound.playing }
        see(FIRST_PAGE)
        assertFalse(shows(CLOSE_PLAYER))
        assertEquals(listOf("radio_play{from=dhikr}", STOPPED_BY_THE_PERSON), counted)
    }

    // ---- One sound

    @Test
    fun a_recitation_started_in_the_reader_stops_the_radio_which_is_counted_once_and_does_not_come_back() {
        playOnTheCard()
        home()
        assertTrue(radioDockShows())

        // Into the reader, an ayah of the first page, «استمع».
        tap(QURAN)
        tap(FIRST_SURAH)
        tap(WIFI_ONLY)
        gone(WIFI_ONLY)
        see(OF_ALL)
        assertTrue(radio.state.value is RadioState.Playing, "reading does not stop the radio")
        val ayah = hasContentDescription("$FIRST_SURAH ، الآية ٢،", substring = true)
        wait { compose.onAllNodes(ayah).fetchSemanticsNodes().size == 1 }
        compose.onNode(ayah).performSemanticsAction(SemanticsActions.OnClick)
        tap("استمع")

        // The radio is off at the tap; the reader's bar is the recitation's.
        see(CLOSE_PLAYER)
        assertEquals(RadioState.Off, radio.state.value)
        wait { listening.state.value.active && sound.playing }
        assertEquals("https://audio.invalid/1.mp3", sound.loaded)
        assertEquals(
            listOf("radio_play{from=dhikr}", GAVE_WAY),
            counted,
        )

        // On the main page the dock is the recitation's, and the radio's is gone. On ذِكر the card is stopped.
        home()
        see(RECITATION_DOCK)
        assertFalse(radioDockShows())
        tap(DHIKR)
        see(PRESS_TO_LISTEN)
        assertFalse(shows(STOP), "nothing of the radio is left to stop")

        // And the reverse: the radio started here ends the recitation.
        tapSaid(PLAY)
        see(CARD_ON_AIR)
        assertFalse(listening.state.value.active, "the recitation gave way to the radio")
        assertEquals(
            listOf("audio_stop{minutes_bucket=…, reason=other_sound}"),
            sent.events.filter { it.startsWith("audio_stop") }.map { it.replace(MINUTES, "minutes_bucket=…") },
        )
        assertEquals(1, counted.count { it.startsWith("radio_stop") }, "the radio's stop was counted once")
    }

    // ---- The stations (R2, ADR 0077)

    @Test
    fun another_station_is_chosen_on_the_radios_page_heard_at_once_and_named_by_the_dock() {
        // The clock is corrected already: a station's surah then asks no host for the time.
        theClockWasCorrected()
        playOnTheCard()
        compose.onNode(hasText(RADIO_CARD) and hasText(STATION_NAME)).performSemanticsAction(SemanticsActions.OnClick)
        see(RADIO_PAGE)
        tap("المحطة")
        see("المحطات")
        compose.onNode(hasText(OTHER_STATION) and isSelectable()).performClick()
        wait { (radio.state.value as? RadioState.Playing)?.station == "muhammad-ayyub" }
        assertTrue(sound.loaded.orEmpty().contains("mp3quran.net"), "their own recitation is what sounds")
        home()
        wait { shows(OTHER_STATION) }
        gone(STATION_NAME)
        assertEquals(listOf("radio_play{from=dhikr}"), counted, "one listening, and nothing of the station")
    }

    // ---- The dock

    @Test
    fun the_dock_on_the_main_page_says_the_station_and_the_surah_on_air_opens_the_radio_and_stops_it() {
        playOnTheCard()
        home()
        wait { radioDockShows() }
        see(STOP)

        // A tap on its words opens the radio's own page, counted as reached through the dock. The dock is not on
        // that page, which has the dial; it is there again on the main page.
        compose.onNode(dockWords).performClick()
        see(RADIO_PAGE)
        assertEquals("screen_view{screen_name=radio, from=dock}", sent.events.last { it.startsWith("screen_view") })
        assertFalse(radioDockShows(), "the radio's page holds the dial: no dock")
        back()
        see(MAIN_PAGE)
        wait { radioDockShows() }

        // Its stop ends the radio, and the dock goes.
        tapSaid(STOP)
        wait { !radioDockShows() }
        gone(STOP)
        assertEquals(RadioState.Off, radio.state.value)
        wait { sound.stops == 1 && !sound.playing }
        assertEquals(listOf("radio_play{from=dhikr}", STOPPED_BY_THE_PERSON), counted)

        // It does not come back with the next page.
        tap(DHIKR)
        see(PRESS_TO_LISTEN)
        assertFalse(radioDockShows())
        assertEquals(1, counted.count { it.startsWith("radio_stop") })
    }

    // ---- The timer

    @Test
    fun the_radios_timer_is_chosen_on_its_page_counts_down_and_stops_it_at_the_ayahs_end() {
        playOnTheCard()
        compose.onNode(hasText(RADIO_CARD) and hasText(STATION_NAME)).performSemanticsAction(SemanticsActions.OnClick)
        see(RADIO_PAGE)
        // The row opens the radio's settings, where the timer is chosen. The sheet stays, and says the time left
        // as the row does; Back closes it, and the page is still the radio's.
        tap("مؤقت النوم")
        see(SETTINGS)
        tap("١٥ د")
        see("بقيت ١٥ دقيقة")
        back()
        gone("ساعة")
        see(RADIO_PAGE)
        see("بقيت ١٥ دقيقة")
        letPass(10 * MINUTE)
        see("بقيت ٥ دقائق")
        assertTrue(radio.state.value is RadioState.Playing)

        // The time runs out a little past the 90th minute of the surah, in its tenth ayah, which is heard to its
        // end at the 100th minute; the row says so meanwhile.
        letPass(6 * MINUTE)
        see("حتى نهاية الآية")
        assertTrue(radio.state.value is RadioState.Playing && sound.playing, "the ayah on air is heard out")
        letPass(10 * MINUTE)
        see(PRESS_TO_LISTEN)
        assertEquals(RadioState.Off, radio.state.value)
        assertFalse(sound.playing)
        val end = 100 * MINUTE
        assertTrue(sound.stoppedAt in end..end + SECOND, "it stopped at the ayah's end: ${sound.stoppedAt} ms")
        assertEquals(
            "radio_stop{minutes_bucket=15-45, reason=sleep_timer}",
            sent.events.last { it.startsWith("radio_stop") },
            "some twenty-five minutes sounded",
        )
        // The choice is kept for the next listening, and the row says it.
        see("١٥ د")
    }

    // ---- The settings (R3)

    @Test
    fun the_gear_opens_the_settings_and_with_the_switch_on_opening_dhikr_starts_the_radio_but_not_over_a_recitation() {
        tap(DHIKR)
        see(PRESS_TO_LISTEN)
        compose.onNode(hasText(RADIO_CARD) and hasText(STATION_NAME)).performSemanticsAction(SemanticsActions.OnClick)
        see(RADIO_PAGE)

        // The gear opens the sheet: the timer's four segments and the one switch that does something today.
        tapSaid(SETTINGS)
        listOf("مطفأ", "١٥ د", "٣٠ د", "ساعة", AUTOPLAY, "تكمل آخر محطة").forEach(::see)
        listOf("أوقفها عند بدء البث", "توفير البيانات", "أظهرها على شاشة القفل").forEach { assertFalse(shows(it), it) }
        tap(AUTOPLAY)
        wait { AUTOPLAY_ON in sent.events }
        assertEquals(RadioState.Off, radio.state.value, "turning the switch on starts nothing")

        // Back closes the sheet; Back again returns to ذِكر, which is not an opening of it: nothing starts.
        back()
        gone(AUTOPLAY)
        see(RADIO_PAGE)
        back()
        see(DHIKR_PAGE)
        letPass(SECOND)
        assertEquals(RadioState.Off, radio.state.value)
        assertEquals(emptyList(), counted)

        // Opened from the main page, ذِكر starts the radio by itself, where the air is.
        home()
        tap(DHIKR)
        see(CARD_ON_AIR)
        wait { radio.state.value is RadioState.Playing && sound.playing }
        assertEquals("https://audio.invalid/2.mp3", sound.loaded)
        assertTrue(sound.at() in MINUTE * 75..MINUTE * 80, "joined where the air is: ${sound.at()} ms in")
        assertEquals(listOf("radio_play{from=dhikr}"), counted)

        // Its dial stops it, and it stays stopped on this page.
        tapSaid(STOP)
        see(PRESS_TO_LISTEN)
        letPass(SECOND)
        assertEquals(RadioState.Off, radio.state.value)

        // A recitation under way: opening ذِكر starts nothing over it, and the recitation goes on.
        home()
        tap(QURAN)
        tap(FIRST_SURAH)
        tap(WIFI_ONLY)
        gone(WIFI_ONLY)
        see(OF_ALL)
        val ayah = hasContentDescription("$FIRST_SURAH ، الآية ٢،", substring = true)
        wait { compose.onAllNodes(ayah).fetchSemanticsNodes().size == 1 }
        compose.onNode(ayah).performSemanticsAction(SemanticsActions.OnClick)
        tap("استمع")
        see(CLOSE_PLAYER)
        wait { listening.state.value.active && sound.playing }
        home()
        tap(DHIKR)
        see(PRESS_TO_LISTEN)
        letPass(SECOND)
        assertEquals(RadioState.Off, radio.state.value, "a start nobody pressed stops nothing")
        assertTrue(listening.state.value.active && sound.playing, "the recitation plays on")
        assertEquals("https://audio.invalid/1.mp3", sound.loaded)
        assertEquals(1, counted.count { it.startsWith("radio_play") }, "nothing more was counted for the radio")
        assertEquals(1, sent.events.count { it.startsWith("setting_change") }, "the switch was counted once")
    }

    // ---- Helpers

    /** From the main page to ذِكر, and the dial on the radio's card: the radio is on air. */
    private fun playOnTheCard() {
        tap(DHIKR)
        see(PRESS_TO_LISTEN)
        tapSaid(PLAY)
        see(CARD_ON_AIR)
        wait { radio.state.value is RadioState.Playing && sound.playing }
    }

    /** On the radio's own page the dial is what stops it. */
    private fun stopOnThePage() {
        see(STOP)
        compose.onAllNodes(hasContentDescription(STOP)).onFirst().performClick()
        compose.waitForIdle()
    }

    /**
     * An answer of the `recitation` function came, and its own time is the time the phone's clock says: from now
     * on the radio's clock is a corrected one (ADR 0052, "Whose clock"), and nothing jumps.
     */
    private fun theClockWasCorrected() {
        val corrected = GlobalContext.get().get<CorrectedClock>()
        corrected.learn(clock.now())
        assertTrue(corrected.corrected)
    }

    /** The ayah the radio says is on air, as the Mushaf page is told it; null while it is not known. */
    private fun onAir(): AyahKey? = runBlocking { radio.ayahOnAir.first() }

    /**
     * Where a lit ayah's band is on the screen, from its first row to its last, read from the picture of the screen
     * itself; null when no ayah is lit. The band's colour is the page's own for a recited ayah
     * (`mushafPage.recited`), and nothing else on the reader's screen has it.
     */
    /**
     * The lit band, waited for: the page is drawn a moment after the radio says its ayah, and on a loaded machine
     * that moment is long. Reading the picture once, straight after, failed five whole checks on 26 December 2026.
     */
    private fun theLitBand(why: String = "an ayah is lit"): IntRange {
        var band: IntRange? = null
        compose.waitUntil(WAIT) { litBand().also { band = it } != null }
        return assertNotNull(band, why)
    }

    /** No band, waited for, for the same reason. */
    private fun noBandIsLit(why: String = "no ayah is lit") {
        compose.waitUntil(WAIT) { litBand() == null }
        assertNull(litBand(), why)
    }

    private fun litBand(): IntRange? {
        compose.waitForIdle()
        val picture = compose.onAllNodes(isRoot()).onFirst().captureToImage().toPixelMap()
        val band = MushafPapers.light.recited.toArgb()
        val rows = (0 until picture.height).filter { y ->
            (0 until picture.width step BAND_STEP).count { x -> picture[x, y].toArgb() == band } >= BAND_LEAST
        }
        return if (rows.isEmpty()) null else rows.first()..rows.last()
    }

    /** A swipe over the page, as a hand turns it. The Mushaf opens right to left: the next page comes from the left. */
    private fun turnThePage(forward: Boolean) {
        compose.onAllNodes(isRoot()).onFirst().performTouchInput { if (forward) swipeRight() else swipeLeft() }
        compose.waitForIdle()
    }

    private val dockWords: SemanticsMatcher = hasText(STATION_NAME) and hasText(PAGE_ON_AIR)

    /** The radio's dock, by its words, which are one thing to press: the station over the line on air. */
    private fun radioDockShows(): Boolean {
        compose.waitForIdle()
        return compose.onAllNodes(dockWords).fetchSemanticsNodes().isNotEmpty()
    }

    /** Lets [ms] of the phone's time pass, with every look the radio takes in them. */
    private fun letPass(ms: Long) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
        compose.waitForIdle()
    }

    /** Waits, letting a twentieth of a second of the phone's time pass at each look. */
    private fun wait(done: () -> Boolean) = compose.waitUntil(WAIT) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(LOOK_MS))
        done()
    }

    private fun saying(label: String): SemanticsMatcher = hasText(label) or hasContentDescription(label)

    private fun shows(label: String): Boolean = compose.onAllNodes(saying(label)).fetchSemanticsNodes().isNotEmpty()

    private fun see(label: String) = wait { shows(label) }

    private fun gone(label: String) = wait { !shows(label) }

    private fun tap(label: String) {
        see(label)
        compose.onNode(hasText(label)).performClick()
        compose.waitForIdle()
    }

    /** A press on a control that has no words: by what a screen reader hears. */
    private fun tapSaid(label: String) {
        see(label)
        compose.onAllNodes(hasContentDescription(label)).onFirst().performClick()
        compose.waitForIdle()
    }

    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    /** Back, press by press, until the main page. */
    private fun home() {
        var presses = 0
        while (!shows(MAIN_PAGE)) {
            assertTrue(presses++ < MOST_PRESSES, "Back did not lead to the main page")
            back()
        }
        see(QURAN)
    }

    /**
     * An engine with no sound, whose place runs with the phone's steady time while it plays, as a real engine's
     * does. It stands still while the test lets no time pass.
     */
    private class Sound : AudioEngine {
        @Volatile var playing = false

        @Volatile var stops = 0

        @Volatile var loaded: String? = null

        /** Where it was when it was last emptied. */
        @Volatile var stoppedAt = 0L
        private var ms = 0L
        private var seen = SystemClock.elapsedRealtime()

        private fun run() {
            val now = SystemClock.elapsedRealtime()
            if (playing) ms += now - seen
            seen = now
        }

        fun at(): Long {
            run()
            return ms
        }

        override suspend fun load(url: String, title: String, reciter: Reciter) {
            loaded = url
            ms = 0
        }
        override suspend fun play() {
            run()
            playing = true
        }
        override suspend fun pause() {
            run()
            playing = false
        }
        override suspend fun seekTo(ms: Long) {
            run()
            this.ms = ms
        }
        override suspend fun setSpeed(speed: Float) = Unit
        override suspend fun position(): EnginePosition {
            run()
            return EnginePosition(ms, playing, sounding = playing, ended = false)
        }
        override suspend fun stop() {
            run()
            stoppedAt = ms
            playing = false
            stops++
        }
    }

    /** Every surah as ayahs of ten minutes, or of [ayahMs] when a journey says so: nothing is fetched. */
    private class Recitations : RecitationSource {
        @Volatile var ayahMs = TEN_MINUTES

        override suspend fun surah(surah: Int): AppResult<SurahRecitation> {
            val ayahs = (1..AYAHS).map { AyahTiming(AyahKey(surah, it), (it - 1) * ayahMs, it * ayahMs) }
            return AppResult.Success(SurahRecitation(surah, "https://audio.invalid/$surah.mp3", ayahs))
        }
    }

    private companion object {
        const val SECOND = 1_000L
        const val MINUTE = 60_000L
        const val TEN_MINUTES = 10 * MINUTE
        const val AYAHS = 40

        /** How much of the phone's time a look of a wait lets pass: half of what is between two looks of the radio. */
        const val LOOK_MS = 50L

        /** A stop's minutes, which a wait on a slow machine could move across a bucket's edge. */
        val MINUTES = Regex("minutes_bucket=[^,]+")
        const val STOPPED_BY_THE_PERSON = "radio_stop{minutes_bucket=…, reason=user}"
        const val GAVE_WAY = "radio_stop{minutes_bucket=…, reason=other_sound}"

        /**
         * The moment the journey begins: 26 December 2026, 01:15:52 UTC. It is the start of the app's loop, 339
         * whole loops of 91,497,314 ms, the 63 seconds of the first surah, and 75 minutes: so سورة البقرة is on air,
         * 75 minutes in. The loop's length and the first surah's are the app's table's, which `RadioRealTableTest`
         * holds to the reciter's timings; were either to change, this journey would say another surah.
         */
        const val ON_AIR_MS = LOOP_BEGAN_MS + 339 * 91_497_314L + 63_000L + 75 * MINUTE

        /** The app's one station, by its own code. */
        const val STATION_ID = "ali-jaber"

        const val QURAN = "قُرآن"
        const val DHIKR = "ذِكر"
        const val FIRST_SURAH = "الفاتحة"
        const val WIFI_ONLY = "على Wi-Fi فقط"

        /** The main page's row: only the main page shows it (ذِكر's own page is titled «الذكر»). */
        const val MAIN_PAGE = DHIKR

        const val DHIKR_PAGE = "الذكر"
        const val RADIO_CARD = "القرآن"
        const val STATION_NAME = "علي جابر"
        const val OTHER_STATION = "محمد أيوب"
        const val PRESS_TO_LISTEN = "اضغط للاستماع"
        const val SETTINGS = "إعدادات الإذاعة"
        const val AUTOPLAY = "شغّلها عند فتح ذِكر"
        const val AUTOPLAY_ON = "setting_change{setting=radio_autoplay, value=on}"
        const val PLAY = "شغّل الإذاعة"
        const val STOP = "أوقف الإذاعة"
        const val CARD_ON_AIR = "الآن: سورة البقرة"
        const val RADIO_PAGE = "إذاعة القرآن"
        const val PAGE_ON_AIR = "على الهواء ، الآن: سورة البقرة"
        const val NEXT = "بعدها: سورة آل عمران"
        const val OPEN_SURAH = "افتح السورة التي تُتلى"

        /** The reader: the end of its page bar, the page of the ayah on air, and its player bar's close. */
        const val OF_ALL = "من ٦٠٤"
        const val FIRST_PAGE = "الصفحة ١"
        const val THIRD_PAGE = "الصفحة ٣"
        const val FOURTH_PAGE = "الصفحة ٤"
        const val FIFTH_PAGE = "الصفحة ٥"

        /** Reading the lit band from a picture: every fourth pixel of a row, and how many of them make a band. */
        const val BAND_STEP = 4
        const val BAND_LEAST = 20
        const val CLOSE_PLAYER = "أغلق المشغّل"

        /** The recitation's dock, by the line only it has. */
        const val RECITATION_DOCK = "علي جابر ، تلاوة"

        const val MOST_PRESSES = 8
        const val WAIT = 30_000L
    }
}

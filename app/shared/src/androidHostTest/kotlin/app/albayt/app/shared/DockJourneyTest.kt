package app.albayt.app.shared

import android.content.Context
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTextExactly
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.analytics.AnalyticsSink
import app.albayt.core.audio.AudioEngine
import app.albayt.core.audio.EnginePosition
import app.albayt.core.audio.RecitationSource
import app.albayt.core.common.AppClock
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.data.NotesRepository
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.FindingVisit
import app.albayt.core.domain.Findings
import app.albayt.core.domain.Listening
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.domain.Radio
import app.albayt.core.domain.RootNotes
import app.albayt.core.domain.Studying
import app.albayt.core.live.PartAccess
import app.albayt.core.live.PartId
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahTiming
import app.albayt.core.model.NotePlace
import app.albayt.core.model.RadioState
import app.albayt.core.model.Reciter
import app.albayt.core.model.SoughtWord
import app.albayt.core.model.SoundFailure
import app.albayt.core.model.StudySearch
import app.albayt.core.model.StudyWord
import app.albayt.core.model.SurahRecitation
import app.albayt.core.navigation.AboutKey
import app.albayt.core.navigation.AccountKey
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.navigation.BlockedKey
import app.albayt.core.navigation.ClipKey
import app.albayt.core.navigation.CollectionKey
import app.albayt.core.navigation.DailyHizbsKey
import app.albayt.core.navigation.DailyReadingKey
import app.albayt.core.navigation.DailyTimesKey
import app.albayt.core.navigation.DhikrKey
import app.albayt.core.navigation.DownloadsKey
import app.albayt.core.navigation.FindingAyahsKey
import app.albayt.core.navigation.FindingKey
import app.albayt.core.navigation.HomeKey
import app.albayt.core.navigation.HouseAccountsKey
import app.albayt.core.navigation.HouseAirKey
import app.albayt.core.navigation.HouseChosenKey
import app.albayt.core.navigation.HouseKey
import app.albayt.core.navigation.HousePartsKey
import app.albayt.core.navigation.HousePersonKey
import app.albayt.core.navigation.HouseRecordKey
import app.albayt.core.navigation.HouseRequestKey
import app.albayt.core.navigation.HouseRequestsKey
import app.albayt.core.navigation.HouseSubjectsKey
import app.albayt.core.navigation.IndexDoor
import app.albayt.core.navigation.LiveKey
import app.albayt.core.navigation.LivePlanKey
import app.albayt.core.navigation.LiveScheduleKey
import app.albayt.core.navigation.MoonCrescentKey
import app.albayt.core.navigation.MoonKey
import app.albayt.core.navigation.MoonMomentsKey
import app.albayt.core.navigation.MoonMonthKey
import app.albayt.core.navigation.MoonNowKey
import app.albayt.core.navigation.MoonRemindersKey
import app.albayt.core.navigation.MoonSunKey
import app.albayt.core.navigation.MoonWhyKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.MushafSearchKey
import app.albayt.core.navigation.NoteKey
import app.albayt.core.navigation.PictureKey
import app.albayt.core.navigation.QuranHubKey
import app.albayt.core.navigation.QuranHubTabKey
import app.albayt.core.navigation.RadioKey
import app.albayt.core.navigation.RadioSettingsKey
import app.albayt.core.navigation.ReciteKey
import app.albayt.core.navigation.RecitingRequestKey
import app.albayt.core.navigation.RootNoteKey
import app.albayt.core.navigation.RulesKey
import app.albayt.core.navigation.SettingsAccountNewsKey
import app.albayt.core.navigation.SettingsAppearanceKey
import app.albayt.core.navigation.SettingsKey
import app.albayt.core.navigation.SettingsMoonKey
import app.albayt.core.navigation.SettingsTextFormKey
import app.albayt.core.navigation.SignInKey
import app.albayt.core.navigation.SourcesKey
import app.albayt.core.navigation.StudyAlikeKey
import app.albayt.core.navigation.StudyAyahKey
import app.albayt.core.navigation.StudyBesideKey
import app.albayt.core.navigation.StudyCompareKey
import app.albayt.core.navigation.StudyFoundKey
import app.albayt.core.navigation.StudySearchKey
import app.albayt.core.navigation.StudySearchStartKey
import app.albayt.core.navigation.StudyWalkKey
import app.albayt.core.navigation.StudyWordKey
import app.albayt.core.navigation.WallpaperKey
import app.albayt.core.navigation.WallpapersKey
import app.albayt.core.navigation.WhatWeKeepKey
import app.albayt.core.navigation.appNavSerializersModule
import app.albayt.core.platform.NetworkInfo
import app.albayt.core.realtime.RequestForm
import app.albayt.core.realtime.Voice
import app.albayt.core.realtime.VoiceState
import app.albayt.core.realtime.standInModule
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.LiveScript
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.testing.FakeNetworkInfo
import app.albayt.core.testing.FakeVoice
import app.albayt.core.testing.RecordingSink
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.modules.SerializersModuleCollector
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestName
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
import kotlin.reflect.KClass
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant
import app.albayt.core.model.Sound as OnAir

/**
 * The dock as a person meets it (ADR 0051), in the real shell over the real Quran; only the sound is not real. It is
 * walked once for each sound.
 *
 * **A recitation** is started in the reader. The person then walks to every page of the app: the dock is on the
 * main page and on every page of قُرآن, the reader keeps its own bar, and no other page has it, while the sound goes
 * on: not ذِكر's pages either, which are the radio's place and not the recitation's. On the main page the dock is
 * closed, and with that the recitation is over, playing or paused, and is counted once.
 *
 * **The radio** is started from its card on the ذِكر page. The same walk: its dock is on the main page, and in the
 * reader, which holds it itself in its player bar's slot (docs/specs/screens/reader.md, "The radio on the Mushaf
 * page"). It is not on ذِكر nor on the radio's own page, which hold the radio's dial, as the reader holds the
 * recitation's bar: there the dial is the one control. It is not on قُرآن's other pages. Wherever it is, one control
 * stops the radio and never two. On the main page its stop ends it, and the dock goes. The two docks never show
 * together: starting one sound takes the other's dock away.
 *
 * **A live** is heard from «استمع» on its card on ذِكر (docs/specs/live-heard-beside.md, "The dock"). The same walk:
 * its dock is on the main page, in the reader, which holds it itself, and on the pages of ذِكر that have no control of
 * it: «مواعيد البث», and the radio's page with its settings. It is not on ذِكر, whose card stops it.
 *
 * The pages walked are the keys the app saves and restores ([appNavSerializersModule], which a Konsist test holds to
 * every key there is), and what each page must show is said here key by key ([place]), with no page left to a
 * default: a page added to the app does not compile here until its way and its answer are written.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE) // the frame of the Mushaf's first page is drawn into a picture
@Suppress("TooManyFunctions", "LargeClass") // one walk for each place and each sound
class DockJourneyTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** The test's own name: the walks over the pages of an account say that they need a service. */
    @get:Rule
    val test = TestName()

    /**
     * The stand-in for the service, bound only for the tests whose names say "with_a_service": the pages of an
     * account are reached in no other build (docs/specs/realtime.md, "What is bound"). Every other test walks the
     * app as it is published.
     */
    private val house = StandInHouse()
    private val voice = FakeVoice()

    private val sound = Sound()

    /** A phone on mobile data, as the test phone is: the reader asks once about the Mushaf's own fonts. */
    private val network = FakeNetworkInfo(metered = true)

    /** While it is set, a surah cannot be asked for. */
    @Volatile private var noConnection = false
    private val sent = RecordingSink()

    /** The board's own evening in Amman, held, so the Moon's pages say what `MoonJourneyTest` reads on them. */
    private val evening = object : AppClock {
        override val timeZone: TimeZone = TimeZone.of("Asia/Amman")
        override fun now(): Instant = Instant.parse("2026-12-23T18:41:00Z")
    }

    private val listening: Listening get() = GlobalContext.get().get()
    private val radio: Radio get() = GlobalContext.get().get()

    @Before
    fun open() {
        val app = RuntimeEnvironment.getApplication()
        val service = listOfNotNull(
            standInModule(house, PHONE).takeIf { WITH_A_SERVICE in test.methodName },
            // A sound for a live, bound after the app's own modules as the build that holds one binds it.
            module { single<Voice> { voice } }.takeIf { AND_A_VOICE in test.methodName },
        )
        startKoin {
            modules(
                appModules + service + module {
                    single<Context> { app }
                    single<AppClock> { evening }
                    single<AnalyticsSink> { sent }
                    // The app's own player, over a recitation that needs no connection and an engine with no sound.
                    single<RecitationSource> { Recitations() }
                    single<AudioEngine> { sound }
                    single<NetworkInfo> { network }
                },
            )
        }
        // The shell asks for the page fonts at its start. The work is taken, with the app's own workers, and held:
        // nothing is fetched while the journey walks.
        WorkManagerTestInitHelper.initializeTestWorkManager(app, WorkManagerSetup.configuration())
        compose.setContent { App() }
        // The app prepares القرآن behind its first screen; here it is waited for, however slow the machine.
        runBlocking { GlobalContext.get().get<PrepareQuran>()() }
    }

    @After
    fun close() = stopKoin()

    // ---- Where the dock shows

    @Test
    fun the_keys_walked_are_every_key_the_app_saves() {
        val walked = Walk.entries.flatMap(::pagesOf)
        assertEquals(everyKey().toSet(), walked.toSet())
        assertEquals(walked.size, walked.toSet().size, "no page is walked twice")
        // The list is the app's own, not this test's: it holds pages of every kind.
        listOf(HomeKey, QuranHubKey, MushafKey(), MushafSearchKey(), SettingsKey, MoonKey, MoonRemindersKey)
            .forEach { assertTrue(it in walked, "$it is a page of the app") }
    }

    @Test
    fun the_dock_is_on_the_main_page_and_on_every_page_of_the_quran_and_the_reader_keeps_its_own_bar() {
        // A collection's page is one of قُرآن's: one is made, as «أضف إلى دراسة» makes it, so that its card is there.
        aStudyIsKept()
        // So is the page of a note: one is kept, so that its row is on the shelf.
        runBlocking { GlobalContext.get().get<NotesRepository>().put(NotePlace(1, 2, 2), "ملاحظة") }
        startARecitation()
        walk(Walk.Quran)
    }

    /** docs/specs/screens/shell.md, "The keyboard". */
    @Test
    fun the_dock_stands_on_the_keyboard_over_what_is_written_on_and_takes_no_more_room_with_it() {
        startARecitation()
        tap(QURAN)
        tap(SEARCH)
        compose.waitUntil(WAIT) { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size == 1 }
        compose.onNode(hasSetTextAction()).performTextInput("الصبر")
        see("السورة", part = true)
        fun stands(height: Float): Pair<Rect, Rect> {
            compose.runOnUiThread { compose.activity.keyboard(height) }
            compose.waitForIdle()
            val list = compose.onNode(hasScrollToNodeAction()).fetchSemanticsNode().boundsInRoot
            return list to compose.onNode(hasText(DOCK_LINE)).fetchSemanticsNode().boundsInRoot
        }
        val (results, dock) = stands(0f)
        val (above, risen) = stands(KEYBOARD)
        val up = (KEYBOARD - NAVIGATION_BAR) * compose.activity.resources.displayMetrics.density
        assertEquals(dock.top - up, risen.top, 1f, "the dock stands on the keyboard")
        assertEquals(results.bottom - up, above.bottom, 1f, "and the results end above it")
        assertTrue(above.bottom <= risen.top)
    }

    @Test
    fun the_dock_is_on_no_page_of_حسابي_or_the_settings_and_the_sound_goes_on() {
        startARecitation()
        walk(Walk.Account)
    }

    /**
     * The pages only a build with a service has: حسابي under the sheet «الدخول» for a visitor, then «قواعد البيت» and
     * «صورتك» for a person who is signed in, then «إدارة البيت» and its pages for an owner.
     */
    @Test
    fun the_dock_is_on_no_page_of_an_account_with_a_service_and_the_sound_goes_on() {
        startARecitation()
        walk(Walk.WayIn)
        runBlocking { house.phone(PHONE).signInAs(Cast.sara) }
        walk(Walk.SignedIn)
        becomesAnOwner()
        walk(Walk.Owner)
    }

    /** A live's own page, which a build has only with a service, and only while a live is on air. */
    @Test
    fun the_dock_is_not_on_a_lives_own_page_with_a_service_and_the_sound_goes_on() {
        runBlocking { house.script.stepTo(LiveScript.PLACE_SET) }
        startARecitation()
        walk(Walk.Live)
    }

    /**
     * The reciter's own page of his live, which only a build with a sound for a live has: the check before it begins.
     * It is no place of either sound, and stops none: that is done as the live's own sound is joined.
     */
    @Test
    fun the_dock_is_not_on_a_reciters_page_with_a_service_and_a_voice_and_the_sound_goes_on() {
        aLiveOfHisIsNear()
        startARecitation()
        walk(Walk.Reciter)
    }

    @Test
    fun the_dock_is_on_no_page_of_the_moon_and_the_sound_goes_on() {
        startARecitation()
        // The Moon's other pages open from tonight's page once a city is chosen.
        tap(MOON)
        tap("اختر مدينتك لترى الشروق والغروب")
        tap("عمّان")
        see("غيّر المدينة")
        home()
        walk(Walk.Moon)
    }

    @Test
    fun the_recitations_dock_is_not_on_the_pages_of_dhikr_which_are_the_radios_place_and_the_sound_goes_on() {
        startARecitation()
        walk(Walk.Dhikr)
    }

    // ---- Where the radio's dock shows

    @Test
    fun the_radios_dock_is_on_the_main_page_and_in_the_reader_and_on_no_other_page_of_the_quran() {
        aStudyIsKept()
        runBlocking { GlobalContext.get().get<NotesRepository>().put(NotePlace(1, 2, 2), "ملاحظة") }
        startTheRadio()
        answerAboutTheFonts()
        walkWithTheRadio(Walk.Quran)
    }

    @Test
    fun the_radios_dock_is_not_on_dhikr_nor_on_the_radios_own_page_which_hold_its_dial() {
        startTheRadio()
        walkWithTheRadio(Walk.Dhikr)
    }

    @Test
    fun the_radios_dock_is_on_no_page_of_حسابي_or_the_settings_and_the_sound_goes_on() {
        startTheRadio()
        walkWithTheRadio(Walk.Account)
    }

    @Test
    fun the_radios_dock_is_on_no_page_of_an_account_with_a_service_and_the_sound_goes_on() {
        startTheRadio()
        walkWithTheRadio(Walk.WayIn)
        runBlocking { house.phone(PHONE).signInAs(Cast.sara) }
        walkWithTheRadio(Walk.SignedIn)
        becomesAnOwner()
        walkWithTheRadio(Walk.Owner)
    }

    /** The live has no sound yet, so entering one stops nothing: the radio plays on, and its page has no dock. */
    @Test
    fun the_radios_dock_is_not_on_a_lives_own_page_with_a_service_and_the_sound_goes_on() {
        runBlocking { house.script.stepTo(LiveScript.PLACE_SET) }
        startTheRadio()
        walkWithTheRadio(Walk.Live)
    }

    @Test
    fun the_radios_dock_is_not_on_a_reciters_page_with_a_service_and_a_voice_and_the_sound_goes_on() {
        startTheRadio()
        // After it: whoever holds a role is not counted, and the walk reads that the radio was, once.
        aLiveOfHisIsNear()
        walkWithTheRadio(Walk.Reciter)
    }

    /** The phone is the reciter's, and the live he set is about to begin: his line on ذِكر has «ابدأ». */
    private fun aLiveOfHisIsNear() = runBlocking {
        house.phone(PHONE).signInAs(Cast.reciter)
        house.script.stepTo(LiveScript.ABOUT_TO_BEGIN)
    }

    @Test
    fun the_radios_dock_is_on_no_page_of_the_moon_and_the_sound_goes_on() {
        startTheRadio()
        tap(MOON)
        tap("اختر مدينتك لترى الشروق والغروب")
        tap("عمّان")
        see("غيّر المدينة")
        home()
        walkWithTheRadio(Walk.Moon)
    }

    // ---- Where a live's dock shows

    @Test
    fun a_lives_dock_is_on_the_main_page_and_the_reader_and_no_other_page_of_the_quran_with_a_service_and_a_voice() {
        aStudyIsKept()
        runBlocking { GlobalContext.get().get<NotesRepository>().put(NotePlace(1, 2, 2), "ملاحظة") }
        hearALive()
        answerAboutTheFonts()
        walkWithALive(Walk.Quran)
    }

    @Test
    fun a_lives_dock_is_on_the_pages_of_dhikr_that_have_no_control_of_it_with_a_service_and_a_voice() {
        hearALive()
        walkWithALive(Walk.Dhikr)
        walkWithALive(Walk.WayIn)
    }

    @Test
    fun a_lives_dock_is_on_no_page_of_حسابي_or_the_settings_but_the_radios_with_a_service_and_a_voice() {
        // In a build with a service a visitor's circle says «دخول»: the way of the walk is a signed-in person's.
        runBlocking { house.phone(PHONE).signInAs(Cast.sara) }
        hearALive()
        walkWithALive(Walk.Account)
    }

    @Test
    fun a_lives_dock_is_on_no_page_of_a_signed_in_person_with_a_service_and_a_voice() {
        runBlocking { house.phone(PHONE).signInAs(Cast.sara) }
        hearALive()
        walkWithALive(Walk.SignedIn)
    }

    @Test
    fun a_lives_dock_is_on_no_page_of_an_owner_with_a_service_and_a_voice() {
        runBlocking { house.phone(PHONE).signInAs(Cast.sara) }
        becomesAnOwner()
        hearALive()
        walkWithALive(Walk.Owner)
    }

    @Test
    fun a_lives_dock_is_on_no_page_of_the_moon_with_a_service_and_a_voice() {
        hearALive()
        tap(MOON)
        tap("اختر مدينتك لترى الشروق والغروب")
        tap("عمّان")
        see("غيّر المدينة")
        home()
        walkWithALive(Walk.Moon)
    }

    /** The live's own page and the reciter's have the sound's control at their foot: no walk leads there with one. */
    @Test
    fun a_lives_dock_is_never_on_the_pages_of_a_live() {
        assertFalse(dockShowsOn(OnAir.Live, LiveKey("a")))
        assertFalse(dockShowsOn(OnAir.Live, ReciteKey("a")))
    }

    // ---- One sound, one dock

    @Test
    fun stopping_the_radio_from_its_dock_on_the_main_page_ends_it_takes_the_dock_away_and_is_counted_once() {
        startTheRadio()
        assertTrue(radioDockShows(), "the radio's dock is on the main page")

        tapSaid(STOP_RADIO)
        compose.waitUntil(WAIT) { !radioDockShows() }
        gone(STOP_RADIO)
        assertEquals(RadioState.Off, radio.state.value)
        compose.until(WAIT) { sound.stops == 1 && !sound.playing }
        assertEquals(listOf("radio_play{from=dhikr}"), sent.events.filter { it.startsWith("radio_play") })
        assertEquals(
            listOf("radio_stop{minutes_bucket=0-1, reason=user}"),
            sent.events.filter { it.startsWith("radio_stop") },
            "the person's own stop, counted once",
        )

        // It does not come back with the next page: on ذِكر the card is the stopped card, and nothing stops.
        tap(DHIKR)
        see(PRESS_TO_LISTEN)
        assertFalse(radioDockShows())
        assertFalse(shows(STOP_RADIO), "a stopped radio leaves no stop behind")
        assertEquals(1, sent.events.count { it.startsWith("radio_stop") })
    }

    @Test
    fun the_radio_started_over_a_recitation_takes_the_docks_place_and_a_recitation_takes_it_back() {
        startARecitation()
        assertTrue(dockShows() && !radioDockShows())

        // The radio is started: the recitation is over at the tap, and its dock goes with it.
        startTheRadio()
        assertFalse(listening.state.value.active, "the recitation gave way")
        assertTrue(radioDockShows(), "the radio's dock is on the main page")
        assertFalse(dockShows(), "and the recitation's is not: never the two together")
        assertFalse(shows(CLOSE))
        assertEquals(
            listOf("audio_stop{minutes_bucket=0-1, reason=other_sound}"),
            sent.events.filter { it.startsWith("audio_stop") },
        )

        // A recitation is started in the reader: the radio is off at the tap, and the dock is the recitation's.
        startARecitation(first = false)
        assertEquals(RadioState.Off, radio.state.value)
        assertTrue(dockShows(), "the recitation's dock is back on the main page")
        assertFalse(radioDockShows(), "and the radio's is gone")
        assertFalse(shows(STOP_RADIO))
        assertEquals(
            listOf("radio_stop{minutes_bucket=0-1, reason=other_sound}"),
            sent.events.filter { it.startsWith("radio_stop") },
            "the radio that gave way, counted once",
        )
    }

    // ---- Closing it

    @Test
    fun closing_the_dock_on_the_main_page_ends_the_recitation_and_is_counted_once() {
        startARecitation()
        assertTrue(dockShows(), "the dock is on the main page")
        assertTrue(listening.state.value.playing)

        tapSaid(CLOSE)
        gone(DOCK_LINE)
        gone(CLOSE)
        assertFalse(listening.state.value.active, "the recitation is over")
        compose.until(WAIT) { sound.stops == 1 && !sound.playing }
        assertEquals(listOf("audio_play{mode=ayah}"), sent.events.filter { it.startsWith("audio_play") })
        assertEquals(
            listOf("audio_stop{minutes_bucket=0-1, reason=user}"),
            sent.events.filter { it.startsWith("audio_stop") },
            "the person's own stop, counted once",
        )

        // It does not come back with the next page, and the reader has no bar left either.
        tap(QURAN)
        see(FIRST_SURAH)
        assertFalse(dockShows())
        tap(FIRST_SURAH)
        see(OF_ALL)
        assertFalse(shows(CLOSE), "the reader's player bar went with the recitation")
        assertEquals(1, sent.events.count { it.startsWith("audio_stop") })
    }

    /** docs/specs/screens/listening.md, "A sound that fails": the dock stays, says why, and its play tries again. */
    @Test
    fun a_recitation_whose_sound_fails_keeps_its_dock_which_says_why_and_play_goes_on_from_that_ayah() {
        startARecitation()
        val ayah = listening.state.value.current
        // The connection is lost, and the phone's player gives up on the file: why stands in the line's place.
        sound.lost = true
        see(LOST)
        assertFalse(shows(DOCK_LINE))
        see(PLAY)
        assertEquals(SoundFailure.ConnectionLost to ayah, listening.state.value.let { it.failure to it.current })
        assertEquals(listOf("audio_stop{minutes_bucket=0-1, reason=error}"), sent.events.filter { "audio_stop" in it })
        // A press on the words opens the Mushaf there, and its player bar says the same.
        tap(AYAH)
        see(OF_ALL)
        see(LOST)
        assertTrue(shows(CLOSE) && !shows(DOCK_LINE), "the reader's player bar stays too")
        // Back on the main page the connection is there again, and play goes on from that ayah.
        home()
        sound.lost = false
        tapSaid(PLAY)
        compose.until(WAIT) { listening.state.value.playing && sound.playing }
        gone(LOST)
        see(DOCK_LINE)
        assertEquals(null to ayah, listening.state.value.let { it.failure to it.current })
    }

    /** The same page: with no connection the recitation is held, and goes on with no press when there is one. */
    @Test
    fun a_recitation_that_lost_its_connection_waits_in_its_dock_and_in_its_bar_and_goes_on_by_itself() {
        startARecitation()
        val ayah = listening.state.value.current
        network.connected.value = false
        sound.lost = true
        see(HELD)
        assertFalse(shows(DOCK_LINE) || shows(LOST))
        assertTrue(listening.state.value.playing, "its button is the pause, for as long as it waits")
        assertEquals(emptyList(), sent.events.filter { "audio_stop" in it }, "it is not over")
        tap(AYAH)
        see(OF_ALL)
        see(HELD)
        home()
        sound.lost = false
        network.connected.value = true
        gone(HELD)
        see(DOCK_LINE)
        compose.until(WAIT) { sound.playing }
        assertEquals(null to ayah, listening.state.value.let { it.held to it.current })
        assertEquals(emptyList(), sent.events.filter { "audio_stop" in it }, "one recitation all the while")
    }

    @Test
    fun a_recitation_asked_for_with_no_connection_says_that_it_goes_on_by_itself_and_does() {
        startARecitation()
        network.connected.value = false
        sound.lost = true
        see(HELD)
        // A pause ends the waiting; play then asks for a surah that there is no connection for.
        tapSaid(PAUSE)
        see(LOST)
        noConnection = true
        tapSaid(PLAY)
        see(GOES_ON)
        noConnection = false
        sound.lost = false
        network.connected.value = true
        gone(GOES_ON)
        see(DOCK_LINE)
        compose.until(WAIT) { sound.playing }
    }

    @Test
    fun a_paused_recitation_is_closed_from_the_dock_too() {
        startARecitation()
        tapSaid(PAUSE)
        see(PLAY)
        assertTrue(listening.state.value.active && !listening.state.value.playing, "paused, and still under way")
        assertTrue(dockShows(), "a paused recitation keeps its dock")

        tapSaid(CLOSE)
        gone(DOCK_LINE)
        assertFalse(listening.state.value.active, "the recitation is over")
        compose.until(WAIT) { sound.stops == 1 }
        assertEquals(
            listOf("audio_stop{minutes_bucket=0-1, reason=user}"),
            sent.events.filter { it.startsWith("audio_stop") },
        )
    }

    // ---- The walk

    /** Which of the walks a page is seen on: they are split so that no one of them is long. */
    private enum class Walk {
        Quran,
        Account,
        Moon,
        Dhikr,

        /** A visitor's pages in a build that has a way to sign in. */
        WayIn,

        /** The pages of a person who is signed in. */
        SignedIn,

        /** «إدارة البيت» and its pages, which only an owner has. */
        Owner,

        /** A live's own page, which is there only while a live is on air. */
        Live,

        /** The reciter's page of his own live, in a build that has a sound for one. */
        Reciter,
    }

    /**
     * One press on the way to a page: on what says [label], or on what a screen reader is told [label] of. A thing
     * that holds another button in its middle is pressed [asAScreenReaderDoes], by its own action: the radio's card,
     * whose middle is its dial. A word a card also says among its own is pressed where it stands [alone]: the
     * reciter's «ابدأ» on ذِكر, which the daily reading's card ends with before the reading is begun. An ayah of the
     * page is pressed by [part] of what is said of it: its place, before its words. Of several that say the same, as
     * «الكل» of each list does, the [first] is pressed.
     */
    private data class Step(
        val label: String,
        val scrolledTo: Boolean = false,
        val asAScreenReaderDoes: Boolean = false,
        val alone: Boolean = false,
        val part: Boolean = false,
        val first: Boolean = false,
    )

    /**
     * A page of the app: the [walk] it is seen on, the [way] to it from the main page, [landmark], which only it
     * shows, and whether it has the recitation's [dock], and the [radio]'s: the shell's, by ADR 0051, or the one the
     * reader holds itself while the radio plays. A page with the radio's [dial] holds the radio's own control, and so
     * has no dock for it. [live] is whether it has the dock of a live that is heard beside the app.
     */
    private data class Place(
        val walk: Walk,
        val way: List<Step>,
        val landmark: String,
        val dock: Boolean,
        val radio: Boolean = false,
        val dial: Boolean = false,
        val live: Boolean = false,
    )

    private fun quran(landmark: String, dock: Boolean, vararg way: String) =
        Place(Walk.Quran, way.map(::Step), landmark, dock)

    private fun account(landmark: String, vararg way: Step) = Place(Walk.Account, way.toList(), landmark, dock = false)

    /** A page of a signed-in person, reached from حسابي by a press on each thing that says one of [presses]. */
    private fun signedIn(landmark: String, vararg presses: String) =
        Place(Walk.SignedIn, listOf(Step(ACCOUNT)) + presses.map(::Step), landmark, dock = false)

    private val whatWeKeep = account(
        "ساعدنا بتحسين البيت",
        Step(ACCOUNT),
        Step(SETTINGS),
        Step("ما نحفظه عنك", scrolledTo = true),
    )

    /** Whom the account blocked (A3): the row under «ما نحفظه عنك», for a signed-in person alone. */
    private val blocked = Place(
        walk = Walk.SignedIn,
        way = listOf(Step(ACCOUNT), Step(SETTINGS), Step("المحجوبون", scrolledTo = true)),
        landmark = "من تحجبه في محادثة بث تجده هنا ، ولك أن تلغي الحجب متى شئت.",
        dock = false,
    )

    /** A page of «إدارة البيت», reached from the row on top of الإعدادات by the presses of [way]. */
    private fun owner(landmark: String, vararg way: String) = Place(
        walk = Walk.Owner,
        way = listOf(Step(ACCOUNT), Step(SETTINGS), Step(HOUSE)) + way.map(::Step),
        landmark = landmark,
        dock = false,
    )

    private fun moon(landmark: String, vararg way: String) = Place(Walk.Moon, way.map(::Step), landmark, dock = false)

    /**
     * ADR 0051, page by page, for each sound. The recitation's dock is on the main page and on قُرآن's pages; the
     * reader has its own bar; no other page has it. The radio's is on the main page and in the reader, which draws
     * it in its player bar's slot; ذِكر's two pages have its dial. A live's is on both of those, and on the pages of
     * ذِكر that have no control of it. No `else`: a new page is decided here, for the three, before this compiles.
     */
    @Suppress("CyclomaticComplexMethod", "LongMethod") // one line for each page: the list is the point
    private fun place(key: AppNavKey): Place = when (key) {
        HomeKey -> quran(MAIN_PAGE, dock = true).copy(radio = true, live = true)
        // A widget's doors open the index at a tab; inside the app it is the same page, reached the same way.
        QuranHubKey, is QuranHubTabKey -> quran(FIRST_SURAH, dock = true, QURAN)
        is MushafSearchKey -> quran("بحث متقدم", dock = true, QURAN, SEARCH)
        DownloadsKey -> quran("صفحات المصحف", dock = true, QURAN, "خيارات أخرى", "التنزيلات")
        // A collection opened from the shelf, which is the index's third tab.
        is CollectionKey -> quran("خيارات الدراسة", dock = true, QURAN, "المرجعيات", COLLECTION)
        // «دراسة» is of قُرآن's pages: a word's walk from its row in a study, and from there every place of it; an ayah
        // from the reader, by «ادرس».
        is StudyWalkKey -> quran("خيارات الموضع", dock = true, QURAN, "المرجعيات", COLLECTION, ROOT)
        // The advanced search is of them too: from the shelf's tools, from the simple search, and a kept one run again.
        StudySearchStartKey -> quran(WHAT_TO_GATHER, dock = true, QURAN, "المرجعيات", "بحث متقدم")
        is StudySearchKey -> quran("بأي صورة", dock = true, QURAN, SEARCH, "بحث متقدم")
        is StudyFoundKey -> quran("ترتيب المصحف", dock = true, QURAN, "المرجعيات", "بحث متقدم", KEPT_SEARCH)
        is StudyWordKey ->
            quran(EACH_FORM, dock = true, QURAN, "المرجعيات", COLLECTION, ROOT, "خيارات الموضع", "كل مواضعها")
        // What stands beside a word: «الكل» of its first list, from the form's own page.
        is StudyBesideKey -> quran(BESIDE_IT, dock = true, QURAN).copy(
            way = listOf(QURAN, "المرجعيات", COLLECTION, FORM, "خيارات الموضع", "كل مواضعها", "الجوار").map(::Step) +
                Step("الكل", first = true),
        )
        // What was concluded in a study: its third part, one of them, and the ayahs of the study for it to rest on.
        is FindingKey -> quran("خيارات الخلاصة", dock = true, QURAN, "المرجعيات", COLLECTION, "الخلاصات", FINDING)
        is FindingAyahsKey -> quran(
            "أضف آية من الدراسة",
            dock = true,
            QURAN,
            "المرجعيات",
            COLLECTION,
            "الخلاصات",
            FINDING,
            "أضف آية من الدراسة",
        )
        // The note on a root, from «اللغة» of its word's page.
        is RootNoteKey -> quran("خيارات الملاحظة", dock = true, QURAN).copy(
            way = listOf(QURAN, "المرجعيات", COLLECTION, FORM, "خيارات الموضع", "كل مواضعها", "اللغة").map(::Step) +
                Step(ROOT_NOTE, scrolledTo = true),
        )
        is StudyCompareKey ->
            quran("اكتب كلمتين لتقارن بينهما.", dock = true, QURAN, "المرجعيات", "قارن كلمتين")
        StudyAlikeKey -> quran(
            "كلمات متتابعة تشترك فيها آيات ، الأطول أولًا",
            dock = true,
            QURAN,
            "المرجعيات",
            "الآيات المتشابهة",
        )
        is StudyAyahKey -> quran("السياق", dock = true, QURAN).copy(
            way = listOf(Step(QURAN), Step(FIRST_SURAH), Step("$AYAH،", asAScreenReaderDoes = true, part = true)) +
                listOf("المزيد", "ادرس").map(::Step),
        )
        // A clip, from an ayah's «شارك» in the reader.
        is ClipKey -> quran("اصنع المقطع", dock = false, QURAN).copy(
            way = listOf(Step(QURAN), Step(FIRST_SURAH), Step("$AYAH،", asAScreenReaderDoes = true, part = true)) +
                listOf("شارك", "مقطع فيديو").map(::Step),
        )
        // The page a note is written on, opened from its row on the shelf: one of قُرآن's pages.
        is NoteKey -> quran("خيارات الملاحظة", dock = true, QURAN, "المرجعيات", NOTED)
        // The reader has its own bar for a recitation, and holds the radio's dock, or a live's, in that bar's slot.
        is MushafKey -> quran(OF_ALL, dock = false, QURAN, FIRST_SURAH).copy(radio = true, live = true)
        // ذِكر's pages are the radio's place, not the recitation's. Each holds the radio's dial, so neither has the
        // radio's dock either. The radio's own page opens from the words of its card.
        DhikrKey -> Place(Walk.Dhikr, listOf(Step(DHIKR)), landmark = "تلاوة اليوم", dock = false, dial = true)
        // «تلاوة اليوم», from its card on ذِكر: it holds no control of the radio or of a live, so each has its dock.
        DailyReadingKey -> daily()
        DailyTimesKey, DailyHizbsKey -> dailyTimes(hizbs = key == DailyHizbsKey)
        RadioKey -> Place(
            Walk.Dhikr,
            listOf(Step(DHIKR), Step(RADIO_CARD, asAScreenReaderDoes = true)),
            landmark = "المحطة",
            dock = false,
            dial = true,
            live = true,
        )
        // The radio's page under the sheet of its settings, which the row «الإذاعة» of الإعدادات opens. It is known by
        // the sheet's switch. The page under the sheet holds the radio's dial, so it has no dock for the radio.
        RadioSettingsKey ->
            account(AUTOPLAY, Step(ACCOUNT), Step(SETTINGS), Step(RADIO_ROW)).copy(dial = true, live = true)
        LiveScheduleKey, is LivePlanKey, is LiveKey, is ReciteKey -> livesPlace(key)
        MoonKey -> moon("غيّر المدينة", MOON)
        MoonMonthKey -> moon("الليلة ١٥ ، البدر", MOON, "الشهر")
        MoonCrescentKey -> moon("هلال محرم", MOON, "الهلال القادم")
        MoonMomentsKey -> moon("ما يُرى من مدينتك ، القادم منها", MOON, "لحظات مميزة")
        MoonSunKey -> moon("متى يظهر كلٌّ منهما", MOON, "القمر والشمس")
        MoonWhyKey -> moon("كما يُرى من فوق", MOON, "لماذا يتغيّر")
        MoonNowKey -> moon("أين القمر الآن", MOON, "دلّني")
        // Tonight's page under the reminders' sheet, which the Moon's page of settings opens by the row of the
        // reminders. That row is pressed by its line: its name, «القمر», is the page's own too.
        MoonRemindersKey -> account(
            "كلها متوقفة حتى تشغّلها.",
            Step(ACCOUNT),
            Step(SETTINGS),
            Step(MOON),
            Step("ليلة الهلال ، والبدر ، والخسوف والكسوف", scrolledTo = true),
        )
        AccountKey -> account("عن البيت", Step(ACCOUNT))
        // The pages of an account, which only a build with a service has. A visitor's «دخول» opens حسابي under the
        // sheet of the sign-in; a signed-in person's circle says «حسابي», and the circle of حسابي's head «صورتك».
        SignInKey -> Place(Walk.WayIn, listOf(Step(SIGN_IN)), landmark = "ادخل لتسأل وتشارك", dock = false)
        RulesKey -> signedIn("البيت للقرآن وذكر الله.", RULES)
        PictureKey -> signedIn("حرف اسمك", "صورتك")
        // A member's own request to recite (ADR 0054); its answering is an owner's, in «إدارة البيت».
        RecitingRequestKey -> signedIn("اطلب أن تتلو في البيت", "اطلب أن تتلو")
        HouseKey, HouseAccountsKey, is HousePersonKey, HouseRecordKey -> ownersPlace(key)
        HouseRequestsKey, is HouseRequestKey -> ownersPlace(key)
        HousePartsKey, is HouseChosenKey, HouseSubjectsKey, HouseAirKey -> ownersPlace(key)
        SettingsKey -> account("الخصوصية", Step(ACCOUNT), Step(SETTINGS))
        // The pages of الإعدادات, each known by a choice that only its own page offers.
        SettingsAppearanceKey -> account("فاتح", Step(ACCOUNT), Step(SETTINGS), Step("المظهر"))
        SettingsTextFormKey -> account("نص مشكول", Step(ACCOUNT), Step(SETTINGS), Step("عرض الآيات وأسماء السور"))
        is WallpapersKey -> account("الباب ، داكن", Step(ACCOUNT), Step(SETTINGS), Step(WALLPAPERS))
        is WallpaperKey ->
            account("اجعلها خلفية", Step(ACCOUNT), Step(SETTINGS), Step(WALLPAPERS), Step("الباب ، داكن"))
        SettingsMoonKey -> account("من البدر", Step(ACCOUNT), Step(SETTINGS), Step(MOON))
        // The account's notices on this phone (ADR 0054): a row of الإعدادات for a signed-in person alone.
        SettingsAccountNewsKey -> signedIn("نبّهني على هذا الهاتف", SETTINGS, "أخبار حسابك")
        AboutKey -> account("بيت هادئ للقرآن والذكر. غير ربحي ، بلا إعلانات.", Step(ACCOUNT), Step("عن البيت"))
        SourcesKey -> account(
            "نص القرآن ، وبيانات السور والأجزاء",
            Step(ACCOUNT),
            Step("عن البيت"),
            Step("مصادر النص والصوت"),
        )
        WhatWeKeepKey -> whatWeKeep
        BlockedKey -> blocked
    }

    /**
     * «مواعيد البث», which «الكل» opens from ذِكر's live part: only a build with a service has a way to it. It is a
     * page of ذِكر with no dial of its own, so the radio's dock is there, and a live's; the recitation's is not.
     */
    /**
     * «بث جديد», which an owner, who recites with no other role, opens from the line on ذِكر. It is a page that is
     * written on: neither sound's dock stands over its field and its foot.
     */
    /** The pages of a live: every live, the page that sets one, and a live's own page. */
    private fun livesPlace(key: AppNavKey): Place = when (key) {
        LiveScheduleKey -> everyLive()
        is LivePlanKey -> newLive()
        // His own, from his line: known by its check, since nothing is begun by a walk.
        is ReciteKey ->
            Place(
                Walk.Reciter,
                listOf(Step(DHIKR), Step("ابدأ", alone = true)),
                landmark = "فحص قبل البث",
                dock = false,
            )
        // A live's own page, entered from its card on ذِكر: its foot is the live's, and no dock stands over it.
        else -> Place(Walk.Live, listOf(Step(DHIKR), Step("ادخل البث")), landmark = "يتبع القارئ", dock = false)
    }

    private fun newLive() =
        Place(Walk.Owner, listOf(Step(DHIKR), Step("بث جديد")), landmark = "ماذا ستقرأ؟", dock = false)

    private fun daily() = Place(
        Walk.Dhikr,
        listOf(Step(DHIKR), Step("تلاوة اليوم")),
        // Before the reading is begun the page is its first opening, which only it says.
        landmark = "تغيّر كل هذا متى شئت من أوقات التلاوة.",
        dock = false,
        radio = true,
        live = true,
    )

    /**
     * «أوقات التلاوة», from its row in الإعدادات, and from it the page of the sixty [hizbs]: pages of the reading,
     * with the same two docks.
     */
    private fun dailyTimes(hizbs: Boolean): Place {
        val times = account(
            "التلاوات",
            Step(ACCOUNT),
            Step(SETTINGS),
            Step("تلاوة اليوم"),
        ).copy(radio = true, live = true)
        if (!hizbs) return times
        return times.copy(way = times.way + Step("ابدأ من حزب آخر", scrolledTo = true), landmark = "الجزء ١")
    }

    private fun everyLive() =
        Place(Walk.WayIn, listOf(Step(DHIKR), Step("الكل")), landmark = "مواعيد البث", dock = false)
            .copy(radio = true, live = true)

    /**
     * «إدارة البيت» and its pages (O2 to O8): pages of الإعدادات, for an owner alone, with no dock for either sound.
     * The person whose page is opened is the first of the list, by the full name only an owner is shown.
     */
    private fun ownersPlace(key: AppNavKey): Place = when (key) {
        HouseKey -> owner(HOUSE_ACCOUNTS)
        HouseAccountsKey -> owner("مشرفون عامّون", HOUSE_ACCOUNTS)
        is HousePersonKey -> owner("الدور", HOUSE_ACCOUNTS, "عبد الله الأمين")
        // Its newest line is the one that opened «دراسة» for people, so that they have a page to open.
        HouseRecordKey -> owner("صار قسم «دراسة» لأشخاص", "سجل التغييرات")
        HousePartsKey -> owner("لا أحد بعد ، اخترهم", PARTS)
        is HouseChosenKey -> owner("اختر من الحسابات", PARTS, "لا أحد بعد ، اخترهم")
        HouseSubjectsKey -> owner("يختار السائل واحدًا منها حين يسأل عن آية.", "مواضيع الأسئلة")
        HouseAirKey -> owner("أظهر السطر", "سطر الإعلان")
        HouseRequestsKey -> owner("تنتظر ردًّا", REQUESTS)
        is HouseRequestKey -> owner("اعتذر", REQUESTS, ASKED)
        else -> error("$key is no page of the owner's")
    }

    private fun pagesOf(walk: Walk): List<AppNavKey> = everyKey().filter { place(it).walk == walk }

    /** The person on this phone signs out, and an owner signs in: the main page's circle is then hers. */
    private fun becomesAnOwner() {
        runBlocking {
            val phone = house.phone(PHONE)
            phone.session.signOut()
            phone.signInAs(Cast.owner)
            // A member asked to recite, from a phone of their own: the owner has a request to open.
            val asker = house.phone("asker").also { it.signInAs(Cast.nour) }
            asker.requests.begin()
            asker.requests.write(RequestForm(wouldRecite = ASKED))
            asker.requests.send()
            // And a part of the app is for people, so that the list of them has a page to open.
            phone.house.setPart(STUDY, PartAccess.Closed)
            phone.house.setPart(STUDY, PartAccess.Chosen(emptySet()))
        }
        compose.waitForIdle()
    }

    /** Walks to every page of [walk] from the main page, and back, and reads on each whether the dock is there. */
    private fun walk(walk: Walk) {
        val pages = pagesOf(walk)
        assertTrue(pages.isNotEmpty(), "$walk has pages")
        pages.forEach { key ->
            val place = place(key)
            place.way.forEach(::press)
            see(place.landmark)
            assertEquals(place.dock, dockShows(), "the dock on the page of $key")
            assertFalse(radioDockShows(), "the radio is off: its dock is on no page, the page of $key included")
            if (key is MushafKey) {
                assertTrue(shows(CLOSE), "the reader has its own player bar, with its close")
            } else if (!place.dock) {
                assertFalse(shows(CLOSE), "no control of the player on the page of $key")
            }
            // The sound is the same wherever the person is: nothing but a press stops it.
            assertTrue(listening.state.value.playing && sound.playing, "the sound goes on, on the page of $key")
            assertEquals(0, sound.stops, "nothing stopped the sound on the way to $key")
            home()
        }
        assertEquals(emptyList(), sent.events.filter { it.startsWith("audio_stop") }, "and no stop was counted")
    }

    /**
     * The same walk while the radio plays: on each page of [walk] the radio's dock is there or not as ADR 0051 says,
     * the recitation's is nowhere, and the radio plays on wherever the person is.
     */
    private fun walkWithTheRadio(walk: Walk) {
        val pages = pagesOf(walk)
        assertTrue(pages.isNotEmpty(), "$walk has pages")
        pages.forEach { key ->
            val place = place(key)
            place.way.forEach(::press)
            see(place.landmark)
            assertEquals(place.radio, radioDockShows(), "the radio's dock on the page of $key")
            assertFalse(dockShows(), "no recitation plays: its dock is on no page, the page of $key included")
            // Neither the recitation's dock nor the reader's player bar: the radio's dock has that slot.
            assertFalse(shows(CLOSE), "no control of the recitation on the page of $key")
            // One control stops the radio where there is one, and never two: the dock's, or the page's own dial.
            // In the reader that is the dock the reader draws: the shell adds none under it.
            val stops = compose.onAllNodes(hasContentDescription(STOP_RADIO)).fetchSemanticsNodes().size
            assertEquals(if (place.radio || place.dial) 1 else 0, stops, "what stops the radio on the page of $key")
            assertTrue(radio.state.value is RadioState.Playing && sound.playing, "the radio plays on, on $key")
            assertEquals(0, sound.stops, "nothing stopped the sound on the way to $key")
            home()
        }
        assertEquals(emptyList(), sent.events.filter { it.startsWith("radio_stop") }, "and no stop was counted")
        assertEquals(listOf("radio_play{from=dhikr}"), sent.events.filter { it.startsWith("radio_play") })
    }

    /**
     * The same walk while a live is heard beside the app: on each page of [walk] its dock is there or not, no other
     * sound's is, one control stops it where there is a dock and none where there is not, and it is heard all the way.
     */
    private fun walkWithALive(walk: Walk) {
        val pages = pagesOf(walk)
        assertTrue(pages.isNotEmpty(), "$walk has pages")
        pages.forEach { key ->
            val place = place(key)
            place.way.forEach(::press)
            see(place.landmark)
            assertEquals(place.live, liveDockShows(), "the live's dock on the page of $key")
            assertFalse(dockShows() || radioDockShows(), "no other sound's, on the page of $key")
            assertFalse(shows(CLOSE), "no control of the recitation on the page of $key")
            val stops = compose.onAllNodes(hasContentDescription(STOP_LIVE)).fetchSemanticsNodes().size
            assertEquals(if (place.live) 1 else 0, stops, "what stops the live on the page of $key")
            assertIs<VoiceState.In>(voice.state.value, "the live is heard, on the page of $key")
            home()
        }
        assertEquals(1, voice.passes.size, "joined once, and never left on the way")
    }

    /** A study with an ayah and a root, as «إلى دراسة» keeps them: its card, its page and the walk of its word. */
    private fun aStudyIsKept() = runBlocking {
        val koin = GlobalContext.get()
        koin.get<AyahActions>().newCollection(COLLECTION, listOf(AyahKey(1, 2)))
        val study = koin.get<AyahActions>().studies().first().single()
        koin.get<Studying>().setKept(study.id, StudyWord.Root("حمد"), kept = true)
        koin.get<Studying>().setKept(study.id, StudyWord.Form(FORM, "حمد"), kept = true)
        val search = StudySearch(SoughtWord(KEPT_SEARCH))
        koin.get<Studying>().setKept(study.id, StudyWord.Search(search), kept = true)
        koin.get<RootNotes>().keep("حمد", ROOT_NOTE)
        koin.get<Findings>().keep("finding", study.id, FINDING, FindingVisit("finding", ""))
    }

    /** The test phone is on mobile data: the reader's one question, which covers its page, is answered first. */
    private fun answerAboutTheFonts() {
        tap(QURAN)
        tap(FIRST_SURAH)
        tap("على Wi-Fi فقط")
        gone("على Wi-Fi فقط")
        home()
    }

    private fun press(step: Step) {
        val one = when {
            step.part -> hasContentDescription(step.label, substring = true)
            step.alone -> hasTextExactly(step.label)
            else -> saying(step.label)
        }
        compose.waitUntil("«${step.label}» to press", WAIT) {
            compose.onAllNodes(one).fetchSemanticsNodes().isNotEmpty()
        }
        val said = if (step.first) compose.onAllNodes(one).onFirst() else compose.onNode(one)
        if (step.scrolledTo) said.performScrollTo()
        if (step.asAScreenReaderDoes) said.performSemanticsAction(SemanticsActions.OnClick) else said.performClick()
        compose.waitForIdle()
    }

    /**
     * From the main page to ذِكر, where the dial of the radio's card is pressed, and back out to the main page, where
     * the radio's dock now is. The sound makes no noise; the radio's own looks at it, which it takes ten times a
     * second, are let through until it says that it plays.
     */
    private fun startTheRadio() {
        tap(DHIKR)
        see(PRESS_TO_LISTEN)
        tapSaid(PLAY_RADIO)
        compose.waitUntil(WAIT) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(LOOK_MS))
            radio.state.value is RadioState.Playing && sound.playing
        }
        // The card says what is on air. No dock is under it: the card's dial is the page's control.
        see(ON_AIR_NOW, part = true)
        assertFalse(radioDockShows(), "ذِكر holds the radio's dial, so it has no dock")
        home()
        compose.waitUntil(WAIT) { radioDockShows() }
    }

    /** From the main page to ذِكر, where «استمع» on the live's card is pressed, and back out, where its dock now is. */
    private fun hearALive() {
        runBlocking { house.script.stepTo(LiveScript.PLACE_SET) }
        tap(DHIKR)
        tap(LISTEN)
        compose.until(WAIT) { voice.state.value is VoiceState.In }
        see("تستمع الآن", part = true)
        assertFalse(liveDockShows(), "the card on ذِكر stops the live, so ذِكر has no dock")
        home()
        compose.waitUntil(WAIT) { liveDockShows() }
    }

    /**
     * From the main page into the reader, an ayah of the first page is pressed, «استمع» in its bar, and back out to
     * the main page, where the dock now is.
     */
    private fun startARecitation(first: Boolean = true) {
        tap(QURAN)
        tap(FIRST_SURAH)
        // The test phone is on mobile data, so the reader asks once about the Mushaf's own fonts. This answer
        // fetches nothing.
        if (first) {
            tap("على Wi-Fi فقط")
            gone("على Wi-Fi فقط")
        }
        see(OF_ALL)
        // The page's second ayah, as a screen reader presses it, by the name it is told before the ayah's words:
        // it is selected, and its bar comes.
        val ayah = hasContentDescription("$AYAH،", substring = true)
        compose.waitUntil(WAIT) { compose.onAllNodes(ayah).fetchSemanticsNodes().size == 1 }
        compose.onNode(ayah).performSemanticsAction(SemanticsActions.OnClick)
        tap("استمع")
        // The reader's own bar, with its close, and no dock under it.
        see(CLOSE)
        // The player reads from the device on another thread before the sound starts, so this wait lets the app
        // go on between its looks ([until]). When the sound does not come, the failure says what the player held:
        // a wait that only ran out says nothing.
        try {
            compose.until(WAIT) { listening.state.value.active && sound.playing }
        } catch (e: ComposeTimeoutException) {
            val held = "${listening.state.value}, playing=${sound.playing}, stops=${sound.stops}"
            throw AssertionError("no sound: $held", e)
        }
        assertFalse(dockShows(), "the reader has its player bar, not the dock")
        home()
        see(DOCK_LINE)
        // The dock names the ayah being recited.
        see(AYAH)
    }

    /** Back, press by press, until the main page: the way out of a selection, a sheet, a menu and each page. */
    private fun home() {
        var presses = 0
        while (!shows(MAIN_PAGE)) {
            assertTrue(presses++ < MOST_PRESSES, "Back did not lead to the main page")
            compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
            compose.waitForIdle()
        }
        see(QURAN)
    }

    /** The recitation's dock, by the line only it has: the reader's bar names the reciter alone. */
    private fun dockShows(): Boolean {
        compose.waitForIdle()
        return shows(DOCK_LINE)
    }

    /**
     * The radio's dock, by its words, which are one thing to press: the station over the line that says what is on
     * air. The radio's own page says the two apart, and its card on ذِكر says «الآن: سورة …» without «على الهواء».
     */
    private fun radioDockShows(): Boolean {
        compose.waitForIdle()
        val words = hasText(STATION) and hasText(DOCK_ON_AIR, substring = true)
        return compose.onAllNodes(words).fetchSemanticsNodes().isNotEmpty()
    }

    /** A live's dock, by its words, which are one thing to press: the live's title over what is heard of it. */
    private fun liveDockShows(): Boolean {
        compose.waitForIdle()
        val words = hasText(EVENING) and hasText("مباشر ، تلاوة", substring = true)
        return compose.onAllNodes(words).fetchSemanticsNodes().isNotEmpty()
    }

    private fun saying(label: String): SemanticsMatcher =
        hasText(label) or hasContentDescription(label) or hasContentDescription(label, substring = label == MOON)

    private fun shows(label: String): Boolean = compose.onAllNodes(saying(label)).fetchSemanticsNodes().isNotEmpty()

    private fun tap(label: String) = press(Step(label))

    /** A press on a control that has no words: by what a screen reader hears. */
    private fun tapSaid(label: String) {
        see(label)
        compose.onNode(hasContentDescription(label)).performClick()
        compose.waitForIdle()
    }

    /** Waits for [label]; with [part], for something whose words hold it. */
    private fun see(label: String, part: Boolean = false) = compose.waitUntil("«$label» to show", WAIT) {
        val held = if (part) hasText(label, substring = true) else saying(label)
        compose.onAllNodes(held).fetchSemanticsNodes().isNotEmpty()
    }

    private fun gone(label: String) = compose.waitUntil(WAIT) { !shows(label) }

    /**
     * An engine with no sound: it is where it was put, and says so. While it plays its place moves on by a
     * thousandth of a second at each look, as a place that sounds does: the radio takes a place that moves for
     * sound, and a recitation is no further for it.
     */
    private class Sound : AudioEngine {
        @Volatile var playing = false

        @Volatile var stops = 0

        @Volatile var lost = false
        private var ms = 0L

        override suspend fun load(url: String, title: String, reciter: Reciter) = Unit
        override suspend fun play() {
            playing = true
        }
        override suspend fun pause() {
            playing = false
        }
        override suspend fun seekTo(ms: Long) {
            this.ms = ms
        }
        override suspend fun setSpeed(speed: Float) = Unit
        override suspend fun position(): EnginePosition {
            if (playing && !lost) ms++
            // While the connection is [lost] the engine has given up on its file, and says why.
            val why = SoundFailure.ConnectionLost.takeIf { lost }
            return EnginePosition(ms, playing, sounding = playing && !lost, ended = false, failed = lost, why = why)
        }
        override suspend fun stop() {
            playing = false
            stops++
        }
    }

    /** A recitation of every surah's first seven ayahs, a minute each: nothing is fetched. */
    private inner class Recitations : RecitationSource {
        override suspend fun surah(surah: Int): AppResult<SurahRecitation> {
            if (noConnection) return AppResult.Failure(AppError.Offline)
            val ayahs = (1..AYAHS).map { AyahTiming(AyahKey(surah, it), (it - 1) * MINUTE, it * MINUTE) }
            return AppResult.Success(SurahRecitation(surah, "https://audio.invalid/$surah.mp3", ayahs))
        }
    }

    private companion object {
        /** In the name of a test that walks the pages only a build with a service has. */
        const val WITH_A_SERVICE = "with_a_service"
        const val AND_A_VOICE = "and_a_voice"

        /** This phone, in the stand-in's house. */
        const val PHONE = "this-phone"
        const val QURAN = "قُرآن"
        const val ACCOUNT = "حسابي"
        const val SIGN_IN = "دخول"
        const val RULES = "قواعد البيت"
        const val SETTINGS = "الإعدادات"
        const val WALLPAPERS = "الخلفيات"
        const val HOUSE = "إدارة البيت"
        const val HOUSE_ACCOUNTS = "الحسابات والأدوار"
        const val PARTS = "ما هو مفتوح"
        val STUDY = PartId("study")
        const val REQUESTS = "طلبات التلاوة"

        /** What the member who asks to recite wrote first: the words their row is known by. */
        const val ASKED = "جزء عمّ ، لمن يبدأ الحفظ"
        const val FIRST_SURAH = "الفاتحة"

        /** The main page's row that opens ذِكر, and the title of the radio's card on that page. */
        const val DHIKR = "ذِكر"
        const val RADIO_CARD = "القرآن"
        const val RADIO_ROW = "الإذاعة"
        const val AUTOPLAY = "شغّلها عند فتح ذِكر"

        /** The radio's card while it is stopped, what its dial says to a screen reader, and its dock's stop. */
        const val PRESS_TO_LISTEN = "اضغط للاستماع"
        const val PLAY_RADIO = "شغّل الإذاعة"
        const val STOP_RADIO = "أوقف الإذاعة"

        /** The live of the stand-in's script, on its card and on its dock, whose square is the last of these. */
        const val EVENING = "تلاوة المساء"
        const val LISTEN = "استمع"
        const val STOP_LIVE = "أوقف البث"

        /** The card's line while the radio plays begins so, and ends with the surah on air. */
        const val ON_AIR_NOW = "الآن: سورة"

        /** The radio's dock: the station, and the beginning of its line, which ends with the surah on air. */
        const val STATION = "علي جابر"
        const val DOCK_ON_AIR = "على الهواء ، الآن: سورة"

        /** How often the radio looks at its sound. */
        const val LOOK_MS = 100L

        /** The collection the walk of قُرآن opens: its name, as its card says it. */
        const val COLLECTION = "آيات الحمد"
        const val EACH_FORM = "كل صيغة تُدرس وحدها. اضغط صيغة لترى مواضعها."

        /** The letters stand apart by a space that does not let a line break. */
        const val WHAT_TO_GATHER = "ماذا تريد أن تجمع؟"
        const val KEPT_SEARCH = "الصلاة"
        const val FORM = "حَمْد"

        /** A word that stands once before «حَمْد»: the whole list names it, and the three rows of its page do not. */
        const val BESIDE_IT = "رَعْد"
        const val ROOT_NOTE = "ما كتبته عن الجذر"
        const val FINDING = "ما خلصت إليه"
        const val ROOT = "الجذر ح\u00A0م\u00A0د"

        /** The note the walk of قُرآن opens: its place, as its row on the shelf says it. */
        const val NOTED = "الفاتحة ٢"

        /** The ayah that is recited, as the page names it to a screen reader and as the dock names it. */
        const val AYAH = "الفاتحة ، الآية ٢"

        /** The end of the reader's page bar: only the reader shows it. */
        const val OF_ALL = "من ٦٠٤"

        /** The main page's row: only the main page shows it (ذِكر's own page is titled «الذكر»). */
        const val MAIN_PAGE = DHIKR

        /** The moon in the main page's head says its phase after this word. */
        const val MOON = "القمر"

        /** The dock's second line, and what its controls and the reader's close say to a screen reader. */
        const val DOCK_LINE = "علي جابر ، تلاوة"

        /** Why a recitation stopped when its connection was lost, in the dock and in the reader's player bar. */
        const val LOST = "انقطع الاتصال ، فتوقفت التلاوة."

        /** The same two places, while the recitation waits for its connection. */
        const val HELD = "انقطع الاتصال ، تُكمل وحدها حين يعود"
        const val GOES_ON = "يُكمل وحده حين يعود الاتصال"
        const val SEARCH = "ابحث ، أو اكتب سورة وآية"

        /** A phone's keyboard, in dp. */
        const val KEYBOARD = 320f
        const val CLOSE = "أغلق المشغّل"
        const val PAUSE = "أوقف"
        const val PLAY = "شغّل"

        const val AYAHS = 7
        const val MINUTE = 60_000L
        const val MOST_PRESSES = 8

        /**
         * How long a step may take. A wait ends the moment its step is done, so a long limit costs a passing run
         * nothing. The class's first journey takes five seconds alone (the app, the Quran and the first recitation
         * all start in it); inside the whole check, beside three other test processes, one of its waits once passed
         * ten (25 December 2026). Eight runs alone and the whole check again all passed.
         */
        const val WAIT = 30_000L

        /**
         * Every key the app has, one of each: the keys registered for saving and restoring, which a Konsist test
         * holds to every key in `core:navigation`. A key that is one place is itself; one that is opened with
         * something (a page, a search) is taken as it is with nothing given; a collection's key cannot be without
         * its collection, and is taken with none named, since the walk reaches the page through its card; a
         * note's key cannot be without its place, and the walk reaches the page through its row.
         */
        @OptIn(ExperimentalSerializationApi::class)
        fun everyKey(): List<AppNavKey> {
            val keys = mutableListOf<AppNavKey>()
            appNavSerializersModule.dumpTo(
                object : SerializersModuleCollector {
                    override fun <Base : Any, Sub : Base> polymorphic(
                        baseClass: KClass<Base>,
                        actualClass: KClass<Sub>,
                        actualSerializer: KSerializer<Sub>,
                    ) {
                        val type = actualClass.java
                        val only = type.declaredFields.firstOrNull { it.name == "INSTANCE" }
                        val made = when {
                            only != null -> only.get(null)
                            type == CollectionKey::class.java -> CollectionKey(id = "")
                            type == QuranHubTabKey::class.java -> QuranHubTabKey(IndexDoor.Juz)
                            type == NoteKey::class.java -> NoteKey(surah = 1, fromAyah = 2, toAyah = 2)
                            // A person's page cannot be without its person: the walk reaches it through a row.
                            type == HousePersonKey::class.java -> HousePersonKey(number = "")
                            // Nor the people of a part without the part.
                            type == HouseChosenKey::class.java -> HouseChosenKey(part = "study")
                            // Nor can a request without whose it is: the walk reaches it through its row.
                            type == HouseRequestKey::class.java -> HouseRequestKey(person = "")
                            // Nor can a live's page without its live: the walk reaches it through the live's card.
                            type == LiveKey::class.java -> LiveKey(live = "")
                            type == ReciteKey::class.java -> ReciteKey(live = "")
                            // Nor can a page of «دراسة» without what is studied: the walk reaches it by presses.
                            type == FindingKey::class.java -> FindingKey(studyId = "", id = "")
                            type == FindingAyahsKey::class.java -> FindingAyahsKey(studyId = "", findingId = "")
                            type == RootNoteKey::class.java -> RootNoteKey(root = "")
                            type == StudyAyahKey::class.java -> StudyAyahKey(surah = 1, ayah = 2)
                            type == StudyWordKey::class.java -> StudyWordKey(word = "")
                            type == StudyWalkKey::class.java -> StudyWalkKey(word = "")
                            type == StudyBesideKey::class.java -> StudyBesideKey(word = "", side = "")
                            type == StudyCompareKey::class.java -> StudyCompareKey()
                            type == StudyFoundKey::class.java -> StudyFoundKey(search = "")
                            type == ClipKey::class.java -> ClipKey(surah = 1, from = 2)
                            type == WallpaperKey::class.java -> WallpaperKey("Door-Dark", dark = true)
                            else -> type.getDeclaredConstructor().newInstance()
                        }
                        keys += made as AppNavKey
                    }

                    override fun <T : Any> contextual(
                        kClass: KClass<T>,
                        provider: (typeArgumentsSerializers: List<KSerializer<*>>) -> KSerializer<*>,
                    ) = Unit

                    override fun <Base : Any> polymorphicDefaultSerializer(
                        baseClass: KClass<Base>,
                        defaultSerializerProvider: (value: Base) -> SerializationStrategy<Base>?,
                    ) = Unit

                    override fun <Base : Any> polymorphicDefaultDeserializer(
                        baseClass: KClass<Base>,
                        defaultDeserializerProvider: (className: String?) -> DeserializationStrategy<Base>?,
                    ) = Unit
                },
            )
            return keys
        }
    }
}

package app.albayt.app.shared

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.analytics.AnalyticsSink
import app.albayt.core.analytics.RadioFrom
import app.albayt.core.audio.AudioEngine
import app.albayt.core.audio.EnginePosition
import app.albayt.core.audio.OneSound
import app.albayt.core.audio.RecitationSource
import app.albayt.core.common.AppClock
import app.albayt.core.common.AppResult
import app.albayt.core.common.Cause
import app.albayt.core.domain.Listening
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.domain.Radio
import app.albayt.core.live.Way
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahTiming
import app.albayt.core.model.RadioState
import app.albayt.core.model.Reciter
import app.albayt.core.model.Sound
import app.albayt.core.model.SurahRecitation
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.Voice
import app.albayt.core.realtime.VoiceRoom
import app.albayt.core.realtime.VoiceState
import app.albayt.core.realtime.standInModule
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.LiveScript
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.testing.FakeVoice
import app.albayt.core.testing.RecordingSink
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * A live that is heard, as a person meets it (docs/specs/screens/live.md, "The sound of a live"), in the real shell
 * over the app's own Quran: the stand-in for the service in the service's place, and in the voice library's place a
 * voice a test answers for ([FakeVoice]), bound after the app's own modules as the handed-out app binds the real one.
 * The recitation and the radio are the app's own players over an engine with no sound.
 *
 * - From ذِكر's card the live's page opens and its sound is joined; nothing says any more that listening comes later.
 *   The radio that played is stopped. With the app off the screen the sound goes on, and coming back joins nothing
 *   twice. Back goes on hearing it, beside the app: its card on ذِكر stops it, and the radio does not come back.
 * - From «استمع» on the card it is heard without entering. Its dock on the main page opens its page, Back goes on
 *   beside, and the reader's dock stops it: one sound all the way, joined once.
 * - A sound that fails says why, and «أعد المحاولة» joins it.
 * - A recitation and the radio, started from outside the page while the live is heard, each end the live's sound; the
 *   page says so, and «استمع» brings it back and stops them.
 * - In a break whoever speaks is seen to, by the names the service gives the voices, and until they are silent.
 * - The live ends, and its sound with it.
 *
 * `LiveListenerJourneyTest` walks the same page in a build with no voice.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LiveSoundJourneyTest {

    /** The app's screen as `MainActivity` makes it: the app is drawn from the moment the screen is created. */
    class AppScreen : ComponentActivity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            setContent { App() }
        }
    }

    @get:Rule
    val compose = createEmptyComposeRule()

    private val app: Context = RuntimeEnvironment.getApplication()
    private var screen: ActivityController<AppScreen>? = null

    private val house = StandInHouse()
    private val phone = house.phone(PHONE)
    private val voice = FakeVoice()
    private val engine = SilentEngine()
    private val sent = RecordingSink()
    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

    private val radio: Radio get() = GlobalContext.get().get()
    private val listening: Listening get() = GlobalContext.get().get()
    private val sounds: OneSound get() = GlobalContext.get().get()

    /** The phone's clock keeps the service's time. */
    private val clock = object : AppClock {
        override val timeZone: TimeZone = TimeZone.UTC
        override fun now(): Instant = Instant.fromEpochMilliseconds(house.now.ms)
    }

    @After
    fun close() {
        screen?.pause()?.stop()?.destroy()
        if (GlobalContext.getOrNull() != null) stopKoin()
    }

    @Test
    fun a_live_is_heard_from_its_page_through_the_screen_going_off_until_the_person_goes_back() {
        start()
        step(LiveScript.PLACE_SET)
        compose.runOnIdle { radio.play(RadioFrom.Dhikr) }
        compose.until(WAIT) { engine.playing }

        tap(DHIKR)
        see(EVENING)
        // This build has a sound for a live: its card says nothing of a later version.
        gone(LISTEN_LATER)
        tap(JOIN)
        see(FOLLOWING)
        compose.until(WAIT) { voice.state.value is VoiceState.In }
        val room = assertIs<VoiceRoom.OfLive>((voice.state.value as VoiceState.In).room)
        assertEquals(house.scriptedLive, room.live)
        gone(NO_SOUND)
        gone(JOINING)
        // One sound: the radio was stopped, not paused, and the phone's player is silent.
        assertEquals(RadioState.Off, radio.state.value)
        assertFalse(engine.playing)
        assertEquals(Sound.Live, sounds.playing.value)

        // Another app in front, or the screen off: the live and its sound go on.
        val activity = checkNotNull(screen)
        activity.pause().stop()
        step(LiveScript.PLACE_MOVES)
        assertIs<VoiceState.In>(voice.state.value)
        assertIs<LiveLink.In>(phone.lives.state.value)
        activity.start().resume()
        see("البقرة ١٤٣")
        assertIs<VoiceState.In>(voice.state.value)
        assertEquals(1, voice.passes.size, "coming back joins nothing again")

        // Back goes on hearing it, beside the app; the card stops it, and what it stopped does not come back.
        back()
        see("تستمع الآن ، البقرة ١٤٣")
        gone(JOIN)
        compose.until(WAIT) { way() == Way.Card }
        assertIs<VoiceState.In>(voice.state.value)
        assertEquals(1, voice.passes.size, "nothing was joined again")
        tap("أوقف")
        see(JOIN)
        compose.until(WAIT) { voice.state.value == VoiceState.Left && phone.lives.state.value == LiveLink.Out }
        assertEquals(null, sounds.playing.value)
        assertEquals(RadioState.Off, radio.state.value)
        assertFalse(engine.playing)
        // Nothing of a live is counted yet.
        assertEquals(emptyList(), sent.events.filter { it.startsWith("live_") || "screen_name=live," in it })
        assertTrue(sent.events.any { it.startsWith("radio_stop") && "other_sound" in it }, "${sent.events}")
    }

    /** docs/specs/live-heard-beside.md, "How it is proven": the journey. */
    @Test
    fun a_live_is_heard_without_entering_and_its_docks_open_its_page_and_stop_it() {
        start()
        step(LiveScript.PLACE_SET)
        tap(DHIKR)
        see(EVENING)
        tap(LISTEN)
        see("تستمع الآن", substring = true)
        compose.until(WAIT) { voice.state.value is VoiceState.In && way() == Way.Card }
        // ذِكر is still in front, and its card is the one control.
        see("تلاوة اليوم")
        gone(STOP_LIVE)

        // The main page: the dock. Its words open the live's own page, with no dock over it.
        back()
        see(STOP_LIVE)
        step(LiveScript.PLACE_MOVES)
        see("مباشر ، تلاوة ، البقرة ١٤٣", substring = true)
        compose.onNode(hasText(EVENING) and hasText("مباشر ، تلاوة", substring = true)).performClick()
        see(FOLLOWING)
        compose.until(WAIT) { way() == Way.Inside }
        gone(STOP_LIVE)

        // Back, to the main page it was opened from: it goes on, beside.
        back()
        see(STOP_LIVE)
        compose.until(WAIT) { way() == Way.Card }

        // The person's own Mushaf, with the live under it.
        tap(QURAN)
        tap(FIRST_SURAH)
        tap(WIFI_ONLY)
        see("من ٦٠٤")
        see(STOP_LIVE)
        assertIs<VoiceState.In>(voice.state.value)
        assertEquals(1, voice.passes.size, "one sound all the way, joined once")

        compose.onNodeWithContentDescription(STOP_LIVE).performClick()
        gone(STOP_LIVE)
        compose.until(WAIT) { voice.state.value == VoiceState.Left && phone.lives.state.value == LiveLink.Out }
        assertEquals(null, sounds.playing.value)
    }

    @Test
    fun a_sound_that_fails_says_why_and_is_joined_by_trying_again() {
        voice.joins = Answer.Failed(Cause.Service)
        start()
        step(LiveScript.PLACE_SET)
        tap(DHIKR)
        tap(JOIN)
        see(FAILED)
        // The live is followed all the same.
        see(FOLLOWING)
        voice.joins = Answer.Done(Unit)
        tap(RETRY)
        compose.until(WAIT) { voice.state.value is VoiceState.In }
        gone(FAILED)
        gone(JOINING)
    }

    @Test
    fun another_sound_started_in_a_live_ends_the_lives_and_the_page_brings_it_back() {
        start()
        step(LiveScript.PLACE_SET)
        tap(DHIKR)
        tap(JOIN)
        see(FOLLOWING)
        compose.until(WAIT) { voice.state.value is VoiceState.In }

        // As a widget or the phone's own controls would start it: the page is still in front.
        compose.runOnIdle { listening.listenFrom(AyahKey(2, 1)) }
        see(OTHER_SOUND)
        compose.until(WAIT) { voice.state.value == VoiceState.Left && engine.playing }
        assertEquals(Sound.Recitation, sounds.playing.value)
        // The person is still in the live, and follows it.
        assertIs<LiveLink.In>(phone.lives.state.value)
        see(FOLLOWING)

        tap(LISTEN)
        gone(OTHER_SOUND)
        compose.until(WAIT) { voice.state.value is VoiceState.In && !engine.playing }
        assertFalse(listening.state.value.active)
        assertEquals(Sound.Live, sounds.playing.value)

        compose.runOnIdle { radio.play(RadioFrom.Radio) }
        see(OTHER_SOUND)
        compose.until(WAIT) { voice.state.value == VoiceState.Left && engine.playing }
        assertEquals(Sound.Radio, sounds.playing.value)
        // Leaving the page now leaves the radio alone: it is the one sound.
        back()
        see(JOIN)
        compose.until(WAIT) { phone.lives.state.value == LiveLink.Out }
        assertTrue(engine.playing)
        assertEquals(Sound.Radio, sounds.playing.value)
    }

    @Test
    fun whoever_speaks_in_a_break_is_seen_in_the_strip_until_they_are_silent() {
        start()
        step(LiveScript.HANDS)
        tap(DHIKR)
        tap(JOIN)
        see("مباشر ، استراحة")
        compose.until(WAIT) { voice.state.value is VoiceState.In }
        assertFalse(shows(SPEAKING, substring = true), "nobody speaks yet")

        voice.sounds(StandInHouse.voiceOf(Cast.sara.id, house.scriptedLive) to LOUD)
        see(SPEAKING, substring = true)
        voice.sounds()
        gone(SPEAKING, substring = true)
    }

    @Test
    fun the_live_ends_and_its_sound_with_it() {
        start()
        step(LiveScript.RECITER_RETURNS)
        tap(DHIKR)
        tap(JOIN)
        see("مباشر ، استراحة")
        compose.until(WAIT) { voice.state.value is VoiceState.In }
        step(LiveScript.ENDS)
        see("انتهى البث")
        compose.until(WAIT) { voice.state.value == VoiceState.Left }
        assertEquals(null, sounds.playing.value)
    }

    // ---- The app

    private fun start() {
        startKoin {
            modules(
                appModules + standInModule(house, PHONE) + module {
                    single<Voice> { voice }
                    single<Context> { app }
                    single<AnalyticsSink> { sent }
                    single<AppClock> { clock }
                    single<RecitationSource> { Recitations() }
                    single<AudioEngine> { engine }
                },
            )
        }
        // The shell asks for the page fonts at its start. The work is taken, with the app's own workers, and held.
        WorkManagerTestInitHelper.initializeTestWorkManager(app, WorkManagerSetup.configuration())
        screen = Robolectric.buildActivity(AppScreen::class.java).setup()
        compose.waitForIdle()
        runBlocking { GlobalContext.get().get<PrepareQuran>()() }
        see(QURAN)
    }

    // ---- The steps

    /** The scripted live is taken as far as [name], by its own people. */
    private fun step(name: String) {
        runBlocking { house.script.stepTo(name) }
        compose.waitForIdle()
    }

    /** How this phone is in the live, as the service has it; null when it is not. */
    private fun way(): Way? = (phone.lives.state.value as? LiveLink.In)?.seen?.view?.me?.way

    private fun shows(label: String, substring: Boolean = false): Boolean = compose
        .onAllNodes(hasText(label, substring) or hasContentDescription(label, substring))
        .fetchSemanticsNodes()
        .isNotEmpty()

    private fun tap(text: String) {
        see(text)
        val pressed = compose.onAllNodes(hasText(text) and button).fetchSemanticsNodes().size
        // A button is read as one with its words; a word that is no button is pressed as it stands.
        if (pressed > 0) {
            compose.onAllNodes(hasText(text) and button).onLast().performClick()
        } else {
            compose.onNodeWithText(text).performClick()
        }
    }

    private fun see(label: String, substring: Boolean = false) = compose.waitUntil(WAIT) { shows(label, substring) }

    private fun gone(label: String, substring: Boolean = false) = compose.waitUntil(WAIT) { !shows(label, substring) }

    private fun back() {
        val activity = checkNotNull(screen).get()
        compose.runOnIdle { activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    /** The app's one engine, with no sound: whether it was asked to play and not stopped since. */
    private class SilentEngine : AudioEngine {
        @Volatile var playing = false
        override suspend fun load(url: String, title: String, reciter: Reciter) = Unit
        override suspend fun play() {
            playing = true
        }
        override suspend fun pause() {
            playing = false
        }
        override suspend fun seekTo(ms: Long) {
            at = ms
        }
        override suspend fun setSpeed(speed: Float) = Unit
        override suspend fun position() = EnginePosition(at, playing, sounding = playing, ended = false)
        override suspend fun stop() {
            playing = false
        }
        private var at = 0L
    }

    /** Every surah as ayahs of ten minutes: nothing is fetched. */
    private class Recitations : RecitationSource {
        override suspend fun surah(surah: Int): AppResult<SurahRecitation> {
            val ayahs = (1..AYAHS).map { AyahTiming(AyahKey(surah, it), (it - 1) * TEN_MINUTES, it * TEN_MINUTES) }
            return AppResult.Success(SurahRecitation(surah, "https://audio.invalid/$surah.mp3", ayahs))
        }
    }

    private companion object {
        const val PHONE = "this-phone"
        const val QURAN = "قُرآن"
        const val DHIKR = "ذِكر"
        const val EVENING = "تلاوة المساء"
        const val JOIN = "ادخل البث"
        const val FOLLOWING = "يتبع القارئ"
        const val SPEAKING = "يتحدث الآن"
        const val LOUD = 0.7f
        const val RETRY = "أعد المحاولة"
        const val LISTEN = "استمع"
        const val STOP_LIVE = "أوقف البث"
        const val FIRST_SURAH = "الفاتحة"
        const val WIFI_ONLY = "على Wi-Fi فقط"
        const val JOINING = "جارٍ وصل الصوت"
        const val FAILED = "تعذّر وصل الصوت ، الخدمة لا تستجيب الآن ، حاول بعد قليل."
        const val OTHER_SOUND = "توقّف صوت البث لأن صوتًا آخر بدأ."
        const val NO_SOUND = "الاستماع يأتي في إصدار قادم ، وهذه الصفحة تتابع موضع التلاوة."
        const val LISTEN_LATER = "الاستماع من هنا يأتي في إصدار قادم."
        const val TEN_MINUTES = 600_000L
        const val AYAHS = 40
        const val WAIT = 30_000L
    }
}

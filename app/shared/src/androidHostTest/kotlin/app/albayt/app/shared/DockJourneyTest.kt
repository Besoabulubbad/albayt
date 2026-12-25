package app.albayt.app.shared

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.analytics.AnalyticsSink
import app.albayt.core.analytics.Entry
import app.albayt.core.audio.AudioEngine
import app.albayt.core.audio.EnginePosition
import app.albayt.core.audio.RecitationSource
import app.albayt.core.common.AppClock
import app.albayt.core.common.AppResult
import app.albayt.core.data.NotesRepository
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.Listening
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahTiming
import app.albayt.core.model.NotePlace
import app.albayt.core.model.SurahRecitation
import app.albayt.core.navigation.AboutKey
import app.albayt.core.navigation.AccountKey
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.navigation.CollectionKey
import app.albayt.core.navigation.DhikrKey
import app.albayt.core.navigation.DownloadsKey
import app.albayt.core.navigation.HomeKey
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
import app.albayt.core.navigation.QuranHubKey
import app.albayt.core.navigation.SettingsKey
import app.albayt.core.navigation.SourcesKey
import app.albayt.core.navigation.WhatWeKeepKey
import app.albayt.core.navigation.appNavSerializersModule
import app.albayt.core.testing.RecordingSink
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
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.reflect.KClass
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * The dock as a person meets it (ADR 0051), in the real shell over the real Quran; only the sound is not real. A
 * recitation is started in the reader. The person then walks to every page of the app: the dock is on the main page
 * and on every page of قُرآن, the reader keeps its own bar, and no other page has it, while the sound goes on: not
 * ذِكر either, which is the radio's place and not the recitation's. On the main page the dock is closed, and with
 * that the recitation is over, playing or paused, and is counted once.
 *
 * The pages walked are the keys the app saves and restores ([appNavSerializersModule], which a Konsist test holds to
 * every key there is), and what each page must show is said here key by key ([place]), with no page left to a
 * default: a page added to the app does not compile here until its way and its answer are written.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE) // the frame of the Mushaf's first page is drawn into a picture
class DockJourneyTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val sound = Sound()
    private val sent = RecordingSink()

    /** The board's own evening in Amman, held, so the Moon's pages say what `MoonJourneyTest` reads on them. */
    private val evening = object : AppClock {
        override val timeZone: TimeZone = TimeZone.of("Asia/Amman")
        override fun now(): Instant = Instant.parse("2026-12-23T18:41:00Z")
    }

    private val listening: Listening get() = GlobalContext.get().get()

    @Before
    fun open() {
        val app = RuntimeEnvironment.getApplication()
        startKoin {
            modules(
                appModules + module {
                    single<Context> { app }
                    single<AppClock> { evening }
                    single<AnalyticsSink> { sent }
                    // The app's own player, over a recitation that needs no connection and an engine with no sound.
                    single<RecitationSource> { Recitations() }
                    single<AudioEngine> { sound }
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
        // A collection's page is one of قُرآن's: one is made, as «أضف إلى مجموعة» makes it, so that its card is there.
        runBlocking { GlobalContext.get().get<AyahActions>().newCollection(COLLECTION, listOf(AyahKey(1, 2))) }
        // So is the page of a note: one is kept, so that its row is on the shelf.
        runBlocking { GlobalContext.get().get<NotesRepository>().put(NotePlace(1, 2, 2), "ملاحظة") }
        startARecitation()
        walk(Walk.Quran)
    }

    @Test
    fun the_dock_is_on_no_page_of_حسابي_or_the_settings_and_the_sound_goes_on() {
        startARecitation()
        walk(Walk.Account)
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
    fun the_recitations_dock_is_not_on_dhikr_which_is_the_radios_place_and_the_sound_goes_on() {
        startARecitation()
        walk(Walk.Dhikr)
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
        compose.waitUntil(WAIT) { sound.stops == 1 && !sound.playing }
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
        compose.waitUntil(WAIT) { sound.stops == 1 }
        assertEquals(
            listOf("audio_stop{minutes_bucket=0-1, reason=user}"),
            sent.events.filter { it.startsWith("audio_stop") },
        )
    }

    // ---- The walk

    /** Which of the four walks a page is seen on: they are split so that no one of them is long. */
    private enum class Walk { Quran, Account, Moon, Dhikr }

    /** One press on the way to a page: on what says [label], or on what a screen reader is told [label] of. */
    private data class Step(val label: String, val scrolledTo: Boolean = false)

    /**
     * A page of the app: the [walk] it is seen on, the [way] to it from the main page, [landmark], which only it
     * shows, and whether ADR 0051 gives it the [dock]. A page that no control opens yet has no way of presses: it
     * is [opened] by its key, over the main page.
     */
    private data class Place(
        val walk: Walk,
        val way: List<Step>,
        val landmark: String,
        val dock: Boolean,
        val opened: AppNavKey? = null,
    )

    private fun quran(landmark: String, dock: Boolean, vararg way: String) =
        Place(Walk.Quran, way.map(::Step), landmark, dock)

    private fun account(landmark: String, vararg way: Step) = Place(Walk.Account, way.toList(), landmark, dock = false)

    private fun moon(landmark: String, vararg way: String) = Place(Walk.Moon, way.map(::Step), landmark, dock = false)

    /**
     * ADR 0051, page by page: the dock is on the main page and on قُرآن's pages; the reader has its own bar; no
     * other page has it. No `else`: a new page is decided here before this compiles.
     */
    @Suppress("CyclomaticComplexMethod") // one line for each page: the list is the point
    private fun place(key: AppNavKey): Place = when (key) {
        HomeKey -> quran(MAIN_PAGE, dock = true)
        QuranHubKey -> quran(FIRST_SURAH, dock = true, QURAN)
        is MushafSearchKey -> quran("بحث متقدم", dock = true, QURAN, "ابحث ، أو اكتب سورة وآية")
        DownloadsKey -> quran("صفحات المصحف", dock = true, QURAN, "خيارات أخرى", "التنزيلات")
        // A collection opened from the shelf, which is the index's third tab.
        is CollectionKey -> quran("خيارات المجموعة", dock = true, QURAN, "المرجعيات", COLLECTION)
        // The page a note is written on, opened from its row on the shelf: one of قُرآن's pages.
        is NoteKey -> quran("خيارات الملاحظة", dock = true, QURAN, "المرجعيات", NOTED)
        is MushafKey -> quran(OF_ALL, dock = false, QURAN, FIRST_SURAH)
        // ذِكر is the radio's place: the recitation's dock is not there. Its row on the main page is closed until
        // the radio can play, so the page is opened by its key.
        DhikrKey -> Place(Walk.Dhikr, way = emptyList(), landmark = "تلاوة اليوم", dock = false, opened = key)
        MoonKey -> moon("غيّر المدينة", MOON)
        MoonMonthKey -> moon("الليلة ١٥ ، البدر", MOON, "الشهر")
        MoonCrescentKey -> moon("هلال محرم", MOON, "الهلال القادم")
        MoonMomentsKey -> moon("ما يُرى من مدينتك ، القادم منها", MOON, "لحظات مميزة")
        MoonSunKey -> moon("متى يظهر كلٌّ منهما", MOON, "القمر والشمس")
        MoonWhyKey -> moon("كما يُرى من فوق", MOON, "لماذا يتغيّر")
        MoonNowKey -> moon("أين القمر الآن", MOON, "دلّني")
        // Tonight's page under the reminders' sheet, which الإعدادات opens.
        MoonRemindersKey -> account(
            "كلها متوقفة حتى تشغّلها.",
            Step(ACCOUNT),
            Step(SETTINGS),
            Step("القمر", scrolledTo = true),
        )
        AccountKey -> account("عن البيت", Step(ACCOUNT))
        SettingsKey -> account("حجم الخط", Step(ACCOUNT), Step(SETTINGS))
        AboutKey -> account("بيت هادئ للقرآن والذكر. غير ربحي ، بلا إعلانات.", Step(ACCOUNT), Step("عن البيت"))
        SourcesKey -> account(
            "نص القرآن ، وبيانات السور والأجزاء",
            Step(ACCOUNT),
            Step("عن البيت"),
            Step("مصادر النص والصوت"),
        )
        WhatWeKeepKey -> account(
            "ساعدنا بتحسين البيت",
            Step(ACCOUNT),
            Step(SETTINGS),
            Step("ما نحفظه عنك", scrolledTo = true),
        )
    }

    private fun pagesOf(walk: Walk): List<AppNavKey> = everyKey().filter { place(it).walk == walk }

    /** Walks to every page of [walk] from the main page, and back, and reads on each whether the dock is there. */
    private fun walk(walk: Walk) {
        val pages = pagesOf(walk)
        assertTrue(pages.isNotEmpty(), "$walk has pages")
        pages.forEach { key ->
            val place = place(key)
            place.way.forEach(::press)
            place.opened?.let { AppEntry.open(listOf(it), Entry.Link) }
            see(place.landmark)
            if (place.opened != null) {
                // A page asked for from outside is counted through the door its ask named, and no other.
                val reached = sent.events.last { it.startsWith("screen_view") }
                assertTrue(reached.endsWith("from=link}"), "the page of $key was counted as $reached")
            }
            assertEquals(place.dock, dockShows(), "the dock on the page of $key")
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

    private fun press(step: Step) {
        see(step.label)
        val said = compose.onNode(saying(step.label))
        if (step.scrolledTo) said.performScrollTo()
        said.performClick()
        compose.waitForIdle()
    }

    /**
     * From the main page into the reader, an ayah of the first page is pressed, «استمع» in its bar, and back out to
     * the main page, where the dock now is.
     */
    private fun startARecitation() {
        tap(QURAN)
        tap(FIRST_SURAH)
        // The test phone is on mobile data, so the reader asks once about the Mushaf's own fonts. This answer
        // fetches nothing.
        tap("على Wi-Fi فقط")
        gone("على Wi-Fi فقط")
        see(OF_ALL)
        // The page's second ayah, as a screen reader presses it, by the name it is told before the ayah's words:
        // it is selected, and its bar comes.
        val ayah = hasContentDescription("$AYAH،", substring = true)
        compose.waitUntil(WAIT) { compose.onAllNodes(ayah).fetchSemanticsNodes().size == 1 }
        compose.onNode(ayah).performSemanticsAction(SemanticsActions.OnClick)
        tap("استمع")
        // The reader's own bar, with its close, and no dock under it.
        see(CLOSE)
        compose.waitUntil(WAIT) { listening.state.value.active && sound.playing }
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

    /** The dock, by the line only it has: the reader's bar names the reciter alone. */
    private fun dockShows(): Boolean {
        compose.waitForIdle()
        return shows(DOCK_LINE)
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

    private fun see(label: String) = compose.waitUntil(WAIT) { shows(label) }

    private fun gone(label: String) = compose.waitUntil(WAIT) { !shows(label) }

    /** An engine with no sound: it is where it was put, and says so. */
    private class Sound : AudioEngine {
        @Volatile var playing = false

        @Volatile var stops = 0
        private var ms = 0L

        override suspend fun load(url: String, title: String) = Unit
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
        override suspend fun position() = EnginePosition(ms, playing, sounding = playing, ended = false)
        override suspend fun stop() {
            playing = false
            stops++
        }
    }

    /** A recitation of every surah's first seven ayahs, a minute each: nothing is fetched. */
    private class Recitations : RecitationSource {
        override suspend fun surah(surah: Int): AppResult<SurahRecitation> {
            val ayahs = (1..AYAHS).map { AyahTiming(AyahKey(surah, it), (it - 1) * MINUTE, it * MINUTE) }
            return AppResult.Success(SurahRecitation(surah, "https://audio.invalid/$surah.mp3", ayahs))
        }
    }

    private companion object {
        const val QURAN = "قُرآن"
        const val ACCOUNT = "حسابي"
        const val SETTINGS = "الإعدادات"
        const val FIRST_SURAH = "الفاتحة"

        /** The collection the walk of قُرآن opens: its name, as its card says it. */
        const val COLLECTION = "آيات الحمد"

        /** The note the walk of قُرآن opens: its place, as its row on the shelf says it. */
        const val NOTED = "الفاتحة ٢"

        /** The ayah that is recited, as the page names it to a screen reader and as the dock names it. */
        const val AYAH = "الفاتحة ، الآية ٢"

        /** The end of the reader's page bar: only the reader shows it. */
        const val OF_ALL = "من ٦٠٤"

        /** A closed place of the main page: only the main page shows it. */
        const val MAIN_PAGE = "ضِياء"

        /** The moon in the main page's head says its phase after this word. */
        const val MOON = "القمر"

        /** The dock's second line, and what its controls and the reader's close say to a screen reader. */
        const val DOCK_LINE = "علي جابر ، تلاوة"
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
                            type == NoteKey::class.java -> NoteKey(surah = 1, fromAyah = 2, toAyah = 2)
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

package app.albayt.feature.mushaf

import app.albayt.core.analytics.Analytics
import app.albayt.core.audio.AudioEngine
import app.albayt.core.audio.EnginePosition
import app.albayt.core.audio.RecitationPlayer
import app.albayt.core.audio.RecitationSource
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.data.CollectionsRepository
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.data.ReadingRepository
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.Downloads
import app.albayt.core.domain.FontsProgress
import app.albayt.core.domain.Listening
import app.albayt.core.domain.MobileData
import app.albayt.core.domain.MushafFonts
import app.albayt.core.domain.PageMargins
import app.albayt.core.domain.PageTheme
import app.albayt.core.domain.Passage
import app.albayt.core.domain.ReadMushaf
import app.albayt.core.domain.ReaderSettings
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahPosition
import app.albayt.core.model.AyahTiming
import app.albayt.core.model.CollectedVerse
import app.albayt.core.model.CollectionPlace
import app.albayt.core.model.MushafLine
import app.albayt.core.model.MushafPage
import app.albayt.core.model.MushafPosition
import app.albayt.core.model.PageFont
import app.albayt.core.model.PlayScope
import app.albayt.core.model.QuranWord
import app.albayt.core.model.RecitationDownloads
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.Surah
import app.albayt.core.model.SurahNameFont
import app.albayt.core.model.SurahRecitation
import app.albayt.core.model.VerseCollection
import app.albayt.core.model.WordRange
import app.albayt.core.navigation.MushafKey
import app.albayt.core.platform.NetworkInfo
import app.albayt.core.quran.QuranReader
import app.albayt.core.testing.FakeScreenReader
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.runAppTest
import app.albayt.core.ui.ScreenState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class MushafViewModelTest {

    /** A page the Mushaf cannot give, in the test that names one. */
    private var missingPage: Int? = null

    /** Whether a screen reader is on, for the test that turns it. */
    private val screenReader = FakeScreenReader()

    /** Every page opens with the ayah whose number is the page, in surah 2. */
    private val quran = object : QuranReader {
        override suspend fun page(number: Int): AppResult<MushafPage> {
            if (number == missingPage) return AppResult.Failure(AppError.Offline)
            val word = QuranWord(1, AyahKey(2, number), 1, "", "كلمة", false)
            return AppResult.Success(MushafPage(number, listOf(MushafLine.Words(1, false, listOf(word)))))
        }
        override suspend fun ayah(key: AyahKey) = AppResult.Success(Ayah(key, 1, emptyList(), ""))
        override suspend fun surahs() =
            AppResult.Success(listOf(Surah(2, "البقرة", 286, RevelationPlace.Medinan, 87, 2)))
        override suspend fun position(key: AyahKey) = AppResult.Success(AyahPosition(key, 40, 2, 3, 1, false))
    }

    private class Reading : ReadingRepository {
        val mushaf = MutableStateFlow<MushafPosition?>(null)
        override fun mushafPosition(): Flow<MushafPosition?> = mushaf
        override suspend fun saveMushafPosition(position: MushafPosition) {
            mushaf.value = position
        }
        override fun recentPages(): Flow<List<Int>> = flowOf(emptyList())
        override suspend fun pageOpened(page: Int) = Unit
    }

    /** «العلامات» is the collection "default"; the ones the person named are "c1", "c2"… in the order made. */
    private class Collections : CollectionsRepository {
        val members = MutableStateFlow<Map<AyahKey, Set<String>>>(emptyMap())
        val named = MutableStateFlow<List<Pair<String, String>>>(emptyList())
        override fun collections(): Flow<List<VerseCollection>> = combine(named, members) { named, members ->
            (listOf("default" to null) + named).map { (id, name) ->
                val verses = members.values.count { id in it }
                VerseCollection(id, name, isDefault = id == "default", verses, Instant.fromEpochMilliseconds(0))
            }
        }
        override fun verses(collectionId: String): Flow<List<CollectedVerse>> = emptyFlow()
        override fun placesOf(key: AyahKey): Flow<List<CollectionPlace>> = combine(named, members) { named, all ->
            val names = named.toMap()
            all[key].orEmpty().map { CollectionPlace(it, names[it], isDefault = it == "default", note = null) }
        }
        override suspend fun ensureDefault() = "default"
        override suspend fun create(name: String): String {
            val id = "c${named.value.size + 1}"
            named.value += id to name.trim()
            return id
        }
        override suspend fun rename(collectionId: String, name: String) = Unit
        override suspend fun delete(collectionId: String) = Unit
        override suspend fun setMembership(key: AyahKey, collectionIds: Set<String>, quote: WordRange?) {
            members.value += key to collectionIds
        }
        override suspend fun move(collectionId: String, key: AyahKey, index: Int) = Unit
        override suspend fun setNote(collectionId: String, key: AyahKey, note: String?) = Unit
    }

    /** Page fonts: every page is on the fallback until [saved] says otherwise. */
    private class Fonts(var answer: MobileData = MobileData.NotAsked, present: Int = 0) : MushafFonts {
        val saved = MutableStateFlow<Set<Int>>(emptySet())
        val answers = mutableListOf<Boolean>()
        override fun font(page: Int): Flow<PageFont> =
            saved.map { if (page in it) PageFont.Exact(page, bytes = byteArrayOf()) else PageFont.Fallback }
        override val progress: Flow<FontsProgress> = flowOf(FontsProgress(present, running = present < 604))
        override fun surahNames(): Flow<SurahNameFont?> = flowOf(null)
        override suspend fun mobileData(): MobileData = answer
        private val answered = MutableStateFlow(answer)
        override val network: Flow<MobileData> = answered
        override suspend fun begin() = Unit
        override suspend fun answer(allow: Boolean) {
            answers += allow
            answer = if (allow) MobileData.Allowed else MobileData.WifiOnly
            answered.value = answer
        }
    }

    /** What was asked to be downloaded; the answer on networks goes to [fonts]. */
    private class Kept(override val fonts: MushafFonts) : Downloads {
        val asked = mutableListOf<Int>()
        override val recitation = MutableStateFlow(RecitationDownloads())
        override val network: Flow<MobileData> = fonts.network
        override suspend fun begin() = Unit
        override suspend fun downloadPages() = Unit
        override suspend fun download(surahs: List<Int>, all: Boolean) {
            asked += surahs
            recitation.value = RecitationDownloads(queue = surahs)
        }
        override suspend fun cancel(surahs: List<Int>) = Unit
        override suspend fun delete(surah: Int) = Unit
        override suspend fun allowMobileData(allow: Boolean) = fonts.answer(allow)
    }

    /** Preferences in memory. */
    private class Prefs : PreferencesRepository {
        private val values = MutableStateFlow<Map<String, String>>(emptyMap())
        override fun observe(key: String): Flow<String?> = values.map { it[key] }
        override suspend fun put(key: String, value: String) {
            values.value = values.value + (key to value)
        }
        override suspend fun remove(key: String) {
            values.value = values.value - key
        }
    }

    private class Network(private val metered: Boolean) : NetworkInfo {
        override fun metered(): Boolean = metered
    }

    /** Recitations of three ten-second ayahs per surah, or none when [failing]. */
    private class Recitations(private val failing: Boolean = false) : RecitationSource {
        override suspend fun surah(surah: Int): AppResult<SurahRecitation> = if (failing) {
            AppResult.Failure(AppError.Offline)
        } else {
            val ayahs = (40..42).map { AyahTiming(AyahKey(surah, it), (it - 40) * 10_000L, (it - 39) * 10_000L) }
            AppResult.Success(SurahRecitation(surah, "https://audio/$surah.mp3", ayahs))
        }
    }

    /** An engine that stays where it is put. */
    private class Engine : AudioEngine {
        var ms = 0L
        var playing = false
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
        override suspend fun position() = EnginePosition(ms, playing, ended = false)
        override suspend fun stop() {
            playing = false
        }
    }

    /** Here each ayah of surah 2 is on the page of its number, so following the recitation turns pages. */
    private val pagedQuran = object : QuranReader by quran {
        override suspend fun position(key: AyahKey) =
            AppResult.Success(AyahPosition(key, key.ayah, 2, 3, 1, false))
    }

    private fun TestScope.listening(failing: Boolean = false) =
        Listening(RecitationPlayer(Recitations(failing), Engine(), backgroundScope, tickMs = 100), pagedQuran)

    @Test
    fun play_on_one_selected_ayah_plays_onwards_and_the_reader_follows_while_on_the_recited_page() = runAppTest {
        val listening = listening()
        val model = model(MushafKey(page = 40), Reading(), listening = listening)
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.TapWord(page = 40, line = 0, word = 0))
        model.onIntent(MushafIntent.PlaySelection)
        runCurrent()
        val state = model.state.value
        assertNull(state.selection, "the bar closes")
        assertEquals(PlayScope.FromHere(AyahKey(2, 40)), state.playback.scope, "one ayah: from it onwards")
        assertEquals(true, state.playback.active)
        assertEquals(AyahKey(2, 40), state.playback.current)
        assertEquals("البقرة", state.playingSurah)
        assertNull(state.follow, "already on the page")

        model.onIntent(MushafIntent.Player(PlayerControl.Next))
        runCurrent()
        assertEquals(41, model.state.value.follow, "the next ayah is on the next page: the reader turns")
        model.onIntent(MushafIntent.Followed)
        model.onIntent(MushafIntent.Shown(41, turned = true))
        runCurrent()

        model.onIntent(MushafIntent.Shown(60, turned = true)) // the reader turns away
        model.onIntent(MushafIntent.Player(PlayerControl.Next))
        runCurrent()
        assertNull(model.state.value.follow, "turned away: the reader stays where it is")

        val elsewhere = model(MushafKey(page = 90), Reading(), listening = listening)
        testScheduler.advanceUntilIdle()
        assertNull(elsewhere.state.value.follow, "a reader opened elsewhere is not pulled back to the recitation")
        assertEquals(90, elsewhere.state.value.current)

        model.onIntent(MushafIntent.Player(PlayerControl.PlayPause))
        runCurrent()
        assertEquals(false, model.state.value.playback.playing)
        model.onIntent(MushafIntent.Player(PlayerControl.Stop))
        runCurrent()
        assertEquals(false, model.state.value.playback.active, "the mini player goes")
    }

    @Test
    fun a_recitation_that_is_not_available_says_so() = runAppTest {
        val model = model(MushafKey(page = 40), Reading(), listening = listening(failing = true))
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.TapWord(page = 40, line = 0, word = 0))
        model.onIntent(MushafIntent.PlaySelection)
        runCurrent()
        assertEquals(Notice.ListeningUnavailable, model.state.value.notice)
        assertEquals(false, model.state.value.playback.active)
    }

    /** What the reader would have counted. */
    private val sent = RecordingSink()

    private fun TestScope.model(
        key: MushafKey,
        reading: Reading,
        collections: Collections = Collections(),
        downloads: Downloads = Kept(Fonts()),
        metered: Boolean = false,
        prefs: PreferencesRepository = Prefs(),
        listening: Listening = listening(),
    ) = MushafViewModel(
        key,
        ReadMushaf(quran, reading),
        AyahActions(quran, collections),
        Network(metered),
        ReaderSettings(prefs),
        listening,
        downloads,
        screenReader,
        Analytics(sent),
    )

    private companion object {
        /** The page the Mushaf cannot give in the test of a page that failed. */
        const val MISSING_PAGE = 45
    }

    @Test
    fun with_every_page_here_mobile_data_is_not_asked_about() = runAppTest {
        val model = model(MushafKey(page = 40), Reading(), downloads = Kept(Fonts(present = 604)), metered = true)
        testScheduler.advanceUntilIdle()
        assertFalse(model.state.value.askMobileData)
    }

    @Test
    fun the_selection_s_recitation_is_asked_for_once_and_then_leads_to_the_downloads() = runAppTest {
        val fonts = Fonts()
        val downloads = Kept(fonts)
        val model = model(MushafKey(page = 40), Reading(), downloads = downloads, metered = true)
        val effects = mutableListOf<MushafEffect>()
        backgroundScope.launch { model.effects.collect(effects::add) }
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.TapWord(page = 40, line = 0, word = 0))
        testScheduler.runCurrent()
        model.onIntent(MushafIntent.DownloadRecitation)
        testScheduler.runCurrent()
        assertEquals(listOf(2), downloads.asked)
        assertEquals(Notice.DownloadWaitsForWifi, model.state.value.notice, "on mobile data it says what it waits for")

        model.onIntent(MushafIntent.DownloadRecitation)
        testScheduler.runCurrent()
        assertEquals(listOf(2), downloads.asked, "not asked for twice")
        assertEquals(listOf<MushafEffect>(MushafEffect.OpenDownloads), effects)
    }

    @Test
    fun a_tap_moves_the_selection_and_a_tap_on_the_selected_ayah_unselects_it() = runAppTest {
        val model = model(MushafKey(page = 40), Reading())
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.TapWord(page = 40, line = 0, word = 0))
        model.onIntent(MushafIntent.TapWord(page = 41, line = 0, word = 0))
        testScheduler.advanceUntilIdle()
        assertEquals(AyahSpan(AyahKey(2, 41), AyahKey(2, 41)), model.state.value.selection)
        assertEquals(AyahKey(2, 41), model.state.value.about?.ayah?.key)
        assertEquals(listOf("ayah_select{count=one}"), sent.events, "moved, it is still one selection: counted once")

        model.onIntent(MushafIntent.TapWord(page = 41, line = 0, word = 0))
        assertNull(model.state.value.selection, "tapping the selected ayah again unselects it (the bar closes)")

        model.onIntent(MushafIntent.TapWord(page = 40, line = 0, word = 0))
        model.onIntent(MushafIntent.CloseSheet)
        assertNull(model.state.value.selection, "a tap between words, or Back, clears it too")
    }

    @Test
    fun a_long_press_extends_the_selection_and_play_plays_exactly_the_selected_ayahs() = runAppTest {
        val model = model(MushafKey(page = 40), Reading())
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.TapWord(page = 41, line = 0, word = 0))
        model.onIntent(MushafIntent.LongPressWord(page = 39, line = 0, word = 0))
        testScheduler.advanceUntilIdle()
        val state = model.state.value
        assertEquals(AyahSpan(AyahKey(2, 39), AyahKey(2, 41)), state.selection, "Mushaf order, either direction")
        assertEquals((39..41).map { AyahKey(2, it) }, state.passage?.ayahs?.map { it.key })

        model.onIntent(MushafIntent.LongPressWord(page = 40, line = 0, word = 0))
        testScheduler.advanceUntilIdle()
        assertEquals(AyahSpan(AyahKey(2, 40), AyahKey(2, 41)), model.state.value.selection, "from the tapped ayah")

        model.onIntent(MushafIntent.Copy("…"))
        assertEquals(Notice.CopiedMany, model.state.value.notice)
        model.onIntent(MushafIntent.PlaySelection)
        runCurrent()
        assertEquals(PlayScope.Range(AyahKey(2, 40), AyahKey(2, 41)), model.state.value.playback.scope)
        assertNull(model.state.value.selection)
    }

    @Test
    fun a_long_press_with_nothing_selected_selects_that_ayah() = runAppTest {
        val model = model(MushafKey(page = 40), Reading())
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.LongPressWord(page = 40, line = 0, word = 0))
        assertEquals(AyahSpan(AyahKey(2, 40), AyahKey(2, 40)), model.state.value.selection)
    }

    @Test
    fun a_tap_outside_the_words_clears_a_selection_and_with_none_hides_and_shows_the_top_bar() = runAppTest {
        val model = model(MushafKey(page = 40), Reading())
        testScheduler.advanceUntilIdle()
        assertEquals(true, model.state.value.barShown, "the reader opens with its bar")

        model.onIntent(MushafIntent.TapWord(page = 40, line = 0, word = 0))
        model.onIntent(MushafIntent.TapOutside)
        runCurrent()
        assertNull(model.state.value.selection, "with an ayah selected, the tap clears the selection")
        assertEquals(true, model.state.value.barShown, "and that is all it does")

        model.onIntent(MushafIntent.TapOutside)
        assertEquals(false, model.state.value.barShown, "with none, it hides the bar")
        model.onIntent(MushafIntent.TapOutside)
        assertEquals(true, model.state.value.barShown, "and shows it again")
    }

    @Test
    fun the_top_bar_leaves_after_the_wait_and_on_a_page_turn_and_a_tap_on_an_ayah_brings_it_back() = runAppTest {
        val model = model(MushafKey(page = 40), Reading())
        testScheduler.advanceUntilIdle()
        assertEquals(true, model.state.value.barRests, "the bar shows and nothing holds it: the wait runs")
        model.onIntent(MushafIntent.Rested)
        assertEquals(false, model.state.value.barShown, "nothing was touched for as long as the bar waits")
        assertEquals(false, model.state.value.barRests, "a hidden bar waits for nothing")

        model.onIntent(MushafIntent.TapWord(page = 40, line = 0, word = 0))
        runCurrent()
        assertEquals(true, model.state.value.barShown, "selecting an ayah brings the bar back")
        model.onIntent(MushafIntent.TapWord(page = 40, line = 0, word = 0))
        runCurrent()
        assertNull(model.state.value.selection)
        assertEquals(true, model.state.value.barShown, "and it is still there when the selection is cleared")
        assertEquals(true, model.state.value.barRests, "waiting again")

        model.onIntent(MushafIntent.Shown(41, turned = true))
        runCurrent()
        assertEquals(false, model.state.value.barShown, "a page turn hides it")
        model.onIntent(MushafIntent.TapOutside)
        model.onIntent(MushafIntent.Shown(41, turned = false))
        assertEquals(true, model.state.value.barShown, "a page that is only shown, not turned to, hides nothing")
    }

    @Test
    fun what_holds_the_top_bar_keeps_it_and_brings_it_back_and_it_waits_again_after() = runAppTest {
        missingPage = MISSING_PAGE
        val model = model(MushafKey(page = 40), Reading())
        assertEquals(true, model.state.value.barHeld, "the page is not there yet")
        model.onIntent(MushafIntent.Rested)
        assertEquals(true, model.state.value.barShown, "nothing hides the bar while the page loads")
        testScheduler.advanceUntilIdle()
        assertEquals(false, model.state.value.barHeld)

        // Each of these keeps the bar: neither the wait, nor a page turn, nor a tap outside the words hides it.
        val holds = listOf<Pair<MushafIntent, MushafIntent>>(
            MushafIntent.TapWord(page = 40, line = 0, word = 0) to MushafIntent.CloseSheet,
            MushafIntent.Settings(open = true) to MushafIntent.Settings(open = false),
            MushafIntent.Copy("…") to MushafIntent.NoticeShown,
        )
        for ((begins, ends) in holds) {
            model.onIntent(MushafIntent.Rested)
            assertEquals(false, model.state.value.barShown, "hidden before $begins")
            model.onIntent(begins)
            runCurrent()
            assertEquals(true, model.state.value.barShown, "$begins brings the bar back")
            model.onIntent(MushafIntent.Rested)
            model.onIntent(MushafIntent.Shown(40, turned = true))
            if (begins !is MushafIntent.TapWord) model.onIntent(MushafIntent.TapOutside)
            assertEquals(true, model.state.value.barShown, "and nothing hides it while it lasts")
            model.onIntent(ends)
            runCurrent()
            assertEquals(true, model.state.value.barShown, "$ends: the bar is still there")
            assertEquals(true, model.state.value.barRests, "and waits again")
        }

        model.onIntent(MushafIntent.Rested)
        model.onIntent(MushafIntent.Shown(MISSING_PAGE, turned = true))
        testScheduler.advanceUntilIdle()
        assertIs<ScreenState.Offline<*>>(model.state.value.pages[MISSING_PAGE])
        assertEquals(true, model.state.value.barShown, "a page that failed shows the bar: the ways out are on it")
        model.onIntent(MushafIntent.Rested)
        assertEquals(true, model.state.value.barShown)
    }

    @Test
    fun with_a_screen_reader_the_top_bar_never_hides_and_turning_one_on_brings_it_back() = runAppTest {
        screenReader.on.value = true
        val model = model(MushafKey(page = 40), Reading())
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.Rested)
        model.onIntent(MushafIntent.TapOutside)
        model.onIntent(MushafIntent.Shown(41, turned = true))
        runCurrent()
        assertEquals(true, model.state.value.barShown, "not by the wait, a tap or a page turn")
        assertEquals(false, model.state.value.barRests)

        screenReader.on.value = false
        runCurrent()
        assertEquals(true, model.state.value.barRests, "turned off while the reader is open: the bar waits")
        model.onIntent(MushafIntent.Rested)
        assertEquals(false, model.state.value.barShown)
        screenReader.on.value = true
        runCurrent()
        assertEquals(true, model.state.value.barShown, "turned on while the bar is hidden: it comes back")
    }

    @Test
    fun with_the_hiding_turned_off_only_a_tap_outside_the_words_hides_the_top_bar() = runAppTest {
        val prefs = Prefs()
        ReaderSettings(prefs).setHideBars(false)
        val model = model(MushafKey(page = 40), Reading(), prefs = prefs)
        testScheduler.advanceUntilIdle()
        assertEquals(false, model.state.value.look.hideBars)
        assertEquals(false, model.state.value.barRests, "the wait does not run")
        model.onIntent(MushafIntent.Rested)
        model.onIntent(MushafIntent.Shown(41, turned = true))
        runCurrent()
        assertEquals(true, model.state.value.barShown, "neither the wait nor a page turn hides it")
        model.onIntent(MushafIntent.TapOutside)
        assertEquals(false, model.state.value.barShown, "the person's own tap still does")
        model.onIntent(MushafIntent.TapOutside)
        assertEquals(true, model.state.value.barShown)

        ReaderSettings(prefs).setHideBars(true)
        testScheduler.advanceUntilIdle()
        assertEquals(true, model.state.value.barRests, "turned on again, it waits")
    }

    @Test
    fun back_leaves_the_reader_in_one_press_while_the_top_bar_is_hidden() = runAppTest {
        val model = model(MushafKey(page = 40), Reading())
        val effects = mutableListOf<MushafEffect>()
        backgroundScope.launch { model.effects.collect(effects::add) }
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.Rested)
        model.onIntent(MushafIntent.Back)
        runCurrent()
        assertEquals(listOf<MushafEffect>(MushafEffect.Back), effects)
        assertEquals(false, model.state.value.barShown, "it does not first show the bar")
    }

    @Test
    fun saving_a_selection_saves_every_ayah_and_again_takes_them_all_out() = runAppTest {
        val collections = Collections()
        val model = model(MushafKey(page = 40), Reading(), collections)
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.TapWord(page = 40, line = 0, word = 0))
        model.onIntent(MushafIntent.LongPressWord(page = 41, line = 0, word = 0))
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.ToggleSave)
        testScheduler.advanceUntilIdle()
        assertEquals(setOf("default"), collections.members.value[AyahKey(2, 40)])
        assertEquals(setOf("default"), collections.members.value[AyahKey(2, 41)])
        assertEquals(true, model.state.value.saved)
        model.onIntent(MushafIntent.ToggleSave)
        testScheduler.advanceUntilIdle()
        assertEquals(emptySet(), collections.members.value[AyahKey(2, 41)])
    }

    @Test
    fun a_range_across_surahs_holds_every_ayah_in_order() = runAppTest {
        val two = object : QuranReader by quran {
            override suspend fun surahs() = AppResult.Success(
                listOf(
                    Surah(2, "البقرة", 286, RevelationPlace.Medinan, 87, 2),
                    Surah(3, "آل عمران", 200, RevelationPlace.Medinan, 89, 50),
                ),
            )
        }
        val passage = AyahActions(two, Collections()).passage(AyahKey(3, 2), AyahKey(2, 285))
        val keys = assertIs<AppResult.Success<Passage>>(passage).value.ayahs.map { it.key }
        assertEquals(listOf(AyahKey(2, 285), AyahKey(2, 286), AyahKey(3, 1), AyahKey(3, 2)), keys)
    }

    @Test
    fun the_reading_settings_open_and_each_choice_applies_and_is_kept() = runAppTest {
        val fonts = Fonts()
        val prefs = Prefs()
        val model = model(MushafKey(page = 40), Reading(), downloads = Kept(fonts), prefs = prefs)
        testScheduler.advanceUntilIdle()
        assertEquals(ReadingLook(), model.state.value.look, "ضيقة، كالتطبيق by default")

        model.onIntent(MushafIntent.Settings(open = true))
        assertEquals(true, model.state.value.settingsOpen)
        model.onIntent(MushafIntent.Choose(ReadingChoice.Margins(PageMargins.Normal)))
        model.onIntent(MushafIntent.Choose(ReadingChoice.Theme(PageTheme.Dark)))
        testScheduler.advanceUntilIdle()
        assertEquals(ReadingLook(PageMargins.Normal, PageTheme.Dark), model.state.value.look)
        model.onIntent(MushafIntent.Settings(open = false))
        assertEquals(false, model.state.value.settingsOpen)

        val again = model(MushafKey(page = 40), Reading(), downloads = Kept(fonts), prefs = prefs)
        testScheduler.advanceUntilIdle()
        assertEquals(PageMargins.Normal, again.state.value.look.margins, "kept on the device")
    }

    @Test
    fun a_page_is_drawn_in_its_exact_font_the_moment_it_is_saved() = runAppTest {
        val fonts = Fonts()
        val model = model(MushafKey(page = 40), Reading(), downloads = Kept(fonts))
        testScheduler.advanceUntilIdle()
        assertEquals(PageFont.Fallback, model.state.value.fonts[40])
        fonts.saved.value = setOf(40)
        testScheduler.advanceUntilIdle()
        assertIs<PageFont.Exact>(model.state.value.fonts[40])
    }

    @Test
    fun on_mobile_data_the_reader_is_asked_once_and_on_wifi_never() = runAppTest {
        val onWifi = model(MushafKey(page = 40), Reading(), metered = false)
        testScheduler.advanceUntilIdle()
        assertEquals(false, onWifi.state.value.askMobileData)

        val fonts = Fonts()
        val metered = model(MushafKey(page = 40), Reading(), downloads = Kept(fonts), metered = true)
        testScheduler.advanceUntilIdle()
        assertEquals(true, metered.state.value.askMobileData)
        metered.onIntent(MushafIntent.AnswerMobileData(allow = false))
        testScheduler.advanceUntilIdle()
        assertEquals(false, metered.state.value.askMobileData)
        assertEquals(listOf(false), fonts.answers)

        val again = model(MushafKey(page = 40), Reading(), downloads = Kept(fonts), metered = true)
        testScheduler.advanceUntilIdle()
        assertEquals(false, again.state.value.askMobileData, "answered once, never asked again")
    }

    @Test
    fun closing_the_question_remembers_nothing_and_the_network_can_change_in_the_settings() = runAppTest {
        val fonts = Fonts()
        val model = model(MushafKey(page = 40), Reading(), downloads = Kept(fonts), metered = true)
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.PostponeMobileData)
        testScheduler.advanceUntilIdle()
        assertEquals(false, model.state.value.askMobileData)
        assertEquals(emptyList(), fonts.answers, "closed, not answered")
        val next = model(MushafKey(page = 40), Reading(), downloads = Kept(fonts), metered = true)
        testScheduler.advanceUntilIdle()
        assertEquals(true, next.state.value.askMobileData, "asked again next time")

        next.onIntent(MushafIntent.AnswerMobileData(allow = true)) // «أي شبكة» in the settings
        testScheduler.advanceUntilIdle()
        assertEquals(MobileData.Allowed, next.state.value.mobileData)
        next.onIntent(MushafIntent.AnswerMobileData(allow = false)) // back to «Wi-Fi فقط»
        testScheduler.advanceUntilIdle()
        assertEquals(MobileData.WifiOnly, next.state.value.mobileData)
        assertEquals(listOf(true, false), fonts.answers)
    }

    @Test
    fun tapping_a_word_selects_its_ayah_and_the_sheet_saves_and_removes_it() = runAppTest {
        val collections = Collections()
        val model = model(MushafKey(page = 40), Reading(), collections)
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.TapWord(page = 40, line = 0, word = 0))
        testScheduler.advanceUntilIdle()
        assertEquals(AyahKey(2, 40), model.state.value.selection?.from)
        assertEquals("البقرة", model.state.value.about?.surahName)

        model.onIntent(MushafIntent.ToggleSave)
        testScheduler.advanceUntilIdle()
        assertEquals(setOf("default"), collections.members.value[AyahKey(2, 40)])
        assertEquals(Notice.Saved, model.state.value.notice)
        assertEquals(true, model.state.value.saved)

        model.onIntent(MushafIntent.ToggleSave)
        testScheduler.advanceUntilIdle()
        assertEquals(emptySet(), collections.members.value[AyahKey(2, 40)])
        assertEquals(Notice.Removed, model.state.value.notice)

        model.onIntent(MushafIntent.CloseSheet)
        assertNull(model.state.value.selection)
    }

    @Test
    fun the_bookmark_is_apart_from_the_collections() = runAppTest {
        val collections = Collections()
        val patience = collections.create("الصبر")
        collections.setMembership(AyahKey(2, 40), setOf(patience), quote = null)
        val model = model(MushafKey(page = 40), Reading(), collections)
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.TapWord(page = 40, line = 0, word = 0))
        testScheduler.advanceUntilIdle()
        assertEquals(false, model.state.value.saved, "in a collection is not bookmarked: the bar says «علامة»")

        model.onIntent(MushafIntent.ToggleSave)
        testScheduler.advanceUntilIdle()
        assertEquals(setOf("default", patience), collections.members.value[AyahKey(2, 40)])
        assertEquals(true, model.state.value.saved)

        model.onIntent(MushafIntent.ToggleSave)
        testScheduler.advanceUntilIdle()
        assertEquals(setOf(patience), collections.members.value[AyahKey(2, 40)], "the collection keeps its ayah")
        assertEquals(false, model.state.value.saved)
    }

    @Test
    fun the_saved_line_opens_the_collections_and_a_row_puts_the_ayah_in_and_takes_it_out() = runAppTest {
        val collections = Collections()
        val patience = collections.create("الصبر")
        val thanks = collections.create("الشكر")
        val model = model(MushafKey(page = 40), Reading(), collections)
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.Collections(open = true))
        assertNull(model.state.value.collecting, "nothing is selected: there is nothing to collect")

        model.onIntent(MushafIntent.TapWord(page = 40, line = 0, word = 0))
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.ToggleSave)
        testScheduler.advanceUntilIdle()
        assertEquals(Notice.Saved, model.state.value.notice)

        model.onIntent(MushafIntent.Collections(open = true))
        testScheduler.advanceUntilIdle()
        val open = assertNotNull(model.state.value.collecting)
        assertNull(model.state.value.notice, "the line that led here goes")
        assertTrue(model.state.value.sheetOpen, "the ayah bar is hidden under the sheet")
        assertEquals(listOf(patience, thanks), open.collections?.map { it.id }, "«العلامات» is not a collection")
        assertEquals(emptySet(), open.holding, "the bookmark is not a check")

        model.onIntent(MushafIntent.InCollection(thanks))
        testScheduler.advanceUntilIdle()
        assertEquals(setOf("default", thanks), collections.members.value[AyahKey(2, 40)], "the bookmark stays")
        assertEquals(setOf(thanks), model.state.value.collecting?.holding)
        assertEquals(listOf(0, 1), model.state.value.collecting?.collections?.map { it.verseCount })

        model.onIntent(MushafIntent.InCollection(thanks))
        testScheduler.advanceUntilIdle()
        assertEquals(setOf("default"), collections.members.value[AyahKey(2, 40)])
        assertEquals(emptySet(), model.state.value.collecting?.holding)

        model.onIntent(MushafIntent.Collections(open = false))
        assertNull(model.state.value.collecting)
        assertEquals(AyahKey(2, 40), model.state.value.selection?.from, "the selection is still there")
    }

    @Test
    fun a_collection_is_checked_only_when_it_holds_every_selected_ayah() = runAppTest {
        val collections = Collections()
        val patience = collections.create("الصبر")
        collections.setMembership(AyahKey(2, 40), setOf(patience), quote = null)
        val model = model(MushafKey(page = 40), Reading(), collections)
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.TapWord(page = 40, line = 0, word = 0))
        model.onIntent(MushafIntent.LongPressWord(page = 41, line = 0, word = 0))
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.Collections(open = true))
        testScheduler.advanceUntilIdle()
        assertEquals(emptySet(), model.state.value.collecting?.holding, "one of the two is not in it")

        model.onIntent(MushafIntent.InCollection(patience))
        testScheduler.advanceUntilIdle()
        assertEquals(setOf(patience), collections.members.value[AyahKey(2, 41)], "the tap adds the missing one")
        assertEquals(setOf(patience), model.state.value.collecting?.holding)

        model.onIntent(MushafIntent.InCollection(patience))
        testScheduler.advanceUntilIdle()
        assertEquals(emptySet(), collections.members.value[AyahKey(2, 40)], "and again takes both out")
        assertEquals(emptySet(), collections.members.value[AyahKey(2, 41)])
    }

    @Test
    fun a_new_collection_needs_a_name_of_its_own_and_then_holds_the_selection() = runAppTest {
        val collections = Collections()
        collections.create("الصبر")
        val model = model(MushafKey(page = 40), Reading(), collections)
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.TapWord(page = 40, line = 0, word = 0))
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.Collections(open = true))
        testScheduler.advanceUntilIdle()
        fun asked() = assertNotNull(model.state.value.collecting)

        model.onIntent(MushafIntent.NameCollection(asking = true))
        assertTrue(asked().naming)
        assertFalse(asked().name.usable, "nothing typed yet")
        model.onIntent(MushafIntent.NameTyped("   "))
        assertFalse(asked().name.usable, "spaces are not a name")
        model.onIntent(MushafIntent.NameDone)
        testScheduler.advanceUntilIdle()
        assertTrue(asked().naming, "the done key does nothing without a name")
        assertEquals(1, collections.named.value.size)

        model.onIntent(MushafIntent.NameTyped(" الصبر "))
        assertTrue(asked().name.taken, "one of the person's collections has this name")
        assertFalse(asked().name.usable)
        model.onIntent(MushafIntent.NameDone)
        testScheduler.advanceUntilIdle()
        assertEquals(1, collections.named.value.size)

        model.onIntent(MushafIntent.NameTyped("م".repeat(60)))
        assertEquals(40, asked().name.text.length, "a name is at most forty characters")

        model.onIntent(MushafIntent.NameCollection(asking = false))
        assertFalse(asked().naming, "closing the asking comes back to the list")
        model.onIntent(MushafIntent.NameCollection(asking = true))
        assertEquals(40, asked().name.text.length, "what was typed is still there")

        model.onIntent(MushafIntent.NameTyped("  آيات   الدعاء "))
        assertTrue(asked().name.usable)
        model.onIntent(MushafIntent.NameDone)
        model.onIntent(MushafIntent.NameDone) // a second press, before the first has finished
        testScheduler.advanceUntilIdle()
        assertEquals(listOf("الصبر", "آيات الدعاء"), collections.named.value.map { it.second }, "made once, tidy")
        val made = collections.named.value.last().first
        assertEquals(setOf(made), collections.members.value[AyahKey(2, 40)], "the selected ayah is in it")
        assertFalse(asked().naming, "the list is back")
        assertEquals("", asked().name.text, "and the field is empty for the next one")
        assertEquals(setOf(made), asked().holding, "the new collection shows with its check")
        assertEquals(listOf("الصبر", "آيات الدعاء"), asked().collections?.map { it.name })
    }

    @Test
    fun what_is_done_with_the_selection_is_counted_and_never_what_was_selected() = runAppTest {
        val collections = Collections()
        val patience = collections.create("الصبر")
        val model = model(MushafKey(page = 40), Reading(), collections)
        testScheduler.advanceUntilIdle()
        assertEquals(emptyList(), sent.events, "opening the reader selects nothing")

        model.onIntent(MushafIntent.TapWord(page = 40, line = 0, word = 0))
        // The same selection grown, back to its one ayah, and grown again: `several` is counted once.
        listOf(42, 40, 41).forEach { model.onIntent(MushafIntent.LongPressWord(page = it, line = 0, word = 0)) }
        testScheduler.advanceUntilIdle()
        assertEquals(listOf("ayah_select{count=one}", "ayah_select{count=several}"), sent.events)
        sent.events.clear()

        model.onIntent(MushafIntent.Copy("…"))
        model.onIntent(MushafIntent.Share("…"))
        model.onIntent(MushafIntent.More(open = true))
        model.onIntent(MushafIntent.More(open = false))
        model.onIntent(MushafIntent.ToggleSave)
        testScheduler.advanceUntilIdle()
        assertEquals(
            listOf(
                "ayah_action{action=copy}",
                "ayah_action{action=share}",
                "ayah_action{action=more}",
                "ayah_action{action=bookmark}",
                "bookmark_set{on=yes}",
            ),
            sent.events,
        )
        sent.events.clear()

        model.onIntent(MushafIntent.Collections(open = true))
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.InCollection(patience))
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.InCollection(patience)) // taken out again: not an add
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.NameCollection(asking = true))
        model.onIntent(MushafIntent.NameTyped("الشكر"))
        model.onIntent(MushafIntent.NameDone)
        testScheduler.advanceUntilIdle()
        assertEquals(
            listOf(
                "collection_add{from=saved_line}",
                "collection_create{count=2-5}",
                "collection_add{from=saved_line}",
            ),
            sent.events,
            "the second collection the person has; its name is never sent",
        )
        sent.events.clear()

        model.onIntent(MushafIntent.Collections(open = false))
        model.onIntent(MushafIntent.ToggleSave)
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.PlaySelection)
        runCurrent()
        assertEquals(
            listOf("ayah_action{action=bookmark}", "bookmark_set{on=no}", "ayah_action{action=listen}"),
            sent.events,
        )
    }

    @Test
    fun the_saved_line_goes_with_its_selection_and_a_line_from_the_sheet_closes_the_sheet() = runAppTest {
        val model = model(MushafKey(page = 40), Reading())
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.TapWord(page = 40, line = 0, word = 0))
        testScheduler.advanceUntilIdle()
        model.onIntent(MushafIntent.More(open = true))
        model.onIntent(MushafIntent.ToggleSave)
        testScheduler.advanceUntilIdle()
        assertEquals(Notice.Saved, model.state.value.notice)
        assertFalse(model.state.value.moreOpen, "the line is on the page, so «المزيد» closes for it to be seen")

        model.onIntent(MushafIntent.TapWord(page = 41, line = 0, word = 0))
        assertNull(model.state.value.notice, "its «أضف إلى مجموعة» was for the ayah that is no longer selected")

        model.onIntent(MushafIntent.More(open = true))
        model.onIntent(MushafIntent.Copy("…"))
        assertEquals(Notice.Copied, model.state.value.notice)
        assertFalse(model.state.value.moreOpen)
        model.onIntent(MushafIntent.CloseSheet)
        assertEquals(Notice.Copied, model.state.value.notice, "a line with nothing to press stays its time")
    }

    @Test
    fun a_jump_opens_at_its_verse_highlighted_and_the_reading_moves_only_when_a_page_is_turned() = runAppTest {
        val reading = Reading()
        val model = model(MushafKey(verseKey = "2:40"), reading)
        testScheduler.advanceUntilIdle()
        assertEquals(40, model.state.value.opening)
        assertEquals(AyahKey(2, 40), model.state.value.highlight)
        assertIs<ScreenState.Content<*>>(model.state.value.pages[41], "the neighbours load too")

        model.onIntent(MushafIntent.Shown(40, turned = false))
        testScheduler.advanceUntilIdle()
        assertNull(reading.mushaf.value, "showing the jump's page is not reading it")

        model.onIntent(MushafIntent.Shown(41, turned = true))
        testScheduler.advanceUntilIdle()
        assertEquals(MushafPosition(41, AyahKey(2, 41)), reading.mushaf.value)
        assertEquals(41, model.state.value.current)
    }
}

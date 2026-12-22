package app.qurancommunity.feature.mushaf

import app.qurancommunity.core.audio.AudioEngine
import app.qurancommunity.core.audio.EnginePosition
import app.qurancommunity.core.audio.RecitationPlayer
import app.qurancommunity.core.audio.RecitationSource
import app.qurancommunity.core.common.AppError
import app.qurancommunity.core.common.AppResult
import app.qurancommunity.core.data.CollectionsRepository
import app.qurancommunity.core.data.PreferencesRepository
import app.qurancommunity.core.data.ReadingRepository
import app.qurancommunity.core.domain.AyahActions
import app.qurancommunity.core.domain.Downloads
import app.qurancommunity.core.domain.FontsProgress
import app.qurancommunity.core.domain.Listening
import app.qurancommunity.core.domain.MobileData
import app.qurancommunity.core.domain.MushafFonts
import app.qurancommunity.core.domain.PageMargins
import app.qurancommunity.core.domain.PageTheme
import app.qurancommunity.core.domain.Passage
import app.qurancommunity.core.domain.ReadMushaf
import app.qurancommunity.core.domain.ReaderSettings
import app.qurancommunity.core.model.Ayah
import app.qurancommunity.core.model.AyahKey
import app.qurancommunity.core.model.AyahPosition
import app.qurancommunity.core.model.AyahTiming
import app.qurancommunity.core.model.CollectedVerse
import app.qurancommunity.core.model.CollectionPlace
import app.qurancommunity.core.model.DoorMention
import app.qurancommunity.core.model.HizbPosition
import app.qurancommunity.core.model.MushafLine
import app.qurancommunity.core.model.MushafPage
import app.qurancommunity.core.model.MushafPosition
import app.qurancommunity.core.model.PageFont
import app.qurancommunity.core.model.PlayScope
import app.qurancommunity.core.model.QuranWord
import app.qurancommunity.core.model.RecitationDownloads
import app.qurancommunity.core.model.RevelationPlace
import app.qurancommunity.core.model.RootUsage
import app.qurancommunity.core.model.SharedPhrase
import app.qurancommunity.core.model.Surah
import app.qurancommunity.core.model.SurahNameFont
import app.qurancommunity.core.model.SurahOverview
import app.qurancommunity.core.model.SurahRecitation
import app.qurancommunity.core.model.VerseCollection
import app.qurancommunity.core.model.WordMorphology
import app.qurancommunity.core.model.WordRange
import app.qurancommunity.core.model.WordStudy
import app.qurancommunity.core.navigation.MushafKey
import app.qurancommunity.core.platform.NetworkInfo
import app.qurancommunity.core.quran.QuranReader
import app.qurancommunity.core.quran.QuranStudy
import app.qurancommunity.core.testing.runAppTest
import app.qurancommunity.core.ui.ScreenState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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
import kotlin.test.assertNull

class MushafViewModelTest {

    /** Every page opens with the ayah whose number is the page, in surah 2. */
    private val quran = object : QuranReader {
        override suspend fun page(number: Int) = AppResult.Success(
            MushafPage(
                number,
                listOf(MushafLine.Words(1, false, listOf(QuranWord(1, AyahKey(2, number), 1, "", "كلمة", false)))),
            ),
        )
        override suspend fun ayah(key: AyahKey) = AppResult.Success(Ayah(key, 1, emptyList(), ""))
        override suspend fun surahs() =
            AppResult.Success(listOf(Surah(2, "البقرة", 286, RevelationPlace.Medinan, 87, 2)))
        override suspend fun position(key: AyahKey) = AppResult.Success(AyahPosition(key, 40, 2, 3, 1, false))
    }

    private class Reading : ReadingRepository {
        val mushaf = MutableStateFlow<MushafPosition?>(null)
        override fun mushafPosition(): Flow<MushafPosition?> = mushaf
        override fun hizbPosition(): Flow<HizbPosition?> = emptyFlow()
        override suspend fun saveMushafPosition(position: MushafPosition) {
            mushaf.value = position
        }
        override suspend fun saveHizbPosition(position: HizbPosition) = Unit
        override fun recentPages(): Flow<List<Int>> = flowOf(emptyList())
        override suspend fun pageOpened(page: Int) = Unit
    }

    private val study = object : QuranStudy {
        override suspend fun sharedPhrases(key: AyahKey): AppResult<List<SharedPhrase>> = error("unused")
        override suspend fun morphology(key: AyahKey): AppResult<List<WordMorphology>> = error("unused")
        override suspend fun rootUsage(root: String): AppResult<RootUsage> = error("unused")
        override suspend fun wordStudy(key: AyahKey, position: Int): AppResult<WordStudy> = error("unused")
        override suspend fun surahOverview(surah: Int, rootCount: Int): AppResult<SurahOverview> = error("unused")
        override suspend fun doorsQuoting(key: AyahKey) =
            AppResult.Success(listOf(DoorMention("sabr", "الصبر", true), DoorMention("hidden", "مخفي", false)))
    }

    private class Collections : CollectionsRepository {
        val members = MutableStateFlow<Map<AyahKey, Set<String>>>(emptyMap())
        override fun collections(): Flow<List<VerseCollection>> = emptyFlow()
        override fun verses(collectionId: String): Flow<List<CollectedVerse>> = emptyFlow()
        override fun placesOf(key: AyahKey): Flow<List<CollectionPlace>> = members.map { all ->
            all[key].orEmpty().map { CollectionPlace(it, null, isDefault = true, note = null) }
        }
        override suspend fun ensureDefault() = "default"
        override suspend fun create(name: String) = error("unused")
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
        override suspend fun download(surahs: List<Int>) {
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
        AyahActions(quran, study, collections),
        Network(metered),
        ReaderSettings(prefs),
        listening,
        downloads,
    )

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
        val passage = AyahActions(two, study, Collections()).passage(AyahKey(3, 2), AyahKey(2, 285))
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
        assertEquals(listOf("الصبر"), model.state.value.about?.doors, "only visible doors are named")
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

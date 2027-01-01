package app.albayt.app.shared

import android.content.Context
import android.os.Looper
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.analytics.AnalyticsSink
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.data.CollectionsRepository
import app.albayt.core.data.NotesRepository
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.data.ReadingRepository
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.Appearance
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.CityChoice
import app.albayt.core.domain.Downloads
import app.albayt.core.domain.ListeningSettings
import app.albayt.core.domain.MobileData
import app.albayt.core.domain.MonthCountChoice
import app.albayt.core.domain.MoonReminderKind
import app.albayt.core.domain.PageTheme
import app.albayt.core.domain.PlaceWords
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.domain.Radio
import app.albayt.core.domain.ReaderSettings
import app.albayt.core.domain.SearchQuranText
import app.albayt.core.domain.TextSteps
import app.albayt.core.domain.UsageCounting
import app.albayt.core.model.AyahKey
import app.albayt.core.model.MonthCount
import app.albayt.core.model.NotePlace
import app.albayt.core.model.SleepTimer
import app.albayt.core.model.TextForm
import app.albayt.core.navigation.MushafKey
import app.albayt.core.testing.RecordingSink
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.ScreenViewModel
import app.albayt.core.ui.UiIntent
import app.albayt.feature.account.AppearanceSettingsIntent
import app.albayt.feature.account.AppearanceSettingsViewModel
import app.albayt.feature.account.MoonSettingsIntent
import app.albayt.feature.account.MoonSettingsViewModel
import app.albayt.feature.account.SettingsIntent
import app.albayt.feature.account.SettingsViewModel
import app.albayt.feature.account.TextFormSettingsIntent
import app.albayt.feature.account.TextFormSettingsViewModel
import app.albayt.feature.account.WhatWeKeepIntent
import app.albayt.feature.account.WhatWeKeepViewModel
import app.albayt.feature.dhikr.RadioIntent
import app.albayt.feature.dhikr.RadioViewModel
import app.albayt.feature.moon.MoonCrescentIntent
import app.albayt.feature.moon.MoonCrescentViewModel
import app.albayt.feature.moon.MoonIntent
import app.albayt.feature.moon.MoonMomentsIntent
import app.albayt.feature.moon.MoonMomentsViewModel
import app.albayt.feature.moon.MoonReminding
import app.albayt.feature.moon.MoonViewModel
import app.albayt.feature.mushaf.MushafIntent
import app.albayt.feature.mushaf.MushafViewModel
import app.albayt.feature.mushaf.ReadingChoice
import app.albayt.feature.quran.DownloadsIntent
import app.albayt.feature.quran.DownloadsViewModel
import app.albayt.feature.quran.SearchIntent
import app.albayt.feature.quran.SearchViewModel
import app.albayt.feature.shelf.AyahInStudy
import app.albayt.feature.shelf.CollectionIntent
import app.albayt.feature.shelf.CollectionViewModel
import app.albayt.feature.shelf.NoteIntent
import app.albayt.feature.shelf.NoteViewModel
import app.albayt.feature.shelf.ShelfIntent
import app.albayt.feature.shelf.ShelfViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.coroutines.CoroutineContext
import kotlin.test.assertNotNull
import kotlin.test.fail

/**
 * What a person asked the app to keep is kept though they left the page at once (docs/specs/errors.md, "A write
 * outlives its page").
 *
 * A page writes from its own scope, on another thread. Closing the page ends that scope; a write that had not yet
 * begun on its thread went with it, and the choice was lost with nothing said. A person can hardly press Back that
 * fast on a phone that is not struggling. So the struggle is made on purpose here: the app's own parts, each page's
 * real view model, and background threads that start their work late ([LateThreads]). Every test is the same three
 * steps: the press, the page closed in the same breath, and then what the device holds.
 *
 * One test for each write a page can ask for. Each failed while pages wrote with `launch` (26 December 2026), but the
 * notes', which were built to outlive their page from their first day; each passes with `ScreenViewModel.write`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@Suppress("TooManyFunctions") // one test for each write a page can ask for: the list is the point
class KeptThoughThePageClosedTest {

    private val threads = LateThreads()
    private val pages = ViewModelStore()
    private val koin get() = GlobalContext.get()

    @Before
    fun open() {
        val app = RuntimeEnvironment.getApplication()
        startKoin {
            modules(
                appModules + module {
                    single<Context> { app }
                    single<DispatcherProvider> { threads }
                    single<AnalyticsSink> { RecordingSink() }
                },
            )
        }
        // The work a download asks for is taken, with the app's own workers, and held: nothing is fetched.
        WorkManagerTestInitHelper.initializeTestWorkManager(app, WorkManagerSetup.configuration())
    }

    @After
    fun close() {
        pages.clear()
        stopKoin()
        threads.end()
    }

    // ---- الإعدادات

    @Test
    fun the_look_is_kept() {
        pressAndLeave(page<AppearanceSettingsViewModel>(), AppearanceSettingsIntent.ChooseAppearance(DARK))
        kept("the look") { settings.look.first().appearance == DARK }
    }

    @Test
    fun the_size_of_the_text_is_kept() {
        pressAndLeave(page<AppearanceSettingsViewModel>(), AppearanceSettingsIntent.ChooseTextStep(TextSteps.lastIndex))
        kept("the text's size") { settings.look.first().textScale == TextSteps.last() }
    }

    @Test
    fun the_form_of_the_verses_is_kept() {
        pressAndLeave(page<TextFormSettingsViewModel>(), TextFormSettingsIntent.Choose(TextForm.Bare))
        kept("the form") { settings.look.first().textForm == TextForm.Bare }
    }

    @Test
    fun how_the_month_is_counted_is_kept() {
        val other = MonthCount.entries.first { it != MonthCount.Crescent }
        pressAndLeave(page<MoonSettingsViewModel>(), MoonSettingsIntent.ChooseMonthCount(other))
        kept("the month's count") { koin.get<MonthCountChoice>().count.first() == other }
    }

    @Test
    fun the_switch_of_early_versions_is_kept() {
        pressAndLeave(page<SettingsViewModel>(), SettingsIntent.ChooseEarlyVersions(true))
        kept("early versions") { settings.earlyVersions.first() }
    }

    @Test
    fun the_switch_of_the_usage_counts_is_kept() {
        val usage = koin.get<UsageCounting>()
        waitFor("the switch as it starts") { usage.on.first() }
        pressAndLeave(page<WhatWeKeepViewModel>(), WhatWeKeepIntent.Count(false))
        // The switch is kept in two places. The one apart is written at the press; the database's is the late one.
        kept("the usage switch, off, in the database too") { koin.get<PreferencesRepository>().get(USAGE_OFF) != null }
    }

    // ---- The radio

    @Test
    fun the_radios_sleep_timer_is_kept() {
        pressAndLeave(page<RadioViewModel>(true), RadioIntent.ChooseTimer(SleepTimer.Thirty))
        kept("the radio's timer") { koin.get<Radio>().sleepTimer.first() == SleepTimer.Thirty }
    }

    @Test
    fun the_radios_switch_is_kept() {
        pressAndLeave(page<RadioViewModel>(true), RadioIntent.Autoplay(true))
        kept("the radio's switch") { koin.get<Radio>().autoplay.first() }
    }

    // ---- The Moon

    @Test
    fun the_city_is_kept() {
        val cities = koin.get<CityChoice>()
        val city = runBlocking { cities.offered().first() }
        pressAndLeave(page<MoonViewModel>(), MoonIntent.Choose(city))
        kept("the city") { cities.city.first()?.id == city.id }
    }

    @Test
    fun a_reminder_of_the_moon_is_kept() {
        val kind = MoonReminderKind.entries.last()
        pressAndLeave(page<MoonViewModel>(), MoonIntent.Remind(kind, on = true))
        kept("the reminder") { kind in koin.get<MoonReminding>().choices.first().kinds }
    }

    @Test
    fun the_reminder_of_the_crescent_is_kept_from_its_own_page() {
        pressAndLeave(page<MoonCrescentViewModel>(), MoonCrescentIntent.Remind(on = true))
        kept("the crescent's reminder") { MoonReminderKind.Crescent in koin.get<MoonReminding>().choices.first().kinds }
    }

    @Test
    fun the_bell_of_a_moment_is_kept() {
        val cities = koin.get<CityChoice>()
        runBlocking { cities.choose(cities.offered().first()) }
        val moments = page<MoonMomentsViewModel>()
        waitFor("the moments ahead and their bells") { moments.state.value.bells.isNotEmpty() }
        val key = moments.state.value.bells.keys.first()
        pressAndLeave(moments, MoonMomentsIntent.Bell(key, on = true, title = "لحظة", text = "نص"))
        kept("the moment's bell") { koin.get<MoonReminding>().choices.first().moments.any { it.key == key } }
    }

    // ---- The downloads

    @Test
    fun the_answer_about_mobile_data_is_kept_from_the_downloads() {
        pressAndLeave(page<DownloadsViewModel>(), DownloadsIntent.ChooseNetwork(mobileData = true))
        kept("mobile data allowed") { koin.get<Downloads>().network.first() == MobileData.Allowed }
    }

    @Test
    fun a_surah_asked_to_be_downloaded_is_in_the_queue() {
        pressAndLeave(page<DownloadsViewModel>(), DownloadsIntent.Download(LAST_SURAH))
        kept("the surah asked for") { LAST_SURAH in koin.get<Downloads>().recitation.first().queue }
    }

    // ---- The search

    @Test
    fun a_search_forgotten_stays_forgotten() {
        val search = koin.get<SearchQuranText>()
        runBlocking { search.remember(WORD) }
        waitFor("the search remembered") { WORD in search.recent().first() }
        pressAndLeave(searchPage(), SearchIntent.Forget(WORD))
        kept("the search forgotten") { WORD !in search.recent().first() }
    }

    @Test
    fun the_recent_searches_forgotten_stay_forgotten() {
        val search = koin.get<SearchQuranText>()
        runBlocking { search.remember(WORD) }
        waitFor("the search remembered") { search.recent().first().isNotEmpty() }
        pressAndLeave(searchPage(), SearchIntent.ForgetRecent)
        kept("nothing remembered") { search.recent().first().isEmpty() }
    }

    @Test
    fun what_was_searched_for_is_remembered() {
        val page = searchPage()
        page.onIntent(SearchIntent.Type(WORD))
        pressAndLeave(page, SearchIntent.Submit)
        kept("the search remembered") { WORD in koin.get<SearchQuranText>().recent().first() }
    }

    // ---- The shelf

    @Test
    fun a_new_collection_is_kept() {
        val shelf = page<ShelfViewModel>()
        shelf.onIntent(ShelfIntent.NewCollection(asking = true))
        shelf.onIntent(ShelfIntent.NameTyped(NAME))
        pressAndLeave(shelf, ShelfIntent.NameDone)
        kept("the collection") { collections.collections().first().any { it.name == NAME } }
    }

    @Test
    fun an_ayah_moved_in_a_collection_stays_moved() {
        val id = aCollectionOfTwo()
        val collection = page<CollectionViewModel>(id)
        waitFor("the collection") { collection.state.value.collection is ScreenState.Content }
        pressAndLeave(collection, CollectionIntent.Move(AyahInStudy(FIRST), down = true))
        kept("the new order") { collections.verses(id).first().map { it.key } == listOf(SECOND, FIRST) }
    }

    @Test
    fun an_ayah_taken_out_of_a_collection_stays_out() {
        val id = aCollectionOfTwo()
        val collection = page<CollectionViewModel>(id)
        collection.onIntent(CollectionIntent.AskRemove(SECOND))
        pressAndLeave(collection, CollectionIntent.AnswerRemove(remove = true))
        kept("one ayah left") { collections.verses(id).first().map { it.key } == listOf(FIRST) }
    }

    @Test
    fun a_collections_new_name_is_kept() {
        val id = aCollectionOfTwo()
        val collection = page<CollectionViewModel>(id)
        // The sheet starts from the name the collection has, so the collection is read first.
        waitFor("the collection") { collection.state.value.collection is ScreenState.Content }
        collection.onIntent(CollectionIntent.Rename(asking = true))
        collection.onIntent(CollectionIntent.NameTyped(OTHER_NAME))
        pressAndLeave(collection, CollectionIntent.NameDone)
        kept("the new name") { collections.collections().first().any { it.id == id && it.name == OTHER_NAME } }
    }

    @Test
    fun a_collection_deleted_stays_deleted() {
        val id = aCollectionOfTwo()
        val collection = page<CollectionViewModel>(id)
        collection.onIntent(CollectionIntent.AskDelete)
        pressAndLeave(collection, CollectionIntent.AnswerDelete(delete = true))
        kept("no such collection") { collections.collections().first().none { it.id == id } }
    }

    // ---- The reader

    @Test
    fun a_mark_is_kept() {
        val reader = theReaderWithAnAyahSelected()
        val ayah = assertNotNull(reader.state.value.selection).from
        pressAndLeave(reader, MushafIntent.ToggleSave)
        kept("the mark") { actions.saved(ayah).first() }
    }

    @Test
    fun an_ayah_put_in_a_collection_from_the_reader_is_kept() {
        val id = aCollectionOfTwo()
        val reader = theReaderWithAnAyahSelected()
        val ayah = assertNotNull(reader.state.value.selection).from
        reader.onIntent(MushafIntent.Collections(open = true))
        waitFor("the list of collections") { reader.state.value.collecting?.collections?.any { it.id == id } == true }
        val before = runBlocking { id in actions.holding(listOf(ayah)).first() }
        pressAndLeave(reader, MushafIntent.InCollection(id))
        kept("in the collection, or out of it") { (id in actions.holding(listOf(ayah)).first()) != before }
    }

    @Test
    fun a_collection_made_in_the_reader_is_kept_with_its_ayah() {
        val reader = theReaderWithAnAyahSelected()
        val ayah = assertNotNull(reader.state.value.selection).from
        reader.onIntent(MushafIntent.Collections(open = true))
        waitFor("the list of collections") { reader.state.value.collecting != null }
        reader.onIntent(MushafIntent.NameCollection(asking = true))
        reader.onIntent(MushafIntent.NameTyped(NAME))
        pressAndLeave(reader, MushafIntent.NameDone)
        kept("the collection, with the ayah in it") {
            val made = collections.collections().first().firstOrNull { it.name == NAME }
            made != null && made.id in actions.holding(listOf(ayah)).first()
        }
    }

    @Test
    fun the_colour_of_the_page_is_kept() {
        val reader = theReader()
        waitFor("the reading settings") { reader.state.value.look != null }
        pressAndLeave(reader, MushafIntent.Choose(ReadingChoice.Theme(PageTheme.Dark)))
        kept("the page's colour") { koin.get<ReaderSettings>().theme.first() == PageTheme.Dark }
    }

    @Test
    fun the_recitations_sleep_timer_is_kept() {
        val reader = theReader()
        waitFor("the listening rows") { reader.state.value.listening != null }
        pressAndLeave(reader, MushafIntent.Choose(ReadingChoice.Sleep(SleepTimer.Thirty)))
        kept("the timer") { koin.get<ListeningSettings>().sleepTimer.first() == SleepTimer.Thirty }
    }

    @Test
    fun the_answer_about_mobile_data_is_kept_from_the_reader() {
        pressAndLeave(theReader(), MushafIntent.AnswerMobileData(allow = true))
        kept("mobile data allowed") { koin.get<Downloads>().network.first() == MobileData.Allowed }
    }

    @Test
    fun the_place_read_is_kept() {
        val reader = theReader()
        waitFor("the second page") { reader.state.value.pages[2] is ScreenState.Content }
        pressAndLeave(reader, MushafIntent.Shown(page = 2, turned = true))
        kept("the place read") { koin.get<ReadingRepository>().mushafPosition().first()?.page == 2 }
    }

    // ---- A note: built to outlive its page from its first day

    @Test
    fun what_was_typed_in_a_note_is_kept() {
        val note = page<NoteViewModel>(PLACE)
        waitFor("the note's page") { note.state.value.note is ScreenState.Content }
        pressAndLeave(note, NoteIntent.Typed(WORDS))
        kept("the note") { notes.note(PLACE).first()?.words == WORDS }
    }

    @Test
    fun a_note_deleted_stays_deleted() {
        runBlocking { notes.put(PLACE, WORDS) }
        val note = page<NoteViewModel>(PLACE)
        waitFor("the note's page") { note.state.value.note is ScreenState.Content }
        note.onIntent(NoteIntent.AskDelete)
        pressAndLeave(note, NoteIntent.AnswerDelete(delete = true))
        kept("no note") { notes.note(PLACE).first() == null }
    }

    // ---- The three steps

    private val settings get() = koin.get<AppSettings>()
    private val actions get() = koin.get<AyahActions>()
    private val collections get() = koin.get<CollectionsRepository>()
    private val notes get() = koin.get<NotesRepository>()

    /** A page of the app, as the app makes it, standing until it is left. */
    private inline fun <reified M : ViewModel> page(vararg with: Any?): M {
        val model = koin.get<M> { parametersOf(*with) }
        pages.put(M::class.java.name, model)
        return model
    }

    private fun searchPage(): SearchViewModel =
        page(null, null, PlaceWords(setOf("صفحة"), setOf("جزء"), setOf("حزب"), setOf("سورة")))

    /** The reader on the Mushaf's first page, read. */
    private fun theReader(): MushafViewModel {
        runBlocking { koin.get<PrepareQuran>()() }
        val reader = page<MushafViewModel>(MushafKey(page = 1))
        reader.onIntent(MushafIntent.Shown(page = 1, turned = false))
        waitFor("the first page") { reader.state.value.pages[1] is ScreenState.Content }
        return reader
    }

    /** The reader with an ayah of its first page pressed, and that ayah's words read: its bar can act. */
    private fun theReaderWithAnAyahSelected(): MushafViewModel {
        val reader = theReader()
        // The first lines of the page are its surah's name and the basmala; a word of a later line is an ayah's.
        var line = 0
        while (reader.state.value.selection == null && line < LINES) {
            reader.onIntent(MushafIntent.TapWord(page = 1, line = line++, word = 0))
        }
        waitFor("the selected ayah's words") { reader.state.value.passage != null }
        return reader
    }

    /** A collection that holds two ayahs of الفاتحة, made as «أضف إلى دراسة» makes it. Answers its id. */
    private fun aCollectionOfTwo(): String = runBlocking {
        actions.newCollection(NAME, listOf(FIRST, SECOND))
        collections.collections().first().first { it.name == NAME }.id
    }

    /**
     * The press, and the page closed in the same breath: the write the press asked for has not begun on its thread,
     * which is late, when the page's scope ends.
     */
    private fun <I : UiIntent> pressAndLeave(page: ScreenViewModel<*, I, *>, press: I) {
        threads.lateBy = LATE_MS
        page.onIntent(press)
        pages.clear()
        threads.lateBy = 0
    }

    /** What the device holds once the late threads have had their time. */
    private fun kept(what: String, held: suspend () -> Boolean) = waitFor("kept though the page closed: $what", held)

    private fun waitFor(what: String, there: suspend () -> Boolean) {
        val until = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(WAIT_MS)
        while (System.nanoTime() < until) {
            // A page's work comes back to the main thread, which turns only when a test turns it.
            shadowOf(Looper.getMainLooper()).idle()
            if (runBlocking { there() }) return
            Thread.sleep(STEP_MS)
        }
        fail("not there after $WAIT_MS ms: $what")
    }

    /**
     * The app's background threads, which start what they are handed [lateBy] milliseconds late: a busy phone, made
     * on purpose. With nothing asked they are as quick as they can be.
     */
    private class LateThreads : DispatcherProvider {
        @Volatile var lateBy = 0L

        private val pool = Executors.newScheduledThreadPool(THREADS) { work ->
            Thread(work, "late-thread").apply { isDaemon = true }
        }
        private val late = object : CoroutineDispatcher() {
            override fun dispatch(context: CoroutineContext, block: Runnable) {
                pool.schedule(block, lateBy, TimeUnit.MILLISECONDS)
            }
        }

        override val main: CoroutineDispatcher get() = Dispatchers.Main
        override val io: CoroutineDispatcher get() = late
        override val default: CoroutineDispatcher get() = late

        fun end() {
            pool.shutdownNow()
        }
    }

    private companion object {
        val DARK = Appearance.Dark
        val FIRST = AyahKey(1, 2)
        val SECOND = AyahKey(1, 5)
        val PLACE = NotePlace(1, 2, 2)
        const val NAME = "آيات الحمد"
        const val OTHER_NAME = "الحمد والاستعانة"
        const val WORD = "نور"
        const val WORDS = "ملاحظة"
        const val LAST_SURAH = 114

        /** The key under which the database keeps "the counting is off" (`UsageStore`). */
        const val USAGE_OFF = "usage.off"
        const val LINES = 15
        const val THREADS = 4

        /** Later than a press and the closing of its page, which follow each other at once. */
        const val LATE_MS = 150L
        const val WAIT_MS = 5_000L
        const val STEP_MS = 10L
    }
}

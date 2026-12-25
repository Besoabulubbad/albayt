package app.albayt.app.shared

import android.content.Context
import android.os.Bundle
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.data.NotesRepository
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.model.NotePlace
import app.albayt.feature.shelf.NoteViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.concurrent.TimeUnit.MILLISECONDS
import kotlin.test.assertEquals

/**
 * The phone turned, and the app killed, while a note is typed (docs/guides/quality-bar.md: "nothing the user typed
 * is ever lost: drafts survive rotation, process death and leaving the screen"), in the real shell over the real
 * Quran and the app's own database file. Leaving the screen is walked in `NotesJourneyTest`.
 *
 * A turned phone is Android's own doing, done here as Android does it: the screen is saved, destroyed and made anew,
 * and what the app holds in memory across a turn is handed to the new screen. The screen is [AppScreen], which draws
 * the app as the app's own activity does: from the moment it is created, so that what Android kept is in hand
 * before anything is drawn.
 *
 * A process cannot be killed inside a test, so its death is made of what a death is:
 * - **Nothing of the dead process reaches the disk after the kill.** The database's files are taken as the disk
 *   holds them at the moment of the kill, and the next process is given those bytes in files of their own. What
 *   the test must then do to clear the dead screen away (the app's own tidy closing, which a kill does not run, and
 *   which keeps what is typed) writes to files the next process never sees.
 * - **Nothing in memory survives.** The next process is a new object graph and a new screen with no ViewModel of
 *   the old one.
 * - **Android hands the next process only what it saved of the screen** when the app left the front, or nothing
 *   when the app was killed in front.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE) // the frame of the Mushaf's first page is drawn into a picture
class NotesKilledJourneyTest {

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

    /** Whether the screen has gone behind another app: it is then paused and stopped already. */
    private var behind = false

    @After
    fun close() {
        screen?.let(::clearedAway)
        if (GlobalContext.getOrNull() != null) stopKoin()
    }

    @Test
    fun turning_the_phone_while_a_note_is_typed_loses_nothing_of_it() {
        start()
        openTheNoteOfTheSecondAyah()
        field().performTextInput(TYPED)

        // The phone is turned in the middle of a sentence, before the moment after the last key has passed.
        turned()

        // The same page, with what was typed in its field, and typing goes on from there.
        try {
            see(WRITE)
        } catch (late: ComposeTimeoutException) {
            val roots = compose.onAllNodes(isRoot())
            val seen = List(roots.fetchSemanticsNodes().size) { roots[it].printToString() }
            throw AssertionError("after the turn the screen shows:\n${seen.joinToString("\n")}", late)
        }
        assertEquals("الفاتحة ٢", title())
        assertEquals(TYPED, typed())
        field().performTextInput(" $MORE")
        pass(NoteViewModel.KEEP_AFTER.inWholeMilliseconds + MARGIN)
        until { onDisk() == "$TYPED $MORE" }
        // Back leaves the note's page for the reader, as before the turn; and turned again there, it stays there.
        back()
        see(OF_ALL)
        turned()
        see(OF_ALL)
        assertEquals("$TYPED $MORE", onDisk())
    }

    @Test
    fun the_app_left_and_then_killed_comes_back_to_the_note_s_page_with_every_word() {
        start()
        openTheNoteOfTheSecondAyah()
        field().performTextInput(TYPED)

        // The person goes to another app in the middle of a sentence; Android keeps what it saves of the screen,
        // and later ends the process.
        val saved = leftForAnotherApp()
        until { onDisk() == TYPED }
        killed()

        // Brought back, the app is where it was: the note's page, with what was typed in its field.
        start(saved)
        see(NOTE_MENU)
        assertEquals(TYPED, typed())
        assertEquals("الفاتحة ٢", title())
        // And the way out is still the way in: the reader, then the index.
        back()
        see(OF_ALL)
    }

    @Test
    fun the_app_killed_in_front_while_typing_keeps_what_was_typed_a_moment_before() {
        start()
        openTheNoteOfTheSecondAyah()
        field().performTextInput(TYPED)
        // The moment after the last key passes with the person still on the page: nothing is pressed, nothing left.
        pass(NoteViewModel.KEEP_AFTER.inWholeMilliseconds + MARGIN)
        until { onDisk() == TYPED }

        // The process ends where it stands (the phone runs out of power, the app crashes): nothing is told to it
        // and Android saved nothing of the screen.
        killed()

        // A fresh start opens on the main page; the note is on the shelf, whole.
        start()
        tap(QURAN)
        tap(SHELF)
        see("ملاحظاتي")
        compose.onNode(hasText("الفاتحة ٢") and hasText(TYPED)).performClick()
        see(NOTE_MENU)
        assertEquals(TYPED, typed())
    }

    @Test
    fun a_kill_in_the_very_moment_after_a_key_loses_no_more_than_that_moment() {
        start()
        openTheNoteOfTheSecondAyah()
        field().performTextInput(TYPED)
        pass(NoteViewModel.KEEP_AFTER.inWholeMilliseconds + MARGIN)
        until { onDisk() == TYPED }
        // More is typed, and the process dies before the moment after that key has passed.
        field().performTextInput(" $MORE")
        val disk = onTheDisk()
        killed(disk)

        start()
        // What was typed up to the moment before is there; only the last keys, not yet a moment old, are not.
        assertEquals(TYPED, onDisk())
    }

    // ---- A process, its screen, and its death

    /**
     * The app starts in a new process: a new object graph over what the disk holds, and a new screen. [saved] is
     * what Android kept of the screen for it; with none it starts as from its icon.
     */
    private fun start(saved: Bundle? = null) {
        startKoin { modules(appModules + module { single<Context> { app } }) }
        // The shell asks for the page fonts at its start. The work is taken, with the app's own workers, and held.
        WorkManagerTestInitHelper.initializeTestWorkManager(app, WorkManagerSetup.configuration())
        val controller = Robolectric.buildActivity(AppScreen::class.java)
        if (saved == null) controller.setup() else controller.setup(saved)
        screen = controller
        compose.waitForIdle()
        runBlocking { GlobalContext.get().get<PrepareQuran>()() }
    }

    /**
     * The phone is turned: Android saves the screen, destroys it and makes it anew, and hands the new one what the
     * app holds across a turn (its ViewModels). The app then draws itself again.
     */
    private fun turned() {
        screen = checkNotNull(screen).recreate()
        compose.waitForIdle()
    }

    /** The app goes behind another: it is paused, Android saves what it keeps of the screen, and it is stopped. */
    private fun leftForAnotherApp(): Bundle {
        val saved = Bundle()
        checkNotNull(screen).pause().saveInstanceState(saved).stop()
        behind = true
        compose.waitForIdle()
        return saved
    }

    /**
     * The process is gone, with the disk as it is at this moment, or as [disk] had it. What clearing the dead
     * screen away writes afterwards never reaches the next process.
     */
    private fun killed(disk: Map<String, ByteArray> = onTheDisk()) {
        screen?.let(::clearedAway)
        screen = null
        compose.waitForIdle()
        stopKoin()
        putOnTheDisk(disk)
    }

    /** The test's own tidying of a screen that is over: one that already went behind is only destroyed. */
    private fun clearedAway(over: ActivityController<AppScreen>) {
        if (behind) over.destroy() else over.pause().stop().destroy()
        behind = false
    }

    private val database: File get() = app.getDatabasePath(USER_DATABASE)

    /** Every file of the person's database as the disk holds it at this moment, closed or not. */
    private fun onTheDisk(): Map<String, ByteArray> =
        database.parentFile?.listFiles { found -> found.name.startsWith(USER_DATABASE) }.orEmpty()
            .associate { it.name to it.readBytes() }

    private fun putOnTheDisk(disk: Map<String, ByteArray>) {
        val folder = checkNotNull(database.parentFile).also { it.mkdirs() }
        folder.listFiles { found -> found.name.startsWith(USER_DATABASE) }?.forEach { it.delete() }
        disk.forEach { (name, bytes) -> File(folder, name).writeBytes(bytes) }
    }

    /** The words the device keeps for the second ayah's note, read as the running app reads them. */
    private fun onDisk(): String? =
        runBlocking { GlobalContext.get().get<NotesRepository>().note(NotePlace(1, 2, 2)).first()?.words }

    // ---- The steps

    private fun openTheNoteOfTheSecondAyah() {
        tap(QURAN)
        tap(FIRST_SURAH)
        // The test phone is on mobile data, so the reader asks once about the Mushaf's own fonts. This answer
        // fetches nothing.
        tap(WIFI_ONLY)
        gone(WIFI_ONLY)
        see(OF_ALL)
        val ayah = hasContentDescription("الفاتحة ، الآية ٢،", substring = true)
        until { compose.onAllNodes(ayah).fetchSemanticsNodes().size == 1 }
        compose.onNode(ayah).performSemanticsAction(SemanticsActions.OnClick)
        tap("المزيد")
        tap("ملاحظة")
        see(WRITE)
        until { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size == 1 }
    }

    private fun field(): SemanticsNodeInteraction {
        until { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size == 1 }
        return compose.onNode(hasSetTextAction())
    }

    private fun typed(): String = field().fetchSemanticsNode().config[SemanticsProperties.EditableText].text

    /** The note page's title: its only heading. */
    private fun title(): String {
        val heading = compose.onAllNodes(
            androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading),
        ).fetchSemanticsNodes().first()
        return heading.config[SemanticsProperties.Text].joinToString("") { it.text }
    }

    /**
     * Lets [ms] pass on the phone's own clock, which the test turns by hand: the app waits on that clock before it
     * keeps what was typed.
     */
    private fun pass(ms: Long) {
        shadowOf(Looper.getMainLooper()).idleFor(ms, MILLISECONDS)
        compose.waitForIdle()
    }

    private fun shows(label: String): Boolean =
        compose.onAllNodes(hasText(label) or hasContentDescription(label)).fetchSemanticsNodes().isNotEmpty()

    private fun tap(text: String) {
        see(text)
        compose.onNodeWithText(text).performClick()
    }

    private fun see(label: String) = compose.waitUntil(WAIT) { shows(label) }

    private fun gone(label: String) = compose.waitUntil(WAIT) { !shows(label) }

    private fun until(condition: () -> Boolean) = compose.waitUntil(WAIT, condition)

    private fun back() {
        val activity = checkNotNull(screen).get()
        compose.runOnIdle { activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private companion object {
        /** The file's name on every phone since v0.1.0. */
        const val USER_DATABASE = "user.db"
        const val QURAN = "قُرآن"
        const val FIRST_SURAH = "الفاتحة"
        const val SHELF = "المرجعيات"
        const val WIFI_ONLY = "على Wi-Fi فقط"
        const val OF_ALL = "من ٦٠٤"
        const val NOTE_MENU = "خيارات الملاحظة"
        const val WRITE = "اكتب ملاحظة على هذه الآية"

        /** What the person was typing. */
        const val TYPED = "ما كنت أكتبه حين انقطع كل شيء"
        const val MORE = "وما لم يمضِ عليه لحظة"

        const val MARGIN = 100L
        const val WAIT = 30_000L
    }
}

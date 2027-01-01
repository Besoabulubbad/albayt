package app.albayt.app.shared

import android.content.Context
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextStyle
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.analytics.AnalyticsSink
import app.albayt.core.analytics.Entry
import app.albayt.core.common.AppClock
import app.albayt.core.designsystem.component.LocalPageProbe
import app.albayt.core.designsystem.component.PageProbe
import app.albayt.core.domain.MushafFonts
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.domain.StudyDoor
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.realtime.Voice
import app.albayt.core.realtime.standInModule
import app.albayt.core.realtime.standin.CastMember
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.testing.FakeVoice
import app.albayt.core.testing.RecordingSink
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.android.controller.ActivityController
import kotlin.math.roundToInt
import kotlin.time.Instant

/**
 * The real shell on a phone with a keyboard, for the tests of what the keyboard does to a page
 * (docs/specs/screens/shell.md, "The keyboard"). The test's phone has none that takes room, so the window is told of
 * one as Android tells it, at whatever height it stands ([keyboard]). It asks for none by itself either: whether the
 * app wants one is whether a field is in use ([writing]), since a field in use is what brings it up and holds it.
 */
internal class PhoneWithAKeyboard(private val compose: ComposeTestRule) {

    /** The app's screen as `MainActivity` makes it, with the [words] of the Mushaf's page told to the test. */
    class AppScreen : ComponentActivity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            setContent { CompositionLocalProvider(LocalPageProbe provides words) { App() } }
        }
    }

    val house = StandInHouse()
    val phone = house.phone(PHONE)

    private val app: Context = RuntimeEnvironment.getApplication()
    private var screen: ActivityController<AppScreen>? = null
    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private val activity: AppScreen get() = checkNotNull(screen).get()

    /** The app opens, with [person] signed in on this phone if there is one, and with the study open or not. */
    fun start(person: CastMember? = null, study: Boolean = true) {
        words.forget()
        if (person != null) runBlocking { phone.signInAs(person) }
        startKoin {
            modules(
                appModules + standInModule(house, PHONE) + module {
                    single<Context> { app }
                    single<AnalyticsSink> { RecordingSink() }
                    single { StudyDoor(study) }
                    single<Voice> { FakeVoice() }
                    single<AppClock> {
                        object : AppClock {
                            override val timeZone: TimeZone = TimeZone.UTC
                            override fun now(): Instant = Instant.fromEpochMilliseconds(house.now.ms)
                        }
                    }
                },
            )
        }
        WorkManagerTestInitHelper.initializeTestWorkManager(app, WorkManagerSetup.configuration())
        screen = Robolectric.buildActivity(AppScreen::class.java).setup()
        compose.waitForIdle()
        runBlocking {
            GlobalContext.get().get<PrepareQuran>()()
            // The reader's one question about mobile data is a sheet of its own; here it was answered long ago.
            GlobalContext.get().get<MushafFonts>().answer(allow = false)
        }
        see(QURAN)
        keyboard(0f)
    }

    fun close() {
        screen?.pause()?.stop()?.destroy()
        screen = null
        if (GlobalContext.getOrNull() != null) stopKoin()
    }

    /** Opens the page at the end of [path] over the main page, as a notification does. */
    fun open(vararg path: AppNavKey) {
        AppEntry.open(path.toList(), Entry.Notification)
        compose.waitForIdle()
    }

    /** The keyboard stands [height] dp over the bottom of the screen; nothing at 0. */
    fun keyboard(height: Float) {
        compose.runOnUiThread { activity.keyboard(height) }
        compose.waitForIdle()
    }

    // ---- What is on the screen

    fun shows(label: String): Boolean = compose.onAllNodes(named(label)).fetchSemanticsNodes().isNotEmpty()

    fun see(label: String) = compose.waitUntil("«$label»", WAIT) { shows(label) }

    fun gone(label: String) = compose.waitUntil("no «$label»", WAIT) { !shows(label) }

    fun until(what: String, condition: () -> Boolean) = compose.waitUntil(what, WAIT) {
        compose.waitForIdle()
        condition()
    }

    /** Whether a field is in use, and so holds the keyboard. */
    fun writing(): Boolean = compose.onAllNodes(isFocused() and hasSetTextAction()).fetchSemanticsNodes().isNotEmpty()

    /** A press on what says [label]: a button where one does. The last of them is a sheet's, when one is open. */
    fun tap(label: String) {
        see(label)
        val buttons = compose.onAllNodes(named(label) and button)
        val pressed = if (buttons.fetchSemanticsNodes().isNotEmpty()) buttons else compose.onAllNodes(named(label))
        pressed.onLast().performClick()
    }

    fun back() {
        compose.runOnUiThread { activity.onBackPressedDispatcher.onBackPressed() }
    }

    companion object {
        private const val PHONE = "this-phone"
        private const val QURAN = "قُرآن"
        private const val WAIT = 30_000L

        /** The words of the Mushaf's page, wherever it is on the screen. */
        val words = WordsOnScreen()

        fun named(label: String) = hasText(label) or hasContentDescription(label)
    }
}

/** A phone's own bars, in dp: over the page and under it. */
internal const val STATUS_BAR = 24f
internal const val NAVIGATION_BAR = 24f

/**
 * Tells the window of a keyboard that stands [height] dp over the bottom of the screen, as Android does while one
 * comes and goes; none at 0. The phone's own bars are there all the while.
 */
internal fun ComponentActivity.keyboard(height: Float) {
    val density = resources.displayMetrics.density
    fun px(dp: Float) = (dp * density).roundToInt()
    val insets = WindowInsetsCompat.Builder()
        .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, px(STATUS_BAR), 0, 0))
        .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, px(NAVIGATION_BAR)))
        .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, px(height)))
        .setVisible(WindowInsetsCompat.Type.ime(), height > 0f)
        .build()
    ViewCompat.dispatchApplyWindowInsets(findViewById<View>(android.R.id.content), insets)
}

/** Every word of the Mushaf that is on the screen, read from the page's own layout as each frame leaves it. */
internal class WordsOnScreen : PageProbe {
    private val told = LinkedHashMap<LayoutCoordinates, String>()

    override fun placed(line: Int, word: Int, drawn: String, style: TextStyle, at: LayoutCoordinates) {
        told[at] = "$line:$word $drawn"
    }

    fun forget() = told.clear()

    /**
     * The words of the page in front, each with its box: where it is on the screen from the top, how wide and how
     * high it is, and how far its right edge is from the page's own. A page slides a short step as it arrives and as
     * it leaves, and that is not a change of the page. Nothing while no page is laid out.
     */
    fun boxes(width: Int): Map<String, Rect> {
        told.keys.removeAll { !it.isAttached }
        val seen = told.entries
            .map { (at, word) -> word to Rect(at.positionInRoot(), at.sizeInPx()) }
            .filter { (_, box) -> box.center.x > 0f && box.center.x < width }
        val edge = seen.maxOfOrNull { (_, box) -> box.right } ?: return emptyMap()
        return seen.associate { (word, box) -> word to box.translate(-edge, 0f) }
    }

    private fun LayoutCoordinates.sizeInPx() = Size(size.width.toFloat(), size.height.toFloat())
}

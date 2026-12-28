package app.albayt.app.shared.film

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.app.shared.App
import app.albayt.app.shared.AppEntry
import app.albayt.app.shared.WorkManagerSetup
import app.albayt.app.shared.appModules
import app.albayt.core.analytics.Entry
import app.albayt.core.audio.AudioEngine
import app.albayt.core.audio.RecitationSource
import app.albayt.core.common.AppClock
import app.albayt.core.common.AppResult
import app.albayt.core.common.CorrectedClock
import app.albayt.core.domain.MushafFonts
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.quran.font.PageFontStore
import app.albayt.core.testing.film.Frames
import app.albayt.core.testing.film.Stage
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import java.io.File
import java.time.Duration
import java.util.concurrent.Executors
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt
import kotlin.time.Instant

/**
 * One phone of the main page's moving pictures: the real app, opened as a phone opens it, taken through a script on
 * the picture's own time and drawn frame by frame. Nothing on it is drawn for the picture. The sound has no engine
 * behind it and the clock begins at a chosen [moment]; both run on the picture's time.
 *
 * What it leaves in [to] is its frames and `track.txt`, a line for each: its file, and where a finger is and how far
 * down, if there is one. Frames that are alike are one file. [FilmStage] puts two phones beside each other.
 */
internal class FilmedPhone(
    private val compose: ComposeTestRule,
    private val to: File,
    private val dark: Boolean,
    private val moment: Instant,
    private val zone: TimeZone = TimeZone.UTC,
    private val sound: Sound = Sound(),
) {
    class AppScreen : ComponentActivity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            setTheme(android.R.style.Theme_DeviceDefault_Light_NoActionBar)
            super.onCreate(savedInstanceState)
            setContent { App() }
        }
    }

    private val app: Context = RuntimeEnvironment.getApplication()
    private var screen: ActivityController<AppScreen>? = null
    private val writers = Executors.newFixedThreadPool(WRITERS)
    private val waiting = Semaphore(WRITERS * 2)
    private var last: Bitmap? = null
    private var name = ""
    private var number = 0
    private val track = StringBuilder()
    private var finger: Finger? = null

    /** The picture's time, in milliseconds from its first frame. */
    var now = 0
        private set

    /** The phone's clock. It says [moment] at the first frame, and stands a little before it until then. */
    private val clock = object : AppClock {
        var began: Long? = null
        override val timeZone = zone
        override fun now(): Instant {
            val since = began?.let { SystemClock.elapsedRealtime() - it } ?: -BEFORE
            return Instant.fromEpochMilliseconds(moment.toEpochMilliseconds() + since)
        }
    }

    /** The app opens, with the printed page's fonts of [pages] on it as if they were read before. */
    fun open(pages: Iterable<Int>) {
        to.deleteRecursively()
        to.mkdirs()
        if (dark) RuntimeEnvironment.setQualifiers("+night")
        startKoin {
            modules(
                appModules + module {
                    single<Context> { app }
                    single<RecitationSource> { ItsTimes() }
                    single<AudioEngine> { sound }
                    single<AppClock> { clock }
                },
            )
        }
        WorkManagerTestInitHelper.initializeTestWorkManager(app, WorkManagerSetup.configuration())
        runBlocking { itsFonts(pages) }
        screen = Robolectric.buildActivity(AppScreen::class.java).setup()
        compose.waitForIdle()
        runBlocking {
            GlobalContext.get().get<PrepareQuran>()()
            // The reader's one question about mobile data was answered long ago.
            GlobalContext.get().get<MushafFonts>().answer(allow = false)
        }
        bars()
    }

    fun close() {
        writers.shutdown()
        check(writers.awaitTermination(2, TimeUnit.MINUTES)) { "the frames were not all written" }
        File(to, "track.txt").writeText(track.toString())
        screen?.pause()?.stop()?.destroy()
        if (GlobalContext.getOrNull() != null) stopKoin()
    }

    private suspend fun itsFonts(pages: Iterable<Int>) {
        val store = GlobalContext.get().get<PageFontStore>()
        val woffs = File(checkNotNull(System.getenv("QPC_WOFF_DIR")) { "QPC_WOFF_DIR names no page fonts" })
        pages.forEach {
            check(
                store.save(it, File(woffs, "p$it.woff").readBytes()) is AppResult.Success,
            ) { "page $it" }
        }
        val names = File(checkNotNull(System.getenv("SURAH_NAMES_WOFF")) { "SURAH_NAMES_WOFF names no font" })
        check(store.saveSurahNames(names.readBytes()) is AppResult.Success) { "the surah names' font" }
    }

    /** The phone's own bars over the app, as its window tells of them; the camera and the line are the stage's. */
    private fun bars() {
        val activity = checkNotNull(screen).get()
        fun px(dp: Int) = (dp * activity.resources.displayMetrics.density).roundToInt()
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, px(Stage.TOP_BAR), 0, 0))
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, px(Stage.FOOT_BAR)))
            .build()
        compose.runOnUiThread {
            // Whatever asks for them again on the way is told the same: this machine's window has none of its own.
            val content = activity.findViewById<View>(android.R.id.content)
            ViewCompat.setOnApplyWindowInsetsListener(content) { _, _ -> insets }
            ViewCompat.dispatchApplyWindowInsets(content, insets)
        }
        compose.waitForIdle()
    }

    // ---- What is on the phone

    fun one(what: SemanticsMatcher): SemanticsNodeInteraction = compose.onAllNodes(what).onFirst()

    /** What says [label] to the eye or to a screen reader: whole, in a [part] of it, or at its [start]. */
    fun named(label: String, part: Boolean = false, start: Boolean = false): SemanticsNodeInteraction = one(
        if (!part && !start) hasText(label) or hasContentDescription(label) else says(label, start),
    )

    private fun says(label: String, start: Boolean) = SemanticsMatcher("says «$label»") { node ->
        val words = node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } +
            node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
        // «الآية ١» is not «الآية ١٢».
        words.any { if (start) it.startsWith(label) && it.getOrNull(label.length)?.isDigit() != true else label in it }
    }

    fun see(label: String, part: Boolean = false) = compose.waitUntil("«$label»", WAIT) {
        compose.waitForIdle()
        runCatching { named(label, part).fetchSemanticsNode() }.isSuccess
    }

    /** A press before the picture begins. */
    fun tap(label: String, part: Boolean = false) {
        see(label, part)
        named(label, part).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
    }

    fun back() {
        compose.runOnUiThread { checkNotNull(screen).get().onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    /** Opens [page] over the main page, as a notification does. */
    fun opens(page: AppNavKey) {
        AppEntry.open(listOf(page), Entry.Notification)
        compose.waitForIdle()
    }

    // ---- The picture's time

    /** Takes the phone through [script], from its first frame to [length]. */
    fun film(length: Int, script: Script) {
        compose.mainClock.autoAdvance = false
        clock.began = SystemClock.elapsedRealtime() + WARM_UP * FRAME
        // The service has told the phone the time, as it does with its first answer: the radio lights its ayah by it.
        GlobalContext.get().get<CorrectedClock>().learn(clock.now())
        repeat(WARM_UP) { pass() }
        val only = Frames.onlyAt()
        val acts = script.acts.sortedBy { it.at }.toMutableList()
        while (now < length) {
            while (acts.isNotEmpty() && acts.first().at <= now) acts.removeAt(0).does(this)
            pass()
            if (only == null || only.any { it in now until now + FRAME }) draw()
            now += FRAME
        }
    }

    /**
     * A frame's time passes: on the main thread, in Compose's clock, and on this machine as well, for what the app
     * does on another thread takes as long as it takes.
     */
    private fun pass() {
        val began = System.nanoTime()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(FRAME.toLong()))
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(FRAME.toLong())
        val left = FRAME - (System.nanoTime() - began) / NANOS
        if (left > 0) Thread.sleep(left)
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun draw() {
        val metrics = app.resources.displayMetrics
        val picture = Bitmap.createBitmap(metrics.widthPixels, metrics.heightPixels, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(picture)
        windows().forEach { view ->
            val at = IntArray(2).also(view::getLocationOnScreen)
            canvas.save()
            canvas.translate(at[0].toFloat(), at[1].toFloat())
            view.draw(canvas)
            canvas.restore()
        }
        if (last?.sameAs(picture) != true) {
            name = "%04d.png".format(++number)
            last = picture
            val file = File(to, name)
            waiting.acquire()
            writers.execute {
                file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, FULL, it) }
                waiting.release()
            }
        }
        track.append("$now $name ${finger?.at(now) ?: "-"}\n")
    }

    /** Every window of the app, the lowest first: its own, and those of the bars and sheets that stand over it. */
    private fun windows(): List<View> {
        val global = Class.forName("android.view.WindowManagerGlobal")
        val views = global.getDeclaredField("mViews").apply { isAccessible = true }
        return (views.get(global.getMethod("getInstance").invoke(null)) as List<*>).filterIsInstance<View>()
            .filter { it.visibility == View.VISIBLE && it.width > 0 }
    }

    // ---- A finger

    /** Where a thing is on the phone's screen: its window may stand anywhere on it, as the ayah's bar does. */
    private fun SemanticsNode.onScreen(): Rect {
        val window = IntArray(2).also((root as RootForTest as ViewRootForTest).view::getLocationOnScreen)
        return boundsInRoot.translate(window[0].toFloat(), window[1].toFloat())
    }

    /** Where a finger comes down and when, how it goes from there, and when it lifts. */
    private class Finger(val path: List<Pair<Int, Offset>>) {
        private val downAt = path.first().first
        private val upAt = maxOf(path.last().first, downAt + Script.HOLDS)

        fun where(now: Int): Offset {
            val next = path.firstOrNull { it.first > now } ?: return path.last().second
            val from = path.lastOrNull { it.first <= now } ?: return path.first().second
            val share = (now - from.first) / (next.first - from.first).toFloat()
            // It sets off and comes to rest softly.
            val eased = share * share * (3 - 2 * share)
            return from.second + (next.second - from.second) * eased
        }

        /** Its place, how much of it is there, and whether it is down. */
        fun at(now: Int): String? {
            val there = when {
                now < downAt -> 1f - (downAt - now) / Script.COMES.toFloat()
                now <= upAt -> 1f
                else -> 1f - (now - upAt) / Script.GOES.toFloat()
            }
            if (there <= 0f) return null
            val place = where(now)
            return "${place.x.roundToInt()} ${place.y.roundToInt()} ${"%.2f".format(java.util.Locale.ROOT, there)} " +
                if (now in downAt until upAt) "down" else "up"
        }
    }

    /** What a phone is taken through, each thing at its moment. */
    internal class Script(build: Script.() -> Unit) {
        class Act(val at: Int, val does: FilmedPhone.() -> Unit)

        val acts = mutableListOf<Act>()

        init {
            build()
        }

        fun at(moment: Int, does: FilmedPhone.() -> Unit) {
            acts += Act(moment, does)
        }

        /** A finger comes down on [what], holds for [long], and the app answers it as it answers any press. */
        fun press(moment: Int, what: FilmedPhone.() -> SemanticsNodeInteraction) {
            lateinit var pressed: SemanticsNodeInteraction
            at(moment - COMES) {
                pressed = what()
                val place = pressed.fetchSemanticsNode().onScreen().center
                finger = Finger(listOf(moment to place, moment + HOLDS to place))
            }
            at(moment) { pressed.performTouchInput { down(center) } }
            // What was pressed may be gone by now, and the finger lifts from what took its place.
            at(moment + HOLDS) { runCatching { pressed.performTouchInput { up() } } }
        }

        /** A finger draws [what] by [by] of its own size, from [from] to [until], and lifts when it is at rest. */
        fun drag(from: Int, until: Int, start: Offset, by: Offset, what: FilmedPhone.() -> SemanticsNodeInteraction) {
            lateinit var drawn: SemanticsNodeInteraction
            at(from - COMES) {
                drawn = what()
                val box = drawn.fetchSemanticsNode().onScreen()
                val first = Offset(box.left + box.width * start.x, box.top + box.height * start.y)
                val end = first + Offset(box.width * by.x, box.height * by.y)
                finger = Finger(listOf(from to first, until to end))
            }
            at(from) { drawn.performTouchInput { down(Offset(width * start.x, height * start.y)) } }
            for (moment in from + FRAME..until step FRAME) {
                at(moment) {
                    val place = checkNotNull(finger).where(moment) - drawn.fetchSemanticsNode().onScreen().topLeft
                    drawn.performTouchInput { moveTo(place, delayMillis = FRAME.toLong()) }
                }
            }
            // It rests before it lifts, so nothing is thrown.
            at(until + REST) { runCatching { drawn.performTouchInput { up() } } }
        }

        /** [words] are typed into [where], a letter every [every]. */
        fun types(moment: Int, words: String, every: Int = LETTER, where: FilmedPhone.() -> SemanticsNodeInteraction) {
            words.forEachIndexed { i, letter ->
                at(moment + i * every) { where().performTextInput(letter.toString()) }
            }
        }

        companion object {
            const val COMES = 288
            const val HOLDS = 144
            const val GOES = 336
            private const val REST = 96
            private const val LETTER = 144
        }
    }

    companion object {
        private const val FRAME = Frames.FRAME

        /** The phone's window, its own bars among it, in the stage's own pixels. */
        const val WINDOW = "w${Stage.SCREEN_WIDE}dp-h${Stage.SCREEN_HIGH}dp-port-notnight-196dpi"

        private const val WAIT = 60_000L
        private const val WARM_UP = 40
        private const val BEFORE = 60_000L
        private const val WRITERS = 4
        private const val FULL = 100
        private const val NANOS = 1_000_000L
    }
}

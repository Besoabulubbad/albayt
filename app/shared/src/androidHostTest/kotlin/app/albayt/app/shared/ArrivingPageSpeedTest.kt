package app.albayt.app.shared

import android.content.Context
import android.graphics.Picture
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.remember
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.designsystem.tokens.Durations
import app.albayt.core.domain.MushafFonts
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.platform.MotionSettings
import app.albayt.core.quran.font.PageFontStore
import app.albayt.core.testing.FakeMotionSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.LocalResourceReader
import org.jetbrains.compose.resources.ResourceReader
import org.junit.After
import org.junit.Assume.assumeTrue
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
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertTrue

/**
 * What a page costs as it arrives (docs/testing/README.md, "Speed on the developer's machine";
 * docs/specs/screens.md, "One page gives way to the next"). The real shell over the real Quran, with the clock held:
 * a page is asked for, and the frames are then run one by one until the page is there and nothing changes any
 * more. For each frame it reads how long this machine's main thread worked, whether the screen was composed again,
 * how many statements SQLite ran and how many resource files were read.
 *
 * - **It is this machine's time, not a phone's.** A frame here is composing, measuring and laying out, on a JVM; it
 *   does not draw, and it is several times faster than a phone. The numbers are for comparing before with after, and
 *   for finding which frames are heavy. Whether a phone drops frames is measured on a phone.
 * - **What it guards.** A change that quietly makes a page arrive in more frames, read the database where it did
 *   not, or take several times longer, fails here ([Bars]). The counts are bars on every machine; the times, on
 *   the machine they were measured on, with room for whatever else it is doing.
 * - Each frame is given a few real milliseconds before the next, so that what was read on other threads comes back
 *   into a frame as it does on a phone; that wait is not counted.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ArrivingPageSpeedTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val koin get() = GlobalContext.get()
    private val statements = SqliteStatements()
    private val filesRead = AtomicInteger()

    @After
    fun close() = stopKoin()

    /** As a phone is before the Mushaf's fonts have come: names and pages are drawn in the app's own fonts. */
    @Test
    fun a_page_arrives_within_its_bars_before_the_mushafs_fonts_are_here() {
        open()
        val measured = measure("fonts not here")
        val over = Arrival.entries.mapNotNull { arrival -> arrival.bars.broken(arrival, measured.getValue(arrival)) }
        assertTrue(over.isEmpty(), over.joinToString("\n"))
    }

    /**
     * As most people have it: the surahs' names in their own font and the reader's page in its own. Run when
     * SURAH_NAMES_WOFF names the names' font and QPC_WOFF_DIR a folder of the pages' (never in the repository,
     * ADR 0013). Printed, not held to a bar: the check does not have both fonts.
     */
    @Test
    fun a_page_arrives_with_the_mushafs_own_fonts() {
        val names = System.getenv("SURAH_NAMES_WOFF")?.takeIf { it.isNotBlank() }?.let(::File)
        val pages = System.getenv("QPC_WOFF_DIR")?.takeIf { it.isNotBlank() }?.let(::File)
        assumeTrue("SURAH_NAMES_WOFF and QPC_WOFF_DIR name no fonts", names != null && pages != null)
        open { store ->
            store.saveSurahNames(checkNotNull(names).readBytes())
            PAGES_KEPT.forEach { page -> store.save(page, File(pages, "p$page.woff").readBytes()) }
        }
        measure("fonts here")
    }

    /** Walks the arrivals [WARM_UP] times unread, then [RUNS] times read, and prints what each arrival cost. */
    private fun measure(fonts: String): Map<Arrival, List<Run>> {
        repeat(WARM_UP) { walk { _, _ -> } }
        val runs = Arrival.entries.associateWith { mutableListOf<Run>() }
        repeat(RUNS) { walk { arrival, run -> runs.getValue(arrival) += run } }
        Arrival.entries.forEach { println(report(fonts, it, runs.getValue(it))) }
        return runs
    }

    /** Every arrival once, each from the page a person reaches it from. What is between them is not read. */
    private fun walk(read: (Arrival, Run) -> Unit) {
        Arrival.entries.forEach { arrival ->
            when (arrival) {
                Arrival.Index, Arrival.Main, Arrival.Account, Arrival.Settings -> Unit
                Arrival.Search -> go { tap(QURAN) }
                Arrival.Reader -> go { back() }
                Arrival.Moon -> {
                    go { back() }
                    go { back() }
                    see(MOON)
                }
            }
            read(arrival, arrive(arrival))
            if (arrival == Arrival.Moon) go { back() }
        }
        go { back() }
        go { back() }
        see(DHIKR)
    }

    /** [arrival], read frame by frame, from the tap until the page is there and nothing changes any more. */
    private fun arrive(arrival: Arrival): Run {
        compose.waitForIdle()
        Thread.sleep(REST_MS)
        compose.waitForIdle()
        counted()
        compose.mainClock.autoAdvance = false
        val frames = mutableListOf<Frame>()
        try {
            frames += frame {
                when (arrival) {
                    Arrival.Main -> pressBack()
                    else -> press(arrival.door)
                }
            }
            var quiet = 0
            var there = false
            while (!there && frames.size < GIVE_UP) {
                // What was read on other threads has this long to come back, as it has a frame's time on a phone.
                Thread.sleep(PACE_MS)
                val next = frame {
                    compose.waitForIdle()
                    compose.mainClock.advanceTimeByFrame()
                    compose.waitForIdle()
                }
                frames += next
                quiet = if (next.worked) 0 else quiet + 1
                there = frames.size > CHANGE && quiet >= QUIET && shows(arrival.arrived) && !shows(arrival.left)
            }
            assertTrue(there, "${arrival.title}: the page was not there and still after $GIVE_UP frames")
            return Run(frames.dropLast(quiet), drawnOnce())
        } finally {
            compose.mainClock.autoAdvance = true
            compose.waitForIdle()
        }
    }

    /** Runs [work] as one frame: how long the main thread was in it, and what was composed, asked and read. */
    private fun frame(work: () -> Unit): Frame {
        val started = System.nanoTime()
        work()
        val took = System.nanoTime() - started
        val now = counted()
        return Frame(took, now.composed > 0, now.statements, now.files)
    }

    private var composedBefore = 0L

    /** What happened since this was last asked: compositions that changed the screen, statements, files read. */
    private fun counted(): Counted {
        val composed = Recomposer.runningRecomposers.value.sumOf { it.changeCount }
        val since = composed - composedBefore
        composedBefore = composed
        return Counted(since, statements.sinceLast(), filesRead.getAndSet(0))
    }

    /**
     * The arrived page drawn once into a list of drawing commands, nothing rastered: about what its first frame
     * spends drawing on the main thread. Null where this runtime cannot.
     */
    private fun drawnOnce(): Long? = runCatching {
        val view = compose.activity.window.decorView
        val picture = Picture()
        val started = System.nanoTime()
        view.draw(picture.beginRecording(view.width, view.height))
        picture.endRecording()
        System.nanoTime() - started
    }.getOrNull()

    private fun report(fonts: String, arrival: Arrival, runs: List<Run>): String {
        val byTime = runs.sortedBy { it.nanos }
        val middle = byTime[byTime.size / 2]
        val drawn = runs.mapNotNull { it.drawn }.takeIf { it.isNotEmpty() }?.let { "${ms(median(it))} ms" }
        val asked = runs.map { it.statements }.takeIf { null !in it }?.let { median(it.filterNotNull()) }
        return buildString {
            append("ARRIVING PAGE, $fonts, ${arrival.title}: ")
            append("${ms(median(runs.map { it.nanos }))} ms median, ${ms(byTime.last().nanos)} ms worst, ")
            append("${ms(byTime.first().nanos)} ms fastest; ")
            append("heaviest frame ${ms(median(runs.map { it.heaviest }))} ms; ")
            append("heavy frames ${median(runs.map { it.heavy })}; ")
            append("composed in ${median(runs.map { it.composed.size })} frames; ")
            append("statements ${asked ?: NOT_READ}; files read ${median(runs.map { it.files })}; ")
            append("drawn once ${drawn ?: NOT_READ}; host times, $RUNS runs\n")
            append("    the median run, frame by frame (ms, * composed): ")
            append(middle.frames.joinToString(" | ") { ms(it.nanos) + if (it.composed) "*" else "" })
        }
    }

    private fun open(keep: suspend (PageFontStore) -> Unit = {}) {
        val app = RuntimeEnvironment.getApplication()
        val setting = module {
            single<Context> { app }
            single<MotionSettings> { FakeMotionSettings(reduceMotion = false) }
        }
        startKoin { modules(appModules + setting) }
        WorkManagerTestInitHelper.initializeTestWorkManager(app, WorkManagerSetup.configuration())
        runBlocking {
            keep(koin.get<PageFontStore>())
            // The reader asks once about fetching its fonts over mobile data; here that was answered long ago.
            koin.get<MushafFonts>().answer(allow = false)
        }
        compose.setContent { WithFilesCounted { App() } }
        runBlocking {
            koin.get<PrepareQuran>()()
            koin.get<MushafFonts>().surahNames().first()
        }
        see(QURAN)
        see(MOON)
    }

    /** The app with every resource file it reads counted. */
    @OptIn(ExperimentalResourceApi::class)
    @Composable
    private fun WithFilesCounted(content: @Composable () -> Unit) {
        val real = LocalResourceReader.current
        val counting = remember(real) { CountingReader(real, filesRead) }
        CompositionLocalProvider(LocalResourceReader provides counting, content = content)
    }

    private fun press(label: String) = compose.onAllNodes(named(label)).onFirst().performClick()

    private fun pressBack() = compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

    /** A step between two arrivals, with the clock running, until the screen is still. */
    private fun go(step: () -> Unit) {
        compose.waitForIdle()
        step()
        compose.waitForIdle()
    }

    private fun tap(label: String) {
        see(label)
        press(label)
    }

    private fun back() = pressBack()

    private fun see(label: String) = compose.waitUntil(WAIT) { shows(label) }

    private fun shows(label: String): Boolean = compose.onAllNodes(named(label)).fetchSemanticsNodes().isNotEmpty()

    private fun named(label: String) = hasText(label) or hasContentDescription(label, substring = label == MOON)

    /**
     * The arrivals that are read, in the order they are walked. [door] is what is pressed (Back, for the main page);
     * [arrived] is on the arriving page alone and [left] on the page it takes the place of.
     */
    private enum class Arrival(
        val title: String,
        val door: String,
        val arrived: String,
        val left: String,
        val bars: Bars,
    ) {
        Index("main → قُرآن (the index)", QURAN, FIRST_SURAH, DHIKR, Bars(composedIn = 8, statements = 0, ms = 60)),
        Main("قُرآن → main (back)", "", DHIKR, MENU, Bars(composedIn = 8, statements = 0, ms = 60)),
        Search("the index → search", SEARCH, ADVANCED, MENU, Bars(composedIn = 9, statements = 4, ms = 80)),
        Reader("the index → the reader at a page", THIRD_SURAH, OF_ALL, MENU, Bars(11, statements = 34, ms = 180)),
        Moon("main → the Moon page", MOON, NO_CITY, DHIKR, Bars(composedIn = 8, statements = 6, ms = 70)),
        Account("main → حسابي", ACCOUNT, ABOUT, DHIKR, Bars(composedIn = 8, statements = 0, ms = 60)),
        Settings("حسابي → الإعدادات", SETTINGS, LOOK, ABOUT, Bars(composedIn = 8, statements = 12, ms = 80)),
    }

    /**
     * The most an arrival may cost, from what it cost on 25 December 2026 (docs/specs/screens.md, "One page gives
     * way to the next", has the numbers).
     *
     * - [composedIn]: the frames in which the screen is composed, the middle of the ten runs. Then: 5 for most (the
     *   history changes, the page is composed, what it read arrives, and two as the page that left is taken down),
     *   6 for the search, 8 for the reader, whose two pages beside the open one follow it. Three more are let pass.
     * - [statements]: the statements SQLite runs, the middle of the ten runs. Then: none for the index, the main
     *   page and حسابي; 2 for the search, 26 for the reader, 3 for the Moon page, 6 for الإعدادات (7 since
     *   26 December 2026, when its moon row began to say whether anything reminds; 10 since 31 December 2026, when
     *   the row «تلاوة اليوم» began to name the recitations that are on).
     * - [ms]: the fastest of the ten runs on the machine this was measured on, at about four times what it
     *   took there while the machine was busy with other work. A run is slowed by what else the machine does and
     *   never made faster; elsewhere the times are printed and not held.
     */
    private class Bars(private val composedIn: Int, private val statements: Int, private val ms: Int) {
        fun broken(arrival: Arrival, runs: List<Run>): String? {
            val composed = median(runs.map { it.composed.size })
            val asked = runs.mapNotNull { it.statements }.takeIf { it.isNotEmpty() }?.let { median(it) } ?: 0
            val fastest = runs.minOf { it.nanos }
            return listOfNotNull(
                "composed in $composed frames, over $composedIn".takeIf { composed > composedIn },
                "$asked statements, over $statements".takeIf { asked > statements },
                "the fastest run took ${ms(fastest)} ms, over $ms"
                    .takeIf { onTheMachineMeasured() && fastest > ms * NANOS_IN_MS },
            ).takeIf { it.isNotEmpty() }?.joinToString("; ", prefix = "${arrival.title}: ")
        }
    }

    private companion object {
        const val QURAN = "قُرآن"
        const val DHIKR = "ذِكر"
        const val FIRST_SURAH = "الفاتحة"
        const val THIRD_SURAH = "آل عمران"
        const val MENU = "خيارات أخرى"
        const val SEARCH = "ابحث ، أو اكتب سورة وآية"
        const val ADVANCED = "بحث متقدم"
        const val OF_ALL = "من ٦٠٤"
        const val MOON = "القمر"
        const val NO_CITY = "اختر مدينتك لترى الشروق والغروب"
        const val ACCOUNT = "حسابي"
        const val ABOUT = "عن البيت"
        const val SETTINGS = "الإعدادات"
        const val LOOK = "المظهر"
        const val WAIT = 10_000L
        const val NOT_READ = "not read"

        /** The pages the reader holds ready around the third surah's first, kept as downloaded fonts are. */
        val PAGES_KEPT = 48..52

        const val WARM_UP = 3
        const val RUNS = 10

        const val FRAME_MS = 16

        /** The frames a change of page takes: none is called still before they have passed. */
        val CHANGE = Durations.slow / FRAME_MS + 2

        /** The page is still when this many frames in a row composed nothing and asked the database nothing. */
        const val QUIET = 6
        const val GIVE_UP = 240

        /** Real time between two frames, for what is read on other threads; and before an arrival, to be at rest. */
        const val PACE_MS = 8L
        const val REST_MS = 40L

        private fun onTheMachineMeasured(): Boolean =
            System.getProperty("os.name").orEmpty().startsWith("Mac") && System.getProperty("os.arch") == "aarch64"
    }
}

/** What happened between two readings: compositions that changed the screen, statements run, files read. */
private class Counted(val composed: Long, val statements: Int?, val files: Int)

/**
 * One frame: the main thread's time in it, whether the screen was composed again in it, and what was asked of the
 * database ([statements], null where that cannot be read) and of the resource [files] since the frame before.
 */
private class Frame(val nanos: Long, val composed: Boolean, val statements: Int?, val files: Int) {
    /** Something happened in it or before it that the page was waiting for. */
    val worked: Boolean get() = composed || (statements ?: 0) > 0 || files > 0
}

/** One arrival: its [frames] from the press to the last that did something, and its page [drawn] once. */
private class Run(val frames: List<Frame>, val drawn: Long?) {
    val nanos: Long = frames.sumOf { it.nanos }
    val heaviest: Long = frames.maxOf { it.nanos }

    /** Frames this machine needed over [HEAVY_MS] for: a phone, several times slower, would not end them in time. */
    val heavy: Int = frames.count { it.nanos > HEAVY_MS * NANOS_IN_MS }

    /** The frames in which the screen was composed again, counted from the press. */
    val composed: List<Int> = frames.indices.filter { frames[it].composed }
    val statements: Int? = if (frames.any { it.statements == null }) null else frames.sumOf { it.statements ?: 0 }
    val files: Int = frames.sumOf { it.files }
}

/** A quarter of a frame's time on this machine. */
private const val HEAVY_MS = 4.0
private const val NANOS_IN_MS = 1_000_000.0

private fun ms(nanos: Long): String = "%.1f".format(nanos / NANOS_IN_MS)

private fun median(values: List<Long>): Long = values.sorted().let { (it[(it.size - 1) / 2] + it[it.size / 2]) / 2 }

@JvmName("medianOfCounts")
private fun median(values: List<Int>): Int = values.sorted().let { it[it.size / 2] }

/** The app's own reader of resource files, with each read counted. */
@OptIn(ExperimentalResourceApi::class)
private class CountingReader(private val real: ResourceReader, private val reads: AtomicInteger) : ResourceReader {
    override suspend fun read(path: String): ByteArray {
        reads.incrementAndGet()
        return real.read(path)
    }

    override suspend fun readPart(path: String, offset: Long, size: Long): ByteArray {
        reads.incrementAndGet()
        return real.readPart(path, offset, size)
    }

    override fun getUri(path: String): String = real.getUri(path)
}

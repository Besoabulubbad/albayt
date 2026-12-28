package app.albayt.core.designsystem.component

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * The moon's pictures as they are made and kept (`MoonPictures`; docs/specs/screens.md, "The Moon page"): the file
 * of the surface is the one given; a picture is shaded once and then found; what is kept has a bound; and a moon
 * whose picture is not there yet draws the same moon small in its first frame, and its true picture as soon as it
 * is made, without composing again.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class MoonPicturesTest {

    @get:Rule
    val compose = createComposeRule()

    @Before
    fun nothingKept() = MoonPictures.forget()

    @Test
    fun the_surface_is_the_file_given() = runBlocking<Unit> { theSurfaceIsTheFileGiven() }

    @Test
    fun a_picture_is_the_rule_s_pixels_and_is_shaded_once() = runBlocking<Unit> {
        val key = MoonKey.of(HEAD, lit = 0.31f, waxing = false, southernSky = false)
        assertNull(MoonPictures.kept(key))
        val made = MoonPictures.make(key, Dispatchers.Default)
        assertSame(made, MoonPictures.make(key, Dispatchers.Default), "found, not shaded again")
        assertSame(made, MoonPictures.kept(key))

        val surface = assertNotNull(MoonPictures.surface())
        val rule = moonPixels(HEAD, key.sun, surface.at(HEAD))
        val drawn = made.toPixelMap()
        // Where the disc is whole the picture holds the rule's colours exactly: the middle, a lit and an unlit point.
        val points = listOf(HEAD / 2 to HEAD / 2, HEAD / 4 to HEAD / 2, 3 * HEAD / 4 to HEAD / 2, HEAD / 2 to HEAD / 5)
        points.forEach { (x, y) -> assertEquals(rule[y * HEAD + x], drawn[x, y].toArgbInt(), "the pixel at $x, $y") }
        assertEquals(0f, drawn[0, 0].alpha, "a corner is clear")
    }

    @Test
    fun what_is_kept_has_a_bound_and_the_pictures_asked_for_last_stay() = runBlocking<Unit> {
        val page = 600 // tonight's moon on its page at the densest screen: 150 dp at 4 pixels a dp, 1.44 MB
        val keys = (1..5).map { MoonKey.of(page, lit = it / 10f, waxing = true, southernSky = false) }
        keys.forEach { MoonPictures.make(it, EmptyCoroutineContext) }
        assertTrue(MoonPictures.bytes <= MoonPictures.KEPT_BYTES, "${MoonPictures.bytes} bytes are kept")
        assertEquals(2 * page * page * 4L, MoonPictures.bytes, "two of them fit in 4 MB")
        assertNull(MoonPictures.kept(keys.first()), "the eldest was let go")
        assertNotNull(MoonPictures.kept(keys.last()))
        assertNotNull(MoonPictures.kept(keys[3]))
    }

    @Test
    fun a_month_the_page_and_the_head_are_all_kept_on_a_phone() = runBlocking<Unit> {
        // 3 pixels a dp: thirty nights of 90, tonight's of 450 and the head's of 108 are 1.83 MB together.
        val nights = (1..30).map { MoonKey.of(90, lit = it / 31f, waxing = it < 16, southernSky = false) }
        val all = nights + MoonKey.of(450, 0.5f, true, false) + MoonKey.of(HEAD, 0.5f, true, false)
        all.forEach { MoonPictures.make(it, EmptyCoroutineContext) }
        assertTrue(all.all { MoonPictures.kept(it) != null })
        assertEquals((30 * 90 * 90 + 450 * 450 + HEAD * HEAD) * 4L, MoonPictures.bytes)
    }

    @Test
    fun the_stand_in_is_the_same_moon_small_and_is_there_at_once() = runBlocking<Unit> {
        MoonPictures.surface()
        val key = MoonKey.of(450, lit = 0.5f, waxing = true, southernSky = false)
        val small = MoonPictures.standIn(key)
        assertEquals(48, small.width)
        assertSame(small, MoonPictures.standIn(key), "kept as well")
        val drawn = small.toPixelMap()
        // A half moon that grows: lit on the right, unlit on the left, and neither is one flat colour.
        assertTrue(drawn[36, 24].red > 0.5f, "the right is lit")
        assertTrue(drawn[12, 24].red < 0.3f, "the left is not")
    }

    /**
     * A moon whose picture is still being made: the first frame is not empty and not the old flat drawing. It is
     * the stand-in, the same moon at a quarter the size; the picture follows when it is made.
     */
    @Test
    fun a_moon_shows_its_stand_in_first_and_its_picture_when_it_is_made() {
        val held = Held()
        var shown: ImageBitmap? = null
        val key = MoonKey.of(PAGE, lit = 0.5f, waxing = true, southernSky = false)
        compose.setContent {
            CompositionLocalProvider(LocalFrameDrawing provides held) { shown = moonPicture(key).value }
        }
        compose.waitForIdle()
        assertEquals(48, shown?.width, "the first frame draws the stand-in")
        assertNull(MoonPictures.kept(key))

        held.letGo()
        compose.waitUntil(WAIT) { MoonPictures.kept(key) != null }
        compose.waitForIdle()
        assertSame(MoonPictures.kept(key), shown, "then the picture")
    }

    @Test
    fun a_moon_whose_phase_moves_on_keeps_its_last_picture_until_the_next_is_made() {
        var lit by mutableFloatStateOf(0.5f)
        val held = Held()
        val seen = mutableListOf<Int>()
        runBlocking { MoonPictures.make(MoonKey.of(PAGE, 0.5f, true, false), EmptyCoroutineContext) }
        compose.setContent {
            CompositionLocalProvider(LocalFrameDrawing provides held) {
                seen += moonPicture(MoonKey.of(PAGE, lit, waxing = true, southernSky = false)).value.width
            }
        }
        compose.waitForIdle()
        val next = MoonKey.of(PAGE, 0.501f, waxing = true, southernSky = false)
        lit = 0.501f
        compose.waitForIdle()
        assertNull(MoonPictures.kept(next), "the next picture is still being made")
        assertTrue(seen.size >= 2 && seen.all { it == PAGE }, "the last picture all along, never the stand-in: $seen")
        held.letGo()
        compose.waitUntil(WAIT) { MoonPictures.kept(next) != null }
    }

    /**
     * The moon in the app's three sizes (the head's 36, the page's 150, a night's 30). Each picture arrives after
     * the moon was first drawn, and its arrival only draws the moon again: nothing is composed for it, so a page
     * that arrives is not composed a second time for its moon.
     */
    @Test
    fun a_picture_that_arrives_is_drawn_and_composes_nothing() {
        val held = Held()
        compose.setContent {
            CompositionLocalProvider(LocalFrameDrawing provides held) {
                AppTheme {
                    MoonPhase(LIT, waxing = false, size = 36.dp)
                    MoonPhase(LIT, waxing = false, size = 150.dp)
                    MoonPhase(LIT, waxing = false, size = 30.dp, light = false)
                }
            }
        }
        compose.waitForIdle()
        val keys = listOf(HEAD, PAGE, NIGHT).map { MoonKey.of(it, LIT, waxing = false, southernSky = false) }
        assertTrue(keys.none { MoonPictures.kept(it) != null })
        val composedBefore = composed()

        held.letGo()
        compose.waitUntil(WAIT) { keys.all { MoonPictures.kept(it) != null } }
        compose.waitForIdle()
        assertEquals(composedBefore, composed(), "the pictures' arrival composed nothing")
    }

    /**
     * What a moon costs, on this machine (a JVM several times faster than a phone; the numbers are for comparing and
     * are printed with every run). The stand-ins are the part the main thread pays, in the frame a page arrives
     * whose moons are not kept yet: the month's thirty at once are the most there is. The pictures themselves are
     * shaded off the main thread.
     */
    @Test
    fun what_a_moon_costs_is_printed_and_the_stand_ins_stay_cheap() = runBlocking<Unit> {
        MoonPictures.surface()
        val nights = (1..30).map { MoonKey.of(NIGHT, lit = it / 31f, waxing = it < 16, southernSky = false) }
        fun fastest(work: suspend () -> Unit): Long = (1..RUNS).minOf {
            MoonPictures.forget()
            val started = System.nanoTime()
            runBlocking { work() }
            System.nanoTime() - started
        }
        val month = fastest { nights.forEach { MoonPictures.standIn(it) } }
        val pageStandIn = fastest { MoonPictures.standIn(MoonKey.of(PAGE, LIT, waxing = false, southernSky = false)) }
        val pictures = listOf(HEAD, NIGHT, PAGE, DENSEST).associateWith { side ->
            val key = MoonKey.of(side, LIT, waxing = false, southernSky = false)
            fastest { MoonPictures.make(key, EmptyCoroutineContext) }
        }
        println(
            "MOON PICTURES, host times, the fastest of $RUNS: a month's thirty stand-ins ${ms(month)} ms, " +
                "the page's stand-in ${ms(pageStandIn)} ms; a picture shaded: " +
                pictures.entries.joinToString { (side, nanos) -> "$side px ${ms(nanos)} ms" },
        )
        if (onTheMachineMeasured()) {
            assertTrue(month < MONTH_BAR_MS * NANOS_IN_MS, "a month's stand-ins took ${ms(month)} ms")
        }
    }

    private fun ms(nanos: Long): String = "%.2f".format(nanos / NANOS_IN_MS)

    private fun onTheMachineMeasured(): Boolean =
        System.getProperty("os.name").orEmpty().startsWith("Mac") && System.getProperty("os.arch") == "aarch64"

    /** How many times anything on screen was composed again. */
    private fun composed(): Long = Recomposer.runningRecomposers.value.sumOf { it.changeCount }

    private fun Color.toArgbInt(): Int =
        ((alpha * FULL + HALF).toInt() shl 24) or ((red * FULL + HALF).toInt() shl 16) or
            ((green * FULL + HALF).toInt() shl 8) or (blue * FULL + HALF).toInt()

    /** A place to make pictures that waits until it is let go: a picture that takes its time. */
    private class Held : CoroutineDispatcher() {
        private val gate = CompletableDeferred<Unit>()
        override fun dispatch(context: CoroutineContext, block: Runnable) {
            Thread {
                runBlocking { gate.await() }
                block.run()
            }.start()
        }

        fun letGo() = gate.complete(Unit)
    }

    private companion object {
        /** 36 dp, 150 dp and 30 dp at 3 pixels a dp. */
        const val HEAD = 108
        const val PAGE = 450
        const val NIGHT = 90

        /** 150 dp at 4 pixels a dp. */
        const val DENSEST = 600
        const val RUNS = 20
        const val NANOS_IN_MS = 1_000_000.0

        /**
         * About six times what a month's thirty stand-ins took on the machine measured (a Mac with Apple's chip,
         * 25 December 2026: 0.16 ms; a picture of 450 took 0.82 ms there, off the main thread).
         */
        const val MONTH_BAR_MS = 1.0
        const val LIT = 0.97f
        const val FULL = 255
        const val HALF = 0.5f
        const val WAIT = 10_000L
    }
}

package app.albayt.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import app.albayt.core.designsystem.resources.Res
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.concurrent.Volatile
import kotlin.coroutines.CoroutineContext
import kotlin.math.roundToInt

/**
 * Which picture of the moon: its [side] in pixels, how much of it is lit in thousandths ([lit]: the Moon page says
 * the lit part to a tenth of a percent, and the picture is of that number), whether it grows, whether it is seen from
 * the southern half of the world, and how far its surface leans from the light, in whole degrees ([MoonTurn]). A
 * full or a dark moon is the same picture growing or shrinking.
 */
internal data class MoonKey(
    val side: Int,
    val lit: Int,
    val waxing: Boolean,
    val southernSky: Boolean,
    val lean: Int = 0,
) {
    val sun: MoonSun get() = MoonSun(lit / STEPS.toFloat(), waxing)

    /** The same moon as a small picture: a quarter the side, [STAND_IN] pixels at most. */
    fun small(): MoonKey = copy(side = (side / SMALLER).coerceIn(1, STAND_IN))

    companion object {
        fun of(side: Int, lit: Float, waxing: Boolean, southernSky: Boolean, lean: Int = 0): MoonKey {
            val steps = (lit.coerceIn(0f, 1f) * STEPS).roundToInt()
            return MoonKey(side.coerceAtLeast(1), steps, waxing || steps == 0 || steps == STEPS, southernSky, lean)
        }

        private const val STEPS = 1000
        private const val SMALLER = 4

        /** No larger than the surface's small copy ([MoonSurface.SMALL]), which a stand-in is shaded from. */
        const val STAND_IN = 48
    }
}

/**
 * The pictures of the moon that are kept, so that a moon is shaded once and then only drawn ([moonPixels] is the
 * rule; this is where its pictures live).
 *
 * - **Made off the main thread** ([make], on the context its caller gives it), one picture for each [MoonKey].
 * - **Kept:** the pictures asked for last, [KEPT_BYTES] of pixels at most. On the densest screen tonight's moon on
 *   its page is 1.4 MB, the head's 0.1 MB and a month's thirty together 1.7 MB; on most phones about half of each.
 *   Beside them the surface as it was read (0.4 MB: 640 by 640) and as the sizes in use need it (0.5 MB at most).
 * - **At once** ([standIn]): the same moon a quarter the size, from a small copy of the surface, cheap enough to
 *   be made while a page is composed. It is what a moon shows in its first frame when its picture is not kept
 *   yet. Before the surface has been read at all, once after the app starts, it is the moon with its phase and
 *   its tones on an even ground.
 *
 * In the app it is asked and filled on the main thread, as composing is. What is kept is locked all the same
 * ([held]): it is one object for the whole process, and tests that follow each other in one process each have a
 * main thread of their own, so a picture finished for one test met the next test's reading of the same map (found
 * on 26 December 2026, as a journey that failed on a loaded machine). Reading the file and sizing the surface, which
 * happen where pictures are made, have their own locks.
 */
internal object MoonPictures {
    private val kept = LinkedHashMap<MoonKey, ImageBitmap>()
    private var keptBytes = 0L

    /** Guards [kept] and [keptBytes]. Held for a few map operations only, so waiting for it is a spin, not a sleep. */
    private val keeping = Mutex()

    private inline fun <T> held(work: () -> T): T {
        while (!keeping.tryLock()) {
            // Another thread is inside its few map operations.
        }
        try {
            return work()
        } finally {
            keeping.unlock()
        }
    }

    private val reading = Mutex()

    @Volatile
    private var surface: MoonSurface? = null

    @Volatile
    private var unreadable = false

    /** The surface at the sizes pictures were made in last: an app draws its moons in three. */
    private val sizing = Mutex()
    private val grounds = LinkedHashMap<Int, ByteArray>()

    /** The small copy at the stand-ins' sizes. */
    private val roughGrounds = HashMap<Int, ByteArray>()

    /** The picture of [key] if it is kept; asking for it makes it the last one to be let go. */
    fun kept(key: MoonKey): ImageBitmap? = held { kept.remove(key)?.also { kept[key] = it } }

    /** The moon of [key] as a small picture, made here and now ([MoonKey.small]). */
    fun standIn(key: MoonKey): ImageBitmap {
        val small = key.small()
        kept(small)?.let { return it }
        val ground = surface?.let { read ->
            held { roughGrounds[small.side] }
                ?: read.roughly(small.side).also { made -> held { roughGrounds[small.side] = made } }
        }
        val picture = pictureOf(moonPixels(small.side, small.sun, ground, small.southernSky, small.lean), small.side)
        // One made before the surface was read is not the moon's picture, and is made again next time.
        return if (ground == null) picture else keep(small, picture)
    }

    /** The picture of [key], shaded on [drawing] unless it is kept, and kept from now on. */
    suspend fun make(key: MoonKey, drawing: CoroutineContext): ImageBitmap {
        kept(key)?.let { return it }
        val picture = withContext(drawing) {
            val ground = surface()?.let { ground(it, key.side) }
            pictureOf(moonPixels(key.side, key.sun, ground, key.southernSky, key.lean), key.side)
        }
        return keep(key, picture)
    }

    private fun keep(key: MoonKey, picture: ImageBitmap): ImageBitmap = held {
        kept.remove(key)?.let { keptBytes -= it.bytes() }
        kept[key] = picture
        keptBytes += picture.bytes()
        val eldest = kept.entries.iterator()
        while (keptBytes > KEPT_BYTES && kept.size > 1) {
            keptBytes -= eldest.next().value.bytes()
            eldest.remove()
        }
        picture
    }

    /**
     * The moon's surface, read from the app's own file the first time it is asked for. A file that cannot be read
     * leaves the moon on an even ground, with its phase and its light: a picture is never worth a page that fails.
     * `MoonSurfaceTest` reads the file on both platforms, so that this is not how a fault is found.
     */
    suspend fun surface(): MoonSurface? {
        surface?.let { return it }
        if (unreadable) return null
        return reading.withLock {
            surface ?: try {
                read().also { surface = it }
            } catch (stopped: CancellationException) {
                throw stopped
            } catch (ignored: Exception) {
                unreadable = true
                null
            }
        }
    }

    private suspend fun read(): MoonSurface {
        val picture = Res.readBytes(SURFACE_FILE).decodeToImageBitmap()
        val colours = IntArray(picture.width * picture.height)
        picture.readPixels(colours)
        // Grey: a colour's three parts are one number, and its last byte is one of them.
        return MoonSurface(picture.width, ByteArray(colours.size) { colours[it].toByte() })
    }

    private suspend fun ground(surface: MoonSurface, side: Int): ByteArray = sizing.withLock {
        val ground = grounds.remove(side) ?: surface.at(side)
        grounds[side] = ground
        if (grounds.size > SIZES) grounds.remove(grounds.keys.first())
        ground
    }

    private fun ImageBitmap.bytes(): Long = width.toLong() * height * BYTES_A_PIXEL

    /** How many bytes of pictures are kept now. */
    val bytes: Long get() = keptBytes

    /** What is kept is let go: a test starts from nothing. The surface stays read. */
    fun forget() = held {
        kept.clear()
        keptBytes = 0
    }

    const val KEPT_BYTES = 4L * 1024 * 1024
    private const val BYTES_A_PIXEL = 4
    private const val SIZES = 4
    private const val SURFACE_FILE = "files/moon_surface.webp"
}

/**
 * The picture of the moon to draw now, for a moon of [key]: the kept one; else the one this moon drew last, while
 * the new one is made, so that a moon whose phase moves on never blurs; else its stand-in ([MoonPictures.standIn]).
 * The true picture follows as soon as it is made, on [LocalFrameDrawing]. It is read where the moon is drawn, so
 * its arrival draws the moon again and composes nothing.
 */
@Composable
internal fun moonPicture(key: MoonKey): State<ImageBitmap> {
    val drawing = LocalFrameDrawing.current
    val last = remember { LastPicture() }
    val picture = remember(key) { mutableStateOf(MoonPictures.kept(key) ?: last.drawn ?: MoonPictures.standIn(key)) }
    LaunchedEffect(key) {
        val made = MoonPictures.make(key, drawing)
        last.drawn = made
        picture.value = made
    }
    return picture
}

private class LastPicture(var drawn: ImageBitmap? = null)

/**
 * Makes the picture of a moon of [size] ahead of the page that will draw it, so that it is there in that page's
 * first frame: the main page's head does it for the Moon page it opens.
 */
@Composable
internal fun MoonMadeAhead(lit: Float, waxing: Boolean, size: Dp, turn: MoonTurn?) {
    val drawing = LocalFrameDrawing.current
    val side = with(LocalDensity.current) { size.roundToPx() }
    val key = MoonKey.of(side, lit, waxing, southernSky = false, turn.lean(waxing))
    LaunchedEffect(key) { MoonPictures.make(key, drawing) }
}

/**
 * [argb] (0xAARRGGBB, alpha not multiplied in), [width] by as many rows as it holds, row by row from the top, as a
 * picture to draw.
 */
internal expect fun pictureOf(argb: IntArray, width: Int): ImageBitmap

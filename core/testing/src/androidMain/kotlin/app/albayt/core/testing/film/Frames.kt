package app.albayt.core.testing.film

import android.graphics.Bitmap
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The frames of a moving picture, written into [to] as they are drawn: each its own file, how long each stands in
 * `frames.txt` as `img2webp` reads it ("-d 48 0012.png"), and `still.png`, the one moment for whoever wants no
 * movement. The picture begins again where it ended: its last moments, [GOES_OVER] long, go over into its first.
 */
class Frames(private val to: File, private val length: Int, private val still: Int) {
    private val writers = Executors.newFixedThreadPool(WRITERS)
    private val waiting = Semaphore(WRITERS * 2)
    private val lengths = mutableListOf<Int>()
    private var opening: Bitmap? = null
    private var before: Any? = null

    private val only = onlyAt()

    init {
        to.deleteRecursively()
        to.mkdirs()
    }

    /** The moment [now], as [view] shows it. While [what] it shows is the same, the frame before stands on. */
    fun take(view: View, now: Int, what: Any) {
        if (only != null && only.none { it in now until now + FRAME }) return
        val over = (now - (length - GOES_OVER)) / GOES_OVER.toFloat()
        val isStill = still in now until now + FRAME
        if (what == before && over <= 0f && !isStill) {
            lengths[lengths.lastIndex] += FRAME
            return
        }
        before = what
        val picture = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(picture))
        val first = opening ?: picture.copy(Bitmap.Config.ARGB_8888, false).also { opening = it }
        if (over > 0f) picture.goesOver(first, over.coerceAtMost(1f))
        lengths += FRAME
        write(picture, listOfNotNull(NAME.format(lengths.size), "still.png".takeIf { isStill }))
    }

    fun close() {
        writers.shutdown()
        check(writers.awaitTermination(2, TimeUnit.MINUTES)) { "the frames were not all written" }
        val list = lengths.mapIndexed { i, length -> "-d $length ${NAME.format(i + 1)}" }
        File(to, "frames.txt").writeText(list.joinToString("\n", postfix = "\n"))
    }

    private fun write(picture: Bitmap, names: List<String>) {
        waiting.acquire()
        writers.execute {
            names.forEach { name ->
                File(to, name).outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, FULL, it) }
            }
            picture.recycle()
            waiting.release()
        }
    }

    /**
     * [share] of the way from this picture to [other]. A screen goes by way of its own blank ground, so that no ayah is
     * ever seen through another, and the words under the phones go before others come.
     */
    private fun Bitmap.goesOver(other: Bitmap, share: Float) {
        val was = copy(Bitmap.Config.ARGB_8888, false)
        val grounds = Stage.screens.map { lerp(was.groundOf(it), other.groundOf(it), share) }
        val shown = if (share < HALF) was else other
        // Blank half way, and wholly there at both ends.
        val there = abs(2 * share - 1)
        val coming = Paint().apply { alpha = (FULL_ALPHA * share).toInt() }
        val canvas = Canvas(this)
        eraseColor(Color.Transparent.toArgb())
        canvas.drawBitmap(was, 0f, 0f, Paint().apply { alpha = FULL_ALPHA - coming.alpha })
        canvas.drawBitmap(other, 0f, 0f, coming.apply { blendMode = BlendMode.PLUS })
        canvas.save()
        canvas.clipRect(0f, Stage.WORDS * Stage.DENSITY, width.toFloat(), height.toFloat())
        canvas.drawColor(Color.Transparent.toArgb(), BlendMode.CLEAR)
        canvas.drawBitmap(shown, 0f, 0f, Paint().apply { alpha = (FULL_ALPHA * there).toInt() })
        canvas.restore()
        Stage.screens.zip(grounds).forEach { (screen, ground) ->
            canvas.save()
            canvas.clipPath(Path().apply { addRoundRect(screen, Stage.ROUND, Stage.ROUND, Path.Direction.CW) })
            canvas.clipRect(screen.left, screen.top + Stage.CLOCK, screen.right, screen.bottom - Stage.LINE)
            canvas.drawBitmap(shown, 0f, 0f, null)
            canvas.drawColor(ground.copy(alpha = 1 - there).toArgb())
            canvas.restore()
        }
    }

    /** What a page is on: the colour beside the clock, where nothing else is drawn. */
    private fun Bitmap.groundOf(screen: RectF) =
        Color(getPixel((screen.left + Stage.CLOCK).roundToInt(), (screen.top + Stage.CLOCK / 2).roundToInt()))

    companion object {
        /** Some moments alone, to look at while a picture is made: FILM_AT=2400,9600. Null for all of them. */
        fun onlyAt(): List<Int>? =
            System.getenv("FILM_AT")?.takeIf { it.isNotBlank() }?.split(',')?.mapNotNull { it.trim().toIntOrNull() }

        /** How long a frame stands, in milliseconds, and how long the end takes to go over into the beginning. */
        const val FRAME = 48
        const val GOES_OVER = 384
        private const val NAME = "%04d.png"
        private const val WRITERS = 4
        private const val FULL = 100
        private const val FULL_ALPHA = 0xFF
        private const val HALF = 0.5f
    }
}

package app.albayt.app.shared.film

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import app.albayt.app.shared.film.FilmsOfTheApp.Companion.DARK
import app.albayt.app.shared.film.FilmsOfTheApp.Companion.filmsFolder
import app.albayt.app.shared.film.FilmsOfTheApp.Companion.isAskedFor
import app.albayt.core.testing.film.FingerNow
import app.albayt.core.testing.film.Frames
import app.albayt.core.testing.film.OnStage
import app.albayt.core.testing.film.PhoneOnStage
import app.albayt.core.testing.film.Stage
import app.albayt.core.testing.film.wordsAt
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.roundToInt

/** Puts the two phones that [FilmsOfTheApp] took beside each other, a frame at a time. The script runs it last. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = Stage.WINDOW)
class FilmStage(private val film: String, private val look: String) {

    @get:Rule
    val compose = createComposeRule()

    /** What one phone shows at one moment. */
    private class Shown(val file: File, val finger: FingerNow?, val said: String)

    /** A phone's pictures, read as they are needed: a picture's hundreds are too many to hold at once. */
    private class Pictures {
        private var held: Pair<File, Bitmap>? = null

        fun of(shown: Shown): Bitmap {
            held?.let { (file, picture) -> if (file == shown.file) return picture }
            return checkNotNull(BitmapFactory.decodeFile(shown.file.path)) { "${shown.file}" }
                .also { held = shown.file to it }
        }
    }

    /** Whether the page is dark at [fromTop] of its height: under the camera, or under the line at the foot. */
    private fun Bitmap.isDark(fromTop: Float) =
        Color.luminance(getPixel(width / 4, (height * fromTop).roundToInt())) < HALF

    @Test
    fun picture() {
        val folder = filmsFolder()
        val taken = Film.valueOf(film)
        assumeTrue("FILMS names no folder, or FILM another picture", folder != null && taken.isAskedFor())
        val from = File(folder, "${taken.folder}/$look")
        val (first, second) = listOf(taken.first, taken.second).map { read(File(from, it.folder)) }
        val phones = listOf(Triple(taken.first, first, Pictures()), Triple(taken.second, second, Pictures()))
        var at by mutableStateOf(0)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            OnStage(look == DARK, taken.captions, at * Frames.FRAME) {
                phones.forEach { (phone, all, pictures) ->
                    val picture = pictures.of(all[at])
                    PhoneOnStage(
                        phone.name,
                        phone.inEnglish,
                        look == DARK,
                        darkAtTop = picture.isDark(fromTop = 0.012f),
                        darkAtFoot = picture.isDark(fromTop = 0.988f),
                        finger = all[at].finger,
                    ) {
                        Image(
                            picture.asImageBitmap(),
                            null,
                            Modifier.fillMaxSize(),
                            contentScale = ContentScale.FillBounds,
                        )
                    }
                }
            }
        }
        val frames = Frames(File(from, "stage"), taken.length, taken.still)
        for (index in first.indices) {
            at = index
            compose.mainClock.advanceTimeByFrame()
            val view = (compose.onRoot().fetchSemanticsNode().root as RootForTest as ViewRootForTest).view
            val now = index * Frames.FRAME
            frames.take(view, now, listOf(first[index].said, second[index].said, taken.captions.wordsAt(now)))
        }
        frames.close()
    }

    private fun read(phone: File): List<Shown> {
        val files = mutableMapOf<String, Shown>()
        return File(phone, "track.txt").readLines().map { line ->
            val said = line.substringAfter(' ')
            files.getOrPut(said) {
                val finger = said.substringAfter(' ').takeIf { it != "-" }?.split(' ')?.let { at ->
                    val (x, y, there) = at.map { it.toFloatOrNull() ?: 0f }
                    FingerNow(Offset(x, y), there, down = at.last() == "down")
                }
                Shown(File(phone, said.substringBefore(' ')), finger, said)
            }
        }
    }

    companion object {
        private const val HALF = 0.5f

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0} {1}")
        fun films(): List<Array<Any>> =
            Film.entries.flatMap { film -> listOf(FilmsOfTheApp.LIGHT, DARK).map { arrayOf<Any>(film.name, it) } }
    }
}

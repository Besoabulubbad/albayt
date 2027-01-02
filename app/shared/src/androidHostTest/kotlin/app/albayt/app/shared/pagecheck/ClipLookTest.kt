package app.albayt.app.shared.pagecheck

import android.graphics.Bitmap
import app.albayt.core.designsystem.clip.ClipChoice
import app.albayt.core.designsystem.clip.ClipStage
import app.albayt.core.model.ClipDesign
import app.albayt.core.model.ClipRun
import app.albayt.core.model.ClipShape
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/** Writes clips as pictures, for whoever wants to look at them: ALBAYT_CLIPS names the folder they go to. */
internal class ClipLookTest : ClipCheck() {
    private val folder = System.getenv("ALBAYT_CLIPS")?.let(::File)

    @Test
    fun pictures() {
        assumeTrue("ALBAYT_CLIPS names no folder", folder != null)
        RUNS.forEach { run ->
            val studio = studio(content(run), Letters.Printed)
            ClipDesign.entries.forEach { design ->
                ClipShape.entries.forEach { write(run, studio.stage(ClipChoice(design, it)), "$design-$it") }
            }
        }
    }

    /** A moment near its beginning, one after its middle, and its closing. */
    private fun write(run: ClipRun, stage: ClipStage, name: String) {
        val frames = stage.frames()
        val into = IntArray(frames.width * frames.height)
        listOf("a" to stage.posterMs, "b" to stage.lengthMs * 6 / 10, "z" to stage.lengthMs - 100).forEach { (at, ms) ->
            frames.draw(ms, into)
            val picture = Bitmap.createBitmap(into, frames.width, frames.height, Bitmap.Config.ARGB_8888)
            File(folder, "${run.surah}-${run.from}-$name-$at.png").outputStream().use {
                picture.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }
    }

    private companion object {
        val RUNS = listOf(ClipRun(2, 152, 152), ClipRun(2, 255, 255), ClipRun(1, 1, 7), ClipRun(112, 1, 4))
    }
}

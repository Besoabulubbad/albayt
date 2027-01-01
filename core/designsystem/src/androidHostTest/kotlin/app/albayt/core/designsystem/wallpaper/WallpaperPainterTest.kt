package app.albayt.core.designsystem.wallpaper

import androidx.compose.ui.graphics.toArgb
import app.albayt.core.designsystem.R
import app.albayt.core.designsystem.tokens.Shares
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The wallpapers against the design's own pictures of them (`design/v10/brand/wallpapers`), which another program made
 * from the same drawings; and the one rule that lets a widget stand on them with no edge.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WallpaperPainterTest {

    private fun painted(wallpaper: Wallpaper, width: Int, height: Int, skies: Float = WallpaperPainter.SKIES) =
        WallpaperPainter(wallpaper, width, height, skies).let { painter ->
            val row = IntArray(width)
            IntArray(width * height).also { all ->
                repeat(height) { y ->
                    painter.row(y, row)
                    row.copyInto(all, y * width)
                }
            }
        }

    private fun apart(one: Int, other: Int) =
        listOf(0, 8, 16).maxOf { abs((one shr it and 0xFF) - (other shr it and 0xFF)) }

    @Test
    fun each_is_the_picture_the_design_has_of_it() {
        val wrong = Wallpaper.all.mapNotNull { wallpaper ->
            val name = wallpaper.id.lowercase().replace("dark", "night")
            val drawn = ImageIO.read(File("../../design/v10/brand/wallpapers/$name.png"))
            assertEquals(WIDE to TALL, drawn.width to drawn.height, name)
            val theirs = drawn.getRGB(0, 0, WIDE, TALL, null, 0, WIDE)
            val ours = painted(wallpaper, WIDE, TALL, skies = 1f)
            val far = ours.indices.filter { apart(ours[it], theirs[it]) > SEEN }
            // The dots of the sun that has not risen stand under the horizon alone here; the drawing has them over its
            // lit edge too.
            val known = when (wallpaper.design) {
                WallpaperDesign.Dawn -> DOTS
                WallpaperDesign.Stars -> STARS
                else -> EDGES
            }
            val most = far.maxOfOrNull { apart(ours[it], theirs[it]) }
            "$name: ${far.size} pixels are not the drawing's, by $most at the most, from ${far.firstOrNull()}"
                .takeIf { far.size > known }
        }
        assertTrue(wrong.isEmpty(), wrong.joinToString("\n"))
    }

    @Test
    fun the_upper_part_is_the_ground_alone_on_every_shape_of_screen() {
        for ((width, height) in listOf(1080 to 2340, 1080 to 2424, 720 to 1280, 800 to 1280, 1000 to 800, 400 to 980)) {
            for (wallpaper in Wallpaper.all.filter { it.design != WallpaperDesign.Stars }) {
                val ours = painted(wallpaper, width, height)
                val plain = (height * Shares.wallPlain).toInt() * width
                val ground = wallpaper.ground.colour.toArgb()
                assertTrue((0 until plain).all { ours[it] == ground }, "${wallpaper.id}, $width by $height")
                if (wallpaper.design != WallpaperDesign.Plain) {
                    assertTrue((plain until ours.size).any { ours[it] != ground }, "${wallpaper.id} is drawn")
                }
            }
        }
    }

    @Test
    fun a_ground_is_the_widget_s_of_the_same_name() {
        val context = RuntimeEnvironment.getApplication()
        val widgets = mapOf(
            WallpaperGround.Dark to R.color.widget_dark_ground,
            WallpaperGround.Light to R.color.widget_light_ground,
            WallpaperGround.Paper to R.color.widget_paper_ground,
            WallpaperGround.Lamp to R.color.widget_lamp_ground,
        )
        widgets.forEach { (ground, colour) ->
            assertEquals(context.getColor(colour), ground.colour.toArgb(), "$ground")
        }
    }

    @Test
    fun there_are_twenty_each_found_by_its_own_name() {
        assertEquals(20, Wallpaper.all.toSet().size)
        Wallpaper.all.forEach { assertEquals(it, Wallpaper.of(it.id)) }
        assertEquals(null, Wallpaper.of("Stars-Light"))
        assertEquals(listOf(6, 5, 5, 4), WallpaperGround.entries.map { Wallpaper.on(it).size })
        assertEquals(Wallpaper.all, Wallpaper.on(null))
    }

    private companion object {
        const val WIDE = 1080
        const val TALL = 2400

        /** A difference the eye does not see: what a shade is rounded by, here and there. */
        const val SEEN = 3

        /** How many pixels may differ by more: the rims of the shapes, each rounded in its own way. */
        const val EDGES = 900
        const val STARS = 2400
        const val DOTS = 4000
    }
}

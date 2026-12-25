package app.albayt.core.designsystem.person

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import app.albayt.core.designsystem.tokens.AppPalette
import app.albayt.core.designsystem.tokens.DarkPalette
import app.albayt.core.designsystem.tokens.LightPalette
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The 36 pictures as they are drawn: each number gives its own picture, in the six tones of the look it is drawn in,
 * and the tones keep their meaning in dark (design answers, "Profile pictures": "white hair stays white, dark hair
 * stays dark"). Drawn here as the circle draws them, into a picture of their own, and read pixel by pixel.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class PersonPicturesTest {

    private fun drawn(picture: Picture, colors: AppPalette): PixelMap {
        val image = ImageBitmap(SIDE, SIDE)
        val shapes = picture.shapes()
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Rtl, Canvas(image), Size(SIDE.toFloat(), SIDE.toFloat())) {
            drawPicture(shapes, colors)
        }
        return image.toPixelMap()
    }

    /** The colour at a point of the 48 by 48 box the design draws on. */
    private fun PixelMap.at(x: Float, y: Float): Color = this[(x * SIDE / BOX).toInt(), (y * SIDE / BOX).toInt()]

    private fun PixelMap.pixels(): List<Int> = (0 until SIDE * SIDE).map { this[it % SIDE, it / SIDE].toArgb() }

    @Test
    fun each_of_the_36_numbers_draws_a_picture_of_its_own() {
        val pictures = PersonPictures.numbers.map { drawn(checkNotNull(Picture.of(it)), LightPalette).pixels() }
        assertEquals(PersonPictures.COUNT, pictures.toSet().size, "two numbers draw the same picture")
        pictures.forEachIndexed { index, pixels ->
            val ground = LightPalette.avatarDisc.toArgb()
            val painted = pixels.count { it != ground }
            // More than the disc's ground alone, and never the whole of it: a drawing on a disc.
            assertTrue(painted > SIDE * SIDE / 20, "number ${index + 1} draws almost nothing: $painted pixels")
            assertTrue(painted < SIDE * SIDE * 9 / 10, "number ${index + 1} covers its disc: $painted pixels")
        }
    }

    @Test
    fun a_picture_is_drawn_in_the_six_tones_of_its_look() {
        // The first picture, at four points of the design's own drawing of it: its ground beside the head, the
        // middle of its face, its hair, and its shirt.
        val young = Picture.YoungMan
        val light = drawn(young, LightPalette)
        assertEquals(LightPalette.avatarDisc, light.at(4f, 14f))
        assertEquals(LightPalette.avatarFace, light.at(24f, 22f))
        assertEquals(LightPalette.avatarDark, light.at(24f, 12f))
        assertEquals(LightPalette.avatarAccent, light.at(24f, 43f))

        val dark = drawn(young, DarkPalette)
        assertEquals(DarkPalette.avatarDisc, dark.at(4f, 14f))
        assertEquals(DarkPalette.avatarFace, dark.at(24f, 22f))
        assertEquals(DarkPalette.avatarAccent, dark.at(24f, 43f))
        // Dark hair stays dark in the dark look, where the line around it turns light.
        assertEquals(DarkPalette.avatarDark, dark.at(24f, 12f))
        assertEquals(LightPalette.avatarDark, DarkPalette.avatarDark)
    }

    @Test
    fun every_picture_changes_with_the_look_and_keeps_its_drawing() {
        Picture.entries.forEach { picture ->
            val light = drawn(picture, LightPalette).pixels()
            val dark = drawn(picture, DarkPalette).pixels()
            assertTrue(light != dark, "${picture.id} is the same in both looks")
            // Every picture has a line, and it is the look's own: ink in light, the light tone in dark.
            assertTrue(LightPalette.avatarLine.toArgb() in light, "${picture.id} has no line in light")
            assertTrue(DarkPalette.avatarLine.toArgb() in dark, "${picture.id} has no line in dark")
            assertTrue(LightPalette.avatarDisc.toArgb() in light && DarkPalette.avatarDisc.toArgb() in dark, picture.id)
        }
    }

    private companion object {
        /** Three pixels for each unit of the design's box: a picture at 48 dp on a dense screen. */
        const val SIDE = 144
        const val BOX = 48f
    }
}

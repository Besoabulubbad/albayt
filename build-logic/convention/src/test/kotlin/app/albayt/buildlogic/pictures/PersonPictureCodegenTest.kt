package app.albayt.buildlogic.pictures

import app.albayt.buildlogic.pictures.PersonPictureCodegen.Tone
import java.io.File
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The pictures' generator against the design's own files (`design/v10/brand/avatars`), and against broken files it
 * must refuse. What the app draws is what this reads, so a picture that is read wrongly is found here.
 */
class PersonPictureCodegenTest {

    private val folder = File(System.getProperty("albayt.picturesDir"))
    private val index = File(folder, "avatars.json").readText()
    private val tokens = File(System.getProperty("albayt.tokensFile")).readText()
    private val light = GeneratePersonPicturesTask.set(File(folder, "light"))
    private val dark = GeneratePersonPicturesTask.set(File(folder, "dark"))
    private val real = PersonPictureCodegen.read(index, tokens, light, dark)

    private fun picture(id: String) = real.pictures.single { it.id == id }

    @Test
    fun `the design's 36 pictures are read, in its four groups and its order`() {
        assertEquals(listOf("men" to 8, "women" to 12, "kids" to 4, "nature" to 12), real.groups.map { it.id to it.pictures.size })
        assertEquals(PICTURES, real.pictures.size)
        assertEquals(real.groups.flatMap { it.pictures }, real.pictures.map { it.id })
        assertEquals("young-man", real.pictures.first().id)
        assertEquals("star", real.pictures.last().id)
        assertEquals(PICTURES, light.size)
        assertEquals(PICTURES, dark.size)
    }

    @Test
    fun `every shape of every file is kept, and the disc's ground is the circle itself`() {
        // Counted in the files themselves: every element that paints, less the one ground of each file.
        val painted = Regex("<(path|circle|ellipse|polygon|rect)\\b[^>]*\\bfill=")
        light.forEach { (id, svg) ->
            assertEquals(painted.findAll(svg).count() - 1, picture(id).shapes.size, id)
        }
        assertEquals(SHAPES, real.pictures.sumOf { it.shapes.size })
        assertTrue(real.pictures.none { p -> p.shapes.any { it.fill == Tone.Disc } }, "the ground is not a shape")
    }

    @Test
    fun `a shape's tone is read from its two colours together`() {
        // The first picture, as its files draw it: a shirt in the accent, a neck and a face, and dark hair.
        val shapes = picture("young-man").shapes
        assertEquals(listOf(Tone.Accent, Tone.Face, Tone.Face, Tone.Dark), shapes.map { it.fill })
        assertTrue(shapes.all { it.stroke == Tone.Line && it.width == STROKE && it.matrix == null })
        assertEquals("M7.5 49 C7.5 38 15 33 24 33 C33 33 40.5 38 40.5 49 Z", shapes.first().path)
        // Dark hair stays dark and white hair stays white: #0B0B0C and #FFFFFF in light are two tones each.
        val fills = real.pictures.flatMap { p -> p.shapes.mapNotNull { it.fill } }.toSet()
        assertEquals(setOf(Tone.Accent, Tone.Face, Tone.Dark, Tone.Light), fills)
        assertTrue(Tone.Light in picture("grandfather").shapes.map { it.fill }, "a white beard")
        assertTrue(real.pictures.all { p -> p.shapes.all { it.stroke == null || it.stroke == Tone.Line } })
    }

    @Test
    fun `an ellipse and a circle become two half turns`() {
        val face = picture("young-man").shapes[2]
        assertEquals("M16.4 19.5 a7.6 8.3 0 1 0 15.2 0 a7.6 8.3 0 1 0 -15.2 0 Z", face.path)
        val curl = picture("young-man-curly").shapes.first { it.path.startsWith("M13 17 ") }
        assertEquals("M13 17 a3.2 3.2 0 1 0 6.4 0 a3.2 3.2 0 1 0 -6.4 0 Z", curl.path)
    }

    @Test
    fun `a moved group moves its shapes, and a line inside it is scaled with it`() {
        // The apple's leaf: translate(25.4 11.6) rotate(-24) scale(0.78), with a vein of 1.2 inside.
        val leaf = picture("apple").shapes.filter { it.matrix != null }
        assertEquals(2, leaf.size)
        val matrix = assertNotNull(leaf.first().matrix)
        val turn = Math.toRadians(-24.0)
        val expected = listOf(
            0.78 * Math.cos(turn),
            0.78 * Math.sin(turn),
            -0.78 * Math.sin(turn),
            0.78 * Math.cos(turn),
            25.4,
            11.6,
        )
        expected.zip(matrix).forEach { (want, got) -> assertTrue(abs(want - got) < TINY, "$expected $matrix") }
        assertTrue(abs(leaf.first().width - STROKE * 0.78) < TINY, "the outline, scaled")
        assertTrue(abs(leaf.last().width - 1.2 * 0.78) < TINY, "the vein, scaled")
        assertNull(leaf.last().fill)
    }

    @Test
    fun `the source names every picture and draws it in the six tones by name`() {
        val source = PersonPictureCodegen.generate(index, tokens, light, dark)
        assertTrue("package app.albayt.core.designsystem.person" in source)
        assertTrue("PictureGroup(\"kids\", listOf(\"boy\", \"boy-curly\", \"girl\", \"girl-hijab\"))," in source, source)
        real.pictures.forEach { assertTrue("\"${it.id}\" -> picture" in source, it.id) }
        assertTrue("PictureShape(\"M7.5 49 C7.5 38 15 33 24 33 C33 33 40.5 38 40.5 49 Z\", PictureTone.Accent, PictureTone.Line, 1.75f, null)," in source)
        assertTrue("#" !in source, "no colour is written out: a tone is named, and the theme gives its colour")
        assertNull(Regex("[0-9][eE][-+]?[0-9]").find(source), "no number is written with an exponent")
    }

    @Test
    fun `tones that are not the token file's fail the build`() {
        val moved = tokens.replace("\"#4A4A4E\"", "\"#4A4A4F\"")
        assertTrue(moved != tokens)
        assertFailsWith<IllegalArgumentException> { PersonPictureCodegen.read(index, moved, light, dark) }
    }

    @Test
    fun `a picture without its file, a file without its name, and two sets that differ fail the build`() {
        assertFailsWith<IllegalArgumentException> { PersonPictureCodegen.read(index, tokens, light - "star", dark) }
        assertFailsWith<IllegalArgumentException> {
            PersonPictureCodegen.read(index, tokens, light + ("moon" to light.getValue("star")), dark)
        }
        // The dark file of another picture: the same kind of file, another drawing.
        assertFailsWith<IllegalArgumentException> {
            PersonPictureCodegen.read(index, tokens, light, dark + ("star" to dark.getValue("tree")))
        }
        val twice = index.replace("\"id\": \"star\"", "\"id\": \"tree\"")
        assertTrue(twice != index)
        assertFailsWith<IllegalArgumentException> { PersonPictureCodegen.read(twice, tokens, light, dark) }
    }

    @Test
    fun `a file with something the app cannot draw fails the build`() {
        fun broken(change: (String) -> String) {
            val star = change(light.getValue("star"))
            assertTrue(star != light.getValue("star"), "the change changed nothing")
            assertFailsWith<IllegalArgumentException> { PersonPictureCodegen.read(index, tokens, light + ("star" to star), dark) }
        }
        broken { it.replace("#F2B705", "#FF0000") } // a colour that is none of the six tones
        broken { it.replace("viewBox=\"0 0 48 48\"", "viewBox=\"0 0 24 24\"") } // another box
        broken { it.replace("<rect width=\"48\" height=\"48\"", "<rect width=\"40\" height=\"48\"") } // not the ground
        broken { it.replace("</g></svg>", "<text>x</text></g></svg>") } // an element it does not know
        broken { it.replace("stroke-linecap=\"round\"", "stroke-linecap=\"butt\"") } // a line cut square
        broken { it.replace("<polygon ", "<polygon opacity=\"0.5\" ") } // an attribute it does not know
    }

    private companion object {
        const val PICTURES = 36

        /** Every painted element of the 36 light files, less their 36 grounds (133 + 62 + 26 + 1). */
        const val SHAPES = 222
        const val STROKE = 1.75
        const val TINY = 1e-9
    }
}

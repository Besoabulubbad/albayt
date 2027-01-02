package app.albayt.core.designsystem.clip

import androidx.compose.ui.graphics.Color
import app.albayt.core.designsystem.tokens.DarkPalette
import app.albayt.core.designsystem.tokens.FixedColors
import app.albayt.core.designsystem.tokens.LightPalette
import app.albayt.core.designsystem.tokens.MushafPapers
import app.albayt.core.model.ClipDesign
import app.albayt.core.model.ClipShape

/**
 * The colours of a clip's design (V3): its [ground], its [ink], what stands beside the verse ([muted]), and how the
 * word being said is lit: in [lit], on a [band] where the design has one. [ayah] is behind the whole ayah being said,
 * in «الصفحة» alone. They are the design's own on every phone: a clip has no dark theme.
 */
internal class ClipLook(
    val ground: Color,
    val ink: Color,
    val muted: Color,
    val lit: Color,
    val band: Color? = null,
    val ayah: Color? = null,
    val line: Color = Color.Unspecified,
) {
    companion object {
        fun of(design: ClipDesign): ClipLook = when (design) {
            ClipDesign.Night -> night
            ClipDesign.Door -> night
            ClipDesign.Paper -> ClipLook(
                ground = paper.paper,
                ink = paper.ink,
                muted = paper.muted,
                lit = paper.ink,
                band = paper.recited,
                line = paper.line,
            )
            ClipDesign.Light -> ClipLook(
                ground = LightPalette.bg,
                ink = LightPalette.text,
                muted = LightPalette.textMuted,
                lit = LightPalette.text,
                band = LightPalette.searchHighlight,
            )
            ClipDesign.Lamp -> ClipLook(
                ground = LightPalette.accent,
                ink = LightPalette.onAccent,
                muted = LightPalette.onAccentTint,
                lit = DarkPalette.accent,
                band = FixedColors.black,
            )
            ClipDesign.Page -> ClipLook(
                ground = paper.paper,
                ink = paper.ink,
                muted = paper.muted,
                lit = paper.ink,
                band = paper.shown,
                ayah = paper.recited,
            )
        }

        private val paper get() = MushafPapers.light

        /** «ليل» and «الباب». */
        val night: ClipLook
            get() = ClipLook(
                ground = DarkPalette.bg,
                ink = DarkPalette.text,
                muted = DarkPalette.textMuted,
                lit = DarkPalette.accent,
                line = DarkPalette.lineSoft,
            )
    }
}

/**
 * Where things stand in a clip of one shape, in its own pixels. The design draws the tall one (V3), and its numbers
 * are kept but for a verse of five lines, which would stand on the foot: its lines come as near as the room asks. The
 * other two are ours, by the same order (docs/design-requests.md, "What engineering chose with the clips").
 *
 * @property letter The verse's letter; [least] to [most] is the room its lines have, and [lines] how many it may have.
 * @property column How wide the part is that the words keep to, in the middle of the picture.
 */
@Suppress("LongParameterList") // the board's numbers, side by side
internal class ClipRoom(
    val shape: ClipShape,
    val letter: Float,
    val line: Float,
    val lines: Int,
    val verse: Float,
    val column: Float,
    val head: Float,
    val headText: Float,
    val least: Float,
    val most: Float,
    val foot: Float,
    val footText: Float,
    val door: ClipArch? = null,
) {
    @Suppress("MagicNumber") // the places of a drawing, in its own pixels
    companion object {
        fun of(shape: ClipShape, design: ClipDesign): ClipRoom = when (design) {
            ClipDesign.Door -> door(shape)
            ClipDesign.Page -> page(shape)
            else -> plain(shape)
        }

        private fun plain(shape: ClipShape) = when (shape) {
            ClipShape.Tall -> ClipRoom(shape, 113.4f, 232f, 5, 842f, 842f, 264f, 59.4f, 320f, 1450f, 1495f, 43.2f)
            ClipShape.Square -> low(shape, letter = 95f, lines = 4, verse = 886f, column = 886f)
            ClipShape.Wide -> low(shape, letter = 95f, lines = 4, verse = 1400f, column = 1600f)
        }

        /** The arch stands around the words and never crosses them: fewer lines, and narrower where it is low. */
        private fun door(shape: ClipShape) = when (shape) {
            ClipShape.Tall -> ClipRoom(
                shape, 113.4f, 232f, 4, 842f, 842f, 264f, 59.4f, 320f, 1450f, 1495f, 43.2f,
                ClipArch(middle = 540f, radius = 486f, spring = 582f, foot = 1632f, step = 510f),
            )
            ClipShape.Square -> low(shape, letter = 90f, lines = 3, verse = 756f, column = 842f, door(540f))
            ClipShape.Wide -> low(shape, letter = 90f, lines = 3, verse = 756f, column = 842f, door(960f))
        }

        private fun door(middle: Float) =
            ClipArch(middle = middle, radius = 470f, spring = 500f, foot = 1030f, step = 510f)

        /** The printed page's own lines, so its letter goes by the line's width and not by the verse. */
        private fun page(shape: ClipShape) = when (shape) {
            ClipShape.Tall -> ClipRoom(shape, 0f, 121f, 8, 929f, 929f, 350f, 43.2f, 430f, 1440f, 1495f, 43.2f)
            ClipShape.Square -> low(shape, letter = 0f, lines = 6, verse = 929f, column = 929f)
            ClipShape.Wide -> low(shape, letter = 0f, lines = 5, verse = 1100f, column = 1100f)
        }

        private fun low(
            shape: ClipShape,
            letter: Float,
            lines: Int,
            verse: Float,
            column: Float,
            door: ClipArch? = null,
        ) = ClipRoom(shape, letter, letter * LINE, lines, verse, column, 100f, 48f, 168f, 940f, 985f, 39f, door)

        private const val LINE = 2f
    }
}

/** «الباب»: an arch of [radius] over [spring], its feet at [foot] on a step that reaches [step] to each side. */
internal class ClipArch(
    val middle: Float,
    val radius: Float,
    val spring: Float,
    val foot: Float,
    val step: Float,
)

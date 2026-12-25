package app.albayt.core.designsystem.person

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.resources.Res
import app.albayt.core.designsystem.resources.person_group_kids
import app.albayt.core.designsystem.resources.person_group_men
import app.albayt.core.designsystem.resources.person_group_nature
import app.albayt.core.designsystem.resources.person_group_women
import app.albayt.core.designsystem.resources.person_picture_apple
import app.albayt.core.designsystem.resources.person_picture_aunt
import app.albayt.core.designsystem.resources.person_picture_boy
import app.albayt.core.designsystem.resources.person_picture_boy_curly
import app.albayt.core.designsystem.resources.person_picture_father
import app.albayt.core.designsystem.resources.person_picture_girl
import app.albayt.core.designsystem.resources.person_picture_girl_hijab
import app.albayt.core.designsystem.resources.person_picture_grandfather
import app.albayt.core.designsystem.resources.person_picture_grandmother
import app.albayt.core.designsystem.resources.person_picture_grandmother_hijab
import app.albayt.core.designsystem.resources.person_picture_grapes
import app.albayt.core.designsystem.resources.person_picture_jasmine
import app.albayt.core.designsystem.resources.person_picture_lemon
import app.albayt.core.designsystem.resources.person_picture_man
import app.albayt.core.designsystem.resources.person_picture_mother
import app.albayt.core.designsystem.resources.person_picture_mother_hijab
import app.albayt.core.designsystem.resources.person_picture_mountain
import app.albayt.core.designsystem.resources.person_picture_niqab
import app.albayt.core.designsystem.resources.person_picture_olive
import app.albayt.core.designsystem.resources.person_picture_palm
import app.albayt.core.designsystem.resources.person_picture_pomegranate
import app.albayt.core.designsystem.resources.person_picture_rose
import app.albayt.core.designsystem.resources.person_picture_sheikh
import app.albayt.core.designsystem.resources.person_picture_star
import app.albayt.core.designsystem.resources.person_picture_tree
import app.albayt.core.designsystem.resources.person_picture_uncle
import app.albayt.core.designsystem.resources.person_picture_wheat
import app.albayt.core.designsystem.resources.person_picture_woman
import app.albayt.core.designsystem.resources.person_picture_woman_curly
import app.albayt.core.designsystem.resources.person_picture_woman_hijab
import app.albayt.core.designsystem.resources.person_picture_young_man
import app.albayt.core.designsystem.resources.person_picture_young_man_curly
import app.albayt.core.designsystem.resources.person_picture_young_man_glasses
import app.albayt.core.designsystem.resources.person_picture_young_woman
import app.albayt.core.designsystem.resources.person_picture_young_woman_glasses
import app.albayt.core.designsystem.resources.person_picture_young_woman_hijab
import app.albayt.core.designsystem.tokens.AppPalette
import org.jetbrains.compose.resources.StringResource

/**
 * The profile pictures (design v10 A1c, A1d; design answers, "Profile pictures"): 36 drawings a person may choose one
 * of, drawn for the app. No photo and nothing uploaded.
 *
 * - **An account keeps a picture's number and nothing else** (ADR 0054: "the number of their picture (one of 36, or
 *   none)"). [COUNT] numbers, from 1. A screen hands the number on as the account gave it; a number no picture has
 *   draws the person's letter, as no number does ([has]).
 * - **The shapes are the design's own files,** read at build time (`design/v10/brand/avatars`, the plugin
 *   `albayt.tokens`): the app holds no copy of a picture. They are drawn in the six tones of the token file, so a
 *   picture follows the look as every colour does, and dark hair stays dark and white hair white in both.
 * - **Drawn without eyes or mouths** (the owner, 26 December 2026). The set with eyes would change the design's
 *   files and nothing here.
 */
object PersonPictures {
    /** How many pictures there are. Their numbers are 1 to this. */
    const val COUNT: Int = 36

    /** The numbers a picture has. */
    val numbers: IntRange = 1..COUNT

    /** Whether [number] is a picture's. A circle given any other number, or none, shows the person's letter. */
    fun has(number: Int?): Boolean = Picture.of(number) != null
}

/**
 * The pictures by their numbers. **A picture's number is its place here, from 1, and never changes:** accounts keep
 * it. A picture the design adds takes the next number, at the end, whatever its group; a picture the design takes
 * away keeps its line and its number, so that no number ever comes to mean another picture.
 *
 * [id] is the picture's name in the design (`avatars.json`, and its file). [spoken] is what a screen reader says for
 * it, since nothing is written under a picture (A1c).
 */
internal enum class Picture(val id: String, val spoken: StringResource) {
    YoungMan("young-man", Res.string.person_picture_young_man),
    YoungManCurly("young-man-curly", Res.string.person_picture_young_man_curly),
    YoungManGlasses("young-man-glasses", Res.string.person_picture_young_man_glasses),
    Man("man", Res.string.person_picture_man),
    Father("father", Res.string.person_picture_father),
    Uncle("uncle", Res.string.person_picture_uncle),
    Sheikh("sheikh", Res.string.person_picture_sheikh),
    Grandfather("grandfather", Res.string.person_picture_grandfather),
    YoungWoman("young-woman", Res.string.person_picture_young_woman),
    YoungWomanHijab("young-woman-hijab", Res.string.person_picture_young_woman_hijab),
    YoungWomanGlasses("young-woman-glasses", Res.string.person_picture_young_woman_glasses),
    WomanCurly("woman-curly", Res.string.person_picture_woman_curly),
    Woman("woman", Res.string.person_picture_woman),
    WomanHijab("woman-hijab", Res.string.person_picture_woman_hijab),
    Mother("mother", Res.string.person_picture_mother),
    MotherHijab("mother-hijab", Res.string.person_picture_mother_hijab),
    Aunt("aunt", Res.string.person_picture_aunt),
    Niqab("niqab", Res.string.person_picture_niqab),
    Grandmother("grandmother", Res.string.person_picture_grandmother),
    GrandmotherHijab("grandmother-hijab", Res.string.person_picture_grandmother_hijab),
    Boy("boy", Res.string.person_picture_boy),
    BoyCurly("boy-curly", Res.string.person_picture_boy_curly),
    Girl("girl", Res.string.person_picture_girl),
    GirlHijab("girl-hijab", Res.string.person_picture_girl_hijab),
    Rose("rose", Res.string.person_picture_rose),
    Jasmine("jasmine", Res.string.person_picture_jasmine),
    Olive("olive", Res.string.person_picture_olive),
    Palm("palm", Res.string.person_picture_palm),
    Wheat("wheat", Res.string.person_picture_wheat),
    Pomegranate("pomegranate", Res.string.person_picture_pomegranate),
    Apple("apple", Res.string.person_picture_apple),
    Grapes("grapes", Res.string.person_picture_grapes),
    Lemon("lemon", Res.string.person_picture_lemon),
    Tree("tree", Res.string.person_picture_tree),
    Mountain("mountain", Res.string.person_picture_mountain),
    Star("star", Res.string.person_picture_star),
    ;

    /** The number an account keeps. */
    val number: Int get() = ordinal + 1

    companion object {
        /** The ids the design draws today. */
        private val drawn: Set<String> by lazy { pictureGroups.flatMap { it.pictures }.toSet() }

        /** The picture [number] is, or null when it is no picture's, or the design no longer draws it. */
        fun of(number: Int?): Picture? = number?.let { entries.getOrNull(it - 1) }?.takeIf { it.id in drawn }

        /** The picture the design names [id], or null while it has no number here. */
        fun named(id: String): Picture? = entries.firstOrNull { it.id == id }
    }
}

/** A group of the picker (A1c), by its id in `avatars.json`, with the name the board gives it. */
internal enum class PictureSet(val id: String, val title: StringResource) {
    Men("men", Res.string.person_group_men),
    Women("women", Res.string.person_group_women),
    Kids("kids", Res.string.person_group_kids),
    Nature("nature", Res.string.person_group_nature),
    ;

    /** Its pictures, in the design's order. */
    val pictures: List<Picture>
        get() = pictureGroups.firstOrNull { it.id == id }?.pictures.orEmpty().mapNotNull(Picture::named)

    companion object {
        /**
         * The groups in the design's order. A group the design adds has no name until it is given one here, and a
         * picture it adds no number: neither is shown until then, and `PersonPicturesTest` fails the build meanwhile.
         */
        val inOrder: List<PictureSet>
            get() = pictureGroups.mapNotNull { group -> entries.firstOrNull { it.id == group.id } }
    }
}

/** The six tones a picture is drawn in: the six `avatar` colours of the token file. */
internal enum class PictureTone { Disc, Line, Dark, Light, Face, Accent }

/**
 * One shape of a picture, on the 48 by 48 box: its outline as path data, the tone it is filled with and the tone of
 * its line (either may be absent), the line's [width], and where it was moved to ([matrix], as SVG writes one: a, b,
 * c, d, e, f), if it was.
 */
internal class PictureShape(
    val path: String,
    val fill: PictureTone?,
    val stroke: PictureTone?,
    val width: Float,
    val matrix: FloatArray?,
)

/** A picture's shapes, from the back to the front, over its disc. */
internal class PictureDrawing(val shapes: List<PictureShape>)

/** A group of `avatars.json`: its id, and its pictures' ids in its order. */
internal class PictureGroup(val id: String, val pictures: List<String>)

/** A shape made ready to draw: its path where it is drawn, and its line. */
internal class ReadyShape(val path: Path, val fill: PictureTone?, val stroke: PictureTone?, val line: Stroke?)

private fun PictureShape.ready(): ReadyShape {
    val outline = PathParser().parsePathString(path).toPath()
    matrix?.let { m ->
        // SVG's x' = a x + c y + e and y' = b x + d y + f, as the columns of this matrix.
        val moved = Matrix()
        moved[0, 0] = m[A]
        moved[0, 1] = m[B]
        moved[1, 0] = m[C]
        moved[1, 1] = m[D]
        moved[MOVES, 0] = m[E]
        moved[MOVES, 1] = m[F]
        outline.transform(moved)
    }
    val line = if (stroke == null) null else Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)
    return ReadyShape(outline, fill, stroke, line)
}

private fun AppPalette.tone(tone: PictureTone): Color = when (tone) {
    PictureTone.Disc -> avatarDisc
    PictureTone.Line -> avatarLine
    PictureTone.Dark -> avatarDark
    PictureTone.Light -> avatarLight
    PictureTone.Face -> avatarFace
    PictureTone.Accent -> avatarAccent
}

/**
 * Draws [picture] as a disc [size] across: its ground in `avatarDisc`, its shapes over it, each line as wide as the
 * design draws it on the 48 box (1.75, round caps and joins), all cut by the circle. A drawing without words: it
 * does not grow with the text, and it says nothing to a screen reader; what stands around it does.
 */
@Composable
internal fun PictureDisc(picture: Picture, size: Dp, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val shapes = remember(picture) { picture.shapes() }
    Box(modifier.size(size).clip(CircleShape).drawBehind { drawPicture(shapes, colors) })
}

/** A picture's shapes, ready to draw. Empty for a picture the design no longer draws. */
internal fun Picture.shapes(): List<ReadyShape> = pictureDrawing(id)?.shapes.orEmpty().map { it.ready() }

/** The picture over the whole of what is drawn on: the ground, then each shape's fill and its line over it. */
internal fun DrawScope.drawPicture(shapes: List<ReadyShape>, colors: AppPalette) {
    drawRect(colors.tone(PictureTone.Disc))
    val grown = size.minDimension / BOX
    scale(grown, grown, pivot = Offset.Zero) {
        shapes.forEach { shape ->
            shape.fill?.let { drawPath(shape.path, colors.tone(it)) }
            if (shape.stroke != null && shape.line != null) {
                drawPath(shape.path, colors.tone(shape.stroke), style = shape.line)
            }
        }
    }
}

/** The side of the box the design draws every picture on. */
private const val BOX = 48f

/** The row of a drawing's matrix that holds how far it moves. */
private const val MOVES = 3

// A matrix as SVG writes it.
private const val A = 0
private const val B = 1
private const val C = 2
private const val D = 3
private const val E = 4
private const val F = 5

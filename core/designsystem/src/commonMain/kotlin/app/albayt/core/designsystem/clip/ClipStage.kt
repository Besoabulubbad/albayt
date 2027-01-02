package app.albayt.core.designsystem.clip

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import app.albayt.core.designsystem.PageLetters
import app.albayt.core.designsystem.tokens.Durations
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.ClipDesign
import app.albayt.core.model.ClipFollow
import app.albayt.core.model.ClipFrames
import app.albayt.core.model.ClipScore
import app.albayt.core.model.ClipShape
import app.albayt.core.model.MushafPage
import app.albayt.core.model.QuranWord
import kotlin.math.hypot

/**
 * What the person chose for a clip's look (V2): its [design], its [shape], how the words follow the sound, and
 * whether the house is [named] in it: at its foot, and in «الخاتمة» after the last ayah.
 */
data class ClipChoice(
    val design: ClipDesign = ClipDesign.Night,
    val shape: ClipShape = ClipShape.Tall,
    val follow: ClipFollow = ClipFollow.Words,
    val named: Boolean = true,
)

/** The verses of a clip: its [ayahs] whole, and the printed [pages] they are on. */
data class ClipVerses(val ayahs: List<Ayah>, val pages: List<MushafPage>)

/**
 * The few words of the app's on a clip: the ayahs it holds («البقرة ١٥٢–١٥٣»), whose voice it is, the house's name,
 * the surah's («سورة البقرة») and, for «الصفحة», where each ayah is («الجزء ٢ ، الحزب ٣»).
 */
data class ClipCaptions(
    val place: String,
    val voice: String,
    val house: String,
    val surah: String,
    val parts: Map<AyahKey, String>,
)

/** A clip is measured in its own pixels, whatever the screen it is shown on and the person's text size. */
internal val PIXELS = Density(1f)

/** What draws letters: the measurer, and the two styles of the app's words on a clip. */
class ClipType(val measurer: TextMeasurer, val strong: TextStyle, val plain: TextStyle)

/**
 * A clip, drawn at any moment of it (design v10 V3; docs/specs/screens/clip.md): the one drawing that the page shows
 * while it is set up, and that the film is made of. So what was seen is what is made.
 *
 * - **Nothing is drawn over a verse, and nothing of a design among its letters** (ADR 0067): the stars of «ليل» that
 *   would stand near a word are left out, and the arch of «الباب» goes around the words.
 * - **The word being said** is lit as the design lights it. Where that is a band, whatever letter reaches into the band
 *   from the lines around it is drawn in the band's own ink, so no letter is lost on it.
 * - **The turns follow the recitation,** back as well: where the reciter goes back to words that have passed, so
 *   does the clip.
 */
class ClipStage(
    private val verses: ClipVerses,
    private val score: ClipScore,
    private val choice: ClipChoice,
    private val captions: ClipCaptions,
    private val type: ClipType,
    private val letters: Map<Int, PageLetters>,
) {
    val shape: ClipShape = choice.shape
    internal val look = ClipLook.of(choice.design)
    private val room = ClipRoom.of(shape, choice.design)
    private val turns = ClipLines(type.measurer, letters, room).let {
        if (choice.design == ClipDesign.Page) it.printed(verses.pages, verses.ayahs) else it.flowing(verses.ayahs)
    }

    /** Which turn each word is in, and the mark of an ayah with the word before it. */
    private val turnOf: Map<Pair<Int, Int>, Int> = buildMap {
        turns.forEachIndexed { at, turn -> turn.words.forEach { put(it.word.ayah.ayah to it.word.position, at) } }
    }

    private class Change(val atMs: Long, val turn: Int)

    /** When one turn gives way to another. */
    private val changes: List<Change> = buildList {
        add(Change(0, 0))
        score.words.forEach { said ->
            val turn = turnOf.getValue(said.ayah to said.place)
            if (turn != last().turn) add(Change(said.atMs, turn))
        }
    }

    private val head = caption(captions.place, room.headText, type.strong)
    private val surah = caption(captions.surah, room.footText, type.plain)
    private val parts = captions.parts.mapValues { caption(it.value, room.footText, type.plain) }
    private val voice = caption(captions.voice, room.footText, type.plain)
    private val house = caption(captions.house, room.footText, type.strong)
    private val closing = caption(captions.house, CLOSING_TEXT, type.strong)
    private val stars = if (choice.design == ClipDesign.Night) sky(taken()) else emptyList()
    private val closingStars by lazy { if (stars.isEmpty()) stars else sky(listOf(closingRoom())) }

    val lengthMs: Long = score.lengthMs + closingMs(choice.named)

    /** The moment a still picture of the clip is of: its third word, or the last it has. */
    val posterMs: Long = score.words.getOrElse(POSTER) { score.words.last() }.atMs

    /** The ayah whose words are on the picture at [ms], for whoever hears the page and does not see it. */
    fun ayahAt(ms: Long): Int = (score.at(ms) ?: score.words.first()).ayah

    /** Every word as it stands, turn after turn, for whoever checks that none is missing and none is cut. */
    val standing: List<List<Standing>> = turns.map { turn -> turn.words.map { Standing(it.word, it.box) } }

    /** The room those words keep to, and what else is written around them while they stand. */
    val verseRoom = Rect((shape.width - room.verse) / 2, room.least, (shape.width + room.verse) / 2, room.most)
    val around: List<Rect> = taken().drop(turns.size)

    /** What the picture at [ms] is made of. */
    private data class Picture(
        val turn: Int,
        val before: Int?,
        val come: Int,
        val ayah: Int?,
        val place: Int?,
        val closing: Int,
    )

    private fun picture(ms: Long): Picture {
        val closed = if (choice.named) share(ms - score.lengthMs, FADE) else 0
        if (closed == WHOLE) return Picture(0, null, WHOLE, null, null, WHOLE)
        val now = changes.indexOfLast { it.atMs - FADE / 2 <= ms }.coerceAtLeast(0)
        val change = changes[now]
        val come = if (now == 0) WHOLE else share(ms - (change.atMs - FADE / 2), FADE)
        val said = score.at(ms)
        return Picture(
            turn = change.turn,
            before = changes.getOrNull(now - 1)?.turn.takeIf { come < WHOLE },
            come = come,
            ayah = said?.ayah,
            place = said?.place?.takeIf { choice.follow == ClipFollow.Words },
            closing = closed,
        )
    }

    private fun share(ms: Long, of: Long): Int = (ms.coerceIn(0, of) * WHOLE / of).toInt()

    /** Draws the clip at [ms] over the whole of this scope, which is of the clip's own shape. */
    fun DrawScope.drawClip(ms: Long) = with(picture(ms)) {
        scale(size.width / shape.width, size.height / shape.height, pivot = Offset.Zero) {
            drawRect(look.ground, size = Size(shape.width.toFloat(), shape.height.toFloat()))
            if (closing < WHOLE) {
                drawDesign()
                before?.let { drawTurn(turns[it], this@with, 1f - come / WHOLE.toFloat()) }
                drawTurn(turns[turn], this@with, come / WHOLE.toFloat())
                drawCaptions(turns[turn])
            }
            if (closing > 0) drawClosing(closing / WHOLE.toFloat())
        }
    }

    private fun DrawScope.drawDesign() {
        drawStars(stars, 1f)
        if (choice.design == ClipDesign.Paper) {
            drawRoundRect(
                color = look.line,
                topLeft = Offset(FRAME, FRAME),
                size = Size(shape.width - FRAME * 2, shape.height - FRAME * 2),
                cornerRadius = CornerRadius(FRAME_CORNER),
                style = Stroke(FRAME_LINE),
            )
        }
        room.door?.let { drawDoor(it) }
    }

    private fun DrawScope.drawDoor(door: ClipArch) {
        val line = Path().apply {
            moveTo(door.middle - door.radius, door.foot)
            lineTo(door.middle - door.radius, door.spring)
            arcTo(
                Rect(Offset(door.middle, door.spring), door.radius),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 180f,
                forceMoveTo = false,
            )
            lineTo(door.middle + door.radius, door.foot)
            moveTo(door.middle - door.step, door.foot)
            lineTo(door.middle + door.step, door.foot)
        }
        drawPath(line, look.line, style = Stroke(DOOR_LINE, cap = StrokeCap.Round))
    }

    private fun DrawScope.drawStars(stars: List<ClipStar>, alpha: Float) = stars.forEach { star ->
        drawCircle(
            color = if (star.warm) ClipLook.night.lit else Color.White,
            radius = star.radius * STAR,
            center = Offset(star.x, star.y),
            alpha = star.share * alpha,
        )
    }

    private fun DrawScope.drawTurn(turn: ClipTurn, picture: Picture, alpha: Float) {
        if (alpha == 0f) return
        look.ayah?.let { drawAyahBand(turn, picture.ayah, it, alpha) }
        val lit = turn.words.firstOrNull { it.word.ayah.ayah == picture.ayah && it.word.position == picture.place }
        val band = look.band?.let { colour -> lit?.let { drawBand(it.box, colour, alpha) } }
        turn.words.forEach {
            val ink = when {
                it === lit && band == null -> look.lit
                it.word.isAyahEnd -> look.muted
                else -> look.ink
            }
            drawText(it.layout, color = ink, topLeft = it.at, alpha = alpha)
        }
        if (band != null && lit != null) drawOnBand(turn, lit, band, alpha)
    }

    /** On the band the ink is the band's own: the word's, and that of a mark which reaches in from a line near. */
    private fun DrawScope.drawOnBand(turn: ClipTurn, lit: ClipWord, band: Path, alpha: Float) {
        if (look.lit == look.ink) return
        clipPath(band) {
            drawPath(band, checkNotNull(look.band), alpha = alpha)
            turn.words.filter { it.box.inflate(it.box.height).overlaps(lit.box) }
                .forEach { drawText(it.layout, color = look.lit, topLeft = it.at, alpha = alpha) }
        }
    }

    /** The ayah being said, line by line, under its words. */
    private fun DrawScope.drawAyahBand(turn: ClipTurn, ayah: Int?, colour: Color, alpha: Float) =
        turn.words.filter { it.word.ayah.ayah == ayah }.groupBy { it.box.top }.values.forEach { line ->
            val box = line[0].box.copy(left = line.minOf { it.box.left }, right = line.maxOf { it.box.right })
            drawBand(box, colour, alpha)
        }

    private fun DrawScope.drawBand(box: Rect, colour: Color, alpha: Float): Path {
        val beside = box.height * BAND_BESIDE
        val corner = CornerRadius(box.height * BAND_CORNER)
        val band = Path().apply {
            addRoundRect(
                RoundRect(Rect(box.left - beside, box.top, box.right + beside, box.bottom), corner),
            )
        }
        drawPath(band, colour, alpha = alpha)
        return band
    }

    private fun DrawScope.drawCaptions(turn: ClipTurn) {
        if (choice.design == ClipDesign.Page) {
            drawCaption(surah, rightOf(surah), room.head)
            val ayah = turn.words.first().word.ayah
            parts[ayah]?.let { drawCaption(it, left, room.head) }
        } else {
            drawCaption(head, (shape.width - head.size.width) / 2f, room.head)
        }
        drawCaption(voice, rightOf(voice), room.foot)
        if (choice.named) {
            val mark = room.footText * MARK
            drawCaption(house, left, room.foot)
            drawMark(Offset(left + house.size.width + mark * MARK_APART, room.foot - mark / 2), mark, look.muted, 1f)
        }
    }

    private val left: Float get() = (shape.width - room.column) / 2

    private fun rightOf(text: TextLayoutResult) = (shape.width + room.column) / 2 - text.size.width

    private fun DrawScope.drawCaption(text: TextLayoutResult, left: Float, middle: Float) =
        drawText(text, color = look.muted, topLeft = Offset(left, middle - text.size.height / 2f))

    /** «الخاتمة»: the mark and the house's name, on the design's own ground. */
    private fun DrawScope.drawClosing(alpha: Float) {
        drawRect(look.ground, size = Size(shape.width.toFloat(), shape.height.toFloat()), alpha = alpha)
        drawStars(closingStars, alpha)
        val at = closingRoom()
        drawMark(Offset((shape.width - CLOSING_MARK) / 2, at.top), CLOSING_MARK, look.ink, alpha)
        drawText(
            closing,
            color = look.ink,
            topLeft = Offset((shape.width - closing.size.width) / 2f, at.bottom - closing.size.height),
            alpha = alpha,
        )
    }

    private fun closingRoom(): Rect {
        val height = CLOSING_MARK + CLOSING_APART + closing.size.height
        val width = maxOf(CLOSING_MARK, closing.size.width.toFloat())
        return Rect(Offset((shape.width - width) / 2, (shape.height - height) / 2), Size(width, height))
    }

    /** The lit door, from the mark's own drawing (`brand/svg/mark.svg`). */
    @Suppress("MagicNumber") // the numbers of that drawing
    private fun DrawScope.drawMark(at: Offset, side: Float, colour: Color, alpha: Float) {
        val unit = side / 108f * 0.86f
        fun x(value: Float) = at.x + side / 2 + (value - 54f) * unit
        fun y(value: Float) = at.y + side * 55f / 108f + (value - 54f) * unit
        val door = Path().apply {
            moveTo(x(43f), y(80f))
            lineTo(x(43f), y(60f))
            arcTo(Rect(Offset(x(54f), y(60f)), 11f * unit), 180f, 180f, false)
            lineTo(x(65f), y(80f))
            close()
        }
        val arch = Path().apply {
            moveTo(x(30f), y(80f))
            lineTo(x(30f), y(50f))
            arcTo(Rect(Offset(x(54f), y(50f)), 24f * unit), 180f, 180f, false)
            lineTo(x(78f), y(80f))
            moveTo(x(24f), y(80f))
            lineTo(x(84f), y(80f))
        }
        drawPath(door, colour, alpha = alpha)
        drawPath(arch, colour, alpha = alpha, style = Stroke(7f * unit, cap = StrokeCap.Round))
    }

    private fun caption(text: String, size: Float, style: TextStyle): TextLayoutResult = type.measurer.measure(
        text = text,
        style = style.copy(fontSize = TextUnit(size, TextUnitType.Sp), lineHeight = TextUnit.Unspecified),
        softWrap = false,
        maxLines = 1,
        layoutDirection = LayoutDirection.Rtl,
        density = PIXELS,
    )

    /** Where words stand at any time of the clip. */
    private fun taken(): List<Rect> = turns.map { it.room } + listOf(
        Rect(
            left = (shape.width - head.size.width) / 2f,
            right = (shape.width + head.size.width) / 2f,
            top = room.head - head.size.height / 2f,
            bottom = room.head + head.size.height / 2f,
        ),
        Rect(left, room.foot - room.footText, left + room.column, room.foot + room.footText),
    )

    /** The sky, in this shape's pixels, without the stars that would stand near one of [words]. */
    private fun sky(words: List<Rect>): List<ClipStar> = ClipStars.all
        .map {
            ClipStar(
                it.x * shape.width / ClipStars.WIDE,
                it.y * shape.height / ClipStars.TALL,
                it.radius,
                it.share,
                it.warm,
            )
        }
        .filter { star -> words.none { near(star, it) < STAR_CLEAR } }

    private fun near(star: ClipStar, room: Rect): Float = hypot(
        maxOf(room.left - star.x, star.x - room.right, 0f),
        maxOf(room.top - star.y, star.y - room.bottom, 0f),
    )

    /** The clip's pictures for the film. They are drawn with this stage, so a film is given a stage of its own. */
    fun frames(): ClipFrames = object : ClipFrames {
        private val canvas by lazy { ImageBitmap(shape.width, shape.height) }
        override val width = shape.width
        override val height = shape.height
        override val lengthMs = this@ClipStage.lengthMs

        override fun look(ms: Long): Any = picture(ms)

        override fun draw(ms: Long, into: IntArray) {
            val whole = Size(width.toFloat(), height.toFloat())
            CanvasDrawScope().draw(PIXELS, LayoutDirection.Rtl, Canvas(canvas), whole) { drawClip(ms) }
            canvas.readPixels(into)
        }
    }

    /** A [word] of a clip and its [box] in it, in the clip's own pixels. */
    class Standing(val word: QuranWord, val box: Rect)

    companion object {
        /** How long «الخاتمة» stands, where the house is [named]. */
        fun closingMs(named: Boolean): Long = if (named) CLOSING_MS else 0

        private const val CLOSING_MS = 2_000L
        private const val FADE = Durations.slow.toLong()
        private const val WHOLE = 100
        private const val POSTER = 2

        private const val FRAME = 37.8f
        private const val FRAME_CORNER = 32.4f
        private const val FRAME_LINE = 5.4f
        private const val DOOR_LINE = 14.4f

        /** A star's radius is a part of the tall picture's width, in every shape. */
        private const val STAR = 1080f / ClipStars.WIDE
        private const val STAR_CLEAR = 36f
        private const val BAND_BESIDE = 0.04f
        private const val BAND_CORNER = 0.12f
        private const val MARK = 1.5f
        private const val MARK_APART = 0.2f
        private const val CLOSING_MARK = 281f
        private const val CLOSING_APART = 32f
        private const val CLOSING_TEXT = 97.2f
    }
}

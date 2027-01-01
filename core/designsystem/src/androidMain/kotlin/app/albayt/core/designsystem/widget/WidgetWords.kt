package app.albayt.core.designsystem.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.toArgb
import app.albayt.core.designsystem.tokens.Elevations
import kotlin.math.ceil
import kotlin.math.roundToInt

/** How a word of a widget is written: its size in dp in the room its widget was laid out for, and its weight. */
internal enum class WidgetWord(val size: Float, val medium: Boolean) {
    /** «إذاعة القرآن» over the radio. */
    Head(size = 13f, medium = true),
    Field(size = 16.5f, medium = false),
    Door(size = 15f, medium = true),
    Row(size = 15f, medium = false),
    Small(size = 13.5f, medium = false),

    /** The quiet words of قُرآن's widget: where the person is in the reading, and a search's day. */
    Line(size = 14.5f, medium = false),

    /** «تلاوة اليوم». */
    Day(size = 16.5f, medium = true),

    /** Who recites, under the small dial. */
    Title(size = 15.5f, medium = true),

    /** What a widget is there to say: who recites, and which night it is. */
    Main(size = 20f, medium = true),
}

/**
 * The app's words on the home screen (ADR 0065). The home screen draws a widget by itself and does not read the app's
 * fonts, so a word is drawn here, in the app's own font, as a picture of its shape alone: the layout gives it its
 * colour, and a screen reader is told the word.
 *
 * A word grows with its widget's room, and with the phone's text size or the person's choice for the widget, the
 * larger of the two, up to [LARGEST] (ADR 0066). One that is wider than its place is drawn smaller, as far as [READ];
 * one that is too long even so is cut with an ellipsis, as a line is in the app.
 */
internal class WidgetWords(private val context: Context, private val rtl: Boolean) {
    private val metrics = context.resources.displayMetrics
    private val regular by lazy { font("ibm_plex_sans_arabic_regular") }
    private val medium by lazy { font("ibm_plex_sans_arabic_medium") }

    private fun font(name: String) = Typeface.createFromAsset(context.assets, "$FONTS/$name.ttf")

    private fun pen(word: WidgetWord, size: Float) =
        TextPaint(TextPaint.ANTI_ALIAS_FLAG or TextPaint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = if (word.medium) medium else regular
            textSize = size * metrics.density
        }

    /** The size, in dp, at which [text] is no wider than [room]: [growth] times the word's own, or less. */
    private fun fitting(text: String, word: WidgetWord, room: Float, growth: Float): Float {
        var size = word.size * growth
        // What a person wrote may be of any length: it is cut, and stays nearly the size of the rows beside it.
        val least = if (word == WidgetWord.Row) maxOf(size * ROW_LEAST, READ) else READ
        // A letter's width does not follow its size to the hair, so each smaller size is measured again.
        while (size > least) {
            val wide = Layout.getDesiredWidth(text, pen(word, size)) / metrics.density
            if (wide <= room) break
            size = (size * minOf(room / wide, WITHIN)).coerceAtLeast(least)
        }
        return size
    }

    /** Whether [text] is whole in [room]. */
    fun fits(text: String, word: WidgetWord, room: Float, growth: Float): Boolean {
        val pen = pen(word, fitting(text, word, room, growth))
        return Layout.getDesiredWidth(text, pen) / metrics.density <= room + HAIR
    }

    /** The one growth at which each of [texts] is whole in [room], so that words side by side are of one size. */
    fun together(texts: List<String>, word: WidgetWord, room: Float, growth: Float): Float =
        texts.minOf { fitting(it, word, room, growth) } / word.size

    /**
     * [text] no wider than [room], grown by [growth] where it can be: its shape alone, or, for a light word on the
     * wallpaper, in the colour [shaded] over the softest of the design's shadows.
     */
    fun picture(text: String, word: WidgetWord, room: Float, growth: Float, shaded: Int? = null): Bitmap {
        val shade = Elevations.level1
        val side = if (shaded == null) 0f else shade.blur.value
        val paint = pen(word, fitting(text, word, room - 2 * side, growth))
        if (shaded != null) {
            paint.color = shaded
            val (soft, down) = shade.blur.value * metrics.density to shade.offsetY.value * metrics.density
            paint.setShadowLayer(soft, 0f, down, shade.color.toArgb())
        }
        val shown = cut(text, paint, (room - 2 * side) * metrics.density + HAIR)
        val beside = (side * metrics.density).roundToInt()
        val width = (ceil(Layout.getDesiredWidth(shown, paint)) + 1).roundToInt()
        val line = StaticLayout.Builder
            .obtain(shown, 0, shown.length, paint, width)
            .setTextDirection(if (rtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR)
            .setIncludePad(false)
            .setMaxLines(1)
            .build()
        val kept = if (shaded == null) Bitmap.Config.ALPHA_8 else Bitmap.Config.ARGB_8888
        return Bitmap.createBitmap(line.width + 2 * beside, line.height, kept).also { picture ->
            picture.density = metrics.densityDpi
            line.draw(Canvas(picture).apply { translate(beside.toFloat(), 0f) })
        }
    }

    /**
     * [text], cut with an ellipsis where it is wider than [most]. Android measures the letters it keeps as they were
     * inside the word; the last of them then takes its form at a word's end, which is wider, and pushed the ellipsis's
     * last dot out of the picture. So what is left is measured again as it is drawn.
     */
    private fun cut(text: String, paint: TextPaint, most: Float): CharSequence {
        var room = most
        var shown: CharSequence = text
        while (room > 0 && Layout.getDesiredWidth(shown, paint) > most) {
            shown = TextUtils.ellipsize(text, paint, room, TextUtils.TruncateAt.END)
            room -= paint.textSize / STEPS
        }
        return shown
    }

    companion object {
        /** What the person's text size asks of a widget's words: theirs for the phone or for the widget. */
        fun asked(context: Context, text: WidgetText): Float =
            maxOf(context.resources.configuration.fontScale, text.least).coerceIn(1f, LARGEST)

        /** A cut word is shortened again by a quarter of its size at a time. */
        private const val STEPS = 4
        private const val LARGEST = 1.3f

        /** No word is made smaller than this to be whole. */
        private const val READ = 11.5f
        private const val ROW_LEAST = 0.9f
        private const val HAIR = 0.5f
        private const val WITHIN = 0.985f

        /** Where the design system's bundled fonts are among the app's assets. */
        private const val FONTS = "composeResources/app.albayt.core.designsystem.resources/font"
    }
}

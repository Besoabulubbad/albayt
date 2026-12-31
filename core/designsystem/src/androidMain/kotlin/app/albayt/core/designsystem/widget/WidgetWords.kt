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
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.IdRes
import androidx.compose.ui.unit.Dp
import kotlin.math.ceil
import kotlin.math.roundToInt

/** How a word of a widget is written: the board's size, in dp at the ordinary text size, and its weight. */
internal enum class WidgetWord(val size: Float, val medium: Boolean) {
    Head(size = 13f, medium = true),
    Field(size = 13f, medium = false),
    Door(size = 12f, medium = true),
    Row(size = 12.5f, medium = false),
    Small(size = 12f, medium = false),
    Night(size = 14f, medium = true),
    Title(size = 17f, medium = true),
}

/**
 * The app's words on the home screen (ADR 0065). The home screen draws a widget by itself and does not read the app's
 * fonts, so a word is drawn here, in the app's own font, as a picture of its shape alone: the layout gives it its
 * colour, light or dark, and a screen reader is told the word.
 *
 * A word follows the phone's text size up to [LARGEST]: a widget's room is fixed, and beyond that its words would
 * not fit it. A word that grew past its room is drawn as large as the room lets it, never under the board's size; one
 * that is too long even so is cut with an ellipsis, as a line is in the app.
 */
internal class WidgetWords(private val context: Context) {
    private val metrics = context.resources.displayMetrics
    private val scale = context.resources.configuration.fontScale.coerceIn(1f, LARGEST)
    private val regular by lazy { font("ibm_plex_sans_arabic_regular") }
    private val medium by lazy { font("ibm_plex_sans_arabic_medium") }

    private fun font(name: String) = Typeface.createFromAsset(context.assets, "$FONTS/$name.ttf")

    private fun pen(word: WidgetWord) = TextPaint(TextPaint.ANTI_ALIAS_FLAG or TextPaint.SUBPIXEL_TEXT_FLAG).apply {
        typeface = if (word.medium) medium else regular
        textSize = word.size * metrics.density
    }

    /** The one growth at which [texts] fit [room] beside each other: under 1 on a phone too narrow for the board's. */
    fun together(texts: List<String>, word: WidgetWord, room: Dp): Float {
        val pen = pen(word)
        val wide = texts.sumOf { ceil(Layout.getDesiredWidth(it, pen)).toDouble() + 1 }
        return minOf(scale, (room.value * metrics.density / wide).toFloat())
    }

    /** [text] no wider than [room], grown by [growth] where the caller knows it. */
    fun picture(text: String, word: WidgetWord, room: Dp, growth: Float? = null): Bitmap {
        val most = room.value * metrics.density
        val paint = pen(word)
        paint.textSize *= growth ?: minOf(scale, most / Layout.getDesiredWidth(text, paint)).coerceAtLeast(1f)
        val shown = cut(text, paint, most)
        val width = (ceil(Layout.getDesiredWidth(shown, paint)) + 1).roundToInt()
        val line = StaticLayout.Builder
            .obtain(shown, 0, shown.length, paint, width)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setIncludePad(false)
            .setMaxLines(1)
            .build()
        return Bitmap.createBitmap(line.width, line.height, Bitmap.Config.ALPHA_8).also { picture ->
            picture.density = metrics.densityDpi
            line.draw(Canvas(picture))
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

    private companion object {
        /** A cut word is shortened again by a quarter of its size at a time. */
        const val STEPS = 4

        const val LARGEST = 1.3f

        /** Where the design system's bundled fonts are among the app's assets. */
        const val FONTS = "composeResources/app.albayt.core.designsystem.resources/font"
    }
}

/** Puts [text] in the place [id], no wider than [room]; with no text the place is gone. */
@Suppress("LongParameterList") // the place, its text, and how it is written there
internal fun RemoteViews.word(
    words: WidgetWords,
    @IdRes id: Int,
    text: String?,
    word: WidgetWord,
    room: Dp,
    growth: Float? = null,
) {
    setViewVisibility(id, if (text == null) View.GONE else View.VISIBLE)
    if (text == null) return
    setImageViewBitmap(id, words.picture(text, word, room, growth))
    setContentDescription(id, text)
}

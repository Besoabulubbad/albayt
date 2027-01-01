package app.albayt.core.designsystem.widget

import android.app.PendingIntent
import android.graphics.Bitmap
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.DrawableRes
import androidx.annotation.IdRes
import androidx.annotation.LayoutRes
import app.albayt.core.designsystem.R
import kotlin.math.roundToInt

/** The [layout] of a widget as it is filled for one [drawing], its parts and words sized by [scale]. */
internal class WidgetSheet(
    private val drawing: WidgetDrawing,
    @LayoutRes layout: Int,
    private val scale: WidgetScale,
) {
    private val context = drawing.context
    private val look = drawing.look
    private val density = context.resources.displayMetrics.density
    val words = WidgetWords(context, drawing.rtl)
    val views = RemoteViews(context.packageName, layout)

    init {
        if (!drawing.rtl) views.setInt(R.id.widget_root, "setLayoutDirection", View.LAYOUT_DIRECTION_LTR)
        tint(R.id.widget_ground, WidgetInk.Ground)
        views.setInt(R.id.widget_ground, "setImageAlpha", look.groundAlpha)
    }

    /** A dp of the layout as it is in this room. */
    fun sized(dp: Float): Float = dp * scale.parts

    /**
     * Gives [id] the colour of [ink]. From Android 12 by the colour's name, so that the home screen finds it for the
     * light and for the dark by itself; before it the layout's own colours do that for a widget that follows the phone.
     */
    fun tint(@IdRes id: Int, ink: WidgetInk) {
        val shown = look.inkOf(ink)
        val colour = look.colour.of(shown)
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> views.setColor(id, "setColorFilter", colour)
            look.colour != WidgetColour.Phone || shown != ink ->
                views.setInt(id, "setColorFilter", context.getColor(colour))
        }
    }

    /** A shape that something stands on: a field, a card, a door's outline. */
    fun surface(@IdRes id: Int) {
        tint(id, WidgetInk.Surface)
        views.setInt(id, "setImageAlpha", look.surfaceAlpha)
    }

    fun icon(@IdRes id: Int, side: Float, ink: WidgetInk = WidgetInk.Text, @DrawableRes picture: Int? = null) {
        picture?.let { views.setImageViewResource(id, it) }
        tint(id, ink)
        size(id, side, side)
    }

    /** Before Android 12 a part keeps the size the layout gives it. */
    fun size(@IdRes id: Int, width: Float, height: Float) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        views.setViewLayoutWidth(id, sized(width), TypedValue.COMPLEX_UNIT_DIP)
        views.setViewLayoutHeight(id, sized(height), TypedValue.COMPLEX_UNIT_DIP)
    }

    /**
     * Writes [text] in the place [id], no wider than [room] dp; with no text the place is gone. Returns its picture.
     * [growth] is the words' own where several are of one size.
     */
    @Suppress("LongParameterList") // the place, its text, and how it is written there
    fun word(
        @IdRes id: Int,
        text: String?,
        word: WidgetWord,
        room: Float,
        ink: WidgetInk = WidgetInk.Text,
        growth: Float = scale.text,
    ): Bitmap? {
        show(id, text != null)
        if (text == null) return null
        val picture = words.picture(text, word, room, growth)
        views.setImageViewBitmap(id, picture)
        views.setContentDescription(id, text)
        tint(id, ink)
        return picture
    }

    /** How many dp a written word takes. */
    fun widthOf(picture: Bitmap?): Float = (picture?.width ?: 0) / density
    fun heightOf(picture: Bitmap?): Float = (picture?.height ?: 0) / density

    fun growth(texts: List<String>, word: WidgetWord, room: Float): Float =
        words.together(texts, word, room, scale.text)

    fun fits(text: String, word: WidgetWord, room: Float): Boolean = words.fits(text, word, room, scale.text)

    fun show(@IdRes id: Int, shown: Boolean) = views.setViewVisibility(id, if (shown) View.VISIBLE else View.GONE)

    fun press(@IdRes id: Int, says: String?, does: PendingIntent) {
        says?.let { views.setContentDescription(id, it) }
        views.setOnClickPendingIntent(id, does)
    }

    /** The room between the widget's edge and what is in it, in dp: [start] and [end] as the words are read. */
    fun padding(@IdRes id: Int, start: Float, top: Float, end: Float, bottom: Float) {
        val (left, right) = if (drawing.rtl) end to start else start to end
        views.setViewPadding(id, left.pixels(), top.pixels(), right.pixels(), bottom.pixels())
    }

    private fun Float.pixels(): Int = (this * density).roundToInt()
}

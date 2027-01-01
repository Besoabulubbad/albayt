package app.albayt.core.designsystem.widget

import android.content.Context
import androidx.annotation.ColorRes
import androidx.compose.ui.graphics.Color
import app.albayt.core.designsystem.R
import app.albayt.core.designsystem.component.ColourDisc
import app.albayt.core.designsystem.tokens.Shares

/** What a colour of a widget is for. */
internal enum class WidgetInk { Ground, Surface, Line, LineSoft, Text, Muted, Accent }

/** The ground a person chose for a widget, with the words' colours that are read on it (ADR 0066). */
@Suppress("LongParameterList") // one for each WidgetInk
enum class WidgetColour(
    @param:ColorRes private val ground: Int,
    @param:ColorRes private val surface: Int,
    @param:ColorRes private val line: Int,
    @param:ColorRes private val lineSoft: Int,
    @param:ColorRes private val text: Int,
    @param:ColorRes private val muted: Int,
    @param:ColorRes private val accent: Int,
) {
    /** The design's light or dark, as the phone is. */
    Phone(
        R.color.widget_ground,
        R.color.widget_surface,
        R.color.widget_line,
        R.color.widget_line_soft,
        R.color.widget_text,
        R.color.widget_text_muted,
        R.color.widget_accent,
    ),
    Light(
        R.color.widget_light_ground,
        R.color.widget_light_surface,
        R.color.widget_light_line,
        R.color.widget_light_line_soft,
        R.color.widget_light_text,
        R.color.widget_light_text_muted,
        R.color.widget_light_accent,
    ),
    Dark(
        R.color.widget_dark_ground,
        R.color.widget_dark_surface,
        R.color.widget_dark_line,
        R.color.widget_dark_line_soft,
        R.color.widget_dark_text,
        R.color.widget_dark_text_muted,
        R.color.widget_dark_accent,
    ),

    /** The Mushaf's paper. */
    Paper(
        R.color.widget_paper_ground,
        R.color.widget_paper_surface,
        R.color.widget_paper_line,
        R.color.widget_paper_line_soft,
        R.color.widget_paper_text,
        R.color.widget_paper_text_muted,
        R.color.widget_paper_accent,
    ),

    /** The yellow of the lit door. */
    Lamp(
        R.color.widget_lamp_ground,
        R.color.widget_lamp_surface,
        R.color.widget_lamp_line,
        R.color.widget_lamp_line_soft,
        R.color.widget_lamp_text,
        R.color.widget_lamp_text_muted,
        R.color.widget_lamp_accent,
    ),

    /** The colours Android takes from the wallpaper, from Android 12. */
    Wallpaper(
        R.color.widget_wall_ground,
        R.color.widget_wall_surface,
        R.color.widget_wall_line,
        R.color.widget_wall_line_soft,
        R.color.widget_wall_text,
        R.color.widget_wall_text_muted,
        R.color.widget_wall_accent,
    ),
    ;

    @ColorRes
    internal fun of(ink: WidgetInk): Int = when (ink) {
        WidgetInk.Ground -> ground
        WidgetInk.Surface -> surface
        WidgetInk.Line -> line
        WidgetInk.LineSoft -> lineSoft
        WidgetInk.Text -> text
        WidgetInk.Muted -> muted
        WidgetInk.Accent -> accent
    }
}

/**
 * What a person choosing a ground sees of it before its word (G8): the ground itself; the light and the dark where it
 * follows the phone; the ground and the accent of the colours taken from the wallpaper.
 */
fun WidgetColour.disc(context: Context): ColourDisc {
    fun of(colour: WidgetColour, ink: WidgetInk) = Color(context.getColor(colour.of(ink)))
    val ground = of(this, WidgetInk.Ground)
    return when (this) {
        WidgetColour.Phone ->
            ColourDisc(of(WidgetColour.Light, WidgetInk.Ground), of(WidgetColour.Dark, WidgetInk.Ground))
        WidgetColour.Wallpaper -> ColourDisc(ground, of(this, WidgetInk.Accent))
        else -> ColourDisc(ground)
    }
}

/** How large a widget's words are beyond what its room makes them: as the phone's own text, or larger than it. */
enum class WidgetText(internal val least: Float) { AsPhone(1f), Large(1.15f), Largest(1.3f) }

/**
 * How a person wants one widget: its [colour], how much of the wallpaper is seen through its ground ([clear], from 0 to
 * 100), and its [text].
 */
data class WidgetLook(
    val colour: WidgetColour = WidgetColour.Phone,
    val clear: Int = 0,
    val text: WidgetText = WidgetText.AsPhone,
) {
    init {
        require(clear in 0..WHOLE) { "A ground is clear from 0 to 100, not $clear" }
    }

    /** How much of the ground is there, for Android (0 to 255). */
    internal val groundAlpha: Int get() = (WHOLE - clear) * FULL / WHOLE

    /** A part that stands on the ground stays there more than the ground does, since a word is read on it. */
    internal val surfaceAlpha: Int get() = FULL - clear * (FULL - LEAST_SURFACE) / WHOLE

    /** Over more wallpaper than ground a quiet word and a quiet line are too faint, and take the stronger colour. */
    internal fun inkOf(ink: WidgetInk): WidgetInk = when {
        clear <= QUIET_UNTIL -> ink
        ink == WidgetInk.Muted -> WidgetInk.Text
        ink == WidgetInk.LineSoft -> WidgetInk.Line
        else -> ink
    }

    /**
     * Over this much wallpaper a word that stands on the ground itself is read on the wallpaper, and takes the colour
     * the phone gives its own labels there (the design's answers, round 6, A4).
     */
    internal val onWallpaper: Boolean get() = clear >= SHADE_FROM

    private companion object {
        const val WHOLE = 100
        const val FULL = 255
        const val LEAST_SURFACE = (Shares.widgetPieceLeast * FULL).toInt()
        const val SHADE_FROM = (Shares.widgetShadeFrom * WHOLE).toInt()
        const val QUIET_UNTIL = 40
    }
}

package app.albayt.core.designsystem.wallpaper

import androidx.compose.ui.graphics.Color
import app.albayt.core.designsystem.tokens.DarkPalette
import app.albayt.core.designsystem.tokens.FixedColors
import app.albayt.core.designsystem.tokens.LightPalette
import app.albayt.core.designsystem.tokens.MushafPapers

/** What is drawn on a wallpaper (the board's P4). The last three are the skies of «تلاوة اليوم». */
enum class WallpaperDesign { Plain, Horizon, Door, Arcade, Stars, Dawn, Morning, Evening }

/** The ground of a wallpaper: one of the grounds a widget may have, in its very colour. */
enum class WallpaperGround(
    val colour: Color,
    internal val line: Color,
    internal val light: Color,
) {
    Dark(DarkPalette.bg, DarkPalette.lineSoft, DarkPalette.accent),
    Light(LightPalette.bg, LightPalette.lineSoft, LightPalette.accent),
    Paper(FixedColors.widgetPaper, MushafPapers.light.line, LightPalette.accent),
    Lamp(FixedColors.widgetLamp, FixedColors.wallLampTone, FixedColors.white),
}

/**
 * One of the app's twenty wallpapers (P1 to P4; ADR 0068): a [design] on a [ground]. Its upper part is the ground
 * alone, so a widget of the same colour stands on it with no edge; what is drawn is under that.
 */
data class Wallpaper(val design: WallpaperDesign, val ground: WallpaperGround) {

    /** What it is called in the app's own keeping, as its file is in the design's. */
    val id: String get() = "${design.name}-${ground.name}"

    /** How clear the widgets that match it are, in the hundred: over «نجوم» the stars are seen through them. */
    val clear: Int get() = if (design == WallpaperDesign.Stars) WHOLE else 0

    companion object {
        private const val WHOLE = 100
        private val OnEach =
            listOf(WallpaperDesign.Plain, WallpaperDesign.Horizon, WallpaperDesign.Door, WallpaperDesign.Arcade)

        /** All of them, in the order the design gives: none is put ahead of another for anything else. */
        val all: List<Wallpaper> =
            OnEach.flatMap { design -> WallpaperGround.entries.map { Wallpaper(design, it) } } + listOf(
                Wallpaper(WallpaperDesign.Stars, WallpaperGround.Dark),
                Wallpaper(WallpaperDesign.Dawn, WallpaperGround.Dark),
                Wallpaper(WallpaperDesign.Morning, WallpaperGround.Light),
                Wallpaper(WallpaperDesign.Evening, WallpaperGround.Paper),
            )

        /** Those on [ground]; all of them where it is null. */
        fun on(ground: WallpaperGround?): List<Wallpaper> = all.filter { ground == null || it.ground == ground }

        fun of(id: String): Wallpaper? = all.firstOrNull { it.id == id }
    }
}

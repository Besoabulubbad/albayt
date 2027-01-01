package app.albayt.feature.account

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.wallpaper.Wallpaper

/**
 * The app's widgets on the phone's home screen, for the wallpapers' pages. The Android shell gives it; a phone whose
 * app has no widgets has none of it, and its pages speak of wallpapers alone.
 */
interface WidgetsOutside {

    /** Whether a widget stands on the home screen whose colour can be chosen: قُرآن's or the radio's. */
    suspend fun anyToColour(): Boolean

    /** Gives each of those the colour of [wallpaper]'s ground, and its clearness; whether there was one. */
    suspend fun match(wallpaper: Wallpaper): Boolean

    /** The three widgets as they will look on [wallpaper]. They are to be looked at, and take no press. */
    @Composable
    fun On(wallpaper: Wallpaper, modifier: Modifier)
}

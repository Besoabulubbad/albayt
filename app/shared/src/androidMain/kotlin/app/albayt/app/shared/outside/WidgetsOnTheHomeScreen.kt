package app.albayt.app.shared.outside

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.wallpaper.Wallpaper
import app.albayt.core.designsystem.wallpaper.WallpaperGround
import app.albayt.core.designsystem.widget.WidgetColour
import app.albayt.core.designsystem.widget.WidgetLook
import app.albayt.core.designsystem.widget.WidgetRoom
import app.albayt.feature.account.WidgetsOutside

/** The home screen's widgets, for the wallpapers' pages (design v10 P2, P3; ADR 0068). */
internal class WidgetsOnTheHomeScreen(private val context: Context) : WidgetsOutside {

    override suspend fun anyToColour(): Boolean = Coloured.any { HomeWidgets.standing(context, it).isNotEmpty() }

    override suspend fun match(wallpaper: Wallpaper): Boolean {
        val there = Coloured.filter { HomeWidgets.standing(context, it).isNotEmpty() }
        there.forEach { HomeWidgets.colour(context, it, wallpaper.look()) }
        return there.isNotEmpty()
    }

    /**
     * قُرآن's over the radio's and the moon's, as the board has them; all smaller together where there is less height.
     * They are as wide as a phone's home screen gives, and no wider on a wide one.
     */
    @Composable
    override fun On(wallpaper: Wallpaper, modifier: Modifier) = BoxWithConstraints(modifier, Alignment.TopCenter) {
        val (gap, tall) = Space.s14 to HomeWidget.Quran.usual.height.dp
        val wide = minOf(maxWidth, (HomeWidget.Quran.usual.width * WIDEST).dp)
        val half = (wide - gap) / 2
        val needed = tall + gap + half
        val smaller = minOf(1f, maxHeight / needed)
        Column(
            Modifier.requiredSize(wide, needed).graphicsLayer {
                scaleX = smaller
                scaleY = smaller
                transformOrigin = TransformOrigin(HALF, 0f)
                // What is taller than its room is laid around the room's middle: it is brought back to its top.
                translationY = ((needed - maxHeight) / 2).toPx().coerceAtLeast(0f)
            },
            Arrangement.spacedBy(gap),
        ) {
            AsMatched(wallpaper, HomeWidget.Quran, WidgetRoom(wide.value, tall.value))
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                AsMatched(wallpaper, HomeWidget.Radio, WidgetRoom(half.value, half.value))
                AsMatched(wallpaper, HomeWidget.Moon, WidgetRoom(half.value, half.value))
            }
        }
    }

    /** The widget as its person has it, or as it is at first, in the colour that matches; the moon's as it is. */
    @Composable
    private fun AsMatched(wallpaper: Wallpaper, widget: HomeWidget, room: WidgetRoom) {
        val own = rememberChoiceOfFirst(widget)
        val look = if (widget == HomeWidget.Moon) own?.look else own?.look?.let { wallpaper.look(it) }
        Box(Modifier.requiredSize(room.width.dp, room.height.dp)) {
            if (own != null && look != null) {
                val dark = wallpaper.ground == WallpaperGround.Dark
                WidgetDrawnFor(widget, LOOKED_AT, own.copy(look = look), room, bright = !dark)
            }
        }
    }

    private companion object {
        /** The widgets whose colour is the person's; the moon's sky is always dark. */
        val Coloured = listOf(HomeWidget.Quran, HomeWidget.Radio)

        /** How much wider than on the board a home screen's widget is shown. */
        const val WIDEST = 1.3f
        const val HALF = 0.5f

        /** The number of a widget that stands on no home screen. */
        const val LOOKED_AT = 0
    }
}

/** How a widget looks that matches this wallpaper, with [own]'s size of words. */
private fun Wallpaper.look(own: WidgetLook = WidgetLook()) = own.copy(
    colour = when (ground) {
        WallpaperGround.Dark -> WidgetColour.Dark
        WallpaperGround.Light -> WidgetColour.Light
        WallpaperGround.Paper -> WidgetColour.Paper
        WallpaperGround.Lamp -> WidgetColour.Lamp
    },
    clear = clear,
)

/**
 * The ground of the wallpapers that go with a widget of this colour; null where it is taken from the wallpaper itself,
 * and every one may be meant. The moon's widget is dark whatever is chosen.
 */
internal fun HomeWidget.wallpapersFor(colour: WidgetColour, context: Context): WallpaperGround? = when {
    this == HomeWidget.Moon -> WallpaperGround.Dark
    else -> when (colour) {
        WidgetColour.Phone -> if (context.inTheDark()) WallpaperGround.Dark else WallpaperGround.Light
        WidgetColour.Light -> WallpaperGround.Light
        WidgetColour.Dark -> WallpaperGround.Dark
        WidgetColour.Paper -> WallpaperGround.Paper
        WidgetColour.Lamp -> WallpaperGround.Lamp
        WidgetColour.Wallpaper -> null
    }
}

private fun Context.inTheDark() =
    resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

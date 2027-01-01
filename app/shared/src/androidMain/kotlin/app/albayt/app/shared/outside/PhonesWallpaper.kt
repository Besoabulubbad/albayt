package app.albayt.app.shared.outside

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf

/**
 * Whether the phone writes its own labels over the home screen's wallpaper in black. Android says so from Android 12;
 * before it they are white, as on most home screens.
 */
internal fun Context.brightWallpaper(): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
    val colours = WallpaperManager.getInstance(this).getWallpaperColors(WallpaperManager.FLAG_SYSTEM) ?: return false
    return colours.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT != 0
}

/** [brightWallpaper] now and after each change of the wallpaper, for as long as it is followed. */
internal fun Context.brightWallpapers(): Flow<Boolean> {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return flowOf(false)
    val wallpapers = WallpaperManager.getInstance(this)
    return callbackFlow {
        val changed = WallpaperManager.OnColorsChangedListener { _, _ -> trySend(brightWallpaper()) }
        wallpapers.addOnColorsChangedListener(changed, Handler(Looper.getMainLooper()))
        send(brightWallpaper())
        awaitClose { wallpapers.removeOnColorsChangedListener(changed) }
    }.distinctUntilChanged()
}

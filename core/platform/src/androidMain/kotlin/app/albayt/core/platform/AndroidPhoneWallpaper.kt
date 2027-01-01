package app.albayt.core.platform

import android.annotation.SuppressLint
import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Point
import android.hardware.display.DisplayManager
import android.os.Build
import android.provider.MediaStore
import android.view.Display
import android.view.WindowManager
import androidx.annotation.RequiresApi
import app.albayt.core.common.AppError
import app.albayt.core.common.AppFailure
import app.albayt.core.common.AppResult
import app.albayt.core.common.runCatchingApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Android's wallpaper. Changing it is a leave the phone gives with the app's installation and asks nobody about
 * (`SET_WALLPAPER`). A phone under somebody's management may refuse it: there the picture is saved instead, which
 * needs no leave from Android 10.
 */
internal class AndroidPhoneWallpaper(private val context: Context) : PhoneWallpaper {
    private val manager get() = WallpaperManager.getInstance(context)

    override val sets: Boolean
        get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            manager.let { it.isWallpaperSupported && it.isSetWallpaperAllowed }

    override fun screen(): Pair<Int, Int> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val display = context.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
        val window = context.createWindowContext(display, WindowManager.LayoutParams.TYPE_APPLICATION, null)
        window.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds.let { it.width() to it.height() }
    } else {
        val size = Point()
        @Suppress("DEPRECATION") // its successor begins with Android 11
        context.getSystemService(WindowManager::class.java).defaultDisplay.getRealSize(size)
        size.x to size.y
    }

    @SuppressLint("MissingPermission") // the app's manifest asks for it
    override suspend fun set(picture: PhonePicture, place: WallpaperPlace): AppResult<Int> =
        withContext(Dispatchers.Default) {
            runCatchingApp {
                // The whole of it is seen, and it may go with the person's own copy of the phone.
                val number = manager.setBitmap(picture.drawn(), null, true, place.which())
                if (number == REFUSED) throw AppFailure(AppError.PermissionDenied)
                number
            }
        }

    /** A home wallpaper that is also the lock's has one number, and the lock has then none of its own. */
    override fun isStill(number: Int, place: WallpaperPlace): Boolean = number == manager.getWallpaperId(
        if (place == WallpaperPlace.Lock) WallpaperManager.FLAG_LOCK else WallpaperManager.FLAG_SYSTEM,
    )

    override suspend fun save(picture: PhonePicture): AppResult<Unit> = withContext(Dispatchers.IO) {
        runCatchingApp {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) throw AppFailure(AppError.PermissionDenied)
            keep(picture.drawn())
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun keep(drawn: Bitmap) {
        val about = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, FILE)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val files = context.contentResolver
        val file = checkNotNull(files.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, about))
        var whole = false
        try {
            whole = checkNotNull(files.openOutputStream(file)).use { out ->
                drawn.compress(Bitmap.CompressFormat.PNG, BEST, out)
            }
            if (!whole) throw AppFailure(AppError.NoRoom)
            files.update(file, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        } finally {
            // A picture that was cut short is not left among the person's own.
            if (!whole) files.delete(file, null, null)
        }
    }

    private fun PhonePicture.drawn(): Bitmap {
        val drawn = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val line = IntArray(width)
        repeat(height) { y ->
            row(y, line)
            drawn.setPixels(line, 0, width, 0, y, width, 1)
        }
        return drawn
    }

    private fun WallpaperPlace.which() = when (this) {
        WallpaperPlace.Home -> WallpaperManager.FLAG_SYSTEM
        WallpaperPlace.Lock -> WallpaperManager.FLAG_LOCK
        WallpaperPlace.Both -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
    }

    private companion object {
        /** The number Android gives where it did not change the wallpaper. */
        const val REFUSED = 0
        const val BEST = 100
        const val FILE = "albayt-wallpaper.png"
    }
}

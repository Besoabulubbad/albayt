package app.albayt.core.platform

import android.app.WallpaperManager
import android.content.Context
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.errorOrNull
import app.albayt.core.common.getOrNull
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** The phone's wallpaper as Android is asked for it: the whole picture, at the place that was asked and no other. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AndroidPhoneWallpaperTest {

    private val context: Context = RuntimeEnvironment.getApplication()
    private val manager = shadowOf(WallpaperManager.getInstance(context))
    private val phone = AndroidPhoneWallpaper(context)

    /** Each row in a colour of its own. */
    private val picture = PhonePicture(width = 4, height = 3) { y, into -> into.fill(OPAQUE or y) }

    @Test
    fun it_is_as_large_as_the_whole_screen() = assertEquals(1080 to 2400, phone.screen())

    @Test
    fun the_home_screen_s_is_put_up_row_by_row_and_the_lock_s_is_left() {
        manager.setIsSetWallpaperAllowed(true)
        runBlocking { phone.set(picture, WallpaperPlace.Home) }
        val up = assertNotNull(manager.getBitmap(WallpaperManager.FLAG_SYSTEM))
        assertEquals(4 to 3, up.width to up.height)
        repeat(3) { y -> assertEquals(OPAQUE or y, up.getPixel(3, y)) }
        assertNull(manager.getBitmap(WallpaperManager.FLAG_LOCK))
    }

    @Test
    fun the_lock_s_alone_and_both() {
        manager.setIsSetWallpaperAllowed(true)
        runBlocking { phone.set(picture, WallpaperPlace.Lock) }
        assertNotNull(manager.getBitmap(WallpaperManager.FLAG_LOCK))
        assertNull(manager.getBitmap(WallpaperManager.FLAG_SYSTEM))
        runBlocking { phone.set(picture, WallpaperPlace.Both) }
        assertNotNull(manager.getBitmap(WallpaperManager.FLAG_SYSTEM))
    }

    @Test
    fun a_phone_whose_keeper_refuses_it_saves_the_picture_instead() {
        manager.setIsSetWallpaperAllowed(false)
        assertEquals(false, phone.sets)
        manager.setIsSetWallpaperAllowed(true)
        assertEquals(true, phone.sets)
    }

    @Test
    @Config(sdk = [28])
    fun before_android_10_it_is_put_up_and_never_saved() {
        manager.setIsSetWallpaperAllowed(false)
        assertEquals(true, phone.sets, "to keep a picture there takes a leave the app does not ask for")
        val saved: AppResult<Unit> = runBlocking { phone.save(picture) }
        assertNull(saved.getOrNull())
        assertEquals(AppError.PermissionDenied, saved.errorOrNull())
    }

    private companion object {
        const val OPAQUE = 0xFF shl 24
    }
}

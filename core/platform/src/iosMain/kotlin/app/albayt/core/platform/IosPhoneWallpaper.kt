package app.albayt.core.platform

import app.albayt.core.common.AppError
import app.albayt.core.common.AppFailure
import app.albayt.core.common.AppResult
import app.albayt.core.common.runCatchingApp
import kotlinx.cinterop.CValue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.CoreGraphics.CGBitmapContextCreate
import platform.CoreGraphics.CGBitmapContextCreateImage
import platform.CoreGraphics.CGColorSpaceCreateDeviceRGB
import platform.CoreGraphics.CGColorSpaceRelease
import platform.CoreGraphics.CGContextRelease
import platform.CoreGraphics.CGImageAlphaInfo
import platform.CoreGraphics.CGImageRelease
import platform.CoreGraphics.CGRect
import platform.CoreGraphics.kCGBitmapByteOrder32Little
import platform.Photos.PHAccessLevelAddOnly
import platform.Photos.PHAssetChangeRequest
import platform.Photos.PHAuthorizationStatusAuthorized
import platform.Photos.PHAuthorizationStatusLimited
import platform.Photos.PHPhotoLibrary
import platform.UIKit.UIImage
import platform.UIKit.UIScreen
import kotlin.coroutines.resume

/**
 * The iPhone lets no app change its wallpaper: the picture is added to the person's photos, by the leave to add alone
 * (`NSPhotoLibraryAddUsageDescription`), which shows the app none of them.
 */
@OptIn(ExperimentalForeignApi::class)
internal class IosPhoneWallpaper : PhoneWallpaper {
    override val sets: Boolean = false

    override fun screen(): Pair<Int, Int> {
        val bounds: CValue<CGRect> = UIScreen.mainScreen.nativeBounds
        return bounds.useContents { size.width.toInt() to size.height.toInt() }
    }

    override suspend fun set(picture: PhonePicture, place: WallpaperPlace): AppResult<Int> =
        AppResult.Failure(AppError.PermissionDenied)

    override fun isStill(number: Int, place: WallpaperPlace): Boolean = false

    override suspend fun save(picture: PhonePicture): AppResult<Unit> = withContext(Dispatchers.Default) {
        runCatchingApp {
            if (!mayAdd()) throw AppFailure(AppError.PermissionDenied)
            val drawn = picture.drawn()
            check(added(drawn)) { "The photos did not take the wallpaper" }
        }
    }

    private suspend fun mayAdd(): Boolean = suspendCancellableCoroutine { answer ->
        PHPhotoLibrary.requestAuthorizationForAccessLevel(PHAccessLevelAddOnly) { given ->
            answer.resume(given == PHAuthorizationStatusAuthorized || given == PHAuthorizationStatusLimited)
        }
    }

    private suspend fun added(drawn: UIImage): Boolean = suspendCancellableCoroutine { answer ->
        PHPhotoLibrary.sharedPhotoLibrary().performChanges(
            changeBlock = { PHAssetChangeRequest.creationRequestForAssetFromImage(drawn) },
            completionHandler = { done, _ -> answer.resume(done) },
        )
    }

    private fun PhonePicture.drawn(): UIImage {
        val pixels = IntArray(width * height)
        val line = IntArray(width)
        repeat(height) { y ->
            row(y, line)
            line.copyInto(pixels, y * width)
        }
        return pixels.usePinned { held ->
            val colours = CGColorSpaceCreateDeviceRGB()
            val sheet = CGBitmapContextCreate(
                data = held.addressOf(0),
                width = width.toULong(),
                height = height.toULong(),
                bitsPerComponent = BITS,
                bytesPerRow = (width * BYTES).toULong(),
                space = colours,
                bitmapInfo = CGImageAlphaInfo.kCGImageAlphaNoneSkipFirst.value or kCGBitmapByteOrder32Little,
            )
            // The image has its own copy of the pixels, and outlives them.
            val image = CGBitmapContextCreateImage(sheet)
            CGContextRelease(sheet)
            CGColorSpaceRelease(colours)
            UIImage.imageWithCGImage(image).also { CGImageRelease(image) }
        }
    }

    private companion object {
        const val BITS = 8uL
        const val BYTES = 4
    }
}

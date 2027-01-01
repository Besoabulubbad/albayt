package app.albayt.core.designsystem.component

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo

/**
 * Skia takes a picture's bytes as blue, green, red, alpha, with the alpha multiplied into the three, each rounded
 * to the nearest whole number, as Android does when it is handed the same colours.
 */
internal actual fun pictureOf(argb: IntArray, width: Int): ImageBitmap {
    val bytes = ByteArray(argb.size * CHANNELS)
    argb.forEachIndexed { pixel, colour ->
        val alpha = colour ushr ALPHA_SHIFT
        val at = pixel * CHANNELS
        bytes[at + BLUE] = multiplied(colour and FULL, alpha)
        bytes[at + GREEN] = multiplied((colour ushr GREEN_SHIFT) and FULL, alpha)
        bytes[at + RED] = multiplied((colour ushr RED_SHIFT) and FULL, alpha)
        bytes[at + ALPHA] = alpha.toByte()
    }
    val info = ImageInfo(width, argb.size / width, ColorType.BGRA_8888, ColorAlphaType.PREMUL)
    return Image.makeRaster(info, bytes, width * CHANNELS).toComposeImageBitmap()
}

private fun multiplied(part: Int, alpha: Int): Byte = ((part * alpha + FULL / 2) / FULL).toByte()

private const val CHANNELS = 4

/** Where each part of a pixel stands among its four bytes. */
private const val BLUE = 0
private const val GREEN = 1
private const val RED = 2
private const val ALPHA = 3
private const val FULL = 255
private const val ALPHA_SHIFT = 24
private const val RED_SHIFT = 16
private const val GREEN_SHIFT = 8

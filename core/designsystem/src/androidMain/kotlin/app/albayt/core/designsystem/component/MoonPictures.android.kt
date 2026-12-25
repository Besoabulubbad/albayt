package app.albayt.core.designsystem.component

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

internal actual fun pictureOf(argb: IntArray, side: Int): ImageBitmap =
    Bitmap.createBitmap(argb, side, side, Bitmap.Config.ARGB_8888).asImageBitmap()

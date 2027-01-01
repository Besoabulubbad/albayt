package app.albayt.core.designsystem.component

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

internal actual fun pictureOf(argb: IntArray, width: Int): ImageBitmap =
    Bitmap.createBitmap(argb, width, argb.size / width, Bitmap.Config.ARGB_8888).asImageBitmap()

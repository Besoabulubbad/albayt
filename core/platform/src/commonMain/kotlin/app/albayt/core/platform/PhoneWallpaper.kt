package app.albayt.core.platform

import app.albayt.core.common.AppResult

/** Where a wallpaper goes: behind the apps and the widgets, on the lock screen, or on both. */
enum class WallpaperPlace { Home, Lock, Both }

/** A picture for the phone, asked for a row at a time: [row] writes row `y`, from the top, as ARGB. */
class PhonePicture(val width: Int, val height: Int, val row: (y: Int, into: IntArray) -> Unit)

/**
 * The phone's own wallpaper (ADR 0068). The app changes it at one press of the person's and never by itself, and reads
 * nothing of the one that is there: not its picture, and not the person's other pictures.
 *
 * Where a phone lets no app change it ([sets] is false; every iPhone), the picture is kept among the person's own
 * ([save]), and they put it up from the phone's settings.
 */
interface PhoneWallpaper {
    val sets: Boolean

    /** The width and the height of the phone's whole screen, as it is held now, in pixels. */
    fun screen(): Pair<Int, Int>

    /** Puts [picture] up at [place]. What it gives is the phone's number for it, by which [isStill] knows it. */
    suspend fun set(picture: PhonePicture, place: WallpaperPlace): AppResult<Int>

    /** Whether the wallpaper the phone numbered [number] is still the one at [place]. */
    fun isStill(number: Int, place: WallpaperPlace): Boolean

    /** Keeps [picture] among the person's pictures. It may ask the phone's leave, once. */
    suspend fun save(picture: PhonePicture): AppResult<Unit>
}

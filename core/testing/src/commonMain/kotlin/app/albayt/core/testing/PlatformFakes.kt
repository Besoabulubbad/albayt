package app.albayt.core.testing

import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.platform.GeoPoint
import app.albayt.core.platform.LocationAnswer
import app.albayt.core.platform.LocationProvider
import app.albayt.core.platform.MotionSettings
import app.albayt.core.platform.NetworkInfo
import app.albayt.core.platform.PhoneCalls
import app.albayt.core.platform.PhonePicture
import app.albayt.core.platform.PhoneWallpaper
import app.albayt.core.platform.ScreenAwake
import app.albayt.core.platform.ScreenReader
import app.albayt.core.platform.ShareSheet
import app.albayt.core.platform.WallpaperPlace
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * A connection the test turns on and off: [connected] says each change, as the phone does. [metered] is whether it
 * spends mobile data.
 */
class FakeNetworkInfo(connected: Boolean = true, var metered: Boolean = false) : NetworkInfo {
    override val connected = MutableStateFlow(connected)

    override fun metered(): Boolean = metered
}

/** Records what was shared, for ViewModel and screen tests. */
class FakeShareSheet : ShareSheet {
    val shared = mutableListOf<String>()
    override fun shareText(text: String) {
        shared += text
    }
}

/** A fixed reduce-motion answer for tests and screenshots. */
class FakeMotionSettings(override val reduceMotion: Boolean = false) : MotionSettings

/** A screen reader that is on or off as the test says, and can be turned while the screen is open. */
class FakeScreenReader(on: Boolean = false) : ScreenReader {
    override val on = MutableStateFlow(on)
}

/** Keeps each asking to hold the screen on or to let it go, in order; [held] is the last of them. */
class FakeScreenAwake : ScreenAwake {
    val asked = mutableListOf<Boolean>()
    val held: Boolean get() = asked.lastOrNull() == true

    override fun keep(on: Boolean) {
        asked += on
    }
}

/** A phone's own place as a test says it: Jerash by default, as in the design's boards. */
class FakeLocationProvider(
    var answer: LocationAnswer = LocationAnswer.Here(GeoPoint(latitude = 32.28, longitude = 35.90)),
) : LocationProvider {
    override fun allowed(): Boolean = answer != LocationAnswer.NotAllowed

    override suspend fun approximate(): LocationAnswer = answer
}

/** A phone's calls, as a test says them: none, until it rings. */
class FakePhoneCalls : PhoneCalls {
    override val calling = MutableStateFlow(false)
}

/** A phone's wallpaper, as a test says it: it takes each picture, or fails with [fails]; [put] is what it took. */
class FakePhoneWallpaper(override val sets: Boolean = true) : PhoneWallpaper {
    val put = mutableListOf<Pair<PhonePicture, WallpaperPlace?>>()
    var fails: AppError? = null

    /** The numbers of what is on the two screens now. */
    var home = 1
    var lock = 1

    /** A phone's shape, and few enough points to be drawn at once. */
    @Suppress("MagicNumber")
    override fun screen() = 90 to 200

    override suspend fun set(picture: PhonePicture, place: WallpaperPlace): AppResult<Int> {
        fails?.let { return AppResult.Failure(it) }
        put += picture to place
        val number = maxOf(home, lock) + 1
        if (place != WallpaperPlace.Lock) home = number
        if (place != WallpaperPlace.Home) lock = number
        return AppResult.Success(number)
    }

    override fun isStill(number: Int, place: WallpaperPlace) =
        number == if (place == WallpaperPlace.Lock) lock else home

    override suspend fun save(picture: PhonePicture): AppResult<Unit> {
        fails?.let { return AppResult.Failure(it) }
        put += picture to null
        return AppResult.Success(Unit)
    }
}

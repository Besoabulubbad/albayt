package app.albayt.core.testing

import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.platform.GeoPoint
import app.albayt.core.platform.LocationPermission
import app.albayt.core.platform.LocationProvider
import app.albayt.core.platform.MotionSettings
import app.albayt.core.platform.ScreenAwake
import app.albayt.core.platform.ScreenReader
import app.albayt.core.platform.ShareSheet
import kotlinx.coroutines.flow.MutableStateFlow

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

/** A location provider with a fixed permission and fix (Jerash by default, as in the design mockups). */
class FakeLocationProvider(
    var permissionState: LocationPermission = LocationPermission.Granted,
    var fix: GeoPoint = GeoPoint(latitude = 32.28, longitude = 35.90),
) : LocationProvider {
    override fun permission(): LocationPermission = permissionState

    override suspend fun currentApproximate(): AppResult<GeoPoint> =
        if (permissionState == LocationPermission.Granted) {
            AppResult.Success(fix)
        } else {
            AppResult.Failure(AppError.PermissionDenied)
        }
}

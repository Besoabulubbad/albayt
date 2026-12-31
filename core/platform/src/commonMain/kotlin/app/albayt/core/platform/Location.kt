package app.albayt.core.platform

import androidx.compose.runtime.Composable

/** A point on Earth, in degrees. Approximate by design: the app never asks for or keeps a precise position. */
data class GeoPoint(val latitude: Double, val longitude: Double)

/** What the phone answered when it was asked where it is. */
sealed interface LocationAnswer {
    /** Roughly here. */
    data class Here(val point: GeoPoint) : LocationAnswer

    /** The person does not let the app read the place. */
    data object NotAllowed : LocationAnswer

    /** The phone's own location is turned off, for every app. */
    data object TurnedOff : LocationAnswer

    /** Everything is allowed and on, and the phone has no place to give now. */
    data object NoPlace : LocationAnswer
}

/**
 * The approximate location for moonrise, moonset, sun times and «أوقات التسبيح» (docs/specs/screens.md §12). Only
 * coarse precision is ever requested (Android `ACCESS_COARSE_LOCATION`, iOS kilometre accuracy), the result is used
 * on the device only, and nothing is sent anywhere. Without permission the app uses the city the user picked.
 */
interface LocationProvider {
    /** Whether the person lets the app read the approximate place. */
    fun allowed(): Boolean

    /** One fresh approximate place, or which of the three reasons there is none. */
    suspend fun approximate(): LocationAnswer
}

/**
 * The leave to read the phone's approximate place, asked for from a screen. [onAnswer] is as for
 * [rememberMicrophonePermission].
 */
@Composable
expect fun rememberLocationPermission(onAnswer: (allowed: Boolean) -> Unit = {}): PhonePermission

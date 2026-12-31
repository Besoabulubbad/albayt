package app.albayt.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLLocationAccuracyKilometer
import platform.Foundation.NSError
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.darwin.NSObject
import kotlin.coroutines.resume

private val CLLocationManager.allows: Boolean
    get() = authorizationStatus == kCLAuthorizationStatusAuthorizedWhenInUse ||
        authorizationStatus == kCLAuthorizationStatusAuthorizedAlways

/** Kilometre accuracy through CoreLocation; one fix per call. */
@OptIn(ExperimentalForeignApi::class)
internal class IosLocationProvider : LocationProvider {

    private val manager = CLLocationManager().apply { desiredAccuracy = kCLLocationAccuracyKilometer }
    private var delegate: OneShotDelegate? = null

    override fun allowed(): Boolean = manager.allows

    override suspend fun approximate(): LocationAnswer {
        // Asked first: with the phone's location turned off, every app is also told that it is not allowed. Apple
        // asks for this question to be put off the main thread.
        val on = withContext(Dispatchers.Default) { CLLocationManager.locationServicesEnabled() }
        return when {
            !on -> LocationAnswer.TurnedOff
            !allowed() -> LocationAnswer.NotAllowed
            else -> fix()
        }
    }

    private suspend fun fix(): LocationAnswer = suspendCancellableCoroutine { continuation ->
        val oneShot = OneShotDelegate { answer -> if (continuation.isActive) continuation.resume(answer) }
        delegate = oneShot
        manager.delegate = oneShot
        manager.requestLocation()
    }

    private class OneShotDelegate(private val done: (LocationAnswer) -> Unit) :
        NSObject(), CLLocationManagerDelegateProtocol {

        override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
            val location = didUpdateLocations.lastOrNull() as? CLLocation
            val here = location?.coordinate?.useContents { LocationAnswer.Here(GeoPoint(latitude, longitude)) }
            done(here ?: LocationAnswer.NoPlace)
        }

        override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
            done(LocationAnswer.NoPlace)
        }
    }
}

@Composable
actual fun rememberLocationPermission(onAnswer: (allowed: Boolean) -> Unit): PhonePermission {
    val answered by rememberUpdatedState(onAnswer)
    return remember { IosLocationPermission { answered(it) } }
}

/** The iPhone asks once; after a "no" its settings for the app are the one way. */
private class IosLocationPermission(private val onAnswer: (allowed: Boolean) -> Unit) : PhonePermission {
    private val manager = CLLocationManager()
    private var asked = false

    override var allowed by mutableStateOf(manager.allows)
        private set

    // Held here: the manager itself does not keep its delegate.
    private val delegate = AuthorizationDelegate { read() }.also { manager.delegate = it }

    override fun request(orSettings: Boolean) {
        asked = true
        when {
            manager.authorizationStatus == kCLAuthorizationStatusNotDetermined ->
                manager.requestWhenInUseAuthorization()
            !manager.allows && orSettings -> openSettings()
            else -> read()
        }
    }

    /** The iPhone also tells this when nothing was asked, as the page opens: that is no answer. */
    private fun read() {
        allowed = manager.allows
        if (!asked || manager.authorizationStatus == kCLAuthorizationStatusNotDetermined) return
        asked = false
        onAnswer(allowed)
    }

    private fun openSettings() {
        val settings = NSURL.URLWithString(UIApplicationOpenSettingsURLString) ?: return
        UIApplication.sharedApplication.openURL(settings, options = emptyMap<Any?, Any>(), completionHandler = null)
    }
}

private class AuthorizationDelegate(private val changed: () -> Unit) : NSObject(), CLLocationManagerDelegateProtocol {
    override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) = changed()
}

package app.albayt.core.platform

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import platform.CoreLocation.CLHeading
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.darwin.NSObject

/**
 * The compass through CoreLocation. The phone gives true north when it knows where it is, and magnetic north
 * otherwise; no permission is asked for here.
 */
internal class IosCompass : Compass {

    override val available: Boolean get() = CLLocationManager.headingAvailable()

    override fun headings(near: GeoPoint?): Flow<Float> = callbackFlow {
        val manager = CLLocationManager()
        val delegate = HeadingDelegate { trySend(it) }
        manager.delegate = delegate
        manager.startUpdatingHeading()
        awaitClose {
            manager.stopUpdatingHeading()
            manager.delegate = null
        }
    }.conflate()

    private class HeadingDelegate(private val heading: (Float) -> Unit) :
        NSObject(), CLLocationManagerDelegateProtocol {

        override fun locationManager(manager: CLLocationManager, didUpdateHeading: CLHeading) {
            // A negative true heading means the phone does not know it.
            val trueNorth = didUpdateHeading.trueHeading
            heading((if (trueNorth >= 0) trueNorth else didUpdateHeading.magneticHeading).toFloat())
        }
    }
}

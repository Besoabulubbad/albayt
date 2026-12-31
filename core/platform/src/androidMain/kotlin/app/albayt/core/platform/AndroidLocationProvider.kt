package app.albayt.core.platform

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** Coarse location through the platform `LocationManager`: no Google Play Services, so it works on every phone. */
internal class AndroidLocationProvider(private val context: Context) : LocationProvider {

    private val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    override fun allowed(): Boolean = locationAllowed(context)

    override suspend fun approximate(): LocationAnswer {
        if (!allowed()) return LocationAnswer.NotAllowed
        if (!LocationManagerCompat.isLocationEnabled(manager)) return LocationAnswer.TurnedOff
        val provider = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            .firstOrNull { it in manager.allProviders && manager.isProviderEnabled(it) }
        return if (provider == null) LocationAnswer.NoPlace else fix(provider)
    }

    @SuppressLint("MissingPermission") // checked by the caller, just above
    private suspend fun fix(provider: String): LocationAnswer = suspendCancellableCoroutine { continuation ->
        val signal = CancellationSignal()
        continuation.invokeOnCancellation { signal.cancel() }
        LocationManagerCompat.getCurrentLocation(
            manager,
            provider,
            signal,
            ContextCompat.getMainExecutor(context),
        ) { location ->
            continuation.resume(
                location?.let { LocationAnswer.Here(GeoPoint(it.latitude, it.longitude)) } ?: LocationAnswer.NoPlace,
            )
        }
    }
}

/** Whether the person lets the app read the phone's approximate place. */
internal fun locationAllowed(context: Context): Boolean = granted(context, Manifest.permission.ACCESS_COARSE_LOCATION)

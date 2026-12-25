package app.albayt.core.platform

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET
import android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkCapabilities
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Whether the phone has a connection, as Android says it: now, and each time it goes and comes back. It is what
 * lets the app do by itself, when the connection is back, what it could not do without one (docs/specs/errors.md,
 * "Solve it first").
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AndroidNetworkInfoTest {

    private val context: Context = RuntimeEnvironment.getApplication()
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private val android = shadowOf(connectivity)

    /** Android says of [network] that it reaches the internet and was seen to. */
    private fun reaches(network: Network) {
        val reaching = ShadowNetworkCapabilities.newInstance()
        shadowOf(reaching).addCapability(NET_CAPABILITY_INTERNET)
        shadowOf(reaching).addCapability(NET_CAPABILITY_VALIDATED)
        android.setNetworkCapabilities(network, reaching)
    }

    @Test
    fun it_says_the_connection_now_and_each_time_it_goes_and_comes_back() = runBlocking {
        val network = checkNotNull(connectivity.activeNetwork)
        reaches(network)
        val said = mutableListOf<Boolean>()
        val watching = launch(Dispatchers.Unconfined) { AndroidNetworkInfo(context).connected.collect(said::add) }
        assertEquals(listOf(true), said, "connected when it is first asked")
        val listeners = android.networkCallbacks.toList()
        assertEquals(1, listeners.size, "Android is asked to tell of each network that comes and goes")
        listeners.forEach { it.onLost(network) }
        assertEquals(listOf(true, false), said, "the last network went")
        listeners.forEach { it.onAvailable(network) }
        assertEquals(listOf(true, false, true), said, "and one is back")
        // The same answer again is not said again.
        listeners.forEach { it.onAvailable(network) }
        assertEquals(listOf(true, false, true), said)
        watching.cancel()
    }

    @Test
    fun a_phone_with_no_network_says_so_at_once_and_says_when_one_comes() = runBlocking {
        val network = checkNotNull(connectivity.activeNetwork)
        android.setActiveNetworkInfo(null)
        val said = mutableListOf<Boolean>()
        val watching = launch(Dispatchers.Unconfined) { AndroidNetworkInfo(context).connected.collect(said::add) }
        assertEquals(listOf(false), said)
        android.networkCallbacks.toList().forEach { it.onAvailable(network) }
        assertEquals(listOf(false, true), said)
        watching.cancel()
    }

    @Test
    fun a_network_that_was_not_seen_to_reach_the_internet_is_no_connection() = runBlocking {
        val network = checkNotNull(connectivity.activeNetwork)
        // A Wi-Fi that answers every address with its own sign-in page has no validated connection.
        val unproven = ShadowNetworkCapabilities.newInstance()
        shadowOf(unproven).addCapability(NET_CAPABILITY_INTERNET)
        android.setNetworkCapabilities(network, unproven)
        val said = mutableListOf<Boolean>()
        val watching = launch(Dispatchers.Unconfined) { AndroidNetworkInfo(context).connected.collect(said::add) }
        assertEquals(listOf(false), said)
        watching.cancel()
    }
}

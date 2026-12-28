package app.albayt.core.common

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET
import android.net.NetworkCapabilities.NET_CAPABILITY_NOT_METERED
import android.net.NetworkCapabilities.NET_CAPABILITY_NOT_RESTRICTED
import android.net.NetworkCapabilities.NET_CAPABILITY_NOT_VPN
import android.net.NetworkCapabilities.NET_CAPABILITY_TRUSTED
import android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED
import android.net.NetworkCapabilities.TRANSPORT_CELLULAR
import android.net.NetworkCapabilities.TRANSPORT_ETHERNET
import android.net.NetworkCapabilities.TRANSPORT_VPN
import android.net.NetworkCapabilities.TRANSPORT_WIFI
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkCapabilities
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * «Wi-Fi فقط» means "does not spend mobile data" (ADR 0013, ADR 0034), and a VPN counts as what carries it. Found on
 * the owner's phone on 23 December 2026: behind a VPN on Wi-Fi, nothing downloaded.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ConnectionsTest {

    private val wifi = network(TRANSPORT_WIFI, metered = false)
    private val hotspot = network(TRANSPORT_WIFI, metered = true)
    private val cable = network(TRANSPORT_ETHERNET, metered = false)
    private val mobile = network(TRANSPORT_CELLULAR, metered = true)

    /** A VPN as most are: it never says it is unmetered. [over] is what Android says carries it. */
    private fun vpn(vararg over: Int, sayingUnmetered: Boolean = false) =
        network(TRANSPORT_VPN, *over, metered = !sayingUnmetered, vpn = true)

    // What the words on screen and the downloads ask

    @Test
    fun wifi_and_a_cable_spend_no_mobile_data_and_mobile_data_does() {
        assertFalse(metered(wifi, wifi))
        assertFalse(metered(cable, cable))
        assertTrue(metered(mobile, mobile))
        assertTrue(metered(hotspot, hotspot), "a phone's hotspot is Wi-Fi that spends mobile data")
    }

    @Test
    fun a_vpn_over_wifi_is_wifi() {
        assertFalse(metered(vpn(TRANSPORT_WIFI), wifi))
        assertFalse(metered(vpn(TRANSPORT_ETHERNET), cable))
        // The phone keeps mobile data connected beside Wi-Fi; the VPN is still carried by Wi-Fi.
        assertFalse(metered(vpn(TRANSPORT_WIFI), wifi, mobile))
    }

    @Test
    fun a_vpn_over_mobile_data_or_over_a_hotspot_spends_mobile_data() {
        assertTrue(metered(vpn(TRANSPORT_CELLULAR), mobile))
        assertTrue(metered(vpn(TRANSPORT_CELLULAR), mobile, wifi), "it runs over mobile data though Wi-Fi is there")
        assertTrue(metered(vpn(TRANSPORT_WIFI), hotspot))
    }

    @Test
    fun a_vpn_that_does_not_say_what_carries_it_is_judged_by_every_network_the_phone_has() {
        // Before Android 9 a VPN names no carrier.
        assertFalse(metered(vpn(), wifi))
        assertTrue(metered(vpn(), wifi, mobile), "it may be the mobile network that carries it")
        assertTrue(metered(vpn(), mobile))
        assertTrue(metered(vpn()), "nothing is known to carry it")
    }

    @Test
    fun a_vpn_that_says_it_is_unmetered_is_believed() {
        assertFalse(metered(vpn(TRANSPORT_WIFI, sayingUnmetered = true), wifi))
    }

    // What the system is asked to wait for

    @Test
    fun the_wifi_only_request_is_met_by_wifi_also_behind_a_vpn_and_never_by_mobile_data() {
        val request = Connections.wifi()
        assertTrue(request.canBeSatisfiedBy(wifi))
        assertTrue(request.canBeSatisfiedBy(cable))
        assertTrue(request.canBeSatisfiedBy(vpn(TRANSPORT_WIFI)), "the case found on the owner's phone")
        assertFalse(request.canBeSatisfiedBy(mobile))
        assertFalse(request.canBeSatisfiedBy(vpn(TRANSPORT_CELLULAR)))
    }

    @Test
    fun the_any_network_request_is_met_behind_a_vpn_too() {
        val request = Connections.any()
        listOf(wifi, mobile, vpn(TRANSPORT_WIFI), vpn(TRANSPORT_CELLULAR)).forEach {
            assertTrue(request.canBeSatisfiedBy(it))
        }
    }

    // Whether there is a connection at all

    @Test
    fun the_phone_is_connected_when_its_network_reaches_the_internet_and_was_seen_to() {
        val context: Context = RuntimeEnvironment.getApplication()
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        val network = checkNotNull(connectivity.activeNetwork)
        shadowOf(connectivity).setNetworkCapabilities(network, wifi)
        assertTrue(Connections.connected(context))
        assertFalse(Connections.none(context))
        // A Wi-Fi that answers every address with its own sign-in page was not seen to reach the internet.
        val unproven = ShadowNetworkCapabilities.newInstance()
        shadowOf(unproven).addCapability(NET_CAPABILITY_INTERNET)
        shadowOf(connectivity).setNetworkCapabilities(network, unproven)
        assertFalse(Connections.connected(context))
        assertFalse(Connections.none(context), "one that came back a moment ago is there, before it was seen to")
        shadowOf(connectivity).setActiveNetworkInfo(null)
        assertFalse(Connections.connected(context), "no network at all")
        assertTrue(Connections.none(context))
    }

    private companion object {
        /** "Not managed by a carrier's own tunnel": every ordinary network has it; Android keeps its name hidden. */
        const val NET_CAPABILITY_NOT_VCN_MANAGED = 28

        val ORDINARY = listOf(
            NET_CAPABILITY_INTERNET,
            NET_CAPABILITY_VALIDATED,
            NET_CAPABILITY_NOT_RESTRICTED,
            NET_CAPABILITY_TRUSTED,
            NET_CAPABILITY_NOT_VCN_MANAGED,
        )
    }

    private fun metered(active: NetworkCapabilities, vararg connected: NetworkCapabilities) =
        Connections.metered(active) { connected.toList() + active }

    private fun network(vararg transports: Int, metered: Boolean, vpn: Boolean = false): NetworkCapabilities =
        ShadowNetworkCapabilities.newInstance().also { capabilities ->
            val shadow = shadowOf(capabilities)
            transports.forEach(shadow::addTransportType)
            // What every ordinary network says of itself, a VPN too; a request asks for these unless told otherwise.
            ORDINARY.forEach(shadow::addCapability)
            if (!metered) shadow.addCapability(NET_CAPABILITY_NOT_METERED)
            if (!vpn) shadow.addCapability(NET_CAPABILITY_NOT_VPN)
        }
}

package app.albayt.core.common

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET
import android.net.NetworkCapabilities.NET_CAPABILITY_NOT_METERED
import android.net.NetworkCapabilities.NET_CAPABILITY_NOT_VPN
import android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED
import android.net.NetworkCapabilities.TRANSPORT_CELLULAR
import android.net.NetworkCapabilities.TRANSPORT_ETHERNET
import android.net.NetworkCapabilities.TRANSPORT_VPN
import android.net.NetworkCapabilities.TRANSPORT_WIFI
import android.net.NetworkRequest

/**
 * What «Wi-Fi فقط» means for a download (ADR 0013, ADR 0034): the connection does not spend mobile data.
 *
 * Android's own word for that is "unmetered", with one trap. A VPN calls itself metered unless its app says
 * otherwise, whatever carries it, so a phone on Wi-Fi behind a VPN looks as if it were on mobile data. Here a VPN
 * counts as what it runs over: Wi-Fi behind a VPN is Wi-Fi.
 */
object Connections {

    /**
     * Whether fetching now would spend metered data. False without any connection: there is nothing to ask about
     * then.
     */
    fun metered(context: Context): Boolean {
        val connectivity = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val active = connectivity.activeNetwork?.let(connectivity::getNetworkCapabilities) ?: return false
        @Suppress("DEPRECATION") // the only way to ask once, without a listener, what else the phone is connected to
        return metered(active) { connectivity.allNetworks.mapNotNull(connectivity::getNetworkCapabilities) }
    }

    /**
     * Whether the phone has, now, a network that reaches the internet and was seen to: what [any] waits for. A VPN
     * counts. False without any network, and when Android cannot be asked.
     */
    fun connected(context: Context): Boolean {
        val connectivity = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val active = connectivity.activeNetwork?.let(connectivity::getNetworkCapabilities) ?: return false
        return active.hasCapability(NET_CAPABILITY_INTERNET) && active.hasCapability(NET_CAPABILITY_VALIDATED)
    }

    /**
     * Whether the phone has no network at all now. It is not the opposite of [connected]: a network is there a moment
     * before it was seen to reach the internet, and a house's Wi-Fi may never reach it. False when Android cannot be
     * asked.
     */
    fun none(context: Context): Boolean {
        val connectivity = context.getSystemService(ConnectivityManager::class.java) ?: return false
        return connectivity.activeNetwork == null
    }

    /**
     * The rule itself, over what Android says of the network in use ([active]) and of every network the phone is
     * connected to ([connected], asked only for a VPN).
     */
    internal fun metered(active: NetworkCapabilities, connected: () -> List<NetworkCapabilities>): Boolean = when {
        active.hasCapability(NET_CAPABILITY_NOT_METERED) -> false
        !active.hasTransport(TRANSPORT_VPN) -> true
        else -> {
            val real = connected()
                .filter { !it.hasTransport(TRANSPORT_VPN) && it.hasCapability(NET_CAPABILITY_INTERNET) }
            // From Android 9 a VPN names, among its own transports, what carries it. Before that it names nothing,
            // and any network the phone is connected to may be the one.
            val named = CARRIERS.filter(active::hasTransport)
            val carrying = if (named.isEmpty()) real else real.filter { network -> named.any(network::hasTransport) }
            // With nothing known to carry it, stay careful.
            carrying.isEmpty() || carrying.any { !it.hasCapability(NET_CAPABILITY_NOT_METERED) }
        }
    }

    /**
     * The network a download set to «Wi-Fi فقط» waits for: Wi-Fi or a cable, also when a VPN runs over it. The system
     * wakes the download when such a network is there, and stops it when it goes. A Wi-Fi that is itself metered (a
     * phone's hotspot) is such a network too, so the download asks [metered] before it fetches.
     */
    fun wifi(): NetworkRequest = online().addTransportType(TRANSPORT_WIFI).addTransportType(TRANSPORT_ETHERNET).build()

    /** Any network that reaches the internet, a VPN included. */
    fun any(): NetworkRequest = online().build()

    /** A request leaves VPNs out unless told otherwise; then nothing would run for a person who uses one. */
    private fun online() = NetworkRequest.Builder()
        .addCapability(NET_CAPABILITY_INTERNET)
        .addCapability(NET_CAPABILITY_VALIDATED)
        .removeCapability(NET_CAPABILITY_NOT_VPN)

    private val CARRIERS = listOf(TRANSPORT_WIFI, TRANSPORT_ETHERNET, TRANSPORT_CELLULAR)
}

package app.albayt.core.audio.download

import android.content.Context
import app.albayt.core.common.Connections
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/**
 * What the system is asked to wait for before it downloads a recitation (ADR 0034). Found on the owner's phone on
 * 23 December 2026: behind a VPN on Wi-Fi the transfer never started, since Android counts a VPN as mobile data and
 * a plain request leaves VPNs out altogether.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RecitationTransferTest {

    private val context: Context = RuntimeEnvironment.getApplication()

    @Test
    fun wifi_only_waits_for_wifi_also_behind_a_vpn_and_says_so_to_the_transfer() {
        val job = AndroidRecitationScheduler.transfer(context, allowMobileData = false, bytes = 1_000)
        assertEquals(Connections.wifi(), job.requiredNetwork)
        assertEquals(true, job.extras.getBoolean(AndroidRecitationScheduler.WIFI_ONLY))
        assertEquals(true, job.isUserInitiated)
    }

    @Test
    fun any_network_is_any_a_vpn_included() {
        val job = AndroidRecitationScheduler.transfer(context, allowMobileData = true, bytes = 1_000)
        assertEquals(Connections.any(), job.requiredNetwork)
        assertEquals(false, job.extras.getBoolean(AndroidRecitationScheduler.WIFI_ONLY))
    }
}

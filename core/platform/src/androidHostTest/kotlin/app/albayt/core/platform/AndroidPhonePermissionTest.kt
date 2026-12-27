package app.albayt.core.platform

import android.Manifest
import android.content.Context
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * What the person lets the app do, as the phone says it (docs/specs/realtime.md, "The address, and the house's
 * Wi-Fi").
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AndroidPhonePermissionTest {
    private val app: Context = RuntimeEnvironment.getApplication()

    @Test
    fun the_local_network_is_the_persons_to_allow_since_android_17_and_nobodys_before() {
        assertTrue(localNetworkAllowed(app, sdk = 33))
        // Android 16 has no such leave to give: asked after there, it would be refused for ever, and no live heard.
        assertTrue(localNetworkAllowed(app, sdk = 36))
        assertFalse(localNetworkAllowed(app, sdk = 37), "not asked yet, so not allowed")
        Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(LOCAL_NETWORK)
        assertTrue(localNetworkAllowed(app, sdk = 37))
    }

    @Test
    fun the_microphone_is_the_persons_to_allow_on_every_phone() {
        assertFalse(microphoneAllowed(app))
        Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.RECORD_AUDIO)
        assertTrue(microphoneAllowed(app))
    }
}

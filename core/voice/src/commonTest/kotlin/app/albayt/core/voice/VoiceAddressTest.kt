package app.albayt.core.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The address of the voice server as the build gives it: an address, and nothing that could carry a key. */
class VoiceAddressTest {

    @Test
    fun `a build that was given no address has none`() {
        assertNull(VoiceAddress.of(""))
        assertNull(VoiceAddress.of("   "))
    }

    @Test
    fun `an address over TLS is taken, with the port it names or the one TLS has`() {
        val plainest = VoiceAddress.of("wss://voice.example.org")!!
        assertEquals("voice.example.org", plainest.host)
        assertEquals(443, plainest.port)
        assertEquals(true, plainest.secure)
        assertEquals("wss://voice.example.org", plainest.url)

        val withPort = VoiceAddress.of(" wss://voice.example.org:7443/live ")!!
        assertEquals("voice.example.org", withPort.host)
        assertEquals(7443, withPort.port)
        assertEquals("wss://voice.example.org:7443/live", withPort.url)
    }

    @Test
    fun `a published build takes no plain address`() {
        assertNull(VoiceAddress.of("ws://192.168.1.23:7880"))
        assertNull(VoiceAddress.of("http://voice.example.org"))
        assertNull(VoiceAddress.of("https://voice.example.org"))
        assertNull(VoiceAddress.of("voice.example.org"))
    }

    @Test
    fun `a trial takes a plain address of the same Wi-Fi`() {
        val mac = VoiceAddress.of("ws://10.0.2.2:7880", plainAllowed = true)!!
        assertEquals("10.0.2.2", mac.host)
        assertEquals(7880, mac.port)
        assertEquals(false, mac.secure)
        assertEquals(80, VoiceAddress.of("ws://mac.local", plainAllowed = true)!!.port)
        val six = VoiceAddress.of("ws://[fe80::1]:7880", plainAllowed = true)!!
        assertEquals("[fe80::1]", six.host)
        assertEquals(7880, six.port)
    }

    @Test
    fun `an address never carries a key, a question or anything but a place`() {
        listOf(
            "wss://name:secret@voice.example.org",
            "wss://voice.example.org?access_token=abc",
            "wss://voice.example.org/#abc",
            "wss://voice.example.org:0",
            "wss://voice.example.org:70000",
            "wss://voice.example.org:port",
            "wss://",
            "wss://:7880",
            "wss://voice example.org",
            "wss://voice.example.org/a b",
            "wss://-voice.example.org",
        ).forEach { assertNull(VoiceAddress.of(it, plainAllowed = true), it) }
    }

    @Test
    fun `an address prints as itself and holds nothing else`() {
        assertEquals("wss://voice.example.org", VoiceAddress.of("wss://voice.example.org").toString())
    }
}

package app.albayt.buildlogic.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * The build's reading of `albayt.voiceServer`, held to the app's own (`VoiceAddressTest`, `:core:voice`) by the
 * same examples.
 */
class VoiceSettingTest {

    @Test
    fun `no setting, and anything that is not a WebSocket address, is none`() {
        listOf("", "   ", "http://voice.example.org", "https://voice.example.org", "voice.example.org", "192.168.1.23:7880")
            .forEach { assertNull(VoiceSetting.of(it), it) }
    }

    @Test
    fun `an address over TLS is taken for any host`() {
        val outside = assertNotNull(VoiceSetting.of(" wss://voice.example.org:7443/live "))
        assertEquals("voice.example.org", outside.host)
        assertEquals(false, outside.local)
        assertNull(outside.plainHost)
        assertEquals(true, VoiceSetting.of("wss://192.168.1.23")!!.local)
    }

    @Test
    fun `a plain address is taken only for a host of the local network`() {
        assertEquals("192.168.1.23", VoiceSetting.of("ws://192.168.1.23:7880")!!.plainHost)
        assertEquals("10.0.2.2", VoiceSetting.of("ws://10.0.2.2:7880")!!.plainHost)
        assertEquals("mac.local", VoiceSetting.of("ws://mac.local")!!.plainHost)
        assertEquals("fe80::1", VoiceSetting.of("ws://[fe80::1]:7880")!!.plainHost)
        listOf(
            "ws://voice.example.org",
            "ws://8.8.8.8:7880",
            "ws://172.32.0.1:7880",
            "ws://192.169.1.1",
            "ws://[2001:db8::1]:7880",
            "ws://local",
        ).forEach { assertNull(VoiceSetting.of(it), it) }
    }

    @Test
    fun `which hosts are of the local network is read from how they are written`() {
        listOf(
            "10.0.0.1", "10.255.255.255", "172.16.0.1", "172.31.9.9", "192.168.0.1", "192.168.1.23",
            "169.254.10.10", "127.0.0.1", "[::1]", "[fe80::1c2:3ff]", "[fd12:3456::1]", "[FC00::1]",
            "mac.local", "Moes-MacBook-Pro.LOCAL",
        ).forEach { assertEquals(true, VoiceSetting.isLocal(it), it) }
        listOf(
            "8.8.8.8", "172.15.0.1", "172.32.0.1", "192.167.1.1", "169.253.1.1", "11.0.0.1", "999.168.1.1",
            "[2001:db8::1]", "[::2]", "voice.example.org", "local", "localhost", "mac.localdomain",
        ).forEach { assertEquals(false, VoiceSetting.isLocal(it), it) }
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
            "ws://name:secret@192.168.1.23:7880",
            "ws://192.168.1.23:7880?access_token=abc",
        ).forEach { assertNull(VoiceSetting.of(it), it) }
    }
}

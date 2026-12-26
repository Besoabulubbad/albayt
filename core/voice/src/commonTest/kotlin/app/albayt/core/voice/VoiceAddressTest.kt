package app.albayt.core.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The address of the voice server as the build gives it: an address, and nothing that could carry a key. */
class VoiceAddressTest {

    @Test
    fun a_build_that_was_given_no_address_has_none() {
        assertNull(VoiceAddress.of(""))
        assertNull(VoiceAddress.of("   "))
    }

    @Test
    fun an_address_over_TLS_is_taken_with_the_port_it_names_or_the_one_TLS_has() {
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
    fun only_a_WebSocket_address_is_one() {
        assertNull(VoiceAddress.of("http://voice.example.org"))
        assertNull(VoiceAddress.of("https://voice.example.org"))
        assertNull(VoiceAddress.of("voice.example.org"))
        assertNull(VoiceAddress.of("192.168.1.23:7880"))
    }

    @Test
    fun a_plain_address_is_taken_only_for_a_host_of_the_local_network() {
        val mac = VoiceAddress.of("ws://192.168.1.23:7880")!!
        assertEquals("192.168.1.23", mac.host)
        assertEquals(7880, mac.port)
        assertEquals(false, mac.secure)
        assertEquals(true, mac.local)
        assertEquals(80, VoiceAddress.of("ws://mac.local")!!.port)
        val six = VoiceAddress.of("ws://[fe80::1]:7880")!!
        assertEquals("[fe80::1]", six.host)
        assertEquals(7880, six.port)
        // The same Mac as its own emulator sees it.
        assertEquals(true, VoiceAddress.of("ws://10.0.2.2:7880")!!.local)

        // Plain, to anywhere outside the house: no address at all (ADR 0059).
        assertNull(VoiceAddress.of("ws://voice.example.org"))
        assertNull(VoiceAddress.of("ws://8.8.8.8:7880"))
        assertNull(VoiceAddress.of("ws://172.32.0.1:7880"))
        assertNull(VoiceAddress.of("ws://192.169.1.1"))
        assertNull(VoiceAddress.of("ws://[2001:db8::1]:7880"))
        assertNull(VoiceAddress.of("ws://local"))
    }

    @Test
    fun which_hosts_are_of_the_local_network_is_read_from_how_they_are_written() {
        listOf(
            "10.0.0.1", "10.255.255.255", "172.16.0.1", "172.31.9.9", "192.168.0.1", "192.168.1.23",
            "169.254.10.10", "127.0.0.1", "[::1]", "[fe80::1c2:3ff]", "[fd12:3456::1]", "[FC00::1]",
            "mac.local", "Moes-MacBook-Pro.LOCAL",
        ).forEach { assertEquals(true, VoiceAddress.isLocal(it), it) }
        listOf(
            "8.8.8.8", "172.15.0.1", "172.32.0.1", "192.167.1.1", "169.253.1.1", "11.0.0.1", "999.168.1.1",
            "[2001:db8::1]", "[::2]", "voice.example.org", "local", "localhost", "mac.localdomain",
        ).forEach { assertEquals(false, VoiceAddress.isLocal(it), it) }
        // Over TLS a local host is still said to be local: the phone is asked before it reaches one.
        assertEquals(true, VoiceAddress.of("wss://192.168.1.23")!!.local)
        assertEquals(false, VoiceAddress.of("wss://voice.example.org")!!.local)
    }

    @Test
    fun an_address_never_carries_a_key_a_question_or_anything_but_a_place() {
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
        ).forEach { assertNull(VoiceAddress.of(it), it) }
    }

    @Test
    fun an_address_prints_as_itself_and_holds_nothing_else() {
        assertEquals("wss://voice.example.org", VoiceAddress.of("wss://voice.example.org").toString())
    }
}

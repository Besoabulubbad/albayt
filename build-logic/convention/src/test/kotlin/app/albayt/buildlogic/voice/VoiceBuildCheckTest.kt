package app.albayt.buildlogic.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * What a build may hold of the voice (ADR 0058, ADR 0059), read on what it carries, on its merged manifest and on
 * the network configuration made for the build's own setting.
 */
class VoiceBuildCheckTest {

    private val house = VoiceSetting.of("ws://192.168.1.23:7880")
    private val outside = VoiceSetting.of("wss://voice.example.org")

    /** What a build that carries the voice holds, among everything else; and what a build without it holds. */
    private val withVoice = setOf(
        ":app:shared",
        ":core:voice",
        "io.livekit:livekit-android",
        "io.github.webrtc-sdk:android-prefixed",
        "com.github.davidliu:audioswitch",
        "com.squareup.okhttp3:okhttp",
    )
    private val without = setOf(":app:shared", ":core:accounts", "com.squareup.okhttp3:okhttp")

    private fun manifest(
        permissions: List<String> = ASKED,
        kinds: String? = "mediaPlayback|microphone",
        more: String = "",
        application: String = "",
    ) = buildString {
        appendLine("""<manifest xmlns:android="http://schemas.android.com/apk/res/android">""")
        permissions.forEach { appendLine("""    <uses-permission android:name="android.permission.$it" />""") }
        appendLine("""    <application android:label="البيت" $application>""")
        if (kinds != null) {
            appendLine("""        <service""")
            appendLine("""            android:name="app.albayt.core.voice.VoiceService"""")
            appendLine("""            android:exported="false"""")
            appendLine("""            android:foregroundServiceType="$kinds" />""")
        }
        appendLine(more)
        appendLine("""    </application>""")
        appendLine("""</manifest>""")
    }

    /** The manifest of a build that was given no voice server: as the app was before the library came. */
    private fun bare(permissions: List<String> = BEFORE, application: String = "") =
        manifest(permissions = permissions, kinds = null, application = application)

    /** The manifest of a build given the house's address, as the build itself makes it. */
    private fun houseManifest() = manifest(
        permissions = ASKED + "ACCESS_LOCAL_NETWORK",
        application = """android:networkSecurityConfig="@xml/voice_network"""",
    )

    /** A build that carries the voice, given [setting]. */
    private fun problems(merged: String, setting: VoiceSetting? = outside, config: String? = null) =
        VoiceBuildCheckTask.problemsIn(merged, setting, config, withVoice)

    /** A build that was given no voice server. */
    private fun unset(merged: String, held: Set<String> = without) =
        VoiceBuildCheckTask.problemsIn(merged, null, null, held)

    @Test
    fun `a build as the decisions say it has nothing wrong, with no voice server, one outside and one in the house`() {
        assertEquals(emptyList(), unset(bare()))
        assertEquals(emptyList(), problems(manifest(), outside))
        assertEquals(emptyList(), problems(houseManifest(), house, VoiceNetwork.config("192.168.1.23")))
    }

    @Test
    fun `a build that was given no voice server carries nothing of the voice`() {
        assertEquals(
            listOf(
                "it was given no voice server and carries :core:voice",
                "it was given no voice server and carries com.github.davidliu:audioswitch",
                "it was given no voice server and carries io.github.webrtc-sdk:android-prefixed",
                "it was given no voice server and carries io.livekit:livekit-android",
            ),
            unset(bare(), held = withVoice),
        )
        // A library that is the app's own anyway is not the voice's.
        assertEquals(emptyList(), unset(bare(), held = without + "com.squareup.okhttp3:okhttp"))
    }

    @Test
    fun `a build that was given no voice server asks for no microphone and holds no service of the voice`() {
        assertEquals(
            listOf("it was given no voice server and its manifest holds android.permission.RECORD_AUDIO"),
            unset(bare(permissions = BEFORE + "RECORD_AUDIO")),
        )
        assertEquals(1, unset(bare(permissions = BEFORE + "FOREGROUND_SERVICE_MICROPHONE")).size)
        assertEquals(1, unset(bare(permissions = BEFORE + "CAMERA")).size)
        assertEquals(1, unset(bare(permissions = BEFORE + "FOREGROUND_SERVICE_MEDIA_PROJECTION")).size)
        assertEquals(
            listOf("it was given no voice server and its manifest holds app.albayt.core.voice.VoiceService"),
            unset(manifest(permissions = BEFORE)),
        )
        // The whole of a build that carries the voice, with no setting to carry it for: each part is named.
        assertEquals(7, unset(manifest(), held = withVoice).size)
        // Playback in the background is the recitation's and the radio's too: it is not the voice's to forbid.
        assertEquals(emptyList(), unset(bare(permissions = BEFORE + "FOREGROUND_SERVICE_MEDIA_PLAYBACK")))
    }

    @Test
    fun `a build that was given no voice server allows no plain traffic and asks nothing of the local network`() {
        val open = """android:usesCleartextTraffic="true""""
        assertEquals(listOf("it allows plain traffic to every host"), unset(bare(application = open)))
        assertEquals(1, unset(bare(application = """android:networkSecurityConfig="@xml/voice_network"""")).size)
        assertEquals(
            listOf("it asks for the local network with no voice server there"),
            unset(bare(permissions = BEFORE + "ACCESS_LOCAL_NETWORK")),
        )
    }

    @Test
    fun `a build that was given a voice server carries the module`() {
        assertEquals(
            listOf("it was given a voice server and does not carry :core:voice"),
            VoiceBuildCheckTask.problemsIn(manifest(), outside, null, without),
        )
    }

    @Test
    fun `a service that names playback alone is caught - it is what cut the owner's microphone`() {
        val found = problems(manifest(kinds = "mediaPlayback"))
        assertEquals(1, found.size)
        assertTrue("not playback and the microphone" in found.single(), found.single())
        assertEquals(1, problems(manifest(kinds = "microphone")).size)
        assertEquals(1, problems(manifest(kinds = null)).size)
        // The order the kinds are written in means nothing.
        assertEquals(emptyList(), problems(manifest(kinds = "microphone|mediaPlayback")))
    }

    @Test
    fun `the camera and sharing the screen are caught, each by its name`() {
        assertEquals(listOf("its manifest asks for the camera"), problems(manifest(permissions = ASKED + "CAMERA")))
        assertEquals(
            listOf("its manifest asks to share the screen"),
            problems(manifest(permissions = ASKED + "FOREGROUND_SERVICE_MEDIA_PROJECTION")),
        )
        val service = """<service android:name="io.livekit.android.room.track.screencapture.ScreenCaptureService" />"""
        assertEquals(
            listOf("its manifest holds LiveKit's service for sharing the screen"),
            problems(manifest(more = service)),
        )
    }

    @Test
    fun `a permission the voice needs and the manifest lost is caught`() {
        assertEquals(
            listOf("its manifest does not ask for android.permission.FOREGROUND_SERVICE_MICROPHONE"),
            problems(manifest(permissions = ASKED - "FOREGROUND_SERVICE_MICROPHONE")),
        )
        assertEquals(1, problems(manifest(permissions = ASKED - "RECORD_AUDIO")).size)
    }

    @Test
    fun `plain traffic to every host is never allowed, whatever the setting`() {
        val open = """android:usesCleartextTraffic="true""""
        assertEquals(listOf("it allows plain traffic to every host"), problems(manifest(application = open)))
        assertTrue("it allows plain traffic to every host" in problems(manifest(application = open), house))
    }

    @Test
    fun `a build with a voice server outside the house has no network configuration and asks nothing of the local network`() {
        val named = """android:networkSecurityConfig="@xml/voice_network""""
        assertEquals(1, problems(manifest(application = named), outside).size)
        assertEquals(
            listOf("it asks for the local network with no voice server there"),
            problems(manifest(permissions = ASKED + "ACCESS_LOCAL_NETWORK"), outside),
        )
    }

    @Test
    fun `a build for the house allows plain traffic to its voice server and to no other host`() {
        val right = VoiceNetwork.config("192.168.1.23")
        assertEquals(emptyList(), problems(houseManifest(), house, right))
        // Another host, a second host, a host's subdomains, every host: each is caught.
        assertEquals(1, problems(houseManifest(), house, VoiceNetwork.config("192.168.1.99")).size)
        val two = right.replace("</domain>", "</domain>\n        <domain includeSubdomains=\"false\">example.org</domain>")
        assertEquals(1, problems(houseManifest(), house, two).size)
        val wide = right.replace("""includeSubdomains="false"""", """includeSubdomains="true"""")
        assertEquals(listOf("plain traffic reaches a host's subdomains"), problems(houseManifest(), house, wide))
        val open = right.replace(
            """<base-config cleartextTrafficPermitted="false" />""",
            """<base-config cleartextTrafficPermitted="true" />""",
        )
        assertEquals(2, problems(houseManifest(), house, open).size)
        // Not made, or not named by the manifest.
        assertEquals(
            listOf("the voice server's network configuration was not made"),
            problems(houseManifest(), house, null),
        )
        assertTrue(
            "its manifest does not name the voice server's network configuration" in
                problems(manifest(permissions = ASKED + "ACCESS_LOCAL_NETWORK"), house, right),
        )
        assertEquals(
            listOf("it does not ask for the local network its voice server is on"),
            problems(manifest(application = """android:networkSecurityConfig="@xml/voice_network""""), house, right),
        )
    }

    @Test
    fun `a build for one house asks the earlier place for its next version, where alone the live is`() {
        val releases = "https://github.com/Besoabulubbad/albayt/releases"
        val everyone = "$releases/latest/download/latest.json"
        val earlier = "$releases/download/early/latest.json"
        val own = "$releases/download/v{version}/latest.json"
        assertEquals(emptyList(), VoiceBuildCheckTask.versions(house, listOf(everyone, earlier, own)))
        val found = VoiceBuildCheckTask.versions(house, listOf(everyone, "", own))
        assertEquals(1, found.size)
        assertTrue(everyone in found.single())
        // A developer's build asks nowhere.
        assertEquals(emptyList(), VoiceBuildCheckTask.versions(house, listOf("", "", "")))
        // Every other build asks where it is told to: one with no voice, and one whose voice server anybody reaches.
        assertEquals(emptyList(), VoiceBuildCheckTask.versions(null, listOf(everyone)))
        assertEquals(emptyList(), VoiceBuildCheckTask.versions(outside, listOf(everyone)))
    }

    @Test
    fun `what the build adds to the manifest follows the setting`() {
        val none = VoiceNetwork.manifest(null)
        assertTrue("uses-permission" !in none && "networkSecurityConfig" !in none, none)
        val tls = VoiceNetwork.manifest(outside)
        assertTrue("uses-permission" !in tls && "networkSecurityConfig" !in tls, tls)
        val plain = VoiceNetwork.manifest(house)
        assertTrue("""<uses-permission android:name="android.permission.ACCESS_LOCAL_NETWORK" />""" in plain)
        assertTrue("""<application android:networkSecurityConfig="@xml/voice_network" />""" in plain)
        // Over TLS to a host of the house: the phone is still asked before it reaches it, and nothing is plain.
        val tlsInTheHouse = VoiceNetwork.manifest(VoiceSetting.of("wss://192.168.1.23"))
        assertTrue("ACCESS_LOCAL_NETWORK" in tlsInTheHouse && "networkSecurityConfig" !in tlsInTheHouse)
    }

    private companion object {
        /** What the app asked for before the voice library came, as far as these rules look. */
        val BEFORE = listOf("INTERNET", "FOREGROUND_SERVICE", "FOREGROUND_SERVICE_MEDIA_PLAYBACK")
        val ASKED = BEFORE + listOf("RECORD_AUDIO", "FOREGROUND_SERVICE_MICROPHONE")
    }
}

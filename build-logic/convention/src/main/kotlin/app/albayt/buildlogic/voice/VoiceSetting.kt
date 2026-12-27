package app.albayt.buildlogic.voice

/**
 * The build's setting `albayt.voiceServer`, read as the app reads it (`VoiceAddress`, `:core:voice`; ADR 0058,
 * ADR 0059): an address over TLS to any host, or a plain one to a host of the local network and to no other. The
 * build reads it too, because what a build may do on the network is written into the app when it is built.
 *
 * The two readings are kept the same by the same examples in their tests (`VoiceSettingTest` here,
 * `VoiceAddressTest` there).
 */
class VoiceSetting private constructor(
    /** The host without an IPv6 number's brackets, as Android's network rules name it. */
    val host: String,
    val secure: Boolean,
    val local: Boolean,
) {
    /** A plain address: the one host this build may speak to without TLS. */
    val plainHost: String? get() = host.takeUnless { secure }

    companion object {
        private val WHOLE = Regex("""(wss?)://(\[[0-9A-Fa-f:.]+]|[A-Za-z0-9]([A-Za-z0-9.-]*[A-Za-z0-9])?)(:(\d{1,5}))?((/[A-Za-z0-9._~-]*)*)""")
        private val NUMBER_4 = Regex("""(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})""")
        private val LOCAL_6 = listOf("fe8", "fe9", "fea", "feb", "fc", "fd")
        private const val HIGHEST_PORT = 65_535

        /** The setting when it holds an address the app takes, or null: empty, or no such address. */
        fun of(text: String): VoiceSetting? {
            val read = WHOLE.matchEntire(text.trim()) ?: return null
            val secure = read.groupValues[1] == "wss"
            val host = read.groupValues[2]
            val port = read.groupValues[5]
            if (port.isNotEmpty() && port.toInt() !in 1..HIGHEST_PORT) return null
            val local = isLocal(host)
            return if (secure || local) VoiceSetting(host.removeSurrounding("[", "]"), secure, local) else null
        }

        @Suppress("MagicNumber") // the private, link-local and loopback blocks, by their first numbers
        fun isLocal(host: String): Boolean {
            val four = NUMBER_4.matchEntire(host)?.groupValues?.drop(1)?.map(String::toInt)
            return when {
                four != null -> four.all { it <= 255 } && (
                    four[0] == 10 || four[0] == 127 || (four[0] == 169 && four[1] == 254) ||
                        (four[0] == 192 && four[1] == 168) || (four[0] == 172 && four[1] in 16..31)
                    )
                host.startsWith("[") -> host.drop(1).lowercase().let { six -> six == "::1]" || LOCAL_6.any(six::startsWith) }
                else -> host.lowercase().endsWith(".local")
            }
        }
    }
}

/** What a build is given for the voice server on the network: Android's own two files, as text. */
object VoiceNetwork {
    const val CONFIG = "voice_network"
    const val LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"

    /**
     * The network security configuration that lets the app speak plainly to [host] and to no other
     * (https://developer.android.com/privacy-and-security/security-config): everything else stays as Android has it
     * for an app of today, with no plain traffic at all.
     */
    fun config(host: String): String = """
        |<?xml version="1.0" encoding="utf-8"?>
        |<!-- Made by the build from `albayt.voiceServer` (ADR 0059): the voice server on the house's own Wi-Fi. -->
        |<network-security-config>
        |    <base-config cleartextTrafficPermitted="false" />
        |    <domain-config cleartextTrafficPermitted="true">
        |        <domain includeSubdomains="false">$host</domain>
        |    </domain-config>
        |</network-security-config>
        |
    """.trimMargin()

    /**
     * What is added to the app's manifest for [setting]: the leave to reach the local network, which Android 17 and
     * later ask the person for, only for a voice server that is there; and the configuration above, only for a
     * plain address. For no setting, nothing.
     */
    fun manifest(setting: VoiceSetting?): String = buildString {
        appendLine("""<?xml version="1.0" encoding="utf-8"?>""")
        appendLine("""<!-- Made by the build from `albayt.voiceServer` (ADR 0059). With no such setting it adds nothing. -->""")
        appendLine("""<manifest xmlns:android="http://schemas.android.com/apk/res/android">""")
        if (setting?.local == true) appendLine("""    <uses-permission android:name="$LOCAL_NETWORK" />""")
        if (setting?.plainHost != null) {
            appendLine("""    <application android:networkSecurityConfig="@xml/$CONFIG" />""")
        }
        appendLine("""</manifest>""")
    }
}

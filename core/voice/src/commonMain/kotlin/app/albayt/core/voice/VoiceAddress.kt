package app.albayt.core.voice

/**
 * Where the voice server is, as the build was told (`albayt.voiceServer`; CLAUDE.md: "the live server's address and
 * keys come from build settings"). It is an address and nothing else: no key is ever part of it, since the server's
 * key is the function's alone (ADR 0054), so an address that carries a name and a secret, or a question, is no
 * address.
 *
 * A published app speaks to the voice server over TLS only (ADR 0058). A plain `ws://` address is taken where
 * [of] is told so, which is a trial against a server on the same Wi-Fi and nothing that is handed out.
 */
class VoiceAddress private constructor(
    /** The address as the voice library is given it. */
    val url: String,
    /** The server's own name or number, as written (an IPv6 number keeps its brackets). */
    val host: String,
    val port: Int,
    val secure: Boolean,
) {
    override fun toString(): String = url

    companion object {
        private const val SECURE = "wss://"
        private const val PLAIN = "ws://"
        private const val SECURE_PORT = 443
        private const val PLAIN_PORT = 80
        private const val HIGHEST_PORT = 65_535
        private val NAME = Regex("""[A-Za-z0-9]([A-Za-z0-9.-]*[A-Za-z0-9])?""")
        private val NUMBER_6 = Regex("""\[[0-9A-Fa-f:.]+]""")
        private val PATH = Regex("""(/[A-Za-z0-9._~-]*)*""")

        /**
         * The address in [text], or null when it holds none: empty, not a WebSocket address, plain where
         * [plainAllowed] is false, or carrying anything but a host, a port and a path.
         */
        fun of(text: String, plainAllowed: Boolean = false): VoiceAddress? {
            val written = text.trim()
            val secure = written.startsWith(SECURE)
            if (!secure && !(plainAllowed && written.startsWith(PLAIN))) return null
            val rest = written.removePrefix(if (secure) SECURE else PLAIN)
            val place = rest.substringBefore('/')
            val path = rest.removePrefix(place)
            val host = if (place.startsWith("[")) place.substringBefore("]") + "]" else place.substringBefore(':')
            val after = place.removePrefix(host)
            val port = when {
                after.isEmpty() -> if (secure) SECURE_PORT else PLAIN_PORT
                after.startsWith(":") -> after.drop(1).takeIf { it.length in 1..5 && it.all(Char::isDigit) }?.toInt()
                else -> null
            }
            val named = NAME.matches(host) || NUMBER_6.matches(host)
            val whole = named && port != null && port in 1..HIGHEST_PORT && PATH.matches(path)
            return if (whole) VoiceAddress(written, host, port, secure) else null
        }
    }
}

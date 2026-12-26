package app.albayt.core.voice

/**
 * Where the voice server is, as the build was told (`albayt.voiceServer`; CLAUDE.md: "the live server's address and
 * keys come from build settings"). It is an address and nothing else: no key is ever part of it, since the server's
 * key is never the app's (ADR 0054), so an address that carries a name and a secret, or a question, is no address.
 *
 * Two kinds are taken (ADR 0058, ADR 0059):
 * - **over TLS** (`wss://`), to any host: what every version for everyone speaks;
 * - **plain** (`ws://`), **only to a host of the local network**: the voice server on the house's own Wi-Fi, for
 *   the house and its tests. A plain address of anywhere else is no address.
 *
 * [local] says that the host is of the local network, by how it is written: a private, link-local or loopback
 * number, or a name ending `.local`. Android 16 and later ask the person before an app reaches such a host.
 */
class VoiceAddress private constructor(
    /** The address as the voice library is given it. */
    val url: String,
    /** The server's own name or number, as written (an IPv6 number keeps its brackets). */
    val host: String,
    val port: Int,
    val secure: Boolean,
    val local: Boolean,
) {
    override fun toString(): String = url

    companion object {
        private const val SECURE = "wss://"
        private const val PLAIN = "ws://"
        private const val SECURE_PORT = 443
        private const val PLAIN_PORT = 80
        private const val HIGHEST_PORT = 65_535
        private const val PORT_DIGITS = 5
        private val NAME = Regex("""[A-Za-z0-9]([A-Za-z0-9.-]*[A-Za-z0-9])?""")
        private val NUMBER_6 = Regex("""\[[0-9A-Fa-f:.]+]""")
        private val PATH = Regex("""(/[A-Za-z0-9._~-]*)*""")
        private val NUMBER_4 = Regex("""(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})""")

        // The private blocks of RFC 1918, the link-local block and the loopback block, by their first numbers.
        private const val BYTE = 255
        private const val TEN = 10
        private const val LOOPBACK = 127
        private const val LINK = 169
        private const val LINK_SECOND = 254
        private const val HOME = 192
        private const val HOME_SECOND = 168
        private const val OFFICE = 172
        private val OFFICE_SECOND = 16..31

        /**
         * The address in [text], or null when it holds none: empty, not a WebSocket address, plain to a host that
         * is not of the local network, or carrying anything but a host, a port and a path.
         */
        fun of(text: String): VoiceAddress? {
            val written = text.trim()
            val secure = written.startsWith(SECURE)
            if (!secure && !written.startsWith(PLAIN)) return null
            val rest = written.removePrefix(if (secure) SECURE else PLAIN)
            val place = rest.substringBefore('/')
            val path = rest.removePrefix(place)
            val host = if (place.startsWith("[")) place.substringBefore("]") + "]" else place.substringBefore(':')
            val port = portOf(place.removePrefix(host), secure) ?: return null
            val named = NAME.matches(host) || NUMBER_6.matches(host)
            val local = isLocal(host)
            val taken = named && PATH.matches(path) && (secure || local)
            return if (taken) VoiceAddress(written, host, port, secure, local) else null
        }

        /** The port written after a host, the kind's own when none is, or null when what is written is no port. */
        private fun portOf(after: String, secure: Boolean): Int? = when {
            after.isEmpty() -> if (secure) SECURE_PORT else PLAIN_PORT
            after.startsWith(":") ->
                after.drop(1).takeIf { it.length in 1..PORT_DIGITS && it.all(Char::isDigit) }?.toInt()
                    ?.takeIf { it in 1..HIGHEST_PORT }
            else -> null
        }

        /** Whether [host], as written, is of the local network. A name that is not `.local` is taken as outside. */
        internal fun isLocal(host: String): Boolean {
            val four = NUMBER_4.matchEntire(host)?.groupValues?.drop(1)?.map(String::toInt)
            return when {
                four != null -> four.all { it <= BYTE } && isLocal(four[0], four[1])
                host.startsWith("[") -> host.drop(1).lowercase().let { six ->
                    six == "::1]" || six.startsWith("fe8") || six.startsWith("fe9") || six.startsWith("fea") ||
                        six.startsWith("feb") || six.startsWith("fc") || six.startsWith("fd")
                }
                else -> host.lowercase().endsWith(".local")
            }
        }

        private fun isLocal(first: Int, second: Int): Boolean = first == TEN || first == LOOPBACK ||
            (first == LINK && second == LINK_SECOND) || (first == HOME && second == HOME_SECOND) ||
            (first == OFFICE && second in OFFICE_SECOND)
    }
}

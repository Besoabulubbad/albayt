package app.albayt.core.clip

/** The frames of an MPEG-1 layer 3 sound, which is what every file of the recitation is. */
internal object Mp3Frames {
    private val KBPS = intArrayOf(0, 32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320)
    private val RATES = intArrayOf(44_100, 48_000, 32_000)
    private const val ALIKE = 3
    private const val HEADER = 4
    private const val BYTES = 144_000

    /**
     * Where the first whole frame of [bytes] begins, which may begin anywhere in a file; null where there is none.
     * A frame is believed when [ALIKE] more follow it, each where the one before it ends: a few bytes of sound can
     * look like the head of a frame.
     */
    fun first(bytes: ByteArray): Int? = bytes.indices.firstOrNull { start ->
        var at = start
        repeat(ALIKE) {
            at += length(bytes, at) ?: return@firstOrNull false
        }
        length(bytes, at) != null
    }

    /** How long the frame is whose head is at [at], or null where no head is. */
    @Suppress("MagicNumber") // the places of a head's bits
    fun length(bytes: ByteArray, at: Int): Int? {
        if (at + HEADER > bytes.size) return null
        val second = bytes[at + 1].toInt() and 0xFF
        val third = bytes[at + 2].toInt() and 0xFF
        val isHead = bytes[at].toInt() and 0xFF == 0xFF && second and 0xFE == 0xFA
        val kbps = KBPS.getOrNull(third shr 4) ?: 0
        val rate = RATES.getOrNull(third shr 2 and 3)
        return if (!isHead || kbps == 0 || rate == null) null else BYTES * kbps / rate + (third shr 1 and 1)
    }
}

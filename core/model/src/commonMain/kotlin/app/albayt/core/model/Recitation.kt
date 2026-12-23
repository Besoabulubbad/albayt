package app.albayt.core.model

/** A word's time in its surah's recitation file, in milliseconds: Quran Foundation's `segments` (ADR 0007). */
data class WordTiming(val position: Int, val fromMs: Long, val toMs: Long)

/** An ayah's time in its surah's recitation file (`timestamp_from` to `timestamp_to`), and its words' if given. */
data class AyahTiming(val key: AyahKey, val fromMs: Long, val toMs: Long, val words: List<WordTiming> = emptyList())

/** One surah's recitation: one file for the whole surah, and where each ayah is in it (ADR 0007). */
data class SurahRecitation(val surah: Int, val audioUrl: String, val ayahs: List<AyahTiming>) {
    init {
        require(ayahs.isNotEmpty()) { "A recitation of surah $surah needs its ayahs' timings" }
    }

    fun timing(key: AyahKey): AyahTiming? = ayahs.firstOrNull { it.key == key }

    /** The ayah being recited at [positionMs]: the last one that has started. */
    fun ayahAt(positionMs: Long): AyahTiming = ayahs.lastOrNull { it.fromMs <= positionMs } ?: ayahs.first()
}

/**
 * What a play covers (design v8 MushafPlay): one ayah, from an ayah onwards (play with one ayah selected), or exactly
 * the selected ayahs, [Range.end] included, across surahs if need be.
 */
sealed interface PlayScope {
    val start: AyahKey

    data class Ayah(override val start: AyahKey) : PlayScope

    data class FromHere(override val start: AyahKey) : PlayScope

    data class Range(override val start: AyahKey, val end: AyahKey) : PlayScope
}

/** Repeating while listening: nothing, the ayah being recited, or the whole surah. */
enum class RecitationRepeat { Off, Ayah, Surah }

/**
 * The recitation as it plays: what it covers, the ayah being recited, and the controls' state. [failed] when the
 * recitation could not be fetched or played (no connection, or listening not available yet).
 *
 * [playing] is the wish to play, from the tap on. [loading] says that no sound comes yet: from the tap until the
 * first sound, and again whenever the sound stops to fetch more (owner, 2026-12-23).
 */
data class PlaybackState(
    val scope: PlayScope? = null,
    val current: AyahKey? = null,
    val playing: Boolean = false,
    val loading: Boolean = false,
    val speed: Float = 1f,
    val repeat: RecitationRepeat = RecitationRepeat.Off,
    val failed: Boolean = false,
) {
    /** Whether a recitation is under way (playing or paused), so the mini player shows. */
    val active: Boolean get() = scope != null
}

/**
 * The recitation on the device and on its way there, by surah: [present] with each file's bytes; [queue] in order, its
 * first being fetched while [running], [fraction] of it done; [failed] ones to try again; [noSpace] when the device is
 * full.
 */
data class RecitationDownloads(
    val present: Map<Int, Long> = emptyMap(),
    val queue: List<Int> = emptyList(),
    val running: Boolean = false,
    val fraction: Float = 0f,
    val failed: Set<Int> = emptySet(),
    val noSpace: Boolean = false,
) {
    val usedBytes: Long get() = present.values.sum()

    /** The surah being fetched now. */
    val current: Int? get() = if (running) queue.firstOrNull() else null
}

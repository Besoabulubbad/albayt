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
 * the selected ayahs, [Range.end] included, across surahs if need be. Where [FromHere] stops is the person's
 * «استمع حتى» ([ListenUntil]); the two others have their own end.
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
 * «استمع حتى» (design v10 Q5): where a recitation that runs on from an ayah ([PlayScope.FromHere]) stops by itself.
 * The end of the surah, of the hizb or of the quarter is the one the ayah being recited is in.
 */
sealed interface ListenUntil {
    data object SurahEnd : ListenUntil
    data object HizbEnd : ListenUntil
    data object QuarterEnd : ListenUntil

    /** «آية أختارها»: [key] is the last ayah recited. */
    data class Ayah(val key: AyahKey) : ListenUntil

    companion object {
        /** What holds until the person chooses (design answers, "The player"). */
        val Default: ListenUntil = SurahEnd
    }
}

/**
 * «مؤقت النوم» (design v10 Q5, and R1 for the radio): off, or the [minutes] after which a recitation, or the radio,
 * stops at the end of its ayah. Each sound has its own choice of it.
 */
enum class SleepTimer(val minutes: Int) { Off(0), Fifteen(15), Thirty(30), Sixty(60) }

/** Why a recitation stopped by itself: it reached its end, or the sleep timer ran out. */
enum class RecitationEnd { Finished, SleepTimer }

/**
 * The recitation as it plays: what it covers, the ayah being recited, and the controls' state. [failed] when the
 * recitation could not be fetched or played (no connection, or listening not available yet).
 *
 * [playing] is the wish to play, from the tap on. [loading] says that no sound comes yet: from the tap until the
 * first sound, and again whenever the sound stops to fetch more (owner, 2026-12-23).
 *
 * [ended] says the recitation stopped by itself, after the last word of an ayah, and why: it reached the end of what
 * it covers (its ayah, its selection, or «استمع حتى»), or the sleep timer ran out. It is null while the recitation
 * is under way, when it [failed], and once the person stops it.
 */
data class PlaybackState(
    val scope: PlayScope? = null,
    val current: AyahKey? = null,
    val playing: Boolean = false,
    val loading: Boolean = false,
    val speed: Float = 1f,
    val repeat: RecitationRepeat = RecitationRepeat.Off,
    val failed: Boolean = false,
    val ended: RecitationEnd? = null,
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

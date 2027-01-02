package app.albayt.core.model

/** A word's time in its surah's recitation file, in milliseconds: Quran Foundation's `segments` (ADR 0007). */
data class WordTiming(val position: Int, val fromMs: Long, val toMs: Long)

/** An ayah's time in its surah's recitation file (`timestamp_from` to `timestamp_to`), and its words' if given. */
data class AyahTiming(val key: AyahKey, val fromMs: Long, val toMs: Long, val words: List<WordTiming> = emptyList())

/** One surah's recitation: one file for the whole surah, and where each ayah is in it (ADR 0007). */
data class SurahRecitation(
    val surah: Int,
    val audioUrl: String,
    val ayahs: List<AyahTiming>,
    val reciter: Reciter = Reciter.AliJaber,
) {
    /** Whether its sound is a file kept on the phone, and not one fetched as it plays. */
    val onPhone: Boolean get() = audioUrl.startsWith("file://")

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
    /** «القرآن كله»: no end. After سورة الناس it goes on from الفاتحة, until the person, or the timer, stops it. */
    data object WholeQuran : ListenUntil
    data object SurahEnd : ListenUntil
    data object HizbEnd : ListenUntil
    data object QuarterEnd : ListenUntil

    /** «آية أختارها»: [key] is the last ayah recited. */
    data class Ayah(val key: AyahKey) : ListenUntil

    companion object {
        /** What holds until the person chooses (the owner, 2 January 2027; the design had the surah's end). */
        val Default: ListenUntil = WholeQuran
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
 * Why a recitation could not go on, as far as the phone can tell (docs/specs/errors.md, part 2). What the code
 * cannot tell apart is [Unknown], never a guess.
 */
sealed interface SoundFailure {
    /** No connection when the surah's sound was asked for. */
    data object NoConnection : SoundFailure

    /** The connection was lost while the sound was on its way: the recitation had begun and stopped. */
    data object ConnectionLost : SoundFailure

    /**
     * The service that says where a surah's sound is, or the host the sound comes from, refused or answered with an
     * error. [code] is how it answered, when it answered.
     */
    data class Service(val code: Int? = null) : SoundFailure

    /**
     * The sound's file cannot be played. Once the player says it, it is the file kept on the phone: of a file fetched
     * as it plays nothing can be told the person that would mend it, and that is [Unknown].
     */
    data object File : SoundFailure

    /** The surah's sound is no longer where it was. */
    data object Gone : SoundFailure

    /** Anything else. */
    data object Unknown : SoundFailure
}

/**
 * The recitation as it plays: what it covers, the ayah being recited, and the controls' state. [failure] says why
 * the recitation could not be fetched or played, and [failed] that it could not.
 *
 * [playing] is the wish to play, from the tap on. [loading] says that no sound comes yet: from the tap until the
 * first sound, and again whenever the sound stops to fetch more (owner, 2026-12-23).
 *
 * [ended] says the recitation stopped by itself, after the last word of an ayah, and why: it reached the end of what
 * it covers (its ayah, its selection, or «استمع حتى»), or the sleep timer ran out. It is null while the recitation
 * is under way, when it [failed], and once the person stops it.
 *
 * [held] is set while the recitation waits for a connection that is not there: why it is silent,
 * [SoundFailure.NoConnection] or [SoundFailure.ConnectionLost]. It is then still under way, [playing] and [loading],
 * and goes on by itself when the connection is back.
 */
data class PlaybackState(
    val scope: PlayScope? = null,
    val current: AyahKey? = null,
    val playing: Boolean = false,
    val loading: Boolean = false,
    val speed: Float = 1f,
    val repeat: RecitationRepeat = RecitationRepeat.Off,
    val failure: SoundFailure? = null,
    val ended: RecitationEnd? = null,
    val held: SoundFailure? = null,
) {
    /** The recitation is over because its sound could not be had. It stays where it stopped, to be played on. */
    val failed: Boolean get() = failure != null

    /** Whether a recitation is under way (playing or paused), so the mini player shows. */
    val active: Boolean get() = scope != null
}

/**
 * Who can be heard reciting the whole Quran in the app (ADR 0076), in the order they are offered. [code] is what the
 * phone keeps of the choice, and the folder their downloaded surahs are in: it never changes.
 */
enum class Reciter(val code: String) {
    AliJaber("ali-jaber"),
    MuhammadAyyub("muhammad-ayyub"),
    MahmoudHusary("mahmoud-husary"),
    SaadGhamdi("saad-ghamdi"),
    ;

    companion object {
        /** Who is heard until the person chooses. */
        val Default = AliJaber

        /** The reciter kept as [code]; the first one for what is no reciter's code. */
        fun of(code: String?): Reciter = entries.firstOrNull { it.code == code } ?: Default
    }
}

/**
 * The recitation of one [reciter] on the device and on its way there, by surah: [present] with each file's bytes;
 * [queue] in order, its first being fetched while [running], [fraction] of it done; [failed] ones to try again;
 * [noSpace] when the device is full; [damaged] ones among the present whose file did not play; [behind] while another
 * reciter's surahs are being fetched, which these wait for.
 */
data class RecitationDownloads(
    val present: Map<Int, Long> = emptyMap(),
    val queue: List<Int> = emptyList(),
    val running: Boolean = false,
    val fraction: Float = 0f,
    val failed: Set<Int> = emptySet(),
    val noSpace: Boolean = false,
    val damaged: Set<Int> = emptySet(),
    val reciter: Reciter = Reciter.Default,
    val behind: Boolean = false,
) {
    val usedBytes: Long get() = present.values.sum()

    /** The surah being fetched now. */
    val current: Int? get() = if (running) queue.firstOrNull() else null
}

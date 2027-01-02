package app.albayt.core.model

/** The ayahs a clip holds (design v10 V2): one, or a run of them in one surah. */
data class ClipRun(val surah: Int, val from: Int, val to: Int) {
    init {
        require(from in 1..to) { "No run of ayahs from $from to $to" }
    }

    val first: AyahKey get() = AyahKey(surah, from)
    val last: AyahKey get() = AyahKey(surah, to)

    companion object {
        /** The longest a clip may be, with what follows its last ayah. No ayah alone is longer. */
        const val MOST_MS: Long = 180_000
    }
}

/** A word as it is said: the word at [place] (from 1) of [ayah], [atMs] after the clip begins. */
data class SaidWord(val ayah: Int, val place: Int, val atMs: Long)

/**
 * What is heard in a clip, and when (docs/specs/screens/clip.md, "The sound"). It is the recitation as it runs: where
 * the reciter goes back and says words again, or a whole ayah, they are in [words] again.
 *
 * @property lengthMs From the clip's first sound to its last.
 * @property joinedBefore The reciter did not stop before the first ayah, so the clip begins inside a breath.
 * @property joinedAfter The same after the last one.
 */
data class ClipScore(
    val run: ClipRun,
    val lengthMs: Long,
    val words: List<SaidWord>,
    val joinedBefore: Boolean = false,
    val joinedAfter: Boolean = false,
) {
    /** The word being said at [ms]: the last one begun. Before the first is begun there is none. */
    fun at(ms: Long): SaidWord? {
        var low = 0
        var high = words.size
        while (low < high) {
            val middle = (low + high) / 2
            if (words[middle].atMs <= ms) low = middle + 1 else high = middle
        }
        return words.getOrNull(low - 1)
    }
}

/**
 * The pictures of a clip, for whatever makes a film of them. They are [width] by [height], and go on for [lengthMs].
 *
 * Not for more than one thread at a time: what makes the film is given its own.
 */
interface ClipFrames {
    val width: Int
    val height: Int
    val lengthMs: Long

    /** What the picture at [ms] is: two moments whose answers are equal have the same picture, drawn once. */
    fun look(ms: Long): Any

    /** Draws the picture at [ms] into [into], row after row from the top, as ARGB. */
    fun draw(ms: Long, into: IntArray)
}

/** A finished clip: the file at [path], private to the app until the person sends it or saves it. */
data class MadeClip(val path: String, val bytes: Long)

/** The six designs of a clip (V3): «ليل», «ورق», «نور», «مصباح», «الباب» and «الصفحة». */
enum class ClipDesign { Night, Paper, Light, Lamp, Door, Page }

/** «المقاس»: the shape of a clip, and its size in pixels. */
enum class ClipShape(val width: Int, val height: Int) {
    Tall(1080, 1920),
    Square(1080, 1080),
    Wide(1920, 1080),
}

/** «تتبّع الصوت»: each word lights as it is said, or each ayah stands for as long as it is, with no word lit. */
enum class ClipFollow { Words, Ayahs }

package app.albayt.tooling.trackingcheck

import app.albayt.core.live.Ayah
import app.albayt.core.tracking.Head
import app.albayt.core.tracking.ListenerSees
import app.albayt.core.tracking.Place

/** What the wheel is at one moment of the recitation, against what is being recited. */
enum class Seen {
    /** No place yet. */
    Nothing,

    /** The ayah being recited; or the next one in the second before it begins, where one ayah gives way to another. */
    Right,

    /** The ayah that was just recited, still said to be followed, for no longer than [LATE_AT_MOST]. */
    Late,

    /** An ayah that was right when the wheel came to it, and the wheel says that it is not sure. */
    Held,

    /** Anything else: another ayah than the one being recited, shown as if it were. */
    Wrong,
}

/** The marks of one recitation (docs/testing/verse-tracking.md, "What is measured"), in milliseconds. */
@Suppress("LongParameterList") // each is one of the page's measures
class Marks(
    val recited: Long,
    val time: Map<Seen, Long>,
    val longestWrong: Long,
    val falseJumps: List<Pair<Long, Ayah>>,
    val firstPlace: Long?,
    /** For each ayah as it was recited, how long after its beginning the wheel came to it; none when it never did. */
    val came: List<Long?>,
    val neverShown: List<Ayah>,
    /** From each real jump of the reciter (back, ahead, elsewhere, the same ayah again) to its ayah on the wheel. */
    val recoveries: List<Long>,
) {
    val wrong: Long get() = time[Seen.Wrong] ?: 0
    val delays: List<Long> get() = came.filterNotNull()
}

/**
 * Marks what was [shown] against what was [recited], a tenth of a second at a time, from the first recited word to
 * the last. The space between two ayahs belongs to the one before it.
 */
fun marks(recited: List<Recited>, shown: List<Change>): Marks {
    val start = recited.first().from
    val end = recited.last().to
    val watch = Watch(recited, shown)
    var at = start
    while (at < end) {
        watch.look(at)
        at += TENTH
    }
    val first = recited.map { it to firstShown(it, shown) }
    return Marks(
        recited = end - start,
        time = watch.time,
        longestWrong = watch.longest,
        falseJumps = watch.jumps,
        firstPlace = first.firstNotNullOfOrNull { it.second }?.let { maxOf(0, it - start) },
        came = first.map { (ayah, came) -> came?.let { maxOf(0, it - ayah.from) } },
        neverShown = first.filter { it.second == null }.map { it.first.ayah },
        recoveries = jumped(recited, shown),
    )
}

/**
 * For every ayah that does not come after the one before it: how long until the wheel stood on it or on one that was
 * recited after it. A jump the wheel never came after has the time that was left.
 */
private fun jumped(recited: List<Recited>, shown: List<Change>): List<Long> =
    (1 until recited.size).filter { !recited[it].follows(recited[it - 1]) }.map { jump ->
        val from = recited[jump].from
        val came = (jump until recited.size).mapNotNull { firstShown(recited[it], shown) }.minOrNull()
        maxOf(0, (came ?: recited.last().to) - from)
    }

/** The next ayah of its surah, or the first of another: a surah that begins is known by its first ayah. */
private fun Recited.follows(before: Recited): Boolean =
    ayah == Ayah(before.ayah.surah, before.ayah.ayah + 1) || ayah == Ayah(before.ayah.surah + 1, 1)

/** One look at the wheel after another, in the order of time. */
private class Watch(private val recited: List<Recited>, private val shown: List<Change>) {
    val time = mutableMapOf<Seen, Long>()
    val jumps = mutableListOf<Pair<Long, Ayah>>()
    var longest = 0L
        private set

    private var stretch = 0L
    private var index = 0
    private var next = 0
    private var place: Ayah? = null
    private var cameRight = false
    private var leftAt: Long? = null

    fun look(at: Long) {
        while (index + 1 < recited.size && recited[index + 1].from <= at) index++
        while (next < shown.size && shown[next].at <= at) next++
        val sees = shown[next - 1].sees
        val ayah = sees.place?.ayah
        val right = ayah != null && ayah in rightAt(at)
        if (ayah != place) comeTo(ayah, right || ayah == justBefore(at), at)
        val since = if (right) null else leftAt ?: at
        leftAt = since
        count(if (since == null) Seen.Right else seen(sees, at - since))
    }

    private fun comeTo(ayah: Ayah?, right: Boolean, at: Long) {
        place = ayah
        cameRight = right
        if (ayah != null && !right) jumps += at to ayah
    }

    /** What a wheel that is not on the right ayah, and has not been [since] so long, is. */
    private fun seen(sees: ListenerSees, since: Long): Seen = when {
        sees.place == null -> Seen.Nothing
        !cameRight -> Seen.Wrong
        sees.head != Head.Following -> Seen.Held
        since <= LATE_AT_MOST -> Seen.Late
        else -> Seen.Wrong
    }

    private fun count(seen: Seen) {
        time[seen] = (time[seen] ?: 0) + TENTH
        stretch = if (seen == Seen.Wrong) stretch + TENTH else 0
        longest = maxOf(longest, stretch)
    }

    /** The ayah being recited, and the next one in the moment before it begins. */
    private fun rightAt(at: Long): List<Ayah> =
        listOfNotNull(recited[index].ayah, recited.getOrNull(index + 1)?.takeIf { it.from - at <= EARLY_AT_MOST }?.ayah)

    /** The ayah that was just over, for as long as coming to it is coming late and not coming wrong. */
    private fun justBefore(at: Long): Ayah? =
        recited.getOrNull(index - 1)?.takeIf { at - recited[index].from <= LATE_AT_MOST }?.ayah
}

/** When the wheel first stood on this ayah while it was being recited, or within [LATE_AT_MOST] after it. */
private fun firstShown(recited: Recited, shown: List<Change>): Long? = shown.indices.firstNotNullOfOrNull { i ->
    val from = shown[i].at
    val to = shown.getOrNull(i + 1)?.at ?: Long.MAX_VALUE
    val meets = shown[i].sees.place?.ayah == recited.ayah &&
        to > recited.from - EARLY_AT_MOST && from < recited.to + LATE_AT_MOST
    if (meets) maxOf(from, recited.from - EARLY_AT_MOST) else null
}

internal const val TENTH = 100L

/** An ayah's published start is this far from its sound at most, and the next is not wrong to show within it. */
const val EARLY_AT_MOST = 1_000L

/** The page's bar for a wrong ayah on the screen: past it, an ayah that is over is no longer late but wrong. */
const val LATE_AT_MOST = 5_000L

/** A word as it was recited, and when it began, in milliseconds. */
data class Said(val ayah: Ayah, val word: Int, val from: Long)

/**
 * How long after each word began the wheel came to it, for the words it came to within [LATE_AT_MOST]; a word the
 * wheel never stood on (the engine names some words and not all) has none.
 */
fun wordDelays(said: List<Said>, shown: List<Change>): List<Long> {
    val came = shown.mapNotNull { change -> change.sees.place?.let { it to change.at } }.groupBy(
        { it.first },
        { it.second },
    )
    return said.mapNotNull { word ->
        came[Place(word.ayah, word.word)]?.firstOrNull { it in word.from - EARLY_AT_MOST..word.from + LATE_AT_MOST }
            ?.let { it - word.from }
    }
}

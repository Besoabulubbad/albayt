package app.albayt.tooling.trackingcheck

import app.albayt.core.live.Ayah
import app.albayt.core.live.Portion
import app.albayt.core.tracking.Candidate
import app.albayt.core.tracking.EngineState
import app.albayt.core.tracking.Head
import app.albayt.core.tracking.Hearing
import app.albayt.core.tracking.ListenerSees
import app.albayt.core.tracking.Mode
import app.albayt.core.tracking.Place
import app.albayt.core.tracking.QuranShape
import app.albayt.core.tracking.RunNumbers
import app.albayt.core.tracking.TrackingNumbers
import app.albayt.core.tracking.TrackingRange
import java.io.File
import java.util.Locale
import kotlin.time.Duration.Companion.seconds

/** The engine's reports as `replay.mjs` writes them. */
fun reports(file: File): List<Report> = file.readLines().filter { it.isNotBlank() }.map { line ->
    val part = line.split('\t')
    val named = part[PLACES].split(' ').filter { it.isNotEmpty() }.map { place ->
        val number = place.split(':')
        val ayah = Ayah(number[0].toInt(), number[AYAH].toInt())
        Candidate(ayah, number[2].toInt(), number[CONFIDENCE].toDouble())
    }
    Report(part[0].toLong(), Hearing(EngineState.valueOf(part[STATE].replaceFirstChar { it.uppercase() }), named))
}

/**
 * What was recited, ayah by ayah, from lines of surah, ayah, from and to in milliseconds. The basmala before a surah
 * is an ayah numbered 0 in these times and in no Mushaf: it is left out, and what is shown over it is not marked.
 */
fun recited(file: File): List<Recited> = file.readLines().filter { it.isNotBlank() && !it.startsWith("#") }
    .map { line -> line.split('\t').map(String::toLong) }
    .filter { it[AYAH] > 0 }
    .map { Recited(Ayah(it[0].toInt(), it[AYAH].toInt()), it[FROM], it[TO]) }

/** What a phone wrote down of its wheel: the moment in the recitation, the ayah or `-`, and what the head said. */
fun wheel(file: File): List<Change> = listOf(Change(Long.MIN_VALUE, ListenerSees(null, Head.ByHand))) +
    file.readLines().filter { it.isNotBlank() }.map { line ->
        val (at, ayah, head) = line.split('\t')
        val place = ayah.takeIf { it != "-" }?.split(':')?.map(String::toInt)?.let { (surah, number) ->
            Place(Ayah(surah, number))
        }
        Change(at.toLong(), ListenerSees(place, Head.valueOf(head)))
    }

/** The words of one surah with the moment each began, from lines of ayah, word, from and to. */
fun said(file: File, surah: Int): List<Said> = file.takeIf { it.exists() }?.readLines().orEmpty()
    .filter { it.isNotBlank() }.map { line -> line.split('\t').map(String::toLong) }
    .filter { it[0] > 0 }
    .map { Said(Ayah(surah, it[0].toInt()), it[AYAH].toInt(), it[FROM]) }

/**
 * The range a moderator would have set: the one the file names on its first line (`# range`, then surah and ayah
 * twice), or from the first ayah that is recited, in the Mushaf's order, to the last.
 */
fun rangeOf(file: File, recited: List<Recited>): TrackingRange {
    val named = file.useLines { it.firstOrNull() }?.takeIf { it.startsWith("# range") }
    if (named != null) {
        val part = named.split('\t').drop(1).map(String::toInt).chunked(2).map { Ayah(it[0], it[1]) }
        return TrackingRange.Of(Portion.Range(part.first(), part.last()))
    }
    val ayahs = recited.map { it.ayah }.sortedWith(compareBy(Ayah::surah, Ayah::ayah))
    return TrackingRange.Of(Portion.Range(ayahs.first(), ayahs.last()))
}

/**
 * Numbers written as `ahead,back,confidence,jump confidence,jump locks,quiet seconds`, and after them, when a new ayah
 * is to need more than the next word, `new ayah's locks,new ayah's confidence`, and after those, when words that read
 * on are to be proof, `a run's least confidence,words of the ayah,more than elsewhere`.
 */
fun numbers(written: String): TrackingNumbers {
    val part = written.split(',').map(String::toDouble).iterator()
    val numbers = TrackingNumbers(
        followsAhead = part.next().toInt(),
        followsBack = part.next().toInt(),
        followsConfidence = part.next(),
        jumpConfidence = part.next(),
        jumpLocks = part.next().toInt(),
        quietAfter = part.next().seconds,
        // Nobody corrects a recording: there is no person's word to read on from.
        readsInASecond = 0.0,
        lateWithin = 0,
    )
    if (!part.hasNext()) return numbers
    val sure = numbers.copy(newAyahLocks = part.next().toInt(), newAyahConfidence = part.next())
    if (!part.hasNext()) return sure
    return sure.copy(run = RunNumbers(part.next(), words = part.next().toInt(), elsewhere = part.next().toInt()))
}

/** One recording: what the engine reported of it, and what was recited in it. */
private class Recording(
    val name: String,
    val reports: List<Report>,
    val recited: List<Recited>,
    val said: List<Said>,
    val range: TrackingRange,
)

private class Marked(val name: String, val marks: Marks, val words: List<Long>)

/**
 * `COUNTS EVENTS TRUTH MODE START NUMBERS...`: marks every recording that has a file in both folders, once for each
 * set of numbers. START is `named` (the reciter named his first ayah) or `alone`. One set prints a line for each
 * recording and then the whole; several print the whole of each, and beside each the same ayahs as the first set shows:
 * within how long nine in ten of those are marked, and how many of them come later than they did with the first.
 *
 * `phones TRUTH SHOWN...`: marks what each phone of a trial's live wrote down (`tooling/voice-trial/recited.ts`).
 */
fun main(args: Array<String>) {
    if (args[0] == "phones") return phones(recited(File(args[1])), args.drop(2).map(::File))
    val quran = Counts(File(args[0]))
    val mode = Mode.valueOf(args[MODE])
    val named = args[START] == "named"
    val sets = args.drop(START + 1)
    val recordings = File(args[1]).listFiles { file -> file.extension == "tsv" }.orEmpty().sorted()
        .map { it to File(args[2], it.name) }.filter { (_, truth) -> truth.exists() }
        .map { (events, truth) ->
            val recited = recited(truth)
            val words = said(File(truth.parentFile, "words/${truth.name}"), recited.first().ayah.surah)
            Recording(events.nameWithoutExtension, reports(events), recited, words, rangeOf(truth, recited))
        }
    println(HEAD)
    var first: List<Marked>? = null
    sets.forEach { set ->
        val each = recordings.map { it.marked(numbers(set), mode, named, quran) }
        if (sets.size == 1) each.forEach { println(line(it.name, listOf(it))) }
        println(line("ALL $set", each) + "\t" + besideTheFirst(first ?: each, each))
        first = first ?: each
        if (sets.size == 1) each.forEach { faults(it.name, it.marks) }
    }
}

private fun phones(recited: List<Recited>, files: List<File>) {
    println(HEAD)
    val each = files.map { Marked(it.nameWithoutExtension, marks(recited, wheel(it)), words = emptyList()) }
    each.forEach { println(line(it.name, listOf(it))) }
    each.forEach { faults(it.name, it.marks) }
}

private fun Recording.marked(numbers: TrackingNumbers, mode: Mode, named: Boolean, quran: QuranShape): Marked {
    val begins = recited.first().ayah.takeIf { named }
    val shown = shown(reports, range, mode, numbers, quran, recited.last().to, begins)
    return Marked(name, marks(recited, shown), wordDelays(said, shown))
}

/** Where a recording went wrong, for a person to go and listen: places and times, never words. */
private fun faults(name: String, marks: Marks) {
    marks.falseJumps.forEach { (at, to) ->
        println("# $name ${at / SECOND} s: the wheel moved to ${to.surah}:${to.ayah}")
    }
    if (marks.neverShown.isNotEmpty()) {
        println("# $name never shown: ${marks.neverShown.joinToString(" ") { "${it.surah}:${it.ayah}" }}")
    }
}

/** Of the ayahs [first] shows, and not of those that only [each] does: else what is shown late hides what is not. */
private fun besideTheFirst(first: List<Marked>, each: List<Marked>): String {
    val both = first.flatMap { it.marks.came }.zip(each.flatMap { it.marks.came })
        .mapNotNull { (then, now) -> if (then == null || now == null) null else then to now }
    val nine = "%.1f".format(Locale.ROOT, both.map { it.second }.sorted().part(NINE_TENTHS))
    return "$nine\t${both.count { (then, now) -> now > then }}"
}

private fun line(name: String, each: List<Marked>): String {
    val all = each.map { it.marks }
    val recited = all.sumOf { it.recited }.toDouble()
    fun share(seen: Seen) = PERCENT * all.sumOf { it.time[seen] ?: 0 } / recited
    val delays = all.flatMap { it.delays }.sorted()
    val words = each.flatMap { it.words }.sorted()
    val first = all.mapNotNull { it.firstPlace }.sorted()
    val jumps = all.flatMap { it.recoveries }.sorted()
    val numbers = listOf(
        all.sumOf { it.wrong } / SECOND / (recited / SECOND / HOUR),
        all.maxOf { it.longestWrong } / SECOND,
        share(Seen.Right),
        share(Seen.Late),
        share(Seen.Held),
        share(Seen.Nothing),
        delays.part(HALF),
        delays.part(NINE_TENTHS),
        words.part(HALF),
        words.part(NINE_TENTHS),
        first.part(NINE_TENTHS),
        jumps.part(NINE_TENTHS),
    ).map { "%.1f".format(Locale.ROOT, it) }
    val counts = listOf(all.sumOf { it.falseJumps.size }, all.sumOf { it.neverShown.size }, delays.size)
    return (listOf(name, "%.0f".format(Locale.ROOT, recited / SECOND)) + numbers + counts).joinToString("\t")
}

/** The value that [share] of these lie under, in seconds. */
private fun List<Long>.part(share: Double): Double =
    if (isEmpty()) 0.0 else this[(size * share).toInt().coerceAtMost(lastIndex)] / SECOND

private const val AYAH = 1
private const val FROM = 2
private const val TO = 3
private const val STATE = 2
private const val PLACES = 3
private const val CONFIDENCE = 3
private const val MODE = 3
private const val START = 4
private const val SECOND = 1000.0
private const val HOUR = 3600.0
private const val PERCENT = 100.0
private const val HALF = 0.5
private const val NINE_TENTHS = 0.9
private const val HEAD = "recording\trecited s\twrong s/h\tlongest wrong\tright %\tlate %\theld %\tnothing %\t" +
    "ayah half\tayah 9/10\tword half\tword 9/10\tfirst 9/10\tjump 9/10\tfalse jumps\tnever shown\tayahs shown\t" +
    "ayah 9/10 of the first's\tlater than the first's"

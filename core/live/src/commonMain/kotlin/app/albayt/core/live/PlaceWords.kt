package app.albayt.core.live

import app.albayt.core.live.crossing.NotThat
import app.albayt.core.live.crossing.couldBe
import app.albayt.core.live.crossing.readOrNull

// The place on its way to the phones (docs/specs/realtime.md, "The wheel that follows him"). The voice server holds a
// few words of each person in a room; three of them on the live's reciter carry it: what he announced and what a person
// put, written by the service, and what the program on the Mac heard. Here is what each holds, how it is written and
// read, and what a phone shows by them. The service, the Mac and the app all ask this, so that none of them guesses.

/** What the wheel's head says of the place (docs/specs/tracking-rules.md, "What a listener is shown"). */
enum class PlaceHead {
    /** «يستمع ليجد الموضع»: the engine is listened to and has said nothing sure yet. */
    Finding,

    /** «يتبع القارئ»: the last thing that happened is a lock the rules took, or a person's act. */
    Following,

    /** «نتأكد من الموضع»: the engine said something the rules did not take; the place is where it was last sure. */
    Unsure,

    /** «التتبّع متوقف ، آخر آية»: the engine lost the place, or has said nothing for too long. */
    Stopped,

    /**
     * The place is set by hand, and nothing listens. The board does not draw it, and what the head says is the
     * screen's: «يتبع القارئ» over a place a person set (the map's point 47), and «نتأكد من الموضع» while nobody has.
     */
    ByHand,
}

/** The names of the three words. */
object PlaceWord {
    /** The [Portion] he announced. In his pass. */
    const val PORTION = "portion"

    /** [PlaceSet]. In his pass, and by an order whenever it changes. */
    const val SET = "set"

    /** [PlaceHeard]. The program's on the Mac. */
    const val HEARD = "heard"
}

/**
 * What the service says of the place: [count], how many times a person has put it; the [ayah] it is on as the service
 * knows it, or none; whether he recites, or it is a break; and [number], the live's own, by which the later of two is
 * told. It names nobody, and not the ayah he chose for the next break.
 */
data class PlaceSet(val count: Int, val ayah: Ayah?, val reciting: Boolean, val number: Long)

/**
 * What the program on the Mac heard: the [count] it stands on, the [ayah], or none yet, what the [head] says, and
 * [said], a number that rises each time it is said, also when nothing changed.
 */
data class PlaceHeard(val count: Int, val ayah: Ayah?, val head: PlaceHead, val said: Long)

/** What the wheel shows: an ayah, or none, and what its head says. */
data class PlaceSeen(val ayah: Ayah?, val head: PlaceHead)

fun LiveState.placeSet(): PlaceSet = PlaceSet(placeCount, place?.ayah, phase == Phase.Reciting, revision)

/**
 * What a phone shows while he recites, of the live as the service sent it and of what the Mac last said in the room, if
 * it said anything. A place from before a person's correction is never shown again: it stands on a lower count. With
 * [silent], the Mac has said nothing for [LiveNumbers.heardWithin] of the recitation.
 *
 * In a break it is the service's fixed ayah, and by hand.
 */
fun LiveView.placeSeen(heard: PlaceHeard?, silent: Boolean): PlaceSeen = when {
    phase != Phase.Reciting || heard == null || heard.count < placeCount -> PlaceSeen(place, PlaceHead.ByHand)
    else -> {
        val head = if (silent && heard.head != PlaceHead.ByHand) PlaceHead.Stopped else heard.head
        PlaceSeen(heard.ayah ?: place, head)
    }
}

// How they are written: a few plain words with one space between, so that whoever looks at the voice server reads them.

fun PlaceSet.word(): String = listOf(count, ayah.word(), if (reciting) RECITING else BREAK, number).joinToString(" ")

fun PlaceHeard.word(): String = listOf(count, ayah.word(), head.name, said).joinToString(" ")

fun Portion.word(): String = when (this) {
    is Portion.Hizb -> "Hizb $number"
    is Portion.Juz -> "Juz $number"
    is Portion.Surah -> "Surah $number"
    is Portion.Range -> "Range ${from.word()} ${to.word()}"
}

private fun Ayah?.word(): String = if (this == null) NONE else "$surah:$ayah"

/** What [word] says, or null when it is not one: what cannot be read whole is not read. */
fun placeSetFrom(word: String?): PlaceSet? = readWord(word, SET_PARTS) { parts ->
    val (count, ayah, state) = parts
    val number = parts.last()
    if (state != RECITING && state != BREAK) throw NotThat(PlaceWord.SET)
    PlaceSet(count.count(), ayah.ayahOrNone(), reciting = state == RECITING, number.number())
}

fun placeHeardFrom(word: String?): PlaceHeard? = readWord(word, HEARD_PARTS) { parts ->
    val (count, ayah, head) = parts
    val said = parts.last()
    val says = PlaceHead.entries.firstOrNull { it.name == head } ?: throw NotThat(PlaceWord.HEARD)
    PlaceHeard(count.count(), ayah.ayahOrNone(), says, said.number())
}

/** An ayah's address by itself, as the program on the Mac hands it to the service: `67:6`. */
fun ayahFromWord(word: String?): Ayah? = word?.let { readOrNull { it.ayah() } }

/** It need not be one the Quran has: that is the verse data's to say, where the program works out its ayahs. */
fun portionFromWord(word: String?): Portion? {
    val portion = if (word.orEmpty().startsWith("Range ")) {
        readWord(word, RANGE_PARTS) { (_, from, to) -> Portion.Range(from.ayah(), to.ayah()) }
    } else {
        readWord(word, NUMBERED_PARTS) { (kind, number) ->
            when (kind) {
                "Hizb" -> Portion.Hizb(number.count())
                "Juz" -> Portion.Juz(number.count())
                "Surah" -> Portion.Surah(number.count())
                else -> throw NotThat(PlaceWord.PORTION)
            }
        }
    }
    return portion?.takeIf { it.exists }
}

private fun <T : Any> readWord(word: String?, parts: Int, read: (List<String>) -> T): T? =
    word?.split(' ')?.takeIf { it.size == parts }?.let { readOrNull { read(it) } }

/** Digits alone, and few enough of them: no sign, no point, and none but 0 to 9. */
private fun String.number(): Long =
    takeIf { it.length in 1..LONGEST_NUMBER && it.all { digit -> digit in '0'..'9' } }?.toLong() ?: throw NotThat(this)

private fun String.count(): Int = number().takeIf { it <= Int.MAX_VALUE }?.toInt() ?: throw NotThat(this)

private fun String.ayahOrNone(): Ayah? = if (this == NONE) null else ayah()

private fun String.ayah(): Ayah {
    val address = split(':').takeIf { it.size == 2 } ?: throw NotThat(this)
    return Ayah(address[0].count(), address[1].count()).takeIf { it.couldBe() } ?: throw NotThat(this)
}

private const val NONE = "-"
private const val RECITING = "reciting"
private const val BREAK = "break"
private const val SET_PARTS = 4
private const val HEARD_PARTS = 4
private const val RANGE_PARTS = 3
private const val NUMBERED_PARTS = 2
private const val LONGEST_NUMBER = 18

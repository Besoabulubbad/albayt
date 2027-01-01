package app.albayt.core.model

import kotlin.time.Instant

/**
 * A door (باب): a word of the Quran and the places it occurs (design/data/abwab-4.json). Only [visible] doors are
 * shown for now (DESIGN, «الأبواب»). Every quote in it is already placed in the shipped text.
 */
data class Door(
    val id: String,
    val order: Int,
    val title: String,
    val word: String,
    val summary: String,
    val cards: List<DoorCard>,
    val entries: List<DoorEntry>,
    val allVerses: List<AyahKey>,
    val allVersesNote: String?,
    val visible: Boolean,
    val layout: DoorLayout?,
)

/** A labelled quote on the door's cover. */
data class DoorCard(val label: String, val quote: WordRange)

/**
 * One place in a door: its verses, a title, up to three [points] (fragments of the verse, written without marks) and
 * whether it may be «تذكرة اليوم» on Home. [ref] is the display reference, such as 13:21-22.
 */
data class DoorEntry(
    val id: String,
    val ref: String,
    val verses: List<AyahKey>,
    val title: String,
    val points: List<DoorPoint>,
    val forHome: Boolean,
)

data class DoorPoint(val label: String, val text: String)

/** How a visible door is laid out (DESIGN: «evidence» sections or the «passages» of الحكمة). */
sealed interface DoorLayout {
    data class Evidence(val sections: List<EvidenceSection>) : DoorLayout

    /** [mentions] are entries shown as other places of the word; [detailPassage] opens first. */
    data class Passages(
        val passages: List<Passage>,
        val mentions: List<String>,
        val detailPassage: String?,
    ) : DoorLayout
}

data class EvidenceSection(val title: String, val sub: String?, val items: List<EvidenceItem>)

/**
 * A quote shown large, then its full verse with the quote highlighted. [entry] links it to one of the door's places;
 * null for a supporting quote that is not one of them (three in الإنفاق).
 */
data class EvidenceItem(
    val entry: String?,
    val quote: WordRange,
    val label: String?,
    val isDua: Boolean,
    val visual: String?,
)

/** A run of verses read as one teaching, step by step (the Isra and Luqman passages). */
data class Passage(
    val id: String,
    val entry: String,
    val title: String,
    val opens: WordRange,
    val closes: WordRange?,
    val verdict: WordRange?,
    val steps: List<PassageStep>,
)

/** [kind] is the step's label in the design (لا، افعل، اعلم); [speaker] who speaks, when the text says so. */
data class PassageStep(val kind: String, val speaker: String?, val quote: WordRange)

/** A verse on the «الذكر» slider (design/data/dhikr-slider.json), taken from a door entry. */
data class Slide(val id: String, val order: Int, val door: String, val entry: String, val quote: WordRange)

/** One of the 60 hizbs, with the ayahs where its four quarters start. */
data class Hizb(val number: Int, val juz: Int, val start: AyahKey, val end: AyahKey, val quarters: List<AyahKey>)

/**
 * A collection of verses (ADR 0012, S1). [name] is null for the default «محفوظاتي» ([isDefault]), which the UI names
 * from its strings. [changedAt] is the last change to it or its verses, for «آخر تغيير».
 */
data class VerseCollection(
    val id: String,
    val name: String?,
    val isDefault: Boolean,
    val verseCount: Int,
    val changedAt: Instant,
    /** How many words the study gathers from ([KeptWord]). */
    val wordCount: Int = 0,
    /** How many searches it keeps ([StudyWord.Search]), which are not among its words. */
    val searchCount: Int = 0,
    /** How many findings the person wrote in it ([Finding]). */
    val findingCount: Int = 0,
)

/**
 * A word a study gathers from (design v10 Q9): the [word], the place its walk stopped at ([stoppedAt], a printed word
 * as its content words; null while nobody has walked it), and when that was.
 */
data class KeptWord(val word: StudyWord, val stoppedAt: WordRange? = null, val walkedAt: Instant? = null)

/** A [search] the study [studyId] keeps, and when it was last used: walked, run again, or put there ([usedAt]). */
data class KeptSearch(val studyId: String, val search: StudySearch, val usedAt: Instant)

/** A verse in a collection, in the reader's order: the whole verse, or the [quote] saved from a door. */
data class CollectedVerse(val key: AyahKey, val quote: WordRange?, val note: String?)

/** A verse of a collection and the moment it was put there ([keptAt]): what the shelf says of a bookmark's day. */
data class KeptVerse(val key: AyahKey, val keptAt: Instant)

/**
 * Where a note is written (docs/specs/screens.md, "Notes"): one ayah, or a run of ayahs that follow each other in
 * one [surah], [fromAyah] to [toAyah]. A note belongs to its place and to nothing else: not to a collection, not to
 * a bookmark. Each place has at most one note, and a single ayah inside a noted run is a place of its own.
 */
data class NotePlace(val surah: Int, val fromAyah: Int, val toAyah: Int) {
    init {
        require(surah in 1..AyahKey.SURAH_COUNT) { "Surah $surah is not 1..${AyahKey.SURAH_COUNT}" }
        require(fromAyah >= 1) { "Ayah $fromAyah is not positive" }
        require(toAyah >= fromAyah) { "A run ends at or after its first ayah: $fromAyah to $toAyah" }
    }

    val first: AyahKey get() = AyahKey(surah, fromAyah)
    val last: AyahKey get() = AyahKey(surah, toAyah)

    /** Whether the place is one ayah. */
    val single: Boolean get() = fromAyah == toAyah

    /** Its ayahs, in order. */
    val ayahs: List<AyahKey> get() = (fromAyah..toAyah).map { AyahKey(surah, it) }

    companion object {
        /** The place of one ayah. */
        fun of(key: AyahKey): NotePlace = NotePlace(key.surah, key.ayah, key.ayah)

        /** The place of the ayahs [from] to [to], in either order; null when they are not of one surah. */
        fun of(from: AyahKey, to: AyahKey): NotePlace? = if (from.surah == to.surah) {
            NotePlace(from.surah, minOf(from.ayah, to.ayah), maxOf(from.ayah, to.ayah))
        } else {
            null
        }
    }
}

/**
 * A person's note on a [place]: plain [words], when it was first written and when it last changed. It is kept on the
 * device and never leaves it by the app's doing.
 */
data class Note(val place: NotePlace, val words: String, val writtenAt: Instant, val changedAt: Instant)

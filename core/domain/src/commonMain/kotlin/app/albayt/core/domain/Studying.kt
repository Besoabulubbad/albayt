package app.albayt.core.domain

import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.map
import app.albayt.core.data.StudyWordsRepository
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahWord
import app.albayt.core.model.Neighbours
import app.albayt.core.model.RootForms
import app.albayt.core.model.SharedRun
import app.albayt.core.model.SimilarAyahs
import app.albayt.core.model.StudyWord
import app.albayt.core.model.VerseCollection
import app.albayt.core.model.WordPlaces
import app.albayt.core.model.WordRange
import app.albayt.core.model.WrittenShape
import app.albayt.core.model.rootLetters
import app.albayt.core.quran.QuranReader
import app.albayt.core.quran.QuranStudy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/**
 * An ayah as its study shows it (design v10 Q8): the [verse] whole, the [hizb] it is in, its [words] in order, and the
 * ayahs [before] and [after] it in the Mushaf, past a surah's end too; null at the Quran's own ends.
 */
data class StudiedAyah(
    val verse: FoundAyah,
    val hizb: Int,
    val words: List<AyahWord>,
    val before: AyahKey?,
    val after: AyahKey?,
)

/** The ayahs around one, in the Mushaf's order, whole, and never of another surah («السياق»). */
data class AyahContext(val before: List<FoundAyah>, val after: List<FoundAyah>)

/**
 * A word as its page shows it (design v10 C1, C1b): its [places], and its root form by form, null where it has no
 * root or the page is not of a form. [shapes] are the ways the Mushaf writes a form (C2), and [neighbours] what stands
 * beside it (C3); none for what is not a form.
 */
data class StudiedWord(
    val places: WordPlaces,
    val root: RootForms?,
    val surahNames: Map<Int, String>,
    val shapes: List<WrittenShape> = emptyList(),
    val neighbours: Neighbours? = null,
) {
    val word: StudyWord get() = places.word
}

/**
 * A word of a study as its row says it (design v10 Q9): how many [places] it has, and the one its walk stopped at
 * ([stoppedAt], from 1; null while nobody has walked it).
 */
data class StudyWordRow(val word: StudyWord, val places: Int, val stoppedAt: Int?) {
    /** The walk reached the last place. */
    val finished: Boolean get() = stoppedAt == places
}

/**
 * The study of an ayah and of a word (design v10, STUDY.md §4; docs/specs/screens/study.md): what the text's own data
 * says of them, every place counted and shown whole, and the person's studies that gather from a word.
 *
 * Nothing here says what a word means. The Quran is the only source, and the page is labelled «من اللغة».
 */
class Studying(
    private val quran: QuranReader,
    private val study: QuranStudy,
    private val verses: SearchQuranText,
    private val actions: AyahActions,
    private val kept: StudyWordsRepository,
) {
    /** Makes the words' places ready before the first page that needs them. */
    suspend fun prepare() = study.prepare()

    @Suppress("ReturnCount") // one early failure exit per data source, via orReturn
    suspend fun ayah(key: AyahKey): AppResult<StudiedAyah> {
        val surahs = quran.surahs().orReturn { return it }
        val surah = surahs.firstOrNull { it.number == key.surah }?.takeIf { key.ayah <= it.ayahCount }
            ?: return AppResult.Failure(AppError.NotFound("$key"))
        val before = when {
            key.ayah > 1 -> AyahKey(key.surah, key.ayah - 1)
            else -> surahs.firstOrNull { it.number == key.surah - 1 }?.let { AyahKey(it.number, it.ayahCount) }
        }
        val after = when {
            key.ayah < surah.ayahCount -> AyahKey(key.surah, key.ayah + 1)
            else -> surahs.firstOrNull { it.number == key.surah + 1 }?.let { AyahKey(it.number, 1) }
        }
        val verse = drawn(listOf(AyahHit(key, emptyList()))).orReturn { return it }.single()
        val hizb = quran.position(key).orReturn { return it }.hizb
        val words = study.wordsOf(key).orReturn { return it }
        return AppResult.Success(StudiedAyah(verse, hizb, words, before, after))
    }

    /** The [each] ayahs before [key] and the [each] after it, as far as its surah goes. */
    suspend fun around(key: AyahKey, each: Int): AppResult<AyahContext> {
        val count = quran.surahs().orReturn { return it }.first { it.number == key.surah }.ayahCount
        fun ayahs(range: IntRange) =
            range.filter { it in 1..count }.map { AyahHit(AyahKey(key.surah, it), emptyList()) }
        val before = ayahs(key.ayah - each until key.ayah)
        return drawn(before + ayahs(key.ayah + 1..key.ayah + each)).map { all ->
            AyahContext(all.take(before.size), all.drop(before.size))
        }
    }

    @Suppress("ReturnCount") // one early failure exit per data source, via orReturn
    suspend fun word(word: StudyWord): AppResult<StudiedWord> {
        val places = study.placesOf(word).orReturn { return it }
        // One way of writing, and one word beside another, are looked at by themselves: their form's page has the root.
        val root = word.takeIf { it !is StudyWord.Shape && it !is StudyWord.Beside }?.rootLetters
            ?.let { letters -> study.formsOf(letters).orReturn { return it } }
        val shapes = (word as? StudyWord.Form)?.let { form -> study.shapesOf(form).orReturn { return it } }.orEmpty()
        val neighbours = (word as? StudyWord.Form)?.let { form -> study.neighboursOf(form).orReturn { return it } }
        val names = quran.surahs().orReturn { return it }.associate { it.number to it.name }
        return AppResult.Success(StudiedWord(places, root, names, shapes, neighbours))
    }

    /** «الجوار» of [form], whole (design v10 C3, «الكل»). */
    suspend fun neighbours(form: StudyWord.Form): AppResult<Neighbours> = study.neighboursOf(form)

    /** «المتشابهة» of an ayah (design v10 Q8b): the ayahs that share a run of four words or more with it. */
    suspend fun ayahsLike(key: AyahKey): AppResult<SimilarAyahs> = study.ayahsLike(key)

    /** «الآيات المتشابهة» of the shelf: every run that ayahs share, the longest first. */
    suspend fun sharedRuns(): AppResult<List<SharedRun>> = study.sharedRuns()

    /** [hits] as verses to draw, with their places lit, as a result of the search is ([SearchQuranText.show]). */
    suspend fun drawn(hits: List<AyahHit>): AppResult<List<FoundAyah>> = verses.show(hits)

    /**
     * What a typed word is studied as: the words behind the places [hits] light, the most frequent there first, and
     * no more than [MOST_ROWS] (design v10 Q6, «ادرس هذه الكلمة»).
     */
    suspend fun behind(hits: List<AyahHit>): AppResult<List<StudyWord>> = study.studyWordsAt(hits.flatMap { it.ranges })
        .map { words -> words.take(MOST_ROWS) }

    /** The person's studies, the last worked on first. */
    fun studies(): Flow<List<VerseCollection>> = actions.studies()

    /** The studies that gather from [word], by their ids, live. */
    fun studiesWith(word: StudyWord): Flow<Set<String>> = kept.studiesWith(word)

    suspend fun setKept(studyId: String, word: StudyWord, kept: Boolean): Boolean =
        this.kept.setKept(studyId, word, kept)

    /** «دراسة جديدة» for a word: how many studies there now are, or null when the name cannot be used. */
    suspend fun newStudy(name: String, word: StudyWord): Int? {
        val known = actions.studies().first().mapTo(HashSet()) { it.id }
        val count = actions.newCollection(name, emptyList()) ?: return null
        actions.studies().first().firstOrNull { it.id !in known }?.let { kept.setKept(it.id, word, kept = true) }
        return count
    }

    /**
     * Where the study [studyId] goes on among the [places] of a word, from 1: where its walk stopped, or at the first
     * place for one nobody has walked and for one that reached its end.
     */
    suspend fun goesOnAt(studyId: String, places: WordPlaces): Int {
        val stopped = kept.words(studyId).first().firstOrNull { it.word == places.word }?.stoppedAt ?: return 1
        return places.numberOf(stopped).takeIf { it < places.places.size } ?: 1
    }

    /** The walk of [word] in the study [studyId] stands at [place]. */
    suspend fun stopAt(studyId: String, word: StudyWord, place: WordRange) = kept.stopAt(studyId, word, place)

    companion object {
        /** More words than this behind one typed word are too many to offer: the search's own steps part them. */
        const val MOST_ROWS = 3
    }
}

/**
 * Where a walk that stopped at [place] stands among [places], from 1: at that place, or, where the text's data has
 * moved it, at the first one after it.
 */
internal fun WordPlaces.numberOf(place: WordRange): Int {
    val order = compareBy<WordRange>({ it.key.surah }, { it.key.ayah }, { it.first })
    val at = places.indexOfFirst { order.compare(it, place) >= 0 }
    return if (at < 0) places.size else at + 1
}

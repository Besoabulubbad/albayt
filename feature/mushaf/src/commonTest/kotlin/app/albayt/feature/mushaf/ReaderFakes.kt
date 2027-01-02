package app.albayt.feature.mushaf

import app.albayt.core.audio.AudioEngine
import app.albayt.core.audio.EnginePosition
import app.albayt.core.audio.RecitationSource
import app.albayt.core.common.AppError
import app.albayt.core.common.AppFailure
import app.albayt.core.common.AppResult
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.data.CollectionsRepository
import app.albayt.core.data.NotesRepository
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.data.ReadingRepository
import app.albayt.core.domain.Downloads
import app.albayt.core.domain.FontsProgress
import app.albayt.core.domain.MobileData
import app.albayt.core.domain.MushafFonts
import app.albayt.core.domain.Notes
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahPosition
import app.albayt.core.model.AyahTiming
import app.albayt.core.model.CollectedVerse
import app.albayt.core.model.CollectionPlace
import app.albayt.core.model.KeptVerse
import app.albayt.core.model.MushafLine
import app.albayt.core.model.MushafPage
import app.albayt.core.model.MushafPosition
import app.albayt.core.model.Note
import app.albayt.core.model.NotePlace
import app.albayt.core.model.PageFont
import app.albayt.core.model.QuranWord
import app.albayt.core.model.RecitationDownloads
import app.albayt.core.model.Reciter
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.SoundFailure
import app.albayt.core.model.Surah
import app.albayt.core.model.SurahNameFont
import app.albayt.core.model.SurahRecitation
import app.albayt.core.model.VerseCollection
import app.albayt.core.model.WordRange
import app.albayt.core.platform.NetworkInfo
import app.albayt.core.quran.QuranReader
import app.albayt.core.testing.TestDispatcherProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

// What the reader's ViewModel stands on in its tests: the real use cases over these (see the Konsist rule's note in
// the module's build file).

/**
 * A Quran where every page opens with the ayah whose number is the page, in surah 2, which ends on page 286; the
 * pages after it open with the ayahs of surah 3, from its first. The page [missing] names, if any, cannot be given.
 */
internal fun readerQuran(missing: () -> Int? = { null }): QuranReader = object : QuranReader {
    override suspend fun page(number: Int): AppResult<MushafPage> {
        if (number == missing()) return AppResult.Failure(AppError.Offline)
        val key = if (number <= BAQARA_AYAHS) AyahKey(2, number) else AyahKey(3, number - BAQARA_AYAHS)
        val word = QuranWord(1, key, 1, "", "كلمة", false)
        return AppResult.Success(MushafPage(number, listOf(MushafLine.Words(1, false, listOf(word)))))
    }
    override suspend fun ayah(key: AyahKey) = AppResult.Success(Ayah(key, 1, emptyList(), ""))
    override suspend fun surahs() = AppResult.Success(
        listOf(
            Surah(2, "البقرة", BAQARA_AYAHS, RevelationPlace.Medinan, 87, 2),
            Surah(3, "آل عمران", 200, RevelationPlace.Medinan, 89, 50),
        ),
    )
    override suspend fun position(key: AyahKey) = AppResult.Success(AyahPosition(key, 40, 2, 3, 1, false))
}

private const val BAQARA_AYAHS = 286

/** The person's notes in memory, by the rules of the real ones: one note for a place. */
internal class Written : NotesRepository {
    private val kept = MutableStateFlow(emptyMap<NotePlace, Note>())
    override fun notes(): Flow<List<Note>> = kept.map { it.values.toList() }
    override fun note(place: NotePlace): Flow<Note?> = kept.map { it[place] }
    override suspend fun put(place: NotePlace, words: String): Boolean {
        val had = place in kept.value
        val at = Instant.fromEpochMilliseconds(0)
        kept.value += place to Note(place, words, at, at)
        return had
    }
    override suspend fun delete(place: NotePlace): Boolean {
        val had = place in kept.value
        kept.value -= place
        return had
    }
}

/** The notes for a reader's ViewModel in a test: over [written], which a test about notes keeps hold of. */
internal fun notes(
    quran: QuranReader = readerQuran(),
    written: NotesRepository = Written(),
    dispatchers: DispatcherProvider = TestDispatcherProvider(),
): Notes = Notes(quran, written, dispatchers)

/** Where the reading was left, in memory. */
internal class Reading : ReadingRepository {
    val mushaf = MutableStateFlow<MushafPosition?>(null)
    override fun mushafPosition(): Flow<MushafPosition?> = mushaf
    override suspend fun saveMushafPosition(position: MushafPosition) {
        mushaf.value = position
    }
    override fun recentPages(): Flow<List<Int>> = flowOf(emptyList())
    override suspend fun pageOpened(page: Int) = Unit
}

/** «العلامات» is the collection "default"; the ones the person named are "c1", "c2"… in the order made. */
internal class Collections : CollectionsRepository {
    val members = MutableStateFlow<Map<AyahKey, Set<String>>>(emptyMap())
    val named = MutableStateFlow<List<Pair<String, String>>>(emptyList())

    /** While set, the phone has no room for one more collection. */
    var full = false
    override fun collections(): Flow<List<VerseCollection>> = combine(named, members) { named, members ->
        (listOf("default" to null) + named).map { (id, name) ->
            val verses = members.values.count { id in it }
            VerseCollection(id, name, isDefault = id == "default", verses, Instant.fromEpochMilliseconds(0))
        }
    }
    override fun verses(collectionId: String): Flow<List<CollectedVerse>> = emptyFlow()
    override fun kept(collectionId: String): Flow<List<KeptVerse>> = emptyFlow()
    override fun placesOf(key: AyahKey): Flow<List<CollectionPlace>> = combine(named, members) { named, all ->
        val names = named.toMap()
        all[key].orEmpty().map { CollectionPlace(it, names[it], isDefault = it == "default", note = null) }
    }
    override suspend fun ensureDefault() = "default"
    override suspend fun create(name: String): String {
        if (full) throw AppFailure(AppError.NoRoom)
        val id = "c${named.value.size + 1}"
        named.value += id to name.trim()
        return id
    }
    override suspend fun rename(collectionId: String, name: String) = Unit
    override suspend fun delete(collectionId: String) = Unit
    override suspend fun setMembership(key: AyahKey, collectionIds: Set<String>, quote: WordRange?) {
        members.value += key to collectionIds
    }
    override suspend fun addAll(collectionId: String, keys: List<AyahKey>): List<AyahKey> {
        val missing = keys.filter { collectionId !in members.value[it].orEmpty() }
        members.value += missing.associateWith { members.value[it].orEmpty() + collectionId }
        return missing
    }
    override suspend fun removeAll(collectionId: String, keys: List<AyahKey>) = Unit
    override suspend fun move(collectionId: String, key: AyahKey, index: Int) = Unit
    override suspend fun setNote(collectionId: String, key: AyahKey, note: String?) = Unit
}

/** The fonts of a phone that has none of the pages' own: it has said so of every page, so every page is drawn. */
internal val inDigitalKhatt: Map<Int, PageFont> = (1..MushafPage.COUNT).associateWith { PageFont.Fallback }

/** Page fonts: every page is on the fallback until [saved] says otherwise. */
internal class Fonts(var answer: MobileData = MobileData.NotAsked, present: Int = 0) : MushafFonts {
    val saved = MutableStateFlow<Set<Int>>(emptySet())
    val answers = mutableListOf<Boolean>()
    override fun font(page: Int): Flow<PageFont> =
        saved.map { if (page in it) PageFont.Exact(page, bytes = byteArrayOf()) else PageFont.Fallback }
    override val progress: Flow<FontsProgress> = flowOf(FontsProgress(present, running = present < 604))
    override fun surahNames(): Flow<SurahNameFont?> = flowOf(null)
    override suspend fun mobileData(): MobileData = answer
    private val answered = MutableStateFlow(answer)
    override val network: Flow<MobileData> = answered
    override suspend fun begin() = Unit
    override suspend fun answer(allow: Boolean) {
        answers += allow
        answer = if (allow) MobileData.Allowed else MobileData.WifiOnly
        answered.value = answer
    }
}

/** What was asked to be downloaded; the answer on networks goes to [fonts]. */
internal class Kept(override val fonts: MushafFonts) : Downloads {
    val asked = mutableListOf<Int>()
    override val recitation = MutableStateFlow(RecitationDownloads())
    override val network: Flow<MobileData> = fonts.network
    override suspend fun begin() = Unit
    override suspend fun downloadPages() = Unit
    override suspend fun download(surahs: List<Int>, all: Boolean) {
        asked += surahs
        recitation.value = RecitationDownloads(queue = surahs)
    }
    override suspend fun cancel(surahs: List<Int>) = Unit
    override suspend fun delete(surah: Int) = Unit
    override suspend fun choose(reciter: Reciter) = Unit
    override suspend fun allowMobileData(allow: Boolean) = fonts.answer(allow)
}

/** Preferences in memory. */
internal class Prefs : PreferencesRepository {
    private val values = MutableStateFlow<Map<String, String>>(emptyMap())
    override fun observe(key: String): Flow<String?> = values.map { it[key] }
    override suspend fun put(key: String, value: String) {
        values.value = values.value + (key to value)
    }
    override suspend fun remove(key: String) {
        values.value = values.value - key
    }
}

/** A connection that spends mobile data, or does not. */
internal class Network(private val metered: Boolean) : NetworkInfo {
    override fun metered(): Boolean = metered
}

/** Recitations of three ten-second ayahs per surah, or none when [failing]. */
internal class Recitations(private val failing: Boolean = false) : RecitationSource {
    override suspend fun surah(surah: Int): AppResult<SurahRecitation> = if (failing) {
        AppResult.Failure(AppError.Offline)
    } else {
        val ayahs = (40..42).map { AyahTiming(AyahKey(surah, it), (it - 40) * 10_000L, (it - 39) * 10_000L) }
        AppResult.Success(SurahRecitation(surah, "https://audio/$surah.mp3", ayahs))
    }
}

/** An engine that stays where it is put. While it is [broken] it says it gave up on its file, and [why]. */
internal class Engine : AudioEngine {
    var ms = 0L
    var playing = false
    var broken = false
    var why: SoundFailure? = null
    override suspend fun load(url: String, title: String, reciter: Reciter) = Unit
    override suspend fun play() {
        playing = true
    }
    override suspend fun pause() {
        playing = false
    }
    override suspend fun seekTo(ms: Long) {
        this.ms = ms
    }
    override suspend fun setSpeed(speed: Float) = Unit
    override suspend fun position() =
        EnginePosition(ms, playing, sounding = playing && !broken, ended = false, failed = broken, why = why)
    override suspend fun stop() {
        playing = false
    }
}

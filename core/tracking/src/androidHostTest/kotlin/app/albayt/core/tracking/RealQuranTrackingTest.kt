package app.albayt.core.tracking

import android.content.Context
import app.albayt.core.common.AppResult
import app.albayt.core.common.DefaultDispatcherProvider
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.live.Ayah
import app.albayt.core.live.Moment
import app.albayt.core.live.Portion
import app.albayt.core.model.AyahKey
import app.albayt.core.model.Hizb
import app.albayt.core.quran.ContentReader
import app.albayt.core.quran.QuranReader
import app.albayt.core.quran.quranModule
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/**
 * The rules over the Quran's own counts, read from the bundled verse data and typed nowhere: every surah's ayahs,
 * every ayah's words as the app draws them (the Mushaf's words, without the mark at an ayah's end), and the sixty
 * hizbs. "The shown word always exists in the shown ayah" is held here for every word of the Quran.
 *
 * That the engine's word numbers are these words is not proven here: it is layer 1 of
 * docs/testing/verse-tracking.md, the first trial's.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RealQuranTrackingTest {

    /** The Quran's counts as the verse data gives them. */
    private class Real(val texts: Map<Ayah, List<String>>, private val hizbs: List<Hizb>) : QuranShape {
        private val words = texts.mapValues { it.value.size }
        private val lengths = words.keys.groupingBy { it.surah }.eachCount()
        private val before = words.keys.zip(words.values.runningFold(0, Int::plus)).toMap()
        val alike: IntArray by lazy { wordsReadAlike(texts.values.flatten()) }
        val ayahs: List<Ayah> = words.keys.toList()

        override fun ayahsIn(surah: Int): Int = lengths[surah] ?: 0
        override fun wordsIn(ayah: Ayah): Int = words[ayah] ?: 0
        override fun alike(ayah: Ayah, word: Int): Int = alike[before.getValue(ayah) + word - 1]
        override fun hizb(number: Int): Span? = hizbs.firstOrNull { it.number == number }?.let {
            Span(Ayah(it.start.surah, it.start.ayah), Ayah(it.end.surah, it.end.ayah))
        }
    }

    private fun <T> AppResult<T>.value(): T = assertIs<AppResult.Success<T>>(this).value

    private val quran: Real by lazy {
        val koin = koinApplication {
            modules(
                quranModule,
                module {
                    single<Context> { RuntimeEnvironment.getApplication() }
                    single<DispatcherProvider> { DefaultDispatcherProvider() }
                },
            )
        }.koin
        val reader = koin.get<QuranReader>()
        runBlocking {
            val words = LinkedHashMap<Ayah, List<String>>()
            for (surah in reader.surahs().value()) {
                for (ayah in 1..surah.ayahCount) {
                    val read = reader.ayah(AyahKey(surah.number, ayah)).value()
                    words[Ayah(surah.number, ayah)] = read.words.filter { !it.isAyahEnd }.map { it.text }
                }
            }
            Real(words, koin.get<ContentReader>().hizbs().value())
        }
    }

    /** The tests' own numbers, measured nowhere: the next word follows on, and anything else is a jump. */
    private val numbers = TrackingNumbers(
        followsAhead = 1,
        followsBack = 0,
        followsConfidence = 0.5,
        jumpConfidence = 0.9,
        jumpLocks = 1,
        quietAfter = 10.seconds,
        readsInASecond = 0.0,
        lateWithin = 0,
    )
    private val now = Moment(0)

    private fun start(range: TrackingRange, mode: Mode, automatic: TrackingNumbers? = numbers): TrackingState =
        assertIs<TrackingOpening.Opened>(startTracking(range, quran, now, automatic, mode = mode)).state

    private fun TrackingState.locked(number: Long, ayah: Ayah, word: Int, confidence: Double): TrackingState {
        val hearing = Hearing(EngineState.Locked, listOf(Candidate(ayah, word, confidence)))
        return decide(TrackingEvent.Heard(resumes, number, hearing, now), quran).state
    }

    @Test
    fun `the Quran's counts are whole and every portion a live can name is in them`() {
        assertEquals(114, (1..200).count { quran.ayahsIn(it) > 0 })
        assertEquals(6236, quran.ayahs.size)
        assertTrue(quran.ayahs.all { quran.wordsIn(it) >= 1 }, "every ayah has a word")
        assertEquals(Ayah(114, 6), quran.ayahs.last())

        val hizbs = (1..Portion.HIZBS).map { assertIs<Span>(quran.span(Portion.Hizb(it)), "hizb $it") }
        assertEquals(Ayah(1, 1), hizbs.first().first)
        assertEquals(Ayah(114, 6), hizbs.last().last)
        for ((one, next) in hizbs.zipWithNext()) assertEquals(next.first, quran.after(one.last), "after ${one.last}")
        assertNull(quran.span(Portion.Hizb(Portion.HIZBS + 1)))
        assertNull(quran.span(Portion.Hizb(0)))
        for (juz in 1..Portion.HIZBS / Portion.HIZBS_IN_A_JUZ) {
            val span = assertIs<Span>(quran.span(Portion.Juz(juz)), "juz $juz")
            assertEquals(Span(hizbs[2 * juz - 2].first, hizbs[2 * juz - 1].last), span)
        }
        assertNull(quran.span(Portion.Juz(31)))
        for (surah in 1..114) {
            assertEquals(Span(Ayah(surah, 1), Ayah(surah, quran.ayahsIn(surah))), quran.span(Portion.Surah(surah)))
        }
        assertNull(quran.span(Portion.Surah(115)))
        // The design's own example (M4): «الحزب ٣: البقرة ١٤٢ إلى ٢٠٢», «الجزء ٢: البقرة ١٤٢ إلى ٢٥٢».
        assertEquals(Span(Ayah(2, 142), Ayah(2, 202)), quran.span(Portion.Hizb(3)))
        assertEquals(Span(Ayah(2, 142), Ayah(2, 252)), quran.span(Portion.Juz(2)))
    }

    @Test
    fun `the next ayah walks the whole Quran and the previous one walks it back`() {
        var state = start(TrackingRange.Anywhere, Mode.ByHand, automatic = null)
        fun act(act: Act, mark: Int): TrackingOutcome =
            state.decide(TrackingEvent.Acted(Mark("press-$mark"), act, now), quran).also { state = it.state }
        var presses = 0
        assertIs<TrackingOutcome.Done>(act(Act.GoTo(Ayah(1, 1)), presses++))
        for (ayah in quran.ayahs.drop(1)) {
            assertIs<TrackingOutcome.Done>(act(Act.Next(checkNotNull(state.followed.place).ayah), presses++))
            assertEquals(Place(ayah), state.forListeners().place)
        }
        assertEquals(
            TrackingRefusal.NoSuchPlace,
            assertIs<TrackingOutcome.Refused>(act(Act.Next(Ayah(114, 6)), presses++)).why,
        )
        for (ayah in quran.ayahs.reversed().drop(1)) {
            assertIs<TrackingOutcome.Done>(act(Act.Previous(checkNotNull(state.followed.place).ayah), presses++))
            assertEquals(Place(ayah), state.forListeners().place)
        }
        assertEquals(
            TrackingRefusal.NoSuchPlace,
            assertIs<TrackingOutcome.Refused>(act(Act.Previous(Ayah(1, 1)), presses)).why,
        )
    }

    @Test
    fun `every word of the Quran is shown when it is locked on and a word past an ayah's end never is`() {
        var state = start(TrackingRange.Anywhere, Mode.Open)
        var number = 0L
        var shown = 0
        for (ayah in quran.ayahs) {
            val words = quran.wordsIn(ayah)
            for (word in 1..words) {
                // Each is the next word after the one before it, so it follows on at the lower bar.
                state = state.locked(number++, ayah, word, confidence = if (shown == 0) 1.0 else 0.6)
                assertEquals(ListenerSees(Place(ayah, word), Head.Following), state.forListeners())
                shown++
            }
            for (missing in listOf(words + 1, 0)) {
                state = state.locked(number++, ayah, missing, confidence = 1.0)
                assertEquals(
                    ListenerSees(Place(ayah, words), Head.Unsure),
                    state.forListeners(),
                    "$ayah, word $missing",
                )
            }
        }
        assertEquals(quran.ayahs.sumOf { quran.wordsIn(it) }, shown)
    }

    /** The tests' own numbers for a run, measured nowhere. */
    private val byItsRun = numbers.copy(followsAhead = 8, run = RunNumbers(0.1, words = 3, elsewhere = 4))

    @Test
    fun `what reads the same elsewhere is what another count of it gives`() {
        // Every row of one word has a name, then every row of two by its first part's name and its last word, and so on
        // until no row is there twice. The rules sort the places instead.
        val letters = quran.texts.values.flatten().map { word ->
            word.filter { it.isLetter() && it !in "\u0621\u0622\u0623\u0625\u0627\u0671\u0640" }
                .replace('\u0624', '\u0648').replace('\u0626', '\u064A')
                .replace('\u0649', '\u064A').replace('\u0629', '\u0647')
                .filter { it in '\u0628'..'\u064A' }
        }
        val counted = IntArray(letters.size)
        var rows: List<Any?> = letters
        var length = 1
        while (true) {
            val times = rows.filterNotNull().groupingBy { it }.eachCount()
            val again = rows.map { row -> row != null && times.getValue(row) > 1 }
            if (again.none { it }) break
            again.forEachIndexed { at, twice -> if (twice) counted[at] = length }
            val names = times.keys.withIndex().associate { it.value to it.index }
            rows = letters.indices.map { at ->
                if (at > 0 && again[at - 1]) names[rows[at - 1]] to letters[at] else null
            }
            length++
        }
        assertEquals(counted.toList(), quran.alike.toList())
        assertTrue(counted.max() >= 5, "some places read alike for many words")
    }

    @Test
    fun `the whole Quran said unsurely is followed ayah by ayah but for those of one word`() {
        var state = start(TrackingRange.Anywhere, Mode.Open, byItsRun)
        state = state.decide(TrackingEvent.Acted(Mark("here"), Act.GoTo(Ayah(1, 1)), now), quran).state
        var number = 0L
        // From the Quran's first word: 1:2 stands word for word in other surahs too, and is known by coming after 1:1.
        val passed = quran.ayahs.filter { ayah ->
            for (word in 1..quran.wordsIn(ayah)) state = state.locked(number++, ayah, word, confidence = 0.2)
            state.forListeners().place?.ayah != ayah
        }
        assertEquals(quran.ayahs.filter { quran.wordsIn(it) == 1 }, passed)
    }

    @Test
    fun `an engine in the wrong one of two places that read alike moves nothing for as long as they do`() {
        // Every row of the Quran's words that is read the same at another place, said unsurely where the wheel is not.
        val places = quran.ayahs.flatMap { ayah -> (1..quran.wordsIn(ayah)).map { ayah to it } }
        val far = Ayah(114, 6)
        for (last in places.indices) {
            val same = quran.alike[last]
            if (same < 4 || places.getOrNull(last + 1)?.let { quran.alike[last + 1] == same + 1 } == true) continue
            if (last >= places.size - 40) continue
            var state = start(TrackingRange.Anywhere, Mode.Open, byItsRun)
            state = state.decide(TrackingEvent.Acted(Mark("here"), Act.GoTo(far), now), quran).state
            (last - same + 1..last).forEachIndexed { number, at ->
                val (ayah, word) = places[at]
                state = state.locked(number.toLong(), ayah, word, confidence = 0.2)
                assertEquals(far, state.forListeners().place?.ayah, "$same words up to ${places[last]}")
            }
        }
    }

    @Test
    fun `locked to each hizb in turn the wheel never leaves it`() {
        for (hizb in 1..Portion.HIZBS) {
            val range = TrackingRange.Of(Portion.Hizb(hizb))
            val span = checkNotNull(quran.span(range.portion))
            var state = start(range, Mode.Locked)
            state = state.locked(0, span.last, 1, confidence = 1.0)
            assertEquals(Place(span.last, 1), state.forListeners().place)
            val outside = listOfNotNull(quran.after(span.last), quran.before(span.first))
            outside.forEachIndexed { index, ayah ->
                val outcome = state.decide(
                    TrackingEvent.Heard(
                        0,
                        index + 1L,
                        Hearing(EngineState.Locked, listOf(Candidate(ayah, 1, 1.0))),
                        now,
                    ),
                    quran,
                )
                state = outcome.state
                assertEquals(ListenerSees(Place(span.last, 1), Head.Unsure), state.forListeners(), "hizb $hizb, $ayah")
                assertEquals(
                    listOf<TrackingNotice>(TrackingNotice.HeardOutside(ayah, stayedOn = span.last)),
                    outcome.tell.map { it.what }.filterIsInstance<TrackingNotice.HeardOutside>(),
                )
            }
        }
    }
}

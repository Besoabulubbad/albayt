package app.albayt.core.tracking

import app.albayt.core.live.Ayah
import app.albayt.core.live.Portion
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

/**
 * "A run of words" (docs/specs/tracking-rules.md) case by case: words of which none is sure, that read on. The
 * promises over every sequence are in [TrackingPromisesTest], which counts every run for itself.
 */
class RunRulesTest {

    /**
     * Two surahs of four ayahs of 6, 5, 2 and 1 words, and of 6, 5, 6 and 6. The first four words of 2:1 are read the
     * same as the first four of 1:1, and no others are read the same as any.
     */
    private val quran = Shape(
        words = listOf(listOf(6, 5, 2, 1), listOf(6, 5, 6, 6)),
        hizbs = listOf(Span(Ayah(1, 1), Ayah(1, 4)), Span(Ayah(2, 1), Ayah(2, 4))),
        read = List(37) { if (it in FIRST_OF_TWO until FIRST_OF_TWO + 4) it - FIRST_OF_TWO else it },
    )

    /** THE TESTS' OWN, measured nowhere: three words of the ayah, and four more than elsewhere. */
    private val asked = RunNumbers(confidence = HEARD, words = 3, elsewhere = 4)
    private val numbers = testNumbers(followsAhead = 5, followsBack = 2, jumpLocks = 2)
        .copy(newAyahLocks = 2, newAyahConfidence = NEAR_ENOUGH, run = asked)

    private fun drive(numbers: TrackingNumbers = this.numbers, range: TrackingRange = TrackingRange.Anywhere) =
        Drive(opened(range, numbers, quran = quran), quran)

    /** Words [words] of an ayah, one report each, none of them sure. */
    private fun Drive.faintly(surah: Int, ayah: Int, words: Iterable<Int>, confidence: Double = 0.2) =
        words.forEach { hear(locked(surah, ayah, it, confidence)) }

    /** The wheel on [ayah], put there by a person: no run yet. */
    private fun putAt(ayah: Ayah, numbers: TrackingNumbers = this.numbers) =
        drive(numbers).also { it.act(Act.GoTo(ayah)) }

    @Test
    fun `the next ayah comes when enough of its own words are named though none is sure`() {
        val drive = putAt(Ayah(2, 1))
        drive.faintly(2, 1, 4..6)
        drive.faintly(2, 2, 1..2)
        assertEquals(ListenerSees(Place(Ayah(2, 1), 6), Head.Unsure), drive.listener, "five words, two of them its own")
        drive.faintly(2, 2, 3..3)
        assertEquals(ListenerSees(Place(Ayah(2, 2), 3), Head.Following), drive.listener)
        assertEquals(0.2, drive.runner.confidence, "what the engine said, and not a sureness made up")
    }

    @Test
    fun `without numbers for a run only sure words move the wheel and none is kept`() {
        val drive = putAt(Ayah(2, 1), numbers.copy(run = null))
        drive.faintly(2, 2, 1..5)
        assertEquals(ListenerSees(Place(Ayah(2, 1)), Head.Unsure), drive.listener)
        assertNull(drive.state.followed.run)
    }

    @Test
    fun `sure words are proof as before and wait for no run`() {
        val drive = putAt(Ayah(2, 1))
        repeat(2) { drive.hear(locked(2, 2, it + 1, NEAR_ENOUGH)) }
        assertEquals(ListenerSees(Place(Ayah(2, 2), 2), Head.Following), drive.listener, "two words, both sure")
    }

    @Test
    fun `a word said again and a word back count for nothing and break nothing`() {
        val drive = putAt(Ayah(2, 1))
        drive.faintly(2, 2, listOf(1, 1, 1, 2, 1, 2, 2))
        assertEquals(Run(Ayah(2, 2), 2, words = 2, own = 2, unbroken = 2, borne = true), drive.state.followed.run)
        assertEquals(Place(Ayah(2, 1)), drive.place, "seven reports and two words")
        drive.faintly(2, 2, 3..3)
        assertEquals(Place(Ayah(2, 2), 3), drive.place)
    }

    @Test
    fun `a word heard badly and then well counts once`() {
        val drive = putAt(Ayah(2, 1))
        drive.faintly(2, 2, 1..1, confidence = UNHEARD)
        assertEquals(Run(Ayah(2, 2), 1, words = 0, own = 0, unbroken = 0, borne = false), drive.state.followed.run)
        drive.faintly(2, 2, listOf(1, 1))
        assertEquals(Run(Ayah(2, 2), 1, words = 1, own = 1, unbroken = 1, borne = true), drive.state.followed.run)
    }

    @Test
    fun `the words right after one another are counted up to the last that was left out or heard badly`() {
        val drive = putAt(Ayah(2, 1))
        fun unbroken() = drive.state.followed.run?.unbroken
        drive.faintly(2, 2, 1..3)
        assertEquals(3, unbroken())
        drive.faintly(2, 2, 5..5)
        assertEquals(1, unbroken(), "the fourth was left out")
        drive.faintly(2, 3, 1..1, confidence = UNHEARD)
        drive.faintly(2, 3, 1..1)
        assertEquals(2, unbroken(), "into the next ayah, and the word heard badly was then heard well")
        drive.faintly(2, 3, 2..2, confidence = UNHEARD)
        drive.faintly(2, 3, 3..3)
        assertEquals(1, unbroken(), "the second was never heard well")
        assertEquals(6, drive.state.followed.run?.words)
    }

    @Test
    fun `a refrain said again is not taken for the next one`() {
        // Four ayahs of four words, the first and the third the same, as the refrains of الرحمن are.
        val refrains = Shape(
            words = listOf(listOf(4, 4, 4, 4), listOf(1)),
            hizbs = emptyList(),
            read = listOf(0, 1, 2, 3, 4, 5, 6, 7, 0, 1, 2, 3, 8, 9, 10, 11, 12),
        )
        val near = numbers.copy(followsAhead = 8)

        // The wheel follows him to the end of the first: its last word is heard surely.
        fun begun() = Drive(opened(TrackingRange.Anywhere, near, quran = refrains), refrains).also {
            it.act(Act.GoTo(Ayah(1, 1)))
            it.faintly(1, 1, 1..3)
            assertEquals(Place(Ayah(1, 1)), it.place, "a refrain alone does not say which of the two it is")
            it.hear(locked(1, 1, 4, 1.0))
        }
        val again = begun()
        again.faintly(1, 2, 1..1)
        again.faintly(1, 3, 1..4)
        assertEquals(Place(Ayah(1, 1), 4), again.place, "a word of the second, and then the first said again")
        again.faintly(1, 2, 1..3)
        assertEquals(Place(Ayah(1, 2), 3), again.place, "and he goes on")
        val on = begun()
        on.faintly(1, 2, 1..4)
        on.faintly(1, 3, 1..3)
        assertEquals(Place(Ayah(1, 3), 3), on.place, "he read the second whole, and came to the third")
        val passed = begun()
        passed.faintly(1, 2, 1..1)
        passed.faintly(1, 3, 1..4)
        passed.faintly(1, 4, 1..3)
        assertEquals(Place(Ayah(1, 4), 3), passed.place, "what comes after tells the two apart")
    }

    @Test
    fun `words left out are not counted and break nothing`() {
        val drive = putAt(Ayah(2, 1))
        drive.faintly(2, 2, listOf(1, 3))
        assertEquals(Place(Ayah(2, 1)), drive.place, "the third word, and only the second that was named")
        drive.faintly(2, 2, 5..5)
        assertEquals(Place(Ayah(2, 2), 5), drive.place)
    }

    @Test
    fun `ordinary talk goes on from word to word and proves nothing`() {
        val drive = putAt(Ayah(2, 1))
        for (ayah in 2..4) drive.faintly(2, ayah, 1..quran.wordsIn(Ayah(2, ayah)), confidence = UNHEARD)
        assertEquals(ListenerSees(Place(Ayah(2, 1)), Head.Unsure), drive.listener)
        assertEquals(0, drive.state.followed.run?.words)
    }

    @Test
    fun `a word heard badly is passed over and cannot itself be the one that is taken`() {
        val drive = putAt(Ayah(2, 1))
        drive.faintly(2, 2, 1..2)
        drive.faintly(2, 2, 3..3, confidence = UNHEARD)
        assertEquals(Place(Ayah(2, 1)), drive.place)
        drive.faintly(2, 2, 4..4)
        assertEquals(Place(Ayah(2, 2), 4), drive.place, "the third that was heard")
        drive.faintly(2, 2, 5..5, confidence = UNHEARD)
        assertEquals(ListenerSees(Place(Ayah(2, 2), 4), Head.Unsure), drive.listener, "three heard, and not this one")
    }

    @Test
    fun `lost and every other report that names no place leave the run as it was`() {
        val drive = putAt(Ayah(2, 1))
        drive.faintly(2, 2, 1..1)
        drive.hear(LOST)
        assertEquals(Head.Stopped, drive.head)
        drive.faintly(2, 2, 2..2)
        drive.hear(ACQUIRING)
        drive.hear(ambiguous(candidate(1, 1, 1), candidate(2, 1, 1)))
        drive.hear(locked(9, 9, 9))
        drive.hear(Hearing(EngineState.Locked))
        drive.pass(30.seconds)
        drive.faintly(2, 2, 3..3)
        assertEquals(ListenerSees(Place(Ayah(2, 2), 3), Head.Following), drive.listener)
    }

    @Test
    fun `a short ayah needs all of its words and one word is never proof`() {
        val drive = putAt(Ayah(1, 2))
        drive.faintly(1, 2, 3..5)
        drive.faintly(1, 3, 1..1)
        assertEquals(Place(Ayah(1, 2), 5), drive.place)
        drive.faintly(1, 3, 2..2)
        assertEquals(Place(Ayah(1, 3), 2), drive.place, "both of its two")
        drive.faintly(1, 4, 1..1)
        assertEquals(Place(Ayah(1, 3), 2), drive.place, "the only one it has")
    }

    @Test
    fun `a place elsewhere needs more words than the next ayah`() {
        val drive = putAt(Ayah(1, 1))
        drive.faintly(2, 3, 1..3)
        assertEquals(ListenerSees(Place(Ayah(1, 1)), Head.Unsure), drive.listener)
        drive.faintly(2, 3, 4..4)
        assertEquals(ListenerSees(Place(Ayah(2, 3), 4), Head.Following), drive.listener)
    }

    @Test
    fun `the first place of a live is a place elsewhere`() {
        val drive = drive()
        drive.faintly(2, 3, 1..3)
        assertNull(drive.place)
        drive.faintly(2, 3, 4..4)
        assertEquals(Place(Ayah(2, 3), 4), drive.place)
    }

    @Test
    fun `where two places read alike the wheel waits until they no longer do`() {
        assertEquals(listOf(1, 2, 3, 4, 0, 0), (1..6).map { quran.alike(Ayah(2, 1), it) })
        val drive = putAt(Ayah(1, 1))
        drive.faintly(2, 1, 1..4)
        assertEquals(Place(Ayah(1, 1)), drive.place, "four words, and all four are read the same in 1:1")
        drive.faintly(2, 1, 5..5)
        assertEquals(Place(Ayah(2, 1), 5), drive.place, "the fifth is in no other place")
    }

    @Test
    fun `elsewhere the whole run is longer than what reads the same by as many words as are asked`() {
        val short = putAt(Ayah(2, 4))
        short.faintly(1, 3, 1..2)
        short.faintly(1, 4, 1..1)
        short.faintly(2, 1, 1..4)
        assertEquals(7, short.state.followed.run?.unbroken)
        assertEquals(Place(Ayah(2, 4)), short.place, "seven words in a row, and four of them are read the same in 1:1")
        short.faintly(2, 1, 5..5)
        assertEquals(Place(Ayah(2, 1), 5), short.place, "the fifth is in no other place")
        val long = putAt(Ayah(2, 4))
        long.faintly(1, 2, 5..5)
        long.faintly(1, 3, 1..2)
        long.faintly(1, 4, 1..1)
        long.faintly(2, 1, 1..2)
        assertEquals(Place(Ayah(2, 4)), long.place)
        long.faintly(2, 1, 3..3)
        assertEquals(Place(Ayah(2, 1), 3), long.place, "seven words, four more than the three that are read the same")
    }

    @Test
    fun `an engine in the wrong one of two places that read alike never moves the wheel`() {
        val drive = putAt(Ayah(2, 3))
        drive.faintly(1, 1, 1..4)
        drive.faintly(2, 1, 5..6)
        assertEquals(Place(Ayah(2, 3)), drive.place, "it named the twin, and then where he was: another run")
        drive.faintly(2, 2, 1..2)
        assertEquals(Place(Ayah(2, 3)), drive.place, "four words of this run, two of them of this ayah")
        drive.faintly(2, 2, 3..3)
        assertEquals(Place(Ayah(2, 2), 3), drive.place)
    }

    @Test
    fun `a lock anywhere else begins another run`() {
        val drive = putAt(Ayah(2, 1))
        drive.faintly(2, 2, 1..2)
        drive.hear(locked(1, 2, 1, 0.2))
        drive.faintly(2, 2, 3..4)
        assertEquals(Place(Ayah(2, 1)), drive.place, "two and two, and not four")
        drive.faintly(2, 2, 5..5)
        assertEquals(Place(Ayah(2, 2), 5), drive.place)
    }

    @Test
    fun `in locked a run that leads outside the range moves nothing and is told to those who run it`() {
        val drive = drive(range = TrackingRange.Of(Portion.Surah(1)))
        drive.act(Act.GoTo(Ayah(1, 2)))
        drive.faintly(2, 3, 1..6)
        assertEquals(ListenerSees(Place(Ayah(1, 2)), Head.Unsure), drive.listener)
        assertEquals(Ayah(2, 3), drive.runner.heardOutside)
    }

    @Test
    fun `while a person's word holds a run of words moves the wheel only on from the ayah they put`() {
        val put = Ayah(2, 2)
        val cameTo = quran.ayahs.filter { ayah ->
            // The place the live began with, and then their correction of it: a beginning holds nothing back.
            val drive = putAt(Ayah(1, 3)).also { it.act(Act.GoTo(put)) }
            drive.faintly(ayah.surah, ayah.ayah, 1..quran.wordsIn(ayah))
            drive.place?.ayah == ayah
        }
        assertEquals(listOf(put, Ayah(2, 3)), cameTo, "never back over their word, and never to another place")
    }

    @Test
    fun `whatever a person does a break and a new beginning of the engine end the run`() {
        val ends = listOf<(Drive) -> Unit>(
            { it.act(Act.Here(Ayah(2, 1))) },
            { it.act(Act.SetMode(Mode.Open)) },
            { it.act(Act.SetRange(TrackingRange.Of(Portion.Surah(2)), tellOutside = true)) },
            { it.send(TrackingEvent.Listening(Mark("again"), it.now)) },
            {
                it.recitation(false)
                it.recitation(true)
            },
        )
        ends.forEachIndexed { index, end ->
            val drive = putAt(Ayah(2, 1))
            drive.faintly(2, 2, 1..2)
            end(drive)
            assertNull(drive.state.followed.run, "end $index")
            drive.faintly(2, 2, 3..4)
            assertEquals(Ayah(2, 1), drive.place?.ayah, "end $index: two words since, and not four")
        }
    }

    @Test
    fun `the numbers of a run refuse one word no confidence and a place elsewhere that needs no more`() {
        assertFailsWith<IllegalArgumentException> { RunNumbers(confidence = 0.0, words = 3, elsewhere = 4) }
        assertFailsWith<IllegalArgumentException> { RunNumbers(confidence = 1.1, words = 3, elsewhere = 4) }
        assertFailsWith<IllegalArgumentException> { RunNumbers(HEARD, words = 1, elsewhere = 4) }
        assertFailsWith<IllegalArgumentException> { RunNumbers(HEARD, words = 3, elsewhere = 3) }
    }

    // What reads the same at another place.

    @Test
    fun `words read the same whatever their marks hamzas and alefs`() {
        // Words of the test's own, no verse: "a house of stone", written twice with other marks and another alef.
        val plain = listOf("\u0628\u064A\u062A", "\u062D\u062C\u0627\u0631\u0629")
        val stone = "\u062D\u0650\u062C\u064E\u0670\u0631\u064E\u0629\u064D\u06DA"
        val marked = listOf("\u0628\u064E\u064A\u0652\u062A\u064C", stone)
        val other = "\u0634\u062C\u0631"
        assertEquals(listOf(1, 2, 0, 1, 2), wordsReadAlike(plain + other + marked).toList())
        val hamzas = listOf("\u0645\u0624\u062A\u0645\u0631", other, "\u0645\u0648\u062A\u0645\u0631")
        assertEquals(listOf(1, 0, 1), wordsReadAlike(hamzas).toList())
        assertEquals(emptyList(), wordsReadAlike(emptyList()).toList())
        assertEquals(listOf(0), wordsReadAlike(plain.take(1)).toList())
    }

    @Test
    fun `what reads the same is what looking at every other word finds`() {
        val letters = "\u0628\u062A\u062B\u062C\u062D\u062E\u062F\u0631"
        repeat(SHAPES) { seed ->
            val random = Random(seed)
            val length = random.nextInt(2, 120)
            val kinds = random.nextInt(1, letters.length + 1)
            val shape = Shape(listOf(listOf(length)), emptyList(), read = List(length) { random.nextInt(kinds) })
            val expected = (1..length).map { shape.alike(Ayah(1, 1), it) }
            assertEquals(expected, wordsReadAlike(shape.read.map { letters[it].toString() }).toList(), "seed $seed")
        }
    }

    private companion object {
        /** A word less sure than this counts for nothing. */
        const val HEARD = 0.1
        const val UNHEARD = 0.05

        /** The number of words before 2:1. */
        const val FIRST_OF_TWO = 14
        const val SHAPES = 200
    }
}

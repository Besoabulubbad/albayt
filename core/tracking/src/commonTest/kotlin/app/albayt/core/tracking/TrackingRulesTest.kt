package app.albayt.core.tracking

import app.albayt.core.live.Ayah
import app.albayt.core.live.Portion
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/** Each rule of docs/specs/tracking-rules.md on its own, over [TINY]. The promises as properties are beside it. */
@Suppress("LargeClass") // one test for each rule
class TrackingRulesTest {

    // How it begins.

    @Test
    fun `with no numbers a live is by hand and shows no place`() {
        val opening = assertIs<TrackingOpening.Opened>(startTracking(MIDDLE, TINY, START))
        assertEquals(Mode.ByHand, opening.state.mode)
        assertEquals(ListenerSees(place = null, head = Head.ByHand), opening.state.forListeners())
        assertTrue(opening.tell.isEmpty(), "no engine is told anything")
        assertFalse(opening.state.forThoseWhoRun().automatic)
    }

    @Test
    fun `with numbers a live begins locked to its range and the engine is told to listen`() {
        val opening = assertIs<TrackingOpening.Opened>(startTracking(MIDDLE, TINY, START, testNumbers()))
        assertEquals(Mode.Locked, opening.state.mode)
        assertEquals(Span(Ayah(2, 1), Ayah(2, 3)), opening.state.span)
        assertEquals(ListenerSees(place = null, head = Head.Finding), opening.state.forListeners())
        assertEquals(listOf(TrackingTell(Told.TheEngine, TrackingNotice.ResumeFrom(0, null))), opening.tell)
    }

    @Test
    fun `a range that is not in the Quran and an automatic mode with no numbers are refused`() {
        fun refusal(range: TrackingRange, mode: Mode = Mode.ByHand) =
            assertIs<TrackingOpening.Refused>(startTracking(range, TINY, START, mode = mode)).why
        assertEquals(TrackingRefusal.NoSuchPlace, refusal(TrackingRange.Of(Portion.Surah(4))))
        assertEquals(TrackingRefusal.NoSuchPlace, refusal(TrackingRange.Of(Portion.Hizb(3))))
        assertEquals(TrackingRefusal.NoSuchPlace, refusal(TrackingRange.Of(Portion.Juz(2))))
        assertEquals(
            TrackingRefusal.NoSuchPlace,
            refusal(TrackingRange.Of(Portion.Range(Ayah(2, 2), Ayah(2, 1)))),
            "a range that runs backwards",
        )
        assertEquals(TrackingRefusal.NotSwitchedOn, refusal(MIDDLE, Mode.Locked))
        assertEquals(TrackingRefusal.NotSwitchedOn, refusal(MIDDLE, Mode.Open))
    }

    @Test
    fun `a portion is the ayahs the Quran's own counts give it`() {
        assertEquals(Span(Ayah(2, 2), Ayah(3, 1)), TINY.span(Portion.Hizb(2)))
        assertEquals(Span(Ayah(1, 1), Ayah(3, 1)), TINY.span(Portion.Juz(1)), "a juz is two hizbs")
        assertEquals(Span(Ayah(1, 1), Ayah(1, 2)), TINY.span(Portion.Surah(1)))
        assertEquals(Span(Ayah(1, 2), Ayah(2, 2)), TINY.span(Portion.Range(Ayah(1, 2), Ayah(2, 2))))
        assertNull(TINY.span(Portion.Range(Ayah(1, 2), Ayah(2, 4))), "2:4 is not an ayah")
        assertNull(TINY.span(Portion.Surah(0)))
        assertNull(opened(TrackingRange.Anywhere).span)
    }

    @Test
    fun `the numbers refuse a jump that needs no more than the next word`() {
        assertFailsWith<IllegalArgumentException> { testNumbers(followsConfidence = 0.8, jumpConfidence = 0.8) }
        assertFailsWith<IllegalArgumentException> { testNumbers(followsConfidence = 0.9, jumpConfidence = 0.8) }
        assertFailsWith<IllegalArgumentException> { testNumbers(followsAhead = 0) }
        assertFailsWith<IllegalArgumentException> { testNumbers(jumpLocks = 0) }
        testNumbers(followsConfidence = 0.8, jumpConfidence = 0.8, jumpLocks = 2)
    }

    // What the engine says, state by state.

    @Test
    fun `a lock inside the range is shown with its word and the head follows`() {
        val drive = Drive(opened())
        drive.hear(locked(2, 2, 3))
        assertEquals(ListenerSees(Place(Ayah(2, 2), 3), Head.Following), drive.listener)
        assertEquals(listOf<TrackingNotice>(TrackingNotice.Shows(drive.listener)), drive.toldTo(Told.Everyone))
        assertEquals(SURE, drive.runner.confidence)
    }

    @Test
    fun `acquiring ambiguous and lost each say so and never move the place`() {
        val drive = Drive(opened())
        drive.hear(locked(2, 2, 1))
        val place = drive.place
        drive.hear(ACQUIRING)
        assertEquals(ListenerSees(place, Head.Finding), drive.listener)
        drive.hear(ambiguous(candidate(2, 3, 1), candidate(2, 1, 1)))
        assertEquals(ListenerSees(place, Head.Unsure), drive.listener)
        drive.hear(LOST)
        assertEquals(ListenerSees(place, Head.Stopped), drive.listener)
        assertTrue(drive.runner.lost, "«ضعها يدويًا» is offered")
        assertNull(drive.runner.confidence)
        drive.hear(locked(2, 2, 2))
        assertEquals(ListenerSees(Place(Ayah(2, 2), 2), Head.Following), drive.listener)
    }

    @Test
    fun `an engine that began and named no place yet is finding it and has not lost it`() {
        val drive = Drive(opened())
        drive.hear(LOST)
        assertEquals(Head.Finding, drive.head, "at the start of a live")
        drive.hear(locked(2, 2, 1))
        drive.hear(LOST)
        assertEquals(Head.Stopped, drive.head)
        // A person puts the ayah, and the engine begins again there, in the middle of it.
        drive.act(Act.Here(Ayah(2, 3)))
        drive.hear(LOST)
        assertEquals(ListenerSees(Place(Ayah(2, 3)), Head.Finding), drive.listener)
        assertFalse(drive.runner.lost, "nobody is told that it stopped")
        drive.hear(ACQUIRING)
        drive.hear(locked(9, 99, 1))
        drive.hear(LOST)
        assertEquals(Head.Finding, drive.head, "a place that is not in the Quran is none")
        drive.hear(ambiguous(candidate(2, 3, 1), candidate(2, 1, 1)))
        drive.hear(LOST)
        assertEquals(ListenerSees(Place(Ayah(2, 3)), Head.Stopped), drive.listener)
    }

    @Test
    fun `the next words are taken at the lower bar and a jump is not`() {
        val drive = Drive(opened())
        drive.hear(locked(2, 1, 1))
        drive.hear(locked(2, 1, 2, NEAR_ENOUGH))
        assertEquals(Place(Ayah(2, 1), 2), drive.place, "the next word")
        drive.hear(locked(2, 2, 2, NEAR_ENOUGH))
        assertEquals(Place(Ayah(2, 2), 2), drive.place, "two words on, into the next ayah")
        drive.hear(locked(2, 2, 1, NEAR_ENOUGH))
        assertEquals(Place(Ayah(2, 2), 1), drive.place, "one word back: a word said again")
        drive.hear(locked(2, 2, 4, NEAR_ENOUGH))
        assertEquals(Place(Ayah(2, 2), 1), drive.place, "three words on is a jump, and needs a jump's confidence")
        assertEquals(Head.Unsure, drive.head)
        drive.hear(locked(2, 2, 4, SURE))
        assertEquals(Place(Ayah(2, 2), 4), drive.place)
        drive.hear(locked(2, 2, 2, SURE))
        assertEquals(Place(Ayah(2, 2), 2), drive.place, "two words back is a jump too, and proven")
    }

    @Test
    fun `where a new ayah needs two locks its first word alone never moves the wheel and says nothing of it`() {
        val drive = Drive(opened(automatic = testNumbers().copy(newAyahLocks = 2, newAyahConfidence = NEAR_ENOUGH)))
        repeat(2) { drive.hear(locked(2, 1, it + 1)) }
        drive.hear(locked(2, 2, 1))
        assertEquals(ListenerSees(Place(Ayah(2, 1), 2), Head.Following), drive.listener, "it may be a guess")
        drive.hear(locked(2, 2, 2, FAINT))
        assertEquals(ListenerSees(Place(Ayah(2, 1), 2), Head.Unsure), drive.listener, "it was: he stopped to talk")
        drive.hear(locked(2, 2, 1))
        drive.hear(locked(2, 2, 2))
        assertEquals(ListenerSees(Place(Ayah(2, 2), 2), Head.Following), drive.listener, "and then he went on")
    }

    @Test
    fun `a word said again is no second word`() {
        // As the engine spoke when a reciter stopped to talk (docs/research/verse-tracking.md): the next ayah's first
        // word, and the same word again three seconds later.
        val numbers = testNumbers(jumpLocks = 2).copy(newAyahLocks = 2, newAyahConfidence = NEAR_ENOUGH)
        val drive = Drive(opened(automatic = numbers))
        repeat(3) { drive.hear(locked(2, 1, 1)) }
        assertNull(drive.place, "the first place too is proven by two words")
        drive.hear(locked(2, 1, 2))
        repeat(3) { drive.hear(locked(2, 2, 1)) }
        assertEquals(ListenerSees(Place(Ayah(2, 1), 2), Head.Following), drive.listener, "he is talking")
        drive.hear(locked(2, 2, 2))
        assertEquals(Place(Ayah(2, 2), 2), drive.place, "he went on")
    }

    @Test
    fun `a first lock on a new ayah is no half of a jump`() {
        val drive = Drive(
            opened(automatic = testNumbers(jumpLocks = 2).copy(newAyahLocks = 2, newAyahConfidence = NEAR_ENOUGH)),
        )
        repeat(2) { drive.hear(locked(2, 1, it + 1)) }
        drive.hear(locked(2, 2, 1, NEAR_ENOUGH))
        drive.hear(locked(2, 2, 3, SURE))
        assertEquals(Ayah(2, 1), drive.place?.ayah, "one lock sure enough for a jump, and one that is not")
    }

    @Test
    fun `a lock too faint to follow on holds the place and the head says so`() {
        val drive = Drive(opened())
        drive.hear(locked(2, 1, 1))
        drive.hear(locked(2, 1, 2, FAINT))
        assertEquals(ListenerSees(Place(Ayah(2, 1), 1), Head.Unsure), drive.listener)
        drive.hear(locked(2, 1, 1, FAINT))
        assertEquals(Head.Unsure, drive.head, "nor does a faint lock on the shown word say it follows")
    }

    @Test
    fun `the first place is a jump and needs a jump's evidence`() {
        val drive = Drive(opened())
        drive.hear(locked(2, 1, 1, NEAR_ENOUGH))
        assertEquals(ListenerSees(null, Head.Unsure), drive.listener)
        drive.hear(locked(2, 1, 1, SURE))
        assertEquals(Place(Ayah(2, 1), 1), drive.place)
    }

    @Test
    fun `a jump is taken when enough locks in a row agree on it`() {
        val drive = Drive(opened(automatic = testNumbers(jumpLocks = 3)))
        drive.hear(locked(2, 1, 1))
        drive.hear(locked(2, 1, 2))
        assertNull(drive.place, "two of three")
        assertEquals(Pending(Ayah(2, 1), 2, 2, SURE), drive.state.followed.pending)
        drive.hear(locked(2, 2, 1))
        assertEquals(Place(Ayah(2, 2), 1), drive.place, "the third follows on from the second")

        drive.hear(locked(2, 3, 1))
        assertEquals(Place(Ayah(2, 2), 1), drive.place, "four words on: a jump, one of three")
        drive.hear(ambiguous(candidate(2, 3, 1), candidate(2, 1, 1)))
        drive.hear(locked(2, 3, 1))
        drive.hear(locked(2, 3, 2))
        assertEquals(Place(Ayah(2, 2), 1), drive.place, "the row was broken: two of three again")
        drive.hear(locked(2, 1, 1))
        val another = Pending(Ayah(2, 1), 1, 1, SURE)
        assertEquals(another, drive.state.followed.pending, "a lock elsewhere starts another row")
        drive.hear(locked(2, 1, 1, NEAR_ENOUGH))
        assertNull(drive.state.followed.pending, "a lock below the jump's bar breaks the row")
        assertEquals(Place(Ayah(2, 2), 1), drive.place)
    }

    @Test
    fun `a place that is not in the Quran is never shown`() {
        val drive = Drive(opened(mode = Mode.Open))
        drive.hear(locked(2, 2, 1))
        val before = drive.listener.place
        for (missing in listOf(locked(2, 2, 5), locked(2, 2, 0), locked(2, 4, 1), locked(4, 1, 1), locked(0, 1, 1))) {
            drive.hear(missing)
            assertEquals(ListenerSees(before, Head.Unsure), drive.listener, "$missing")
        }
        drive.hear(Hearing(EngineState.Locked))
        assertEquals(ListenerSees(before, Head.Unsure), drive.listener, "a lock that names nothing")
        drive.hear(locked(2, 2, 2, Double.NaN))
        assertEquals(ListenerSees(before, Head.Unsure), drive.listener, "a confidence that is no number")
        drive.hear(ambiguous(candidate(2, 2, 9), candidate(5, 1, 1), candidate(2, 3, 1)))
        assertEquals(listOf(Ayah(2, 3)), drive.runner.candidates.map { it.ayah }, "nor offered")
    }

    @Test
    fun `a lock is the place the engine is surest of`() {
        val drive = Drive(opened(mode = Mode.Open))
        drive.hear(Hearing(EngineState.Locked, listOf(candidate(1, 1, 1, NEAR_ENOUGH), candidate(2, 2, 2, SURE))))
        assertEquals(Place(Ayah(2, 2), 2), drive.place)
    }

    // The range.

    @Test
    fun `in locked a lock outside the range never moves the wheel and tells those who run it once`() {
        val drive = Drive(opened())
        drive.hear(locked(2, 2, 4))
        drive.hear(locked(1, 1, 1))
        assertEquals(ListenerSees(Place(Ayah(2, 2), 4), Head.Unsure), drive.listener)
        assertEquals(
            listOf<TrackingNotice>(TrackingNotice.HeardOutside(Ayah(1, 1), stayedOn = Ayah(2, 2))),
            drive.toldTo(Told.ThoseWhoRun).filterIsInstance<TrackingNotice.HeardOutside>(),
        )
        assertEquals(Ayah(1, 1), drive.runner.heardOutside)
        drive.hear(locked(1, 1, 2))
        drive.hear(locked(1, 1, 3))
        assertEquals(1, drive.told.count { it.what is TrackingNotice.HeardOutside }, "its next words tell nobody again")
        drive.hear(locked(1, 2, 1))
        assertEquals(2, drive.told.count { it.what is TrackingNotice.HeardOutside }, "another ayah is another line")
        assertEquals(Place(Ayah(2, 2), 4), drive.place)
        assertTrue(drive.told.none { it.to == Told.Everyone && it.what is TrackingNotice.HeardOutside })

        drive.hear(locked(2, 3, 1))
        assertEquals(ListenerSees(Place(Ayah(2, 3), 1), Head.Following), drive.listener)
        assertNull(drive.runner.heardOutside, "the recitation is inside the range again")
    }

    @Test
    fun `with the switch off an ayah from outside the range is held without a word to anyone who runs it`() {
        val drive = Drive(opened(tellOutside = false))
        drive.hear(locked(2, 2, 4))
        drive.hear(locked(1, 1, 1))
        assertEquals(ListenerSees(Place(Ayah(2, 2), 4), Head.Unsure), drive.listener)
        assertNull(drive.runner.heardOutside)
        assertTrue(drive.told.none { it.what is TrackingNotice.HeardOutside })
    }

    @Test
    fun `in open the same lock is followed and with the range open locked follows anywhere`() {
        for (state in listOf(opened(mode = Mode.Open), opened(range = TrackingRange.Anywhere))) {
            val drive = Drive(state)
            drive.hear(locked(2, 2, 4))
            drive.hear(locked(1, 1, 1))
            assertEquals(ListenerSees(Place(Ayah(1, 1), 1), Head.Following), drive.listener)
            assertNull(drive.runner.heardOutside)
        }
    }

    @Test
    fun `the ayah heard outside the range can be gone to and no other`() {
        val drive = Drive(opened())
        drive.hear(locked(2, 2, 4))
        drive.hear(locked(1, 2, 1))
        drive.refused(drive.act(Act.GoToHeard(Ayah(1, 1))), TrackingRefusal.NotOffered)
        drive.done(drive.act(Act.GoToHeard(Ayah(1, 2))))
        assertEquals(ListenerSees(Place(Ayah(1, 2)), Head.Following), drive.listener)
        assertNull(drive.runner.heardOutside)
        drive.refused(drive.act(Act.GoToHeard(Ayah(1, 2))), TrackingRefusal.NotOffered)

        // The mode is still مقفل: what the engine hears there next is outside the range still. Of the ayah the
        // wheel is on there is nothing to tell; of the next one there is.
        drive.hear(locked(1, 2, 2))
        assertEquals(ListenerSees(Place(Ayah(1, 2)), Head.Unsure), drive.listener)
        assertNull(drive.runner.heardOutside)
        drive.hear(locked(1, 1, 3))
        assertEquals(Place(Ayah(1, 2)), drive.place)
        assertEquals(Ayah(1, 1), drive.runner.heardOutside)
    }

    // Two places that both fit.

    @Test
    fun `of two candidates the one inside the range is marked taken and listeners are shown neither`() {
        val drive = Drive(opened())
        drive.hear(locked(2, 1, 2))
        drive.hear(ambiguous(candidate(1, 1, 1, SURE), candidate(2, 2, 1, NEAR_ENOUGH)))
        assertEquals(ListenerSees(Place(Ayah(2, 1), 2), Head.Unsure), drive.listener)
        assertEquals(
            listOf(
                Offered(Ayah(2, 2), 1, NEAR_ENOUGH, inRange = true, taken = true),
                Offered(Ayah(1, 1), 1, SURE, inRange = false, taken = false),
            ),
            drive.runner.candidates,
        )
        assertEquals(listOf<TrackingNotice>(TrackingNotice.RunnersChanged), drive.toldTo(Told.ThoseWhoRun))
        drive.hear(locked(2, 2, 2))
        assertTrue(drive.runner.candidates.isEmpty(), "it became clear at the next word")
    }

    @Test
    fun `none is marked taken when two are inside the range or the mode is open`() {
        val two = ambiguous(candidate(2, 1, 1), candidate(2, 3, 1))
        val drive = Drive(opened())
        drive.hear(two)
        assertTrue(drive.runner.candidates.none { it.taken })
        val open = Drive(opened(mode = Mode.Open))
        open.hear(ambiguous(candidate(1, 1, 1), candidate(2, 3, 1)))
        assertTrue(open.runner.candidates.all { it.inRange && !it.taken })
    }

    @Test
    fun `a person chooses either candidate and only a candidate`() {
        for (chosen in listOf(Ayah(2, 2), Ayah(1, 1))) {
            val drive = Drive(opened())
            drive.hear(ambiguous(candidate(1, 1, 1), candidate(2, 2, 1)))
            drive.refused(drive.act(Act.Choose(Ayah(2, 3))), TrackingRefusal.NotOffered)
            drive.done(drive.act(Act.Choose(chosen)))
            assertEquals(ListenerSees(Place(chosen), Head.Following), drive.listener, "with no word: a person set it")
            assertTrue(drive.runner.candidates.isEmpty())
            drive.refused(drive.act(Act.Choose(chosen)), TrackingRefusal.NotOffered)
        }
    }

    // A person's acts.

    @Test
    fun `the next and the previous ayah cross a surah's end and stop at the Quran's`() {
        val drive = Drive(opened(automatic = null))
        drive.act(Act.GoTo(Ayah(2, 3)))
        drive.act(Act.Next(Ayah(2, 3)))
        assertEquals(Place(Ayah(3, 1)), drive.place)
        drive.refused(drive.act(Act.Next(Ayah(3, 1))), TrackingRefusal.NoSuchPlace)
        drive.act(Act.Previous(Ayah(2, 1)))
        assertEquals(Place(Ayah(1, 2)), drive.place)
        drive.refused(drive.act(Act.Previous(Ayah(1, 1))), TrackingRefusal.NoSuchPlace)
        drive.refused(drive.act(Act.Next(Ayah(7, 7))), TrackingRefusal.NoSuchPlace)
        drive.refused(drive.act(Act.GoTo(Ayah(2, 4))), TrackingRefusal.NoSuchPlace)
        drive.refused(drive.act(Act.Here(Ayah(0, 1))), TrackingRefusal.NoSuchPlace)
        drive.refused(drive.act(Act.PutByHand(Ayah(3, 2))), TrackingRefusal.NoSuchPlace)
        assertEquals(ListenerSees(Place(Ayah(1, 2)), Head.ByHand), drive.listener)
    }

    @Test
    fun `the next ayah is the one after what the person saw so a lock that got there first is not passed`() {
        val drive = Drive(opened())
        drive.hear(locked(2, 1, 2))
        drive.hear(locked(2, 2, 1))
        // The moderator pressed «التالية» while the wheel still showed 2:1.
        drive.done(drive.act(Act.Next(Ayah(2, 1))))
        assertEquals(Place(Ayah(2, 2)), drive.place)
    }

    @Test
    fun `a correction wins in every mode is not held to the range and tells the engine where to resume`() {
        for (mode in listOf(Mode.Locked, Mode.Open)) {
            val drive = Drive(opened(mode = mode))
            drive.hear(locked(2, 2, 3))
            drive.done(drive.act(Act.Here(Ayah(1, 2))))
            assertEquals(ListenerSees(Place(Ayah(1, 2)), Head.Following), drive.listener)
            assertEquals(SetBy.APerson, drive.state.followed.setBy)
            assertEquals(listOf<TrackingNotice>(TrackingNotice.ResumeFrom(1, Ayah(1, 2))), drive.toldTo(Told.TheEngine))
            assertEquals(1, drive.state.resumes)
        }
    }

    @Test
    fun `what the engine heard before a correction counts for nothing`() {
        val drive = Drive(opened())
        drive.hear(locked(2, 2, 3))
        drive.act(Act.GoTo(Ayah(2, 1)))
        val corrected = drive.state
        drive.refused(drive.hear(locked(2, 3, 1), number = 1, since = 0), TrackingRefusal.BeforeTheResume)
        drive.refused(drive.hear(locked(2, 3, 1), number = 0, since = 2), TrackingRefusal.NoSuchResume)
        assertEquals(corrected, drive.state)
        drive.hear(locked(2, 1, 2, NEAR_ENOUGH), number = 0, since = 1)
        assertEquals(Place(Ayah(2, 1), 2), drive.place, "the engine resumes from it: any word of that ayah follows on")
    }

    @Test
    fun `after a correction every word of its ayah and the start of the next follow on`() {
        for ((lock, follows) in listOf(
            locked(2, 2, 4, NEAR_ENOUGH) to true,
            locked(2, 2, 1, NEAR_ENOUGH) to true,
            locked(2, 3, 1, NEAR_ENOUGH) to true,
            locked(2, 1, 2, NEAR_ENOUGH) to true,
            locked(2, 1, 1, NEAR_ENOUGH) to false,
            locked(3, 1, 2, NEAR_ENOUGH) to false,
        )) {
            val drive = Drive(opened(mode = Mode.Open))
            drive.act(Act.GoTo(Ayah(2, 2)))
            drive.hear(lock)
            assertEquals(follows, drive.place?.word != null, "$lock")
        }
    }

    // A person's word holds until the engine has agreed with it once.

    /** The engine was sure of 2:1, and a person says that he is at 1:1. The next words and a second's reading are 2. */
    private fun corrected(readsInASecond: Double = 2.0): Drive {
        val drive = Drive(opened(mode = Mode.Open, automatic = testNumbers(readsInASecond = readsInASecond)))
        drive.hear(locked(2, 1, 1))
        drive.done(drive.act(Act.Here(Ayah(1, 1))))
        return drive
    }

    @Test
    fun `after a person's word a jump however sure moves nothing and those who run it are told once`() {
        val drive = corrected()
        drive.hear(locked(2, 2, 1))
        assertEquals(ListenerSees(Place(Ayah(1, 1)), Head.Unsure), drive.listener)
        assertEquals(Ayah(2, 2), drive.runner.heardElsewhere)
        assertEquals(
            listOf(TrackingNotice.HeardElsewhere(Ayah(2, 2), stayedOn = Ayah(1, 1)), TrackingNotice.RunnersChanged),
            drive.toldTo(Told.ThoseWhoRun),
        )
        drive.hear(locked(2, 2, 2))
        drive.hear(locked(2, 2, 3))
        assertEquals(Place(Ayah(1, 1)), drive.place)
        assertEquals(emptyList(), drive.toldTo(Told.ThoseWhoRun), "the same ayah tells nobody again")

        // «اذهب إليها» is a person's word in its turn, and nothing else that was not offered is.
        drive.refused(drive.act(Act.GoToHeard(Ayah(2, 3))), TrackingRefusal.NotOffered)
        drive.done(drive.act(Act.GoToHeard(Ayah(2, 2))))
        assertEquals(ListenerSees(Place(Ayah(2, 2)), Head.Following), drive.listener)
        assertNull(drive.runner.heardElsewhere)
        drive.hear(locked(1, 1, 1))
        assertEquals(Place(Ayah(2, 2)), drive.place, "and it holds")
    }

    @Test
    fun `once the engine has gone on from a person's word it is followed as ever`() {
        for (agrees in listOf(locked(1, 1, 3, NEAR_ENOUGH), locked(1, 2, 1, NEAR_ENOUGH))) {
            val drive = corrected()
            drive.hear(locked(2, 2, 1))
            drive.hear(agrees)
            assertEquals(Head.Following, drive.head)
            assertNull(drive.runner.heardElsewhere, "the offer goes")
            drive.hear(locked(2, 2, 1))
            assertEquals(Place(Ayah(2, 2), 1), drive.place, "a jump is a jump again")
        }
    }

    @Test
    fun `an ayah he can have read on to since agrees with a person's word and one further does not`() {
        // From the end of 1:1 to the first word of 2:2 are five words, which take two seconds and a half.
        val drive = corrected()
        drive.pass(2.4.seconds)
        drive.hear(locked(2, 2, 1))
        assertEquals(Place(Ayah(1, 1)), drive.place)
        drive.pass(0.1.seconds)
        drive.hear(locked(2, 2, 1))
        assertEquals(Place(Ayah(2, 2), 1), drive.place)

        val alone = corrected(readsInASecond = 0.0)
        alone.pass(9.seconds)
        alone.hear(locked(2, 2, 1))
        assertEquals(Place(Ayah(1, 1)), alone.place, "with no reading on, only what follows on agrees")
    }

    @Test
    fun `nothing before the ayah a person named agrees with them`() {
        val drive = Drive(opened(mode = Mode.Open))
        drive.hear(locked(1, 1, 1))
        drive.act(Act.GoTo(Ayah(2, 1)))
        drive.pass(9.seconds)
        // The last word of the ayah before: from a lock it would be a word said again.
        drive.hear(locked(1, 2, 2))
        assertEquals(ListenerSees(Place(Ayah(2, 1)), Head.Unsure), drive.listener)
    }

    @Test
    fun `nobody reads on in a break`() {
        val drive = corrected()
        drive.pass(1.seconds)
        drive.recitation(on = false)
        drive.pass(600.seconds)
        drive.recitation(on = true)
        drive.pass(1.4.seconds)
        drive.hear(locked(2, 2, 1))
        assertEquals(Place(Ayah(1, 1)), drive.place, "two seconds and four tenths were recited, and not ten minutes")
        drive.pass(0.1.seconds)
        drive.hear(locked(2, 2, 1))
        assertEquals(Place(Ayah(2, 2), 1), drive.place)
    }

    @Test
    fun `the first place of a live is a beginning and does not hold`() {
        val drive = Drive(opened(mode = Mode.Open))
        drive.act(Act.Here(Ayah(1, 1)))
        drive.hear(locked(2, 2, 1))
        assertEquals(Place(Ayah(2, 2), 1), drive.place)
    }

    @Test
    fun `the same ayah put again on a wheel that says it stopped is taken`() {
        val drive = corrected()
        drive.pass(10.seconds)
        assertEquals(Head.Stopped, drive.head)
        drive.done(drive.act(Act.Here(Ayah(1, 1))))
        assertEquals(ListenerSees(Place(Ayah(1, 1)), Head.Following), drive.listener)
        assertEquals(listOf<TrackingNotice>(TrackingNotice.ResumeFrom(2, Ayah(1, 1))), drive.toldTo(Told.TheEngine))
    }

    @Test
    fun `a press that arrives twice is one press`() {
        val drive = Drive(opened())
        val mark = Mark("the-press")
        drive.done(drive.act(Act.Next(Ayah(2, 1)), mark))
        drive.hear(locked(2, 2, 2))
        drive.hear(locked(2, 2, 4))
        val after = drive.state
        drive.refused(drive.act(Act.Next(Ayah(2, 1)), mark), TrackingRefusal.AlreadySo)
        assertEquals(after, drive.state, "also when it arrives late, after the wheel moved on")
    }

    @Test
    fun `asking for what is so already changes nothing`() {
        val drive = Drive(opened())
        drive.act(Act.GoTo(Ayah(2, 2)))
        val put = drive.state
        drive.refused(drive.act(Act.Here(Ayah(2, 2))), TrackingRefusal.AlreadySo)
        drive.refused(drive.act(Act.Next(Ayah(2, 1))), TrackingRefusal.AlreadySo)
        drive.refused(drive.act(Act.SetMode(Mode.Locked)), TrackingRefusal.AlreadySo)
        drive.refused(drive.act(Act.SetRange(MIDDLE, tellOutside = true)), TrackingRefusal.AlreadySo)
        assertEquals(put, drive.state)
        // Once the engine said anything since, the same ayah put again is a correction again.
        drive.hear(LOST)
        drive.done(drive.act(Act.PutByHand(Ayah(2, 2))))
        assertEquals(ListenerSees(Place(Ayah(2, 2)), Head.Following), drive.listener)
    }

    // The mode.

    @Test
    fun `by hand the engine changes nothing and the word goes`() {
        val drive = Drive(opened())
        drive.hear(locked(2, 2, 3))
        drive.hear(ambiguous(candidate(2, 1, 1), candidate(2, 3, 1)))
        drive.done(drive.act(Act.SetMode(Mode.ByHand)))
        assertEquals(ListenerSees(Place(Ayah(2, 2)), Head.ByHand), drive.listener)
        assertTrue(drive.runner.candidates.isEmpty())
        val byHand = drive.state
        for (hearing in listOf(locked(2, 3, 1), ACQUIRING, LOST, ambiguous(candidate(2, 1, 1), candidate(2, 3, 1)))) {
            drive.refused(drive.hear(hearing), TrackingRefusal.ByHand)
        }
        drive.refused(drive.send(TrackingEvent.Listening(Mark("engine"), drive.now)), TrackingRefusal.ByHand)
        drive.pass(1_000.seconds)
        assertEquals(byHand.copy(asOf = drive.now), drive.state, "nor does it ever go quiet")
        drive.act(Act.Next(Ayah(2, 2)))
        assertEquals(ListenerSees(Place(Ayah(2, 3)), Head.ByHand), drive.listener)
    }

    @Test
    fun `back from by hand the engine is told where the place is and listened to again`() {
        val drive = Drive(opened(mode = Mode.ByHand))
        drive.act(Act.GoTo(Ayah(2, 2)))
        drive.done(drive.act(Act.SetMode(Mode.Locked)))
        assertEquals(ListenerSees(Place(Ayah(2, 2)), Head.Finding), drive.listener)
        assertEquals(listOf<TrackingNotice>(TrackingNotice.ResumeFrom(2, Ayah(2, 2))), drive.toldTo(Told.TheEngine))
        drive.refused(drive.hear(locked(2, 2, 2), number = 0, since = 1), TrackingRefusal.BeforeTheResume)
        drive.hear(locked(2, 2, 2, NEAR_ENOUGH))
        assertEquals(ListenerSees(Place(Ayah(2, 2), 2), Head.Following), drive.listener)
    }

    @Test
    fun `with no numbers the automatic modes cannot be chosen and no report is taken`() {
        val drive = Drive(opened(automatic = null))
        drive.refused(drive.act(Act.SetMode(Mode.Locked)), TrackingRefusal.NotSwitchedOn)
        drive.refused(drive.act(Act.SetMode(Mode.Open)), TrackingRefusal.NotSwitchedOn)
        drive.refused(drive.hear(locked(2, 2, 2)), TrackingRefusal.ByHand)
        assertEquals(ListenerSees(null, Head.ByHand), drive.listener)
    }

    @Test
    fun `between locked and open the place stays and what was heard outside the range is forgotten`() {
        val drive = Drive(opened())
        drive.hear(locked(2, 2, 3))
        drive.hear(locked(1, 1, 1))
        drive.done(drive.act(Act.SetMode(Mode.Open)))
        assertEquals(0, drive.state.resumes, "the engine goes on as it was")
        assertEquals(Place(Ayah(2, 2), 3), drive.place)
        assertNull(drive.runner.heardOutside)
        drive.hear(locked(1, 1, 2))
        assertEquals(Place(Ayah(1, 1), 2), drive.place)
    }

    @Test
    fun `the range applies at once and the place stays where it is`() {
        val drive = Drive(opened())
        drive.hear(locked(2, 2, 3))
        drive.refused(drive.act(Act.SetRange(TrackingRange.Of(Portion.Surah(9)), true)), TrackingRefusal.NoSuchPlace)
        drive.done(drive.act(Act.SetRange(TrackingRange.Of(Portion.Hizb(1)), tellOutside = false)))
        assertEquals(Span(Ayah(1, 1), Ayah(2, 1)), drive.runner.span)
        assertEquals(Place(Ayah(2, 2), 3), drive.place)
        drive.hear(locked(2, 2, 4))
        assertEquals(ListenerSees(Place(Ayah(2, 2), 3), Head.Unsure), drive.listener, "2:2 is outside it now")
        assertNull(drive.runner.heardOutside, "and the switch is off")
        drive.hear(locked(1, 2, 1))
        assertEquals(Place(Ayah(1, 2), 1), drive.place)
        drive.done(drive.act(Act.SetRange(TrackingRange.Anywhere, tellOutside = true)))
        assertNull(drive.runner.span)
    }

    // The break.

    @Test
    fun `in a break the place is held by the engine and by people and the settings can be changed`() {
        val drive = Drive(opened())
        drive.hear(locked(2, 2, 3))
        drive.hear(locked(1, 1, 1))
        drive.done(drive.recitation(on = false))
        drive.refused(drive.recitation(on = false), TrackingRefusal.AlreadySo)
        val held = drive.place
        assertNull(drive.runner.heardOutside, "what the engine only heard does not outlive the recitation")
        drive.refused(drive.hear(locked(2, 3, 1)), TrackingRefusal.NotReciting)
        drive.refused(drive.act(Act.Next(Ayah(2, 2))), TrackingRefusal.NotReciting)
        drive.refused(drive.act(Act.Here(Ayah(2, 1))), TrackingRefusal.NotReciting)
        drive.refused(drive.send(TrackingEvent.Listening(Mark("engine"), drive.now)), TrackingRefusal.NotReciting)
        drive.pass(1_000.seconds)
        assertEquals(held, drive.place)
        assertFalse(drive.state.quiet, "an engine nobody listens to is not quiet")
        drive.done(drive.act(Act.SetRange(TrackingRange.Anywhere, tellOutside = true)))
        drive.done(drive.act(Act.SetMode(Mode.Open)))

        drive.done(drive.recitation(on = true))
        assertEquals(ListenerSees(held, Head.Finding), drive.listener)
        assertEquals(listOf<TrackingNotice>(TrackingNotice.ResumeFrom(1, Ayah(2, 2))), drive.toldTo(Told.TheEngine))
        drive.refused(drive.hear(locked(2, 3, 1), number = 9, since = 0), TrackingRefusal.BeforeTheResume)
    }

    // Time.

    @Test
    fun `an engine that says nothing for too long is stopped and says so until it speaks`() {
        val drive = Drive(opened())
        drive.hear(locked(2, 2, 3))
        drive.pass(9.seconds)
        assertEquals(Head.Following, drive.head)
        drive.pass(1.seconds)
        assertEquals(ListenerSees(Place(Ayah(2, 2), 3), Head.Stopped), drive.listener)
        assertTrue(drive.runner.lost)
        assertEquals(listOf<TrackingNotice>(TrackingNotice.Shows(drive.listener)), drive.toldTo(Told.Everyone))
        drive.hear(locked(2, 2, 4))
        assertEquals(ListenerSees(Place(Ayah(2, 2), 4), Head.Following), drive.listener)

        // A person's act gives it the same time again.
        drive.pass(10.seconds)
        drive.act(Act.Next(Ayah(2, 2)))
        assertEquals(Head.Following, drive.head)
        drive.pass(10.seconds)
        assertEquals(Head.Stopped, drive.head)
    }

    @Test
    fun `an engine that never speaks is stopped too`() {
        val drive = Drive(opened())
        drive.pass(10.seconds)
        assertEquals(ListenerSees(null, Head.Stopped), drive.listener)
    }

    @Test
    fun `time never goes back`() {
        val drive = Drive(opened())
        drive.pass(5.seconds)
        val later = drive.now
        drive.now = START
        drive.hear(locked(2, 2, 3))
        assertEquals(later, drive.state.asOf)
        assertEquals(later, drive.state.quietSince)
    }

    // The engine's reports in their own order.

    @Test
    fun `a report that arrives twice or after a later one is dropped when none may wait`() {
        val drive = Drive(opened())
        drive.hear(locked(2, 1, 1), number = 0)
        drive.hear(locked(2, 2, 1), number = 2)
        val after = drive.state
        drive.refused(drive.hear(locked(2, 2, 1), number = 2), TrackingRefusal.HeardOrPassed)
        drive.refused(drive.hear(locked(2, 3, 1), number = 1), TrackingRefusal.HeardOrPassed)
        drive.refused(drive.hear(locked(2, 3, 1), number = -1), TrackingRefusal.HeardOrPassed)
        assertEquals(after, drive.state)
    }

    @Test
    fun `a report that arrives before an earlier one waits for it and both are taken in order`() {
        val drive = Drive(opened(automatic = testNumbers(lateWithin = 2)))
        drive.hear(locked(2, 1, 1), number = 0)
        drive.hear(locked(2, 2, 2), number = 2)
        assertEquals(Place(Ayah(2, 1), 1), drive.place, "number 1 has not arrived")
        assertEquals(listOf(2L), drive.state.waiting.map { it.number })
        drive.refused(drive.hear(locked(2, 2, 2), number = 2), TrackingRefusal.HeardOrPassed)
        drive.hear(LOST, number = 1)
        assertEquals(ListenerSees(Place(Ayah(2, 2), 2), Head.Following), drive.listener, "lost, then found")
        assertTrue(drive.state.waiting.isEmpty())
        assertEquals(2, drive.state.followed.heardUpTo)
    }

    @Test
    fun `a report is waited for only so long`() {
        val drive = Drive(opened(automatic = testNumbers(lateWithin = 2)))
        drive.hear(locked(2, 1, 1), number = 0)
        drive.hear(locked(2, 1, 2), number = 2)
        drive.hear(locked(2, 2, 1), number = 3)
        assertEquals(Place(Ayah(2, 1), 1), drive.place)
        assertEquals(listOf(2L, 3L), drive.state.waiting.map { it.number })
        drive.hear(locked(2, 2, 2), number = 4)
        assertEquals(Place(Ayah(2, 2), 2), drive.place, "number 1 is given up, and the three that waited are taken")
        assertTrue(drive.state.waiting.isEmpty())
        drive.refused(drive.hear(LOST, number = 1), TrackingRefusal.HeardOrPassed)
        drive.hear(locked(2, 2, 3), number = 5)
        assertEquals(Place(Ayah(2, 2), 3), drive.place, "with nothing missing before it, a report does not wait")
    }

    @Test
    fun `an engine that begins again is told where to resume and its start arrives once`() {
        val drive = Drive(opened())
        drive.hear(locked(2, 2, 3))
        val start = TrackingEvent.Listening(Mark("second-start"), drive.now)
        drive.done(drive.send(start))
        assertEquals(ListenerSees(Place(Ayah(2, 2), 3), Head.Finding), drive.listener)
        assertEquals(listOf<TrackingNotice>(TrackingNotice.ResumeFrom(1, Ayah(2, 2))), drive.toldTo(Told.TheEngine))
        drive.hear(locked(2, 2, 4), number = 0)
        assertEquals(Place(Ayah(2, 2), 4), drive.place, "its count starts again")
        drive.refused(drive.send(start), TrackingRefusal.AlreadySo)
        assertEquals(1, drive.state.resumes)
    }

    // What is counted.

    @Test
    fun `the revision grows with every change and with nothing else`() {
        val drive = Drive(opened())
        drive.hear(locked(2, 2, 3))
        assertEquals(1, drive.state.revision)
        drive.pass(1.seconds)
        assertEquals(1, drive.state.revision, "time alone")
        drive.hear(locked(2, 2, 3), number = 0)
        assertEquals(1, drive.state.revision, "a refusal")
        drive.pass(10.seconds)
        assertEquals(2, drive.state.revision, "gone quiet")
    }
}

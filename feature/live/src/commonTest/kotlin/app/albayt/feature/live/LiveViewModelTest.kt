package app.albayt.feature.live

import androidx.lifecycle.ViewModelStore
import app.albayt.core.audio.AudioEngine
import app.albayt.core.audio.EnginePosition
import app.albayt.core.audio.OneSound
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.common.TryAgain
import app.albayt.core.domain.LivePortions
import app.albayt.core.domain.LiveSound
import app.albayt.core.domain.LiveTurn
import app.albayt.core.domain.LiveVerses
import app.albayt.core.domain.SoundLevels
import app.albayt.core.domain.SoundState
import app.albayt.core.domain.SoundStop
import app.albayt.core.domain.VerseFonts
import app.albayt.core.domain.liveSound
import app.albayt.core.live.Ayah
import app.albayt.core.live.EndReason
import app.albayt.core.live.LiveId
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.PlaceAsk
import app.albayt.core.live.Portion
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.StageAsk
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahPosition
import app.albayt.core.model.MushafPage
import app.albayt.core.model.PageFont
import app.albayt.core.model.QuranWord
import app.albayt.core.model.Reciter
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.Surah
import app.albayt.core.quran.QuranReader
import app.albayt.core.realtime.LEVELS_EVERY
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.Lives
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.VoiceState
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.LiveScript
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.realtime.standin.StandInPhone
import app.albayt.core.testing.FakeNetworkInfo
import app.albayt.core.testing.FakePhoneCalls
import app.albayt.core.testing.FakeVoice
import app.albayt.core.testing.FakeVoiceDoor
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import app.albayt.core.model.Ayah as QuranAyah

/**
 * The listener's page of a live (design v10 L3a, L3c, L3d, L3h, L5, L6, L6a, L6b, L6d; docs/specs/screens/live.md,
 * "The listener's page"), over the stand-in for the service, which runs the real rules, and a small Quran: entering
 * with every answer the seam can give, a failure by each of the nine causes, every state of a live a listener can
 * be in, the place and the wheel, the phone's own connection, leaving, and what the page asks of the live's sound and
 * when.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LargeClass") // one test for each state of the page, and for each thing the seam can say
class LiveViewModelTest {

    private val house = StandInHouse()
    private val phone = house.phone("this-phone")
    private val quran = SmallQuran()
    private val fonts = HashMap<Int, MutableStateFlow<PageFont>>()
    private val sound = FakeLiveSound(SoundState.NotBuilt)
    private val pages = ViewModelStore()

    /** The phone's own word on its connection, which a test turns with the connection or apart from it. */
    private val network = FakeNetworkInfo()

    /** The minute's beat, which a test gives by hand: a page that kept time by itself would never let a test end. */
    private val beats = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private var opened = 0
    private val live: LiveId get() = house.scriptedLive

    private fun TestScope.page(
        dispatchers: TestDispatcherProvider,
        lives: Lives = phone.lives,
        of: LiveId = live,
        on: StandInPhone = phone,
        hears: LiveSound = sound,
    ): LiveViewModel {
        val ofPage = VerseFonts { page -> fonts.getOrPut(page) { MutableStateFlow(PageFont.Fallback) } }
        val verses = LiveVerses(quran, ofPage, dispatchers)
        val beside = beside(lives, hears, on.session, dispatchers)
        val taken = WhatTakesAMicrophone(FakePhoneCalls(), network)
        val clock = HouseClock(house)
        val portions = LivePortions(quran, PagedQuran())
        return LiveViewModel(
            of, lives, on.schedule, on.session, verses, portions, TypedPlaces(), beside, hears, taken, network,
            ChatMemory(), clock, beats,
        ).also {
            pages.put("live-${opened++}", it)
            runCurrent()
        }
    }

    private val LiveViewModel.onAir: LivePage.OnAir get() = assertIs<LivePage.OnAir>(state.value.page)
    private val LiveViewModel.at: PlaceShown.At get() = assertIs<PlaceShown.At>(onAir.live.place)

    /** The person leaves the wheel [by] ayahs from البقرة 142. */
    private fun TestScope.rolls(page: LiveViewModel, by: Int) {
        page.onIntent(LiveIntent.Browse(PLACE_142 + by, moving = false))
        runCurrent()
    }

    private fun TestScope.pass(time: Duration) {
        advanceTimeBy(time)
        runCurrent()
    }

    private suspend fun TestScope.to(step: String) {
        house.script.stepTo(step)
        runCurrent()
    }

    // ---- Entering

    @Test
    fun opening_the_page_enters_the_live_and_shows_what_the_phone_is_sent() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        val page = page(dispatchers)

        val state = page.state.value
        assertEquals("تلاوة المساء", state.title)
        assertFalse(state.signedIn, "a visitor listens, and is in the live like anyone")
        val on = page.onAir
        assertFalse(on.returning)
        assertEquals(Phase.Reciting, on.live.phase)
        assertFalse(on.live.chatOpen, "a live starts with the chat off")
        assertEquals(9, on.live.seats)
        // The stand-in's five and this phone listen; the reciter is not a listener of his own live.
        val view = assertIs<LiveLink.In>(phone.lives.state.value).seen.view
        assertEquals(view.listeners, on.live.listeners)
        assertTrue(on.live.listeners >= 6, "the script's people and this phone: ${on.live.listeners}")
        val reciter = on.live.stage.single()
        assertEquals(Cast.reciter.id, reciter.id)
        assertEquals("أحمد", reciter.name)
        assertTrue(reciter.isReciter && reciter.micOpen, "the reciter alone is on the stage, his microphone open")
        // The sound is told that the phone is in the live, once.
        assertEquals(listOf(live), sound.joined)
        assertEquals(SoundState.NotBuilt, state.sound, "and says of itself that it is not built")
    }

    @Test
    fun the_page_says_it_is_entering_until_the_answer_comes() = runAppTest { dispatchers ->
        to(LiveScript.BEGINS)
        phone.schedule.refresh()
        house.slow = 600.milliseconds
        val page = page(dispatchers)
        // The schedule already says the live recites: the pill can say so while the phone enters.
        assertEquals(LivePage.Entering(Phase.Reciting), page.state.value.page)
        assertEquals("تلاوة المساء", page.state.value.title, "the title is the schedule's until the live's own comes")
        pass(600.milliseconds)
        assertIs<LivePage.OnAir>(page.state.value.page)
    }

    @Test
    fun ten_seconds_with_no_answer_is_not_entered_and_trying_again_enters() = runAppTest { dispatchers ->
        to(LiveScript.BEGINS)
        house.slow = 11.seconds
        val page = page(dispatchers)
        pass(9.seconds)
        assertIs<LivePage.Entering>(page.state.value.page)
        pass(1.seconds)
        assertEquals(LivePage.NotEntered(null), page.state.value.page, "the rules' ten seconds, with no cause to say")
        assertEquals(emptyList(), sound.joined)

        house.slow = Duration.ZERO
        page.onIntent(LiveIntent.Retry)
        runCurrent()
        assertIs<LivePage.OnAir>(page.state.value.page)
    }

    @Test
    fun a_failure_by_each_of_the_nine_causes_is_said_with_its_cause_and_tried_again() = runAppTest { dispatchers ->
        to(LiveScript.BEGINS)
        Cause.entries.forEach { cause ->
            house.failWith(cause)
            val page = page(dispatchers)
            assertEquals(LivePage.NotEntered(Problem.of(cause)), page.state.value.page, "$cause")
            page.onIntent(LiveIntent.Retry)
            runCurrent()
            assertEquals(LivePage.NotEntered(Problem.of(cause, again = true)), page.state.value.page, "$cause again")
            house.failWith(null)
            page.onIntent(LiveIntent.Retry)
            runCurrent()
            assertIs<LivePage.OnAir>(page.state.value.page, "$cause, mended")
            pages.clear()
            runCurrent()
        }
    }

    @Test
    fun a_build_with_no_service_does_not_enter_and_says_so_as_a_fault_of_the_app() = runAppTest { dispatchers ->
        val page = page(dispatchers, lives = NoService.lives, of = LiveId("any"))
        assertEquals(LivePage.NotEntered(Problem.of(Cause.Unexpected)), page.state.value.page)
        assertNull(page.state.value.title)
    }

    // ---- A live that is not running

    @Test
    fun a_live_to_come_is_said_to_be_so_and_is_entered_by_itself_when_it_begins() = runAppTest { dispatchers ->
        phone.schedule.refresh()
        val page = page(dispatchers)
        assertEquals(LivePage.NotBegun(soon = false), page.state.value.page)
        assertEquals("تلاوة المساء", page.state.value.title)
        assertEquals(LiveLink.Out, phone.lives.state.value, "a live that has not begun holds no listener")

        to(LiveScript.ABOUT_TO_BEGIN)
        assertEquals(LivePage.NotBegun(soon = true), page.state.value.page, "about to begin, as the schedule says")
        // While it waits, each minute's beat asks the schedule again, for a service that sends nothing by itself.
        house.failWith(Cause.Service)
        house.failWith(null)
        beats.tryEmit(Unit)
        runCurrent()
        assertEquals(LivePage.NotBegun(soon = true), page.state.value.page)

        to(LiveScript.BEGINS)
        assertIs<LivePage.OnAir>(page.state.value.page, "it began, and the page entered it")
        assertIs<LiveLink.In>(phone.lives.state.value)
    }

    @Test
    fun a_live_nobody_has_heard_of_is_one_that_is_over() = runAppTest { dispatchers ->
        val page = page(dispatchers, of = LiveId("no-such-live"))
        assertEquals(LivePage.Ended(null), page.state.value.page)
    }

    @Test
    fun a_live_that_ends_while_the_phone_is_in_it_says_how_it_ended() = runAppTest { dispatchers ->
        to(LiveScript.RECITER_RETURNS)
        val page = page(dispatchers)
        page.onIntent(LiveIntent.OpenPeople)
        to(LiveScript.ENDS)
        assertEquals(LivePage.Ended(EndReason.ByTheReciter), page.state.value.page)
        assertFalse(page.state.value.people, "the sheet of the stage goes with the live")

        // Entering it again is refused by the rules, and said the same way.
        val again = page(dispatchers, lives = house.phone("another").lives, on = house.phone("another"))
        assertIs<LivePage.Ended>(again.state.value.page)
    }

    @Test
    fun a_person_who_is_removed_is_told_so_and_cannot_enter_again() = runAppTest { dispatchers ->
        to(LiveScript.BEGINS)
        phone.signInAs(Cast.layla)
        val page = page(dispatchers)
        assertTrue(page.state.value.signedIn)
        assertIs<LivePage.OnAir>(page.state.value.page)

        val moderator = house.phone("moderator").also { it.signInAs(Cast.otherModerator) }
        moderator.lives.ask(live, PresenceAsk.Enter())
        moderator.lives.ask(live, StageAsk.Remove(Cast.layla.id))
        runCurrent()
        assertEquals(LivePage.Removed, page.state.value.page)

        pages.clear()
        runCurrent()
        val again = page(dispatchers)
        assertEquals(LivePage.Removed, again.state.value.page, "the rules' own refusal, in its own state")
    }

    // ---- The place and the wheel

    @Test
    fun the_wheel_shows_the_place_a_person_set_with_the_ayahs_around_it_and_follows_it() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        val page = page(dispatchers)
        var at = page.at
        assertEquals(AyahKey(2, 142), at.reciter.key)
        assertEquals(AyahKey(2, 142), at.band.key)
        assertFalse(at.browsing)
        assertFalse(at.held)
        assertNull(at.fixed, "the wheel is the recitation's: nothing is fixed")
        assertEquals("البقرة", at.band.surahName)
        assertEquals(PLACE_142, at.band.place, "the fatiha's seven are before it")

        to(LiveScript.PLACE_MOVES)
        at = page.at
        assertEquals(AyahKey(2, 143), at.reciter.key, "a moderator moved the place, and the wheel follows")
        assertEquals(AyahKey(2, 143), at.band.key)
    }

    @Test
    fun ten_pages_are_on_hand_on_both_sides_of_the_wheel_each_with_its_font() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        val page = page(dispatchers)

        // This small Quran prints ayah n on page n.
        fun ahead(around: Int) {
            val on = page.at.onHand.verses
            assertTrue((around - 10..around + 10).all { it in on }, "ten pages around $around: ${on.keys.sorted()}")
            assertTrue(on.values.all { it.ayah.page in page.state.value.fonts }, "each with its page's font")
        }
        ahead(PLACE_142)
        assertEquals(292, page.at.onHand.last, "the Quran's last ayah, where the wheel ends")
        assertTrue(quran.ayahsRead < 100, "and not the whole of it: ${quran.ayahsRead}")

        // The person rolls far on: what is ahead of them is read while they roll, and the reciter's stays.
        listOf(PLACE_142 + 9, PLACE_142 + 18, PLACE_142 + 27).forEach { place ->
            page.onIntent(LiveIntent.Browse(place, moving = true))
            runCurrent()
            assertEquals(place, page.at.band.place)
            ahead(place)
        }
        assertTrue((PLACE_142 - 1..PLACE_142 + 2).all { it in page.at.onHand.verses }, "the way back is on hand")
    }

    @Test
    fun a_font_that_arrives_reaches_the_page_and_the_ayahs_stay() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        val page = page(dispatchers)
        assertEquals<PageFont?>(PageFont.Fallback, page.state.value.fonts[142])
        val before = page.at.onHand.verses
        val own = PageFont.Exact(142, file = "p142.ttf")
        fonts.getValue(142).value = own
        runCurrent()
        assertEquals<PageFont?>(own, page.state.value.fonts[142])
        assertEquals(before, page.at.onHand.verses)
    }

    @Test
    fun a_place_that_moves_on_never_empties_the_wheel() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        val page = page(dispatchers)
        val moderator = house.phone("moderator").also { it.signInAs(Cast.otherModerator) }
        moderator.lives.ask(live, PresenceAsk.Enter())
        val shown = mutableListOf<PlaceShown>()
        backgroundScope.launch {
            page.state.collect { state -> (state.page as? LivePage.OnAir)?.let { shown += it.live.place } }
        }
        runCurrent()

        // To the next ayah, and to one far away that is not on hand: the wheel stays until it can stand there.
        listOf(Ayah(2, 143), Ayah(2, 5), Ayah(1, 1), Ayah(2, 286)).forEach { to ->
            moderator.lives.ask(live, PlaceAsk.MovePlace(to))
            runCurrent()
            assertEquals(AyahKey(to.surah, to.ayah), page.at.reciter.key)
            assertEquals(AyahKey(to.surah, to.ayah), page.at.band.key)
        }
        assertTrue(shown.all { it is PlaceShown.At }, "never a wheel with no verse: $shown")
    }

    @Test
    fun a_live_with_no_place_shows_no_verse() = runAppTest { dispatchers ->
        to(LiveScript.PEOPLE_ENTER)
        val page = page(dispatchers)
        assertEquals(PlaceShown.None, page.onAir.live.place, "nobody has set a place: listeners never see a guess")
        assertEquals(0, quran.ayahsRead)
    }

    @Test
    fun an_address_the_quran_does_not_have_shows_no_verse() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        val page = page(dispatchers)
        assertIs<PlaceShown.At>(page.onAir.live.place)

        val moderator = house.phone("moderator").also { it.signInAs(Cast.otherModerator) }
        moderator.lives.ask(live, PresenceAsk.Enter())
        moderator.lives.ask(live, PlaceAsk.MovePlace(Ayah(2, 999)))
        runCurrent()
        assertEquals(PlaceShown.None, page.onAir.live.place, "البقرة has 286 ayahs: nothing is drawn for the 999th")
    }

    @Test
    fun verses_that_cannot_be_read_are_said_with_their_cause_and_the_live_stays() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        quran.broken = true
        val page = page(dispatchers)
        val place = assertIs<PlaceShown.Unreadable>(page.onAir.live.place)
        assertEquals(Cause.Unexpected, place.problem.cause)
        assertEquals(Phase.Reciting, page.onAir.live.phase)

        // The next place is read anew.
        quran.broken = false
        to(LiveScript.PLACE_MOVES)
        assertEquals(AyahKey(2, 143), page.at.reciter.key)
    }

    // ---- What is recited

    @Test
    fun what_the_live_recites_is_found_in_the_mushaf_for_the_page_to_say() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        val page = page(dispatchers)

        val recited = assertNotNull(page.state.value.portion, "the scripted live recites the third hizb")
        assertEquals(Portion.Hizb(3), recited.portion)
        assertEquals(AyahKey(2, 142), recited.from.key)
        assertEquals(AyahKey(2, 202), recited.to.key)
        assertEquals("البقرة", recited.from.surahName)

        // It is the live's own, and stays as the place moves.
        to(LiveScript.PLACE_MOVES)
        assertEquals(recited, page.state.value.portion)
    }

    @Test
    fun a_portion_that_cannot_be_read_is_not_said_and_is_looked_for_again() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        quran.broken = true
        val page = page(dispatchers)
        assertNull(page.state.value.portion, "nothing is said of a portion that was not read")
        assertEquals(Phase.Reciting, page.onAir.live.phase, "and the live is as it was")

        quran.broken = false
        to(LiveScript.PLACE_MOVES)
        assertEquals(AyahKey(2, 142), assertNotNull(page.state.value.portion).from.key)
    }

    @Test
    fun the_person_moves_the_wheel_and_it_holds_their_ayah_with_the_reciters_marked() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        val page = page(dispatchers)

        rolls(page, 1)
        var at = page.at
        assertTrue(at.browsing && at.held)
        assertEquals(AyahKey(2, 143), at.band.key)
        assertEquals(AyahKey(2, 142), at.reciter.key)

        rolls(page, 3)
        assertEquals(AyahKey(2, 145), page.at.band.key)

        // The recitation moves on while the person reads elsewhere: the band stays, and the reciter's ayah is known.
        to(LiveScript.PLACE_MOVES)
        at = page.at
        assertEquals(AyahKey(2, 145), at.band.key)
        assertEquals(AyahKey(2, 143), at.reciter.key)

        rolls(page, 1)
        assertFalse(page.at.browsing, "back on the reciter's ayah")
        assertFalse(page.at.held, "is following again")
    }

    @Test
    fun a_recitation_that_comes_to_the_ayah_the_wheel_was_left_on_takes_it_along() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        val page = page(dispatchers)
        rolls(page, 1)
        assertTrue(page.at.held)
        to(LiveScript.PLACE_MOVES)
        assertEquals(AyahKey(2, 143), page.at.reciter.key)
        assertFalse(page.at.held, "they are together again")
        assertFalse(page.at.browsing)
    }

    @Test
    fun a_finger_that_holds_the_reciters_own_ayah_holds_it_when_he_goes_on() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        val page = page(dispatchers)
        page.onIntent(LiveIntent.Browse(PLACE_142, moving = true))
        runCurrent()
        assertFalse(page.at.browsing, "it is his ayah still")
        assertTrue(page.at.held)

        to(LiveScript.PLACE_MOVES)
        assertEquals(AyahKey(2, 142), page.at.band.key, "the wheel is not pulled from under the finger")
        assertTrue(page.at.browsing)
    }

    @Test
    fun the_wheel_returns_by_a_press_and_by_itself_after_twenty_seconds_without_a_touch() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        val page = page(dispatchers)

        rolls(page, -1)
        assertEquals(AyahKey(2, 141), page.at.band.key)
        page.onIntent(LiveIntent.ReturnToReciter)
        runCurrent()
        assertFalse(page.at.browsing)

        rolls(page, 1)
        pass(15.seconds)
        assertTrue(page.at.browsing)
        // A touch starts the twenty seconds again.
        rolls(page, 2)
        pass(15.seconds)
        assertTrue(page.at.browsing, "fifteen seconds after the last touch")
        // While the wheel moves in the person's hand, however long, it does not go.
        page.onIntent(LiveIntent.Browse(PLACE_142 + 3, moving = true))
        pass(60.seconds)
        assertTrue(page.at.browsing, "a minute under a finger")
        rolls(page, 3)
        pass(20.seconds - 1.milliseconds)
        assertTrue(page.at.browsing)
        pass(1.milliseconds)
        assertFalse(page.at.browsing, "twenty seconds after it")
        assertFalse(page.at.held)
        assertEquals(AyahKey(2, 142), page.at.band.key)
    }

    @Test
    fun the_wheel_stops_at_the_ends_of_the_quran() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        val page = page(dispatchers)
        listOf(-1, 293, 500).forEach { nowhere ->
            page.onIntent(LiveIntent.Browse(nowhere, moving = false))
            runCurrent()
            assertFalse(page.at.browsing, "there is no ayah at $nowhere: the wheel stays")
        }
        // At the first ayah and at the last it stands, with nothing before the one and nothing after the other.
        val moderator = house.phone("moderator").also { it.signInAs(Cast.otherModerator) }
        moderator.lives.ask(live, PresenceAsk.Enter())
        listOf(Ayah(1, 1) to 0, Ayah(2, 286) to 292).forEach { (end, place) ->
            moderator.lives.ask(live, PlaceAsk.MovePlace(end))
            runCurrent()
            assertEquals(place, page.at.band.place)
            assertTrue(page.at.onHand.verses.keys.all { it in 0..292 })
        }
    }

    // ---- The voice is seen

    @Test
    fun the_voice_that_is_heard_is_the_reciters_and_in_a_break_whoevers_it_is() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        val page = page(dispatchers)
        var heard = VoicesHeard()
        backgroundScope.launch { page.heard.collect { heard = it } }
        fun voice(of: PersonId) = StandInHouse.voiceOf(of, live)

        sound.levels.value = SoundLevels(voices = mapOf(voice(Cast.reciter.id) to 0.6f))
        runCurrent()
        assertEquals(VoicesHeard(levels = mapOf(Cast.reciter.id to 0.6f)), heard)
        // What arrives of anybody else while he recites is not shown at anybody.
        sound.levels.value = SoundLevels(voices = mapOf(voice(Cast.sara.id) to 0.6f))
        runCurrent()
        assertEquals(VoicesHeard(), heard)

        to(LiveScript.HANDS)
        pass(1.seconds)
        assertEquals(Cast.sara.id, heard.first, "a member who was let speak speaks")
        assertEquals(mapOf(Cast.sara.id to 0.6f), heard.levels)

        // The recitation goes on: nobody but him, and the first place is his by the live's own state.
        to(LiveScript.RECITING_AGAIN)
        pass(LEVELS_EVERY)
        assertEquals(VoicesHeard(), heard, "from the next step on")
        // The live is over: nothing is heard of it.
        sound.levels.value = SoundLevels(voices = mapOf(voice(Cast.reciter.id) to 0.6f))
        runCurrent()
        assertEquals(0.6f, heard.levels[Cast.reciter.id])
        to(LiveScript.ENDS)
        assertEquals(VoicesHeard(), heard)
    }

    @Test
    fun a_cough_in_a_break_takes_nobodys_place_all_the_way_from_the_room_to_the_page() = runAppTest { dispatchers ->
        // The live's real sound over a voice, and not levels given by hand: what is smoothed on the way counts too.
        val voice = FakeVoice()
        val room = liveSound(voice, FakeVoiceDoor(), LiveTurn(OneSound(), Silent), dispatchers)
        to(LiveScript.HANDS)
        val page = page(dispatchers, hears = room)
        pass(1.seconds)
        assertIs<VoiceState.In>(voice.state.value)
        val first = mutableListOf<PersonId?>()
        backgroundScope.launch { page.heard.collect { first += it.first } }
        val sara = StandInHouse.voiceOf(Cast.sara.id, live)

        voice.sounds(sara to 0.9f)
        pass(120.milliseconds)
        voice.sounds()
        pass(5.seconds)
        assertEquals(setOf<PersonId?>(null), first.toSet(), "a cough of 120 ms")

        voice.sounds(sara to 0.9f)
        pass(1.seconds)
        assertEquals(Cast.sara.id, first.last(), "and a voice does")
    }

    @Test
    fun a_reciter_who_closes_his_microphone_is_shown_so_until_he_opens_it() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        val page = page(dispatchers)
        assertFalse(page.onAir.live.isMuted)
        val reciter = house.phone("reciter").also { it.signInAs(Cast.reciter) }
        reciter.lives.ask(live, PresenceAsk.Enter())
        reciter.lives.ask(live, StageAsk.CloseMic)
        runCurrent()
        assertTrue(page.onAir.live.isMuted)
        assertEquals(Phase.Reciting, page.onAir.live.phase, "the live is recited still")
        reciter.lives.ask(live, StageAsk.OpenMic)
        runCurrent()
        assertFalse(page.onAir.live.isMuted)
    }

    @Test
    fun nothing_is_measured_while_nobody_looks() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        val page = page(dispatchers)
        assertEquals(0, sound.levels.subscriptionCount.value)
        val looking = backgroundScope.launch { page.heard.collect { } }
        runCurrent()
        assertEquals(1, sound.levels.subscriptionCount.value)
        looking.cancel()
        runCurrent()
        assertEquals(0, sound.levels.subscriptionCount.value)
    }

    // ---- A break

    @Test
    fun a_break_has_one_fixed_ayah_and_says_why_where_the_phone_can_tell() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_MOVES)
        val page = page(dispatchers)
        rolls(page, 2)
        assertTrue(page.at.browsing)

        to(LiveScript.BREAK)
        val on = page.onAir
        assertEquals(Phase.Break, on.live.phase)
        assertTrue(on.live.chatOpen, "the reciter opened the chat")
        val at = page.at
        assertEquals(AyahKey(2, 143), at.reciter.key)
        assertFalse(at.browsing, "a break has no wheel: what the person browsed is let go")
        assertEquals(FixedWhy.LastRecited, at.fixed, "it is the last place this phone was shown")

        rolls(page, 2)
        assertEquals(AyahKey(2, 143), page.at.band.key, "nothing moves the fixed ayah")

        // The reciter shows another ayah in the break: it is his choice.
        val reciter = house.phone("reciter").also { it.signInAs(Cast.reciter) }
        reciter.lives.ask(live, PresenceAsk.Enter())
        reciter.lives.ask(live, PlaceAsk.ShowAyah(Ayah(2, 150)))
        runCurrent()
        assertEquals(AyahKey(2, 150), page.at.reciter.key)
        assertEquals(FixedWhy.Chosen, page.at.fixed)
    }

    @Test
    fun a_phone_that_entered_in_the_break_does_not_say_why_the_ayah_is_fixed() = runAppTest { dispatchers ->
        to(LiveScript.HANDS)
        val page = page(dispatchers)
        assertNull(page.at.fixed, "it saw no place while the reciter recited, so it cannot tell")
        // The stage: the reciter first, then the member who was accepted, with an open microphone.
        val stage = page.onAir.live.stage
        assertEquals(listOf(Cast.reciter.id, Cast.sara.id), stage.map { it.id })
        assertEquals(listOf(true, false), stage.map { it.isReciter })
        assertTrue(stage.all { it.micOpen })
        assertEquals("سارة", stage[1].name)
        assertEquals(Cast.sara.picture, stage[1].picture)
    }

    @Test
    fun the_reciter_away_is_a_break_that_waits_and_his_return_is_said() = runAppTest { dispatchers ->
        to(LiveScript.RECITING_AGAIN)
        val page = page(dispatchers)
        assertEquals(Phase.Reciting, page.onAir.live.phase)
        assertFalse(page.onAir.live.chatOpen, "the chat closes when he presses play")

        to(LiveScript.RECITER_DROPS)
        assertEquals(Phase.ReciterAway, page.onAir.live.phase)
        assertNull(page.state.value.said)

        to(LiveScript.RECITER_RETURNS)
        assertEquals(Phase.Break, page.onAir.live.phase, "a break until he presses play")
        assertEquals(LiveSaid.ReciterIsBack, page.state.value.said)
        pass(3.seconds)
        assertNull(page.state.value.said, "for three seconds")
    }

    // ---- The phone's own connection

    /** L6a's two sentences: that the app is trying again, and that it waits while the phone has no connection. */
    @Test
    fun a_cut_knows_whether_the_phone_itself_has_no_connection() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        val page = page(dispatchers)
        assertFalse(page.onAir.waits)

        phone.dropConnection()
        runCurrent()
        assertTrue(page.onAir.returning)
        assertFalse(page.onAir.waits, "the phone says it is connected: the app is trying")

        network.connected.value = false
        runCurrent()
        assertTrue(page.onAir.returning && page.onAir.waits, "the phone has none: it waits for one")

        network.connected.value = true
        runCurrent()
        assertFalse(page.onAir.waits)

        phone.comeBack()
        runCurrent()
        assertFalse(page.onAir.returning || page.onAir.waits)
        assertEquals(LiveSaid.Returned, page.state.value.said)
    }

    @Test
    fun a_lost_connection_holds_the_live_as_it_was_and_the_return_is_said() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        val page = page(dispatchers)
        rolls(page, 1)

        phone.dropConnection()
        runCurrent()
        assertTrue(page.onAir.returning)
        assertEquals(AyahKey(2, 142), page.at.band.key, "the wheel holds where the reciter was")
        rolls(page, 1)
        assertFalse(page.at.browsing, "and cannot be moved")
        // What happens meanwhile is not shown: the live is as it was last seen.
        val moderator = house.phone("moderator").also { it.signInAs(Cast.otherModerator) }
        moderator.lives.ask(live, PresenceAsk.Enter())
        moderator.lives.ask(live, PlaceAsk.MovePlace(Ayah(2, 143)))
        runCurrent()
        assertEquals(AyahKey(2, 142), page.at.reciter.key)

        phone.comeBack()
        runCurrent()
        assertFalse(page.onAir.returning)
        assertEquals(LiveSaid.Returned, page.state.value.said)
        assertEquals(AyahKey(2, 143), page.at.reciter.key, "the state is whole again")
        pass(3.seconds)
        assertNull(page.state.value.said, "for three seconds")
    }

    @Test
    fun a_phone_that_stops_trying_is_told_so_and_entering_again_is_the_way_back() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        val page = page(dispatchers)
        page.onIntent(LiveIntent.OpenPeople)
        phone.dropConnection()
        house.pass(31.seconds)
        runCurrent()
        assertEquals(LivePage.ConnectionLost(Cause.Lost), page.state.value.page, "after the rules' thirty seconds")
        assertFalse(page.state.value.people)

        // Still no connection: trying again says so.
        page.onIntent(LiveIntent.Retry)
        runCurrent()
        assertEquals(LivePage.NotEntered(Problem.of(Cause.Offline)), page.state.value.page)

        phone.comeBack()
        page.onIntent(LiveIntent.Retry)
        runCurrent()
        assertIs<LivePage.OnAir>(page.state.value.page)
        assertNull(page.state.value.said, "entering anew is not a return")
    }

    // ---- The sheet, the ways out, and leaving

    @Test
    fun the_stage_opens_as_a_sheet_only_while_the_live_runs() = runAppTest { dispatchers ->
        val waiting = page(dispatchers)
        waiting.onIntent(LiveIntent.OpenPeople)
        assertFalse(waiting.state.value.people, "there is no stage to show before the live begins")
        pages.clear()

        to(LiveScript.BEGINS)
        val page = page(dispatchers)
        page.onIntent(LiveIntent.OpenPeople)
        assertTrue(page.state.value.people)
        page.onIntent(LiveIntent.ClosePeople)
        assertFalse(page.state.value.people)
    }

    @Test
    fun the_way_back_and_the_schedule_are_the_pages_to_open() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        page.onIntent(LiveIntent.Back)
        runCurrent()
        assertEquals(LiveEffect.Back, page.effects.first())
        page.onIntent(LiveIntent.OpenSchedule)
        runCurrent()
        assertEquals(LiveEffect.OpenSchedule, page.effects.first())
    }

    @Test
    fun closing_the_page_leaves_the_live_and_its_sound() = runAppTest { dispatchers ->
        to(LiveScript.BEGINS)
        val before = house.phone("watcher").also { it.lives.ask(live, PresenceAsk.Enter()) }
        val page = page(dispatchers)
        assertIs<LivePage.OnAir>(page.state.value.page)
        val with = assertIs<LiveLink.In>(before.lives.state.value).seen.view.listeners

        pages.clear()
        runCurrent()
        assertEquals(LiveLink.Out, phone.lives.state.value, "the service was told, though the page is gone")
        assertEquals(1, sound.left)
        val without = assertIs<LiveLink.In>(before.lives.state.value).seen.view.listeners
        assertEquals(with - 1, without, "and the person is no longer counted")
    }

    // ---- The sound of the live

    @Test
    fun the_sound_is_joined_with_the_live_and_left_when_it_ends() = runAppTest { dispatchers ->
        sound.state.value = SoundState.Off
        sound.joins = SoundState.On()
        phone.schedule.refresh()
        val page = page(dispatchers)
        assertEquals(emptyList(), sound.joined, "a live that has not begun has no sound to join")
        to(LiveScript.BEGINS)
        assertEquals(listOf(live), sound.joined)
        assertEquals(SoundState.On(), page.state.value.sound)
        to(LiveScript.RECITER_RETURNS)
        assertEquals(listOf(live), sound.joined, "once, whatever the live goes through")
        assertEquals(0, sound.left)

        to(LiveScript.ENDS)
        assertIs<LivePage.Ended>(page.state.value.page)
        assertEquals(1, sound.left, "the live is over, and so is its sound on this phone")
        assertEquals(SoundState.Off, page.state.value.sound)
    }

    @Test
    fun a_person_who_is_removed_is_out_of_the_sound_too() = runAppTest { dispatchers ->
        to(LiveScript.BEGINS)
        sound.joins = SoundState.On()
        phone.signInAs(Cast.layla)
        val page = page(dispatchers)
        val moderator = house.phone("moderator").also { it.signInAs(Cast.otherModerator) }
        moderator.lives.ask(live, PresenceAsk.Enter())
        moderator.lives.ask(live, StageAsk.Remove(Cast.layla.id))
        runCurrent()
        assertEquals(LivePage.Removed, page.state.value.page)
        assertEquals(1, sound.left)
        // Nothing the page is asked brings the sound back.
        page.onIntent(LiveIntent.HearAgain)
        runCurrent()
        assertEquals(1, sound.joined.size)
    }

    /** The phone loses its connection, as it says itself and as the live finds: both go together on a real phone. */
    private suspend fun cut() {
        network.connected.value = false
        phone.dropConnection()
    }

    private suspend fun TestScope.mended() {
        phone.comeBack()
        network.connected.value = true
        runCurrent()
    }

    @Test
    fun a_phone_that_stopped_trying_enters_again_by_itself_when_its_connection_is_back() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        sound.joins = SoundState.On()
        val page = page(dispatchers)
        page.onIntent(LiveIntent.Shown)
        cut()
        house.pass(31.seconds)
        runCurrent()
        assertEquals(
            LivePage.ConnectionLost(Cause.Lost, waits = true),
            page.state.value.page,
            "it says that it goes on by itself, since the phone has no connection",
        )

        mended()
        assertIs<LivePage.OnAir>(page.state.value.page, "with no press")
        assertEquals(2, sound.joined.size, "and its sound with it")
        assertNull(page.state.value.said, "entering anew is not a return")
    }

    @Test
    fun a_connection_the_phone_calls_back_before_a_request_gets_through_is_tried_again() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        val page = page(dispatchers)
        page.onIntent(LiveIntent.Shown)
        cut()
        house.pass(31.seconds)
        runCurrent()

        // The phone's word comes first: the first asking still finds no way through.
        network.connected.value = true
        runCurrent()
        assertIs<LivePage.Entering>(page.state.value.page, "it does not say that it failed: it is trying")
        phone.comeBack()
        pass(TryAgain.FIRST_WAIT)
        assertIs<LivePage.OnAir>(page.state.value.page)
    }

    @Test
    fun a_connection_that_is_back_in_word_only_ends_in_the_cause_and_the_button() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        val page = page(dispatchers)
        page.onIntent(LiveIntent.Shown)
        cut()
        house.pass(31.seconds)
        runCurrent()

        network.connected.value = true
        pass(TryAgain.FIRST_WAIT * 4)
        assertEquals(
            LivePage.NotEntered(Problem.of(Cause.Offline)),
            page.state.value.page,
            "after its three tries it says so, and does not ask in a loop",
        )
        phone.comeBack()
        pass(1.seconds * 60)
        assertIs<LivePage.NotEntered>(page.state.value.page, "nothing asks again until the phone or the person says")
        page.onIntent(LiveIntent.Retry)
        runCurrent()
        assertIs<LivePage.OnAir>(page.state.value.page)
    }

    @Test
    fun a_page_that_is_not_on_screen_waits_until_it_is_and_then_enters() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        sound.joins = SoundState.On()
        val page = page(dispatchers)
        page.onIntent(LiveIntent.Shown)
        cut()
        house.pass(31.seconds)
        runCurrent()
        page.onIntent(LiveIntent.Hidden)

        mended()
        assertEquals(
            LivePage.ConnectionLost(Cause.Lost),
            page.state.value.page,
            "no sound begins in a pocket; it no longer says that it waits for a connection",
        )
        assertEquals(1, sound.joined.size)
        page.onIntent(LiveIntent.Shown)
        runCurrent()
        assertIs<LivePage.OnAir>(page.state.value.page)
    }

    @Test
    fun a_page_that_could_not_enter_without_a_connection_enters_when_there_is_one() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        cut()
        val page = page(dispatchers)
        page.onIntent(LiveIntent.Shown)
        runCurrent()
        assertEquals(LivePage.NotEntered(Problem.of(Cause.Offline), waits = true), page.state.value.page)

        mended()
        assertIs<LivePage.OnAir>(page.state.value.page)
    }

    @Test
    fun what_only_a_person_can_mend_is_not_asked_again_by_the_connection() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        house.failWith(Cause.Service)
        val page = page(dispatchers)
        page.onIntent(LiveIntent.Shown)
        runCurrent()
        val said = page.state.value.page
        assertEquals(LivePage.NotEntered(Problem.of(Cause.Service)), said)

        network.connected.value = false
        runCurrent()
        assertEquals(LivePage.NotEntered(Problem.of(Cause.Service), waits = true), page.state.value.page)
        network.connected.value = true
        runCurrent()
        assertEquals(said, page.state.value.page, "a service that does not answer is not the connection's to mend")
    }

    @Test
    fun a_live_that_ended_while_the_phone_was_away_is_said_so_on_its_return() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        val page = page(dispatchers)
        page.onIntent(LiveIntent.Shown)
        cut()
        house.pass(31.seconds)
        runCurrent()
        to(LiveScript.ENDS)

        mended()
        assertIs<LivePage.Ended>(page.state.value.page)
    }

    @Test
    fun a_phone_that_stops_trying_is_out_of_the_sound_and_entering_again_joins_it_again() = runAppTest { dispatchers ->
        to(LiveScript.BEGINS)
        sound.joins = SoundState.On()
        val page = page(dispatchers)
        phone.dropConnection()
        runCurrent()
        assertTrue(page.onAir.returning)
        assertEquals(0, sound.left, "while the phone tries, the sound is its own to keep")
        house.pass(31.seconds)
        runCurrent()
        assertIs<LivePage.ConnectionLost>(page.state.value.page)
        assertEquals(1, sound.left)
        phone.comeBack()
        page.onIntent(LiveIntent.Retry)
        runCurrent()
        assertEquals(listOf(live, live), sound.joined)
        assertEquals(SoundState.On(), page.state.value.sound)
    }

    @Test
    fun a_sound_that_failed_is_asked_for_again_by_a_press_on_return_and_when_the_page_is_shown() =
        runAppTest { dispatchers ->
            to(LiveScript.BEGINS)
            sound.joins = SoundState.Failed(Cause.Service)
            val page = page(dispatchers)
            assertEquals(SoundState.Failed(Cause.Service), page.state.value.sound)
            assertFalse(page.state.value.soundAgain)
            assertIs<LivePage.OnAir>(page.state.value.page, "the live goes on without it")

            // A press, which fails once more: the page may then say more.
            sound.joins = SoundState.Failed(Cause.Unexpected)
            page.onIntent(LiveIntent.HearAgain)
            runCurrent()
            assertEquals(2, sound.joined.size)
            assertTrue(page.state.value.soundAgain)

            // The page comes back on screen.
            sound.joins = SoundState.On()
            page.onIntent(LiveIntent.Shown)
            runCurrent()
            assertEquals(3, sound.joined.size)
            assertEquals(SoundState.On(), page.state.value.sound)
            page.onIntent(LiveIntent.Shown)
            page.onIntent(LiveIntent.HearAgain)
            runCurrent()
            assertEquals(3, sound.joined.size, "a sound that is on is not joined twice")

            // The phone's connection drops, and the sound is lost for good before the live is back.
            phone.dropConnection()
            sound.state.value = SoundState.Failed(Cause.Lost)
            runCurrent()
            assertFalse(page.state.value.soundAgain, "a sound that was on since starts the count anew")
            assertEquals(3, sound.joined.size)
            phone.comeBack()
            runCurrent()
            assertEquals(4, sound.joined.size, "it is joined with the live's return")
        }

    @Test
    fun another_sound_that_began_is_said_and_only_a_press_brings_the_live_back() = runAppTest { dispatchers ->
        to(LiveScript.BEGINS)
        sound.joins = SoundState.On()
        val page = page(dispatchers)
        sound.state.value = SoundState.Stopped(SoundStop.OtherSound)
        runCurrent()
        assertEquals(SoundState.Stopped(SoundStop.OtherSound), page.state.value.sound)
        page.onIntent(LiveIntent.Shown)
        phone.dropConnection()
        phone.comeBack()
        runCurrent()
        assertEquals(1, sound.joined.size)
        page.onIntent(LiveIntent.HearAgain)
        runCurrent()
        assertEquals(2, sound.joined.size)
    }

    @Test
    fun a_phone_that_may_not_reach_its_network_is_asked_first_by_the_sheet_and_joins_once_it_may() =
        runAppTest { dispatchers ->
            to(LiveScript.BEGINS)
            sound.joins = SoundState.NeedsLocalNetwork
            val page = page(dispatchers)
            assertTrue(page.state.value.askingNetwork, "the page says why before the phone asks")

            page.onIntent(LiveIntent.NotNow)
            assertFalse(page.state.value.askingNetwork)
            assertEquals(SoundState.NeedsLocalNetwork, page.state.value.sound, "the line at the foot stays")

            // From the line: where the phone asks no more, its settings.
            page.onIntent(LiveIntent.AllowNetwork(orSettings = true))
            assertEquals(LiveEffect.AskNetwork(orSettings = true), page.effects.first())
            page.onIntent(LiveIntent.NetworkAnswered(allowed = false))
            runCurrent()
            assertEquals(1, sound.joined.size, "refused: nothing is joined, and nothing is asked again by itself")

            sound.joins = SoundState.On()
            page.onIntent(LiveIntent.NetworkAnswered(allowed = true))
            runCurrent()
            assertEquals(2, sound.joined.size)
            assertEquals(SoundState.On(), page.state.value.sound)
            assertFalse(page.state.value.askingNetwork)
        }

    @Test
    fun whoever_signs_in_while_listening_goes_on_listening_as_themselves() = runAppTest { dispatchers ->
        to(LiveScript.PLACE_SET)
        val page = page(dispatchers)
        assertFalse(page.state.value.signedIn)
        phone.signInAs(Cast.layla)
        runCurrent()
        assertTrue(page.state.value.signedIn)
        assertEquals(AyahKey(2, 142), page.at.reciter.key, "the same live, for the person the phone now is")
    }
}

/** البقرة 142 in the Mushaf's order, from 0: after the seven of الفاتحة and the 141 before it. */
private const val PLACE_142 = 7 + 141

/**
 * A small Quran: الفاتحة and البقرة by their counts, each ayah a few made-up words that are no verse's, on the page
 * of its own number. It counts what was read of it, and can be made unreadable.
 */
private class SmallQuran : QuranReader {
    var broken = false
    var ayahsRead = 0

    override suspend fun page(number: Int): AppResult<MushafPage> = error("unused")

    override suspend fun ayah(key: AyahKey): AppResult<QuranAyah> {
        if (broken) return AppResult.Failure(AppError.Unexpected())
        ayahsRead++
        val text = listOf("كلمة", "من", "الآية")
        val words = (text + "${key.ayah}").mapIndexed { i, word ->
            QuranWord(i, key, i + 1, "", word, isAyahEnd = i == text.size)
        }
        return AppResult.Success(QuranAyah(key, key.ayah, words, text.joinToString(" ")))
    }

    override suspend fun surahs(): AppResult<List<Surah>> = if (broken) {
        AppResult.Failure(AppError.Unexpected())
    } else {
        AppResult.Success(
            listOf(
                Surah(1, "الفاتحة", 7, RevelationPlace.Meccan, 5, 1),
                Surah(2, "البقرة", 286, RevelationPlace.Medinan, 87, 2),
            ),
        )
    }

    override suspend fun position(key: AyahKey): AppResult<AyahPosition> =
        if (broken) {
            AppResult.Failure(AppError.Unexpected())
        } else {
            AppResult.Success(AyahPosition(key, key.ayah, 2, 3, 1, false))
        }
}

/** The app's engine, which nothing here plays. */
private object Silent : AudioEngine {
    override suspend fun load(url: String, title: String, reciter: Reciter) = Unit
    override suspend fun play() = Unit
    override suspend fun pause() = Unit
    override suspend fun seekTo(ms: Long) = Unit
    override suspend fun setSpeed(speed: Float) = Unit
    override suspend fun position() = EnginePosition(0, playing = false, sounding = false, ended = false)
    override suspend fun stop() = Unit
}

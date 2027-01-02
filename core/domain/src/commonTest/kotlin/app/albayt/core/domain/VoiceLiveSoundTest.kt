package app.albayt.core.domain

import app.albayt.core.audio.AudioEngine
import app.albayt.core.audio.EnginePosition
import app.albayt.core.audio.OneSound
import app.albayt.core.common.Cause
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.live.LiveId
import app.albayt.core.live.Refusal
import app.albayt.core.model.Reciter
import app.albayt.core.model.Sound
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.JoinRefusal
import app.albayt.core.realtime.PassRefusal
import app.albayt.core.realtime.SentOut
import app.albayt.core.realtime.Voice
import app.albayt.core.realtime.VoiceName
import app.albayt.core.realtime.VoicePass
import app.albayt.core.realtime.VoiceRoom
import app.albayt.core.realtime.VoiceState
import app.albayt.core.testing.FakeVoice
import app.albayt.core.testing.FakeVoiceDoor
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.expectingFailure
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * The sound of a live by the voice server ([VoiceLiveSound]; docs/specs/screens/live.md, "The sound of a live"), over
 * a voice and a door a test answers for: each state it says and what brings it, a pass that is refused, fails or is
 * not taken, leaving while it is being joined, each way the voice server lets the phone go, the microphone, and its
 * turn among the app's sounds.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class VoiceLiveSoundTest {

    private val live = LiveId("evening")
    private val room = VoiceRoom.OfLive(live)
    private val voice = FakeVoice()
    private val door = FakeVoiceDoor()
    private val sounds = OneSound()
    private val engine = Emptied()

    private fun sound(dispatchers: TestDispatcherProvider, voice: Voice = this.voice) =
        VoiceLiveSound(voice, door, LiveTurn(sounds, engine), dispatchers)

    private fun TestScope.joining(sound: LiveSound, of: LiveId = live) {
        backgroundScope.launch { sound.join(of) }
        runCurrent()
    }

    // ---- How loud the voices are

    @Test
    fun the_levels_say_this_phones_own_apart_and_are_measured_only_while_a_page_looks() = runAppTest { dispatchers ->
        val sound = sound(dispatchers)
        val reciter = VoiceName("the-reciter-in-this-room")
        val me = VoiceName("this-phone-in-the-room")
        voice.joinsWithLeave = true
        joining(sound)
        voice.sounds(me to 1f, reciter to 1f)
        runCurrent()
        assertFalse(voice.isLookedAt, "no page looks")

        var seen = SoundLevels()
        val looking = backgroundScope.launch { sound.levels.collect { seen = it } }
        advanceTimeBy(1.seconds)
        assertEquals(SoundLevels(own = 0f, voices = mapOf(reciter to 1f)), seen, "this phone's microphone is closed")

        sound.openMicrophone()
        advanceTimeBy(1.seconds)
        assertEquals(1f, seen.own)
        assertEquals(setOf(me, reciter), seen.voices.keys)

        // As they are measured and no other way: what draws them smooths them.
        sound.closeMicrophone()
        voice.sounds()
        runCurrent()
        assertEquals(SoundLevels(), seen)

        looking.cancel()
        runCurrent()
        assertFalse(voice.isLookedAt)
    }

    @Test
    fun the_checks_microphone_is_given_as_it_was_measured_and_ends_with_the_joining() = runAppTest { dispatchers ->
        val sound = sound(dispatchers)
        runCurrent()
        assertFalse(voice.isChecked, "no check looks")
        voice.microphone.value = 0f
        val seen = mutableListOf<Float?>()
        val looking = backgroundScope.launch { sound.microphoneBefore.collect { seen += it } }
        runCurrent()
        assertEquals(listOf<Float?>(0f), seen)
        voice.microphone.value = 1f
        runCurrent()
        assertEquals(listOf<Float?>(0f, 1f), seen, "what draws it smooths it")

        voice.joinsWithLeave = true
        joining(sound)
        runCurrent()
        assertNull(seen.last())
        assertFalse(voice.isChecked, "the live's sound has the microphone now")
        looking.cancel()
    }

    // ---- Joining

    @Test
    fun the_pass_is_asked_for_the_live_and_the_sound_is_on_once_the_phone_is_in_the_room() = runAppTest { dispatchers ->
        val sound = sound(dispatchers)
        assertEquals(SoundState.Off, sound.state.value)
        door.waits = CompletableDeferred()
        voice.joinWaits = CompletableDeferred()
        var answered = false
        backgroundScope.launch {
            sound.join(live)
            answered = true
        }
        runCurrent()
        assertEquals(SoundState.Joining, sound.state.value, "from the moment it is asked")
        assertEquals(listOf<VoiceRoom>(room), door.asked)
        door.waits?.complete(Unit)
        runCurrent()
        assertEquals(VoiceState.Joining(room), voice.state.value)
        assertEquals(SoundState.Joining, sound.state.value)
        assertFalse(answered)

        voice.joinWaits?.complete(Unit)
        runCurrent()
        assertEquals(SoundState.On(), sound.state.value, "heard; a listener has no leave to speak")
        assertTrue(answered, "whoever asked is answered once the phone is in")
        assertEquals(listOf(door.given.single()), voice.passes, "the pass of the door is what the voice was shown")
    }

    @Test
    fun a_pass_the_rules_refuse_for_the_lives_own_state_leaves_the_sound_off_and_says_nothing() =
        runAppTest { dispatchers ->
            listOf(Refusal.LiveEnded, Refusal.NotBegun, Refusal.Removed).forEach { why ->
                val sound = sound(dispatchers)
                door.answers = Answer.Refused(PassRefusal.OfLive(why))
                sound.join(live)
                assertEquals(SoundState.Off, sound.state.value, "$why is the live's to say")
            }
            assertEquals(emptyList(), voice.passes, "nothing was joined")
        }

    @Test
    fun a_pass_refused_for_a_reason_no_page_should_meet_is_said_as_a_fault_and_asked_for_again() =
        runAppTest { dispatchers ->
            val sound = sound(dispatchers)
            door.answers = Answer.Refused(PassRefusal.OfLive(Refusal.NotInTheLive))
            sound.join(live)
            assertEquals(SoundState.Failed(Cause.Unexpected), sound.state.value)
            door.answers = null
            sound.join(live)
            assertEquals(SoundState.On(), sound.state.value)
        }

    @Test
    fun a_door_that_fails_and_a_voice_that_fails_are_each_said_with_their_cause() = runAppTest { dispatchers ->
        val sound = sound(dispatchers)
        Cause.entries.forEach { cause ->
            door.answers = Answer.Failed(cause)
            sound.join(live)
            assertEquals(SoundState.Failed(cause), sound.state.value, "the door: $cause")
            door.answers = null
            voice.joins = Answer.Failed(cause)
            sound.join(live)
            assertEquals(SoundState.Failed(cause), sound.state.value, "the voice: $cause")
            voice.joins = Answer.Done(Unit)
            sound.join(live)
            assertEquals(SoundState.On(), sound.state.value, "mended by asking again")
        }
    }

    @Test
    fun a_pass_that_is_not_taken_is_asked_for_once_more_and_no_more() = runAppTest { dispatchers ->
        val refusing = PassesNotTaken(voice, times = 1)
        val sound = sound(dispatchers, refusing)
        sound.join(live)
        assertEquals(SoundState.On(), sound.state.value, "the second was taken, and nothing was said of the first")
        assertEquals(2, door.asked.size)
        assertEquals(2, door.given.map { it.word }.toSet().size, "another pass, not the same one again")
        sound.leave(live)
        runCurrent()

        refusing.times = 2
        door.asked.clear()
        sound.join(live)
        assertEquals(SoundState.Failed(Cause.Service), sound.state.value)
        assertEquals(2, door.asked.size, "two passes in one joining, and it stops")
    }

    @Test
    fun a_phone_that_may_not_reach_its_own_network_says_so_and_joins_once_it_may() = runAppTest { dispatchers ->
        val sound = sound(dispatchers)
        voice.joins = Answer.Refused(JoinRefusal.LocalNetworkNotAllowed)
        sound.join(live)
        assertEquals(SoundState.NeedsLocalNetwork, sound.state.value)
        assertEquals(1, door.asked.size, "it is not asked for again until the person has answered")
        voice.joins = Answer.Done(Unit)
        sound.join(live)
        assertEquals(SoundState.On(), sound.state.value)
    }

    // ---- Leaving

    @Test
    fun leaving_while_it_is_being_joined_leaves_the_room_and_nothing_is_heard_later() = runAppTest { dispatchers ->
        val sound = sound(dispatchers)
        // While the pass is on its way.
        door.waits = CompletableDeferred()
        joining(sound)
        sound.leave(live)
        assertEquals(SoundState.Off, sound.state.value, "at once")
        door.waits?.complete(Unit)
        door.waits = null
        runCurrent()
        assertEquals(emptyList(), voice.passes, "the pass that came is shown to nobody")

        // While the room is being joined.
        voice.joinWaits = CompletableDeferred()
        joining(sound)
        assertEquals(VoiceState.Joining(room), voice.state.value)
        sound.leave(live)
        runCurrent()
        assertEquals(VoiceState.Left, voice.state.value)
        voice.joinWaits?.complete(Unit)
        runCurrent()
        assertEquals(VoiceState.Left, voice.state.value)
        assertEquals(SoundState.Off, sound.state.value)
        assertNull(sounds.playing.value, "and no sound has the one place")
    }

    @Test
    fun leaving_leaves_the_room_hands_the_pass_back_and_may_be_asked_twice() = runAppTest { dispatchers ->
        val sound = sound(dispatchers)
        sound.leave(live)
        assertEquals(0, door.handedBack, "nothing was joined, so nothing is left")
        sound.join(live)
        sound.leave(live)
        sound.leave(live)
        runCurrent()
        assertEquals(VoiceState.Left, voice.state.value)
        assertEquals(SoundState.Off, sound.state.value)
        assertTrue(door.handedBack > 0)
    }

    @Test
    fun one_live_after_another_leaves_the_first_room_and_joins_the_second() = runAppTest { dispatchers ->
        val sound = sound(dispatchers)
        sound.join(live)
        // The page of one is closed as the page of the other opens.
        sound.leave(live)
        joining(sound, LiveId("dawn"))
        assertEquals(SoundState.On(), sound.state.value)
        assertEquals(VoiceRoom.OfLive(LiveId("dawn")), (voice.state.value as VoiceState.In).room)
        // Over the first with no leaving between them.
        joining(sound, live)
        assertEquals(room, (voice.state.value as VoiceState.In).room)
        // And a second that is refused does not leave the phone in the first.
        door.answers = Answer.Refused(PassRefusal.OfLive(Refusal.LiveEnded))
        joining(sound, LiveId("dawn"))
        assertEquals(VoiceState.Left, voice.state.value)
        assertEquals(SoundState.Off, sound.state.value)
    }

    /** As after a cut: a room that is left lets go of the phone's leave to sound with the screen off. */
    @Test
    fun the_live_it_is_in_already_is_joined_anew_without_being_left_in_between() = runAppTest { dispatchers ->
        val sound = sound(dispatchers)
        sound.join(live)
        val seen = mutableListOf<VoiceState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { voice.state.collect { seen += it } }
        joining(sound)
        assertEquals(SoundState.On(), sound.state.value)
        assertEquals(2, door.asked.size, "with a pass of its own")
        assertEquals(VoiceState.Joining(room), seen[1])
        assertFalse(VoiceState.Left in seen, "$seen")
        // Nor where the connection has dropped and it is on its way back by itself.
        door.answers = Answer.Failed(Cause.Offline)
        voice.dropped()
        runCurrent()
        door.answers = null
        joining(sound)
        assertEquals(SoundState.On(), sound.state.value)
        assertFalse(VoiceState.Left in seen, "$seen")
    }

    // ---- The voice server's word

    /** One way back for whoever listens and whoever recites, and it waits for no word of a page. */
    @Test
    fun a_dropped_connection_is_returning_until_a_joining_with_a_fresh_pass_is_done() = runAppTest { dispatchers ->
        val sound = sound(dispatchers)
        voice.joinsWithLeave = true
        sound.join(live)
        sound.openMicrophone()
        val waits = CompletableDeferred<Unit>()
        voice.joinWaits = waits
        voice.dropped()
        runCurrent()
        assertEquals(SoundState.On(maySpeak = true, microphoneOpen = false, returning = true), sound.state.value)
        assertEquals(2, door.asked.size, "tried at once")
        waits.complete(Unit)
        runCurrent()
        assertEquals(SoundState.On(maySpeak = true), sound.state.value, "a microphone is opened by its person's page")
        assertEquals(door.given, voice.passes, "each joining with a pass of its own")
    }

    @Test
    fun without_a_network_it_is_tried_twice_a_second_and_said_to_be_returning_for_thirty_seconds() =
        runAppTest { dispatchers ->
            val sound = sound(dispatchers)
            sound.join(live)
            door.answers = Answer.Failed(Cause.Offline)
            voice.dropped()
            advanceTimeBy(10.seconds)
            runCurrent()
            assertEquals(1 + 21, door.asked.size)
            assertEquals(SoundState.On(returning = true), sound.state.value)
            // The network is back.
            door.answers = null
            advanceTimeBy(501.milliseconds)
            runCurrent()
            assertEquals(SoundState.On(), sound.state.value)

            door.answers = Answer.Failed(Cause.Offline)
            voice.dropped()
            advanceTimeBy(29.seconds)
            runCurrent()
            assertEquals(SoundState.On(returning = true), sound.state.value)
            advanceTimeBy(2.seconds)
            runCurrent()
            assertEquals(SoundState.Failed(Cause.Offline), sound.state.value)
            assertEquals(VoiceState.Left, voice.state.value, "nothing holds the sound any more")
            val asked = door.asked.size
            advanceTimeBy(60.seconds)
            assertEquals(asked, door.asked.size)
            // Asked again, it joins as ever.
            door.answers = null
            joining(sound)
            assertEquals(SoundState.On(), sound.state.value)
        }

    /** The voice server stopped and was started again: each phone finds the room once it is there. */
    @Test
    fun a_voice_server_that_is_away_is_asked_for_every_two_seconds_until_the_room_is_there_again() =
        runAppTest { dispatchers ->
            val sound = sound(dispatchers)
            sound.join(live)
            voice.joins = Answer.Failed(Cause.Gone)
            voice.dropped()
            advanceTimeBy(9.seconds)
            runCurrent()
            assertEquals(1 + 5, door.asked.size)
            assertEquals(SoundState.On(returning = true), sound.state.value, "nothing of the tries is shown")
            voice.joins = Answer.Done(Unit)
            advanceTimeBy(2.seconds)
            runCurrent()
            assertEquals(SoundState.On(), sound.state.value)

            voice.joins = Answer.Failed(Cause.Gone)
            voice.dropped()
            advanceTimeBy(31.seconds)
            runCurrent()
            assertEquals(SoundState.Failed(Cause.Gone), sound.state.value, "and why it is not back")
        }

    @Test
    fun a_try_that_is_not_answered_is_given_up_after_five_seconds_and_another_is_made() = runAppTest { dispatchers ->
        val sound = sound(dispatchers)
        sound.join(live)
        voice.joinWaits = CompletableDeferred()
        voice.dropped()
        advanceTimeBy(4.9.seconds)
        runCurrent()
        assertEquals(2, voice.passes.size)
        voice.joinWaits = null
        advanceTimeBy(700.milliseconds)
        runCurrent()
        assertEquals(3, voice.passes.size)
        assertEquals(SoundState.On(), sound.state.value)
    }

    /** The thirtieth second, and a try's fifth: the phone is in the room, and nobody has been told yet. */
    @Test
    fun a_time_that_is_over_just_as_the_phone_is_in_again_finds_it_in_the_room() = runAppTest { dispatchers ->
        val late = AnswersTooLate(voice)
        val sound = sound(dispatchers, late)
        joining(sound)
        voice.joins = Answer.Failed(Cause.Gone)
        voice.dropped()
        advanceTimeBy(27.seconds)
        assertEquals(SoundState.On(returning = true), sound.state.value)
        voice.joins = Answer.Done(Unit)
        late.isLate = true
        advanceTimeBy(4.seconds)
        runCurrent()
        assertIs<VoiceState.In>(voice.state.value)
        assertEquals(SoundState.On(), sound.state.value, "the thirty seconds are over")
        val tries = voice.passes.size

        // And it is followed as ever: another cut, whose first try is in the room at the end of its five seconds.
        voice.dropped()
        runCurrent()
        assertEquals(SoundState.On(returning = true), sound.state.value)
        advanceTimeBy(6.seconds)
        runCurrent()
        assertEquals(SoundState.On(), sound.state.value)
        assertEquals(tries + 1, voice.passes.size, "not joined anew though it is in")
    }

    @Test
    fun a_live_that_ended_meanwhile_or_a_person_who_leaves_is_not_tried_for_any_more() = runAppTest { dispatchers ->
        val sound = sound(dispatchers)
        sound.join(live)
        door.answers = Answer.Refused(PassRefusal.OfLive(Refusal.LiveEnded))
        voice.dropped()
        runCurrent()
        assertEquals(SoundState.Off, sound.state.value, "the page says why, from the live")
        assertEquals(VoiceState.Left, voice.state.value)

        door.answers = null
        joining(sound)
        door.answers = Answer.Failed(Cause.Offline)
        voice.dropped()
        advanceTimeBy(3.seconds)
        sound.leave(live)
        runCurrent()
        val asked = door.asked.size
        door.answers = null
        advanceTimeBy(60.seconds)
        runCurrent()
        assertEquals(asked, door.asked.size)
        assertEquals(SoundState.Off, sound.state.value)
        assertEquals(VoiceState.Left, voice.state.value)
    }

    @Test
    fun let_down_from_speaking_the_phone_comes_back_in_at_once_with_a_new_pass() = runAppTest { dispatchers ->
        val sound = sound(dispatchers)
        voice.joinsWithLeave = true
        sound.join(live)
        assertEquals(MicrophoneOpening.Open, sound.openMicrophone())
        runCurrent()
        assertEquals(SoundState.On(maySpeak = true, microphoneOpen = true), sound.state.value)

        // «Play»: the service removes whoever held the microphone, and they come back as listeners.
        voice.joinsWithLeave = false
        voice.joinWaits = CompletableDeferred()
        voice.sentOut(SentOut.Removed)
        runCurrent()
        assertEquals(SoundState.Joining, sound.state.value)
        assertEquals(2, door.asked.size, "nothing is waited for")
        voice.joinWaits?.complete(Unit)
        runCurrent()
        assertEquals(SoundState.On(), sound.state.value, "a listener again")
        assertEquals(Sound.Live, sounds.playing.value)
    }

    /** Two clocks apart, or a service of an older day, whose pass is dated by the moment it is asked for. */
    @Test
    fun a_pass_made_too_soon_after_the_letting_down_is_asked_for_again_a_second_later() = runAppTest { dispatchers ->
        listOf(1, 2).forEach { tooSoon ->
            val refusing = PassesNotTaken(voice, times = 0)
            val sound = sound(dispatchers, refusing)
            sound.join(live)
            door.asked.clear()
            refusing.times = tooSoon
            voice.sentOut(SentOut.Removed)
            runCurrent()
            repeat(tooSoon) { before ->
                assertEquals(before + 1, door.asked.size)
                assertEquals(SoundState.Joining, sound.state.value, "and nothing is said of the refused one")
                advanceTimeBy(999.milliseconds)
                assertEquals(before + 1, door.asked.size)
                advanceTimeBy(2.milliseconds)
                runCurrent()
            }
            assertEquals(tooSoon + 1, door.asked.size)
            assertEquals(SoundState.On(), sound.state.value)
            sound.leave(live)
            runCurrent()
        }
    }

    @Test
    fun a_voice_server_that_takes_no_pass_after_the_letting_down_is_said_to_fail_and_nothing_is_held() =
        runAppTest { dispatchers ->
            val refusing = PassesNotTaken(voice, times = 0)
            val sound = sound(dispatchers, refusing)
            sound.join(live)
            door.asked.clear()
            refusing.times = 60
            voice.sentOut(SentOut.Removed)
            advanceTimeBy(60.seconds)
            assertEquals(SoundState.Failed(Cause.Service), sound.state.value)
            assertEquals(3, door.asked.size, "three passes, and it stops")
            assertEquals(VoiceState.Left, voice.state.value)
        }

    /** The app swiped away leaves the room from under this ([Voice.leave]); it is not to go back in by itself. */
    @Test
    fun a_room_left_from_outside_on_the_way_back_into_it_stays_left() = runAppTest { dispatchers ->
        mapOf("let down from speaking" to { voice.sentOut(SentOut.Removed) }, "cut off" to { voice.dropped() })
            .forEach { (how, goes) ->
                val sound = sound(dispatchers)
                sound.join(live)
                if (how == "cut off") voice.joins = Answer.Failed(Cause.Offline)
                goes()
                advanceTimeBy(900.milliseconds)
                val before = voice.passes.size
                voice.leave()
                voice.joins = Answer.Done(Unit)
                advanceTimeBy(60.seconds)
                assertEquals(before, voice.passes.size, "$how: nothing was joined again")
                assertEquals(SoundState.Off, sound.state.value, how)
                assertEquals(VoiceState.Left, voice.state.value, how)
            }
    }

    @Test
    fun a_person_a_moderator_removed_is_given_no_pass_and_the_sound_is_off() = runAppTest { dispatchers ->
        val sound = sound(dispatchers)
        sound.join(live)
        door.answers = Answer.Refused(PassRefusal.OfLive(Refusal.Removed))
        voice.sentOut(SentOut.Removed)
        advanceTimeBy(3.seconds)
        assertEquals(SoundState.Off, sound.state.value, "that they were removed is the live's to say")
        assertEquals(1, voice.passes.size)
        assertEquals(VoiceState.Left, voice.state.value, "and the phone holds nothing more of the room")
    }

    @Test
    fun a_room_that_closed_and_the_same_person_elsewhere_are_each_said_as_a_stop() = runAppTest { dispatchers ->
        val sound = sound(dispatchers)
        sound.join(live)
        voice.sentOut(SentOut.Closed)
        runCurrent()
        assertEquals(SoundState.Stopped(SoundStop.RoomClosed), sound.state.value)
        sound.join(live)
        voice.sentOut(SentOut.Elsewhere)
        runCurrent()
        assertEquals(SoundState.Stopped(SoundStop.OtherPhone), sound.state.value)
        advanceTimeBy(60.seconds)
        assertEquals(2, voice.passes.size, "the two phones do not take the place from each other by themselves")
    }

    // ---- The microphone

    @Test
    fun the_microphone_opens_with_leave_and_each_reason_it_does_not_is_its_own() = runAppTest { dispatchers ->
        val sound = sound(dispatchers)
        assertEquals(MicrophoneOpening.Failed(Cause.Unexpected), sound.openMicrophone(), "in no live's sound")
        sound.join(live)
        assertEquals(MicrophoneOpening.NoLeave, sound.openMicrophone())
        voice.leave(has = true)
        runCurrent()
        assertEquals(SoundState.On(maySpeak = true), sound.state.value)
        voice.microphoneFails = Cause.Permission
        assertEquals(MicrophoneOpening.NotAllowedByPhone, sound.openMicrophone())
        voice.microphoneFails = Cause.Service
        assertEquals(MicrophoneOpening.Failed(Cause.Service), sound.openMicrophone())
        voice.microphoneFails = null
        assertEquals(MicrophoneOpening.Open, sound.openMicrophone())
        runCurrent()
        assertEquals(SoundState.On(maySpeak = true, microphoneOpen = true), sound.state.value)

        // Closed by its person, then by a moderator, then with the leave.
        sound.closeMicrophone()
        runCurrent()
        assertEquals(SoundState.On(maySpeak = true), sound.state.value)
        sound.openMicrophone()
        voice.muted()
        runCurrent()
        assertEquals(SoundState.On(maySpeak = true), sound.state.value)
        sound.openMicrophone()
        voice.leave(has = false)
        runCurrent()
        assertEquals(SoundState.On(), sound.state.value)
    }

    /**
     * The voice answers here before the main thread comes to its word of it, as it did on a small machine on 27
     * December 2026: the page then closed the microphone that its person had just opened.
     */
    @Test
    fun what_was_done_to_the_microphone_is_said_by_the_time_it_is_answered() = runAppTest { dispatchers ->
        val sound = VoiceLiveSound(voice, door, LiveTurn(sounds, engine), AtOnceOffMain(dispatchers))
        voice.joinsWithLeave = true
        joining(sound)
        assertEquals(SoundState.On(maySpeak = true), sound.state.value)
        assertEquals(MicrophoneOpening.Open, sound.openMicrophone())
        assertEquals(SoundState.On(maySpeak = true, microphoneOpen = true), sound.state.value)
        sound.closeMicrophone()
        assertEquals(SoundState.On(maySpeak = true), sound.state.value)
    }

    @Test
    fun a_microphone_muted_in_the_moment_it_opened_is_said_to_be_closed() = runAppTest { dispatchers ->
        val mutes = object : Voice by voice {
            override suspend fun openMicrophone() = voice.openMicrophone().also { voice.muted() }
        }
        val sound = VoiceLiveSound(mutes, door, LiveTurn(sounds, engine), AtOnceOffMain(dispatchers))
        voice.joinsWithLeave = true
        joining(sound)
        sound.openMicrophone()
        assertEquals(SoundState.On(maySpeak = true), sound.state.value, "the last word is the voice's")
    }

    @Test
    fun a_build_with_no_sound_says_so_and_answers_every_request() = runAppTest {
        NoLiveSound.join(live)
        assertEquals(SoundState.NotBuilt, NoLiveSound.state.value)
        assertEquals(MicrophoneOpening.Failed(Cause.Unexpected), NoLiveSound.openMicrophone())
        NoLiveSound.closeMicrophone()
        NoLiveSound.leave(live)
        assertEquals(SoundState.NotBuilt, NoLiveSound.state.value)
    }

    // ---- One sound

    @Test
    fun a_live_takes_the_one_place_and_gives_it_up_when_another_sound_begins() = runAppTest { dispatchers ->
        val sound = sound(dispatchers)
        var stopped = 0
        sounds.seat(Sound.Radio) { stopped++ }
        sounds.take(Sound.Radio)
        sound.join(live)
        assertEquals(1, stopped, "the radio was stopped")
        assertEquals(1, engine.stops, "and the app's engine emptied of it")
        assertEquals(Sound.Live, sounds.playing.value)

        sounds.take(Sound.Radio)
        assertEquals(SoundState.Stopped(SoundStop.OtherSound), sound.state.value, "at the press, not later")
        runCurrent()
        assertEquals(VoiceState.Left, voice.state.value)
        assertEquals(Sound.Radio, sounds.playing.value)
        // The page closes: the place is the radio's, and stays so.
        sound.leave(live)
        assertEquals(Sound.Radio, sounds.playing.value)
        assertEquals(1, stopped)
    }

    @Test
    fun a_live_with_nothing_playing_before_it_touches_the_engine_not_at_all() = runAppTest { dispatchers ->
        val sound = sound(dispatchers)
        sound.join(live)
        assertEquals(0, engine.stops)
        sound.leave(live)
        assertNull(sounds.playing.value)
    }

    @Test
    fun a_fault_nothing_caught_is_said_as_a_failure_and_joining_again_mends_it() = runAppTest { dispatchers ->
        expectingFailure {
            val sound = sound(dispatchers)
            door.throws = true
            joining(sound)
            assertEquals(SoundState.Failed(Cause.Unexpected), sound.state.value)
            door.throws = false
            joining(sound)
            assertEquals(SoundState.On(), sound.state.value)
        }
    }
}

/** What is done off the main thread is done at once, and is over before the main thread goes on. */
@OptIn(ExperimentalCoroutinesApi::class)
private class AtOnceOffMain(others: TestDispatcherProvider) : DispatcherProvider by others {
    override val default: CoroutineDispatcher = UnconfinedTestDispatcher(others.dispatcher.scheduler)
}

/** A voice server that does not take the first [times] passes it is shown. */
private class PassesNotTaken(private val voice: FakeVoice, var times: Int) : Voice by voice {
    override suspend fun join(pass: VoicePass): Answer<Unit, JoinRefusal> {
        voice.joins = if (times-- > 0) Answer.Refused(JoinRefusal.PassNotTaken) else Answer.Done(Unit)
        return voice.join(pass)
    }
}

/** A voice that is in the room, and whose answer that it is does not come in time. */
private class AnswersTooLate(private val voice: FakeVoice) : Voice by voice {
    var isLate = false

    override suspend fun join(pass: VoicePass): Answer<Unit, JoinRefusal> =
        voice.join(pass).also { if (isLate) awaitCancellation() }
}

/** The app's engine, of which only its being emptied is asked here. */
internal class Emptied : AudioEngine {
    var stops = 0
    override suspend fun load(url: String, title: String, reciter: Reciter) = Unit
    override suspend fun play() = Unit
    override suspend fun pause() = Unit
    override suspend fun seekTo(ms: Long) = Unit
    override suspend fun setSpeed(speed: Float) = Unit
    override suspend fun position() = EnginePosition(0, playing = false, sounding = false, ended = false)
    override suspend fun stop() {
        stops++
    }
}

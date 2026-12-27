package app.albayt.feature.live

import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.realtime.VoiceName
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Whose a voice is, and who speaks in a break (docs/specs/screens/live.md, "The voice is seen"), with no sound and no
 * screen: levels in, people out.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class WhoSpeaksTest {

    private val ahmad = PersonId("ahmad")
    private val sara = PersonId("sara")
    private val nour = PersonId("nour")
    private val names = listOf(ahmad, sara, nour).associateWith { VoiceName("voice-of-${it.value}") }

    private fun voices(vararg loud: Pair<PersonId, Float>) =
        loud.associate { (who, level) -> names.getValue(who) to level }

    // ---- Whose

    @Test
    fun while_he_recites_only_the_reciter_is_heard_whatever_else_arrives() {
        val both = voices(ahmad to 0.6f, sara to 0.9f)
        assertEquals(mapOf(ahmad to 0.6f), heardOnStage(both, names, Phase.Reciting, ahmad))
        assertEquals(emptyMap(), heardOnStage(voices(sara to 0.9f), names, Phase.Reciting, ahmad))
    }

    @Test
    fun a_service_that_does_not_name_the_voices_leaves_what_the_rules_say() {
        val unnamed = mapOf(VoiceName("somebody") to 0.4f)
        assertEquals(mapOf(ahmad to 0.4f), heardOnStage(unnamed, emptyMap(), Phase.Reciting, ahmad), "it is his")
        assertEquals(emptyMap(), heardOnStage(unnamed, emptyMap(), Phase.Break, ahmad), "it is nobody's to say")
    }

    @Test
    fun in_a_break_each_voice_is_its_persons_and_one_nobody_named_is_nobodys() {
        val heard = voices(ahmad to 0.3f, sara to 0.7f) + (VoiceName("another") to 0.9f)
        assertEquals(mapOf(ahmad to 0.3f, sara to 0.7f), heardOnStage(heard, names, Phase.Break, ahmad))
    }

    // ---- Who speaks

    private val step = 40.milliseconds

    private fun WhoSpeaks.hears(time: Duration, vararg loud: Pair<PersonId, Float>) {
        var gone = Duration.ZERO
        while (gone < time) {
            next(mapOf(*loud), step)
            gone += step
        }
    }

    @Test
    fun a_cough_is_not_speaking_and_a_breath_is_not_the_end() {
        val who = WhoSpeaks()
        who.hears(120.milliseconds, sara to 0.8f)
        who.hears(1.seconds)
        assertNull(who.first)
        assertTrue(who.isAtRest)

        who.hears(400.milliseconds, sara to 0.5f)
        assertEquals(sara, who.first)
        assertEquals(setOf(sara), who.speaking)
        who.hears(1.seconds)
        assertEquals(sara, who.first, "a breath")
        who.hears(1.2.seconds)
        assertNull(who.first, "two seconds of silence")
        assertEquals(emptySet(), who.speaking)
        assertTrue(who.isAtRest)
    }

    @Test
    fun whoever_speaks_keeps_the_first_place_until_they_are_silent_and_another_speaks() {
        val who = WhoSpeaks()
        who.hears(1.seconds, ahmad to 0.6f)
        who.hears(1.seconds, ahmad to 0.6f, nour to 0.9f)
        assertEquals(ahmad, who.first, "the louder does not push the one who speaks away")
        assertEquals(setOf(ahmad, nour), who.speaking, "both have their ring")
        who.hears(200.milliseconds, nour to 0.9f)
        assertEquals(nour, who.first, "and has the place once he is silent")
        who.hears(2.2.seconds, nour to 0.9f)
        assertEquals(setOf(nour), who.speaking)
    }

    @Test
    fun the_gaps_between_syllables_do_not_begin_a_voice_again_and_two_coughs_are_no_voice() {
        val who = WhoSpeaks()
        repeat(3) {
            who.hears(120.milliseconds, sara to 0.8f)
            who.hears(80.milliseconds)
        }
        assertEquals(sara, who.first, "three syllables with their gaps")

        val another = WhoSpeaks()
        repeat(4) {
            another.hears(120.milliseconds, sara to 0.9f)
            another.hears(400.milliseconds)
            assertNull(another.first)
        }
    }

    @Test
    fun a_quiet_room_is_nobody() {
        val who = WhoSpeaks()
        who.hears(5.seconds, ahmad to 0.1f)
        assertTrue(who.isAtRest)
    }

    // ---- As the page is given it

    @Test
    fun the_page_is_given_who_speaks_and_is_left_alone_while_nobody_does() = runTest {
        val stage = MutableStateFlow(StageHeard(inBreak = true, emptyMap()))
        val given = mutableListOf<VoicesHeard>()
        backgroundScope.launch { stage.asHeard().collect { given += it } }
        advanceTimeBy(60.seconds)
        assertEquals(listOf(VoicesHeard()), given, "a silent minute changes nothing")

        // Their level holds, so no level comes: that they speak on is known all the same, and that they ended.
        stage.value = StageHeard(inBreak = true, mapOf(sara to 0.6f))
        advanceTimeBy(1.seconds)
        assertEquals(VoicesHeard(mapOf(sara to 0.6f), setOf(sara), sara), given.last())
        stage.value = StageHeard(inBreak = true, emptyMap())
        advanceTimeBy(1.seconds)
        assertEquals(VoicesHeard(emptyMap(), setOf(sara), sara), given.last())
        advanceTimeBy(2.seconds)
        assertEquals(VoicesHeard(), given.last())
        assertTrue(given.size <= 6, "one for each thing that changed: ${given.size}")

        // The recitation goes on: who is heard is the rules' to say, and nobody speaks.
        stage.value = StageHeard(inBreak = false, mapOf(ahmad to 0.7f))
        runCurrent()
        assertEquals(VoicesHeard(mapOf(ahmad to 0.7f)), given.last())
    }
}

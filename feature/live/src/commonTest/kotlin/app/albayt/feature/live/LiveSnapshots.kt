package app.albayt.feature.live

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.EndReason
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.Refusal
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen

/**
 * The listener's page of a live (design v10 L3a, L3c, L3d, L3h, L5, L6, L6a, L6b, L6d), in every state it has, over
 * a build that has the service and a live on air: no published build shows any of it. Light and dark at 100, 130
 * and 200 %; the states the board draws also at 320 dp, on a phone on its side (Z3) and on a tablet (Z6). The live,
 * its title and its people are made up; the ayahs are the bundled data's, drawn in Digital Khatt; whatever pulses
 * is held still.
 */
internal val liveSnapshots = listOf(
    // L3a: reciting, the wheel on the reciter's ayah, nine on the stage.
    SnapshotCase("live_reciting", fullMatrix = true, screen = SnapshotScreen.Page) { Live(onAir(wheel(1))) },
    // L3d: the person moved the wheel one ayah back; the reciter's ayah keeps its mark, and the pill returns.
    SnapshotCase("live_browsing", fullMatrix = true, screen = SnapshotScreen.Page) {
        Live(onAir(LiveSamples.wheel(0, reciter = 1)))
    },
    // The same, further: the reciter's ayah is the faded one; and out of the wheel's sight.
    SnapshotCase("live_browsingFar") { Live(onAir(LiveSamples.wheel(1, reciter = 3))) },
    SnapshotCase("live_browsingAhead") { Live(onAir(LiveSamples.wheel(3, reciter = 0))) },
    // L3h: no place that a person set, so no verse; and a place whose verses the phone could not read.
    SnapshotCase("live_noPlace", fullMatrix = true, screen = SnapshotScreen.Page) { Live(onAir(PlaceShown.None)) },
    SnapshotCase("live_unreadable") { Live(onAir(PlaceShown.Unreadable(Problem.of(Cause.File)))) },
    SnapshotCase("live_readingPlace") { Live(onAir(PlaceShown.Reading)) },
    // The head in the tracking's own states, which no phone is sent yet (the map's point 48b): finding the place
    // with none to show, unsure and stopped over the last sure ayah, and following a lock.
    SnapshotCase("live_headFinding") { Live(onAir(PlaceShown.None, head = PlaceHead.Finding)) },
    SnapshotCase("live_headUnsure") { Live(onAir(wheel(1), head = PlaceHead.Unsure)) },
    SnapshotCase("live_headStopped") { Live(onAir(wheel(1), head = PlaceHead.Stopped)) },
    SnapshotCase("live_headFollowing") { Live(onAir(wheel(1), head = PlaceHead.Following)) },
    // The first ayah of the four has none before it here, and the last none after: the wheel with one side empty.
    SnapshotCase("live_recitingFirst") { Live(onAir(wheel(0))) },
    SnapshotCase("live_recitingLast") { Live(onAir(wheel(3))) },
    // The reciter alone on the stage, with no name chosen; and a live nobody listens to yet.
    SnapshotCase("live_reciterAlone") {
        Live(onAir(wheel(1), stage = listOf(reciter.copy(name = null, picture = null)), listeners = 0))
    },
    // L3c: everyone in the live, while reciting and in a break.
    SnapshotCase("live_people", fullMatrix = true, screen = SnapshotScreen.Page) {
        Live(onAir(wheel(1)), people = true)
    },
    SnapshotCase("live_peopleBreak") {
        Live(onAir(fixed(FixedWhy.Chosen), Phase.Break, stage = nine.take(3)), people = true)
    },
    // L4a and L4d without the chat, which is not built: the fixed ayah, and what stands in the chat's place.
    SnapshotCase("live_break", fullMatrix = true, screen = SnapshotScreen.Page) {
        Live(onAir(fixed(FixedWhy.Chosen), Phase.Break))
    },
    SnapshotCase("live_breakChatOpen", fullMatrix = true) {
        Live(onAir(fixed(FixedWhy.LastRecited), Phase.Break, chatOpen = true))
    },
    SnapshotCase("live_breakUnexplained") { Live(onAir(fixed(null), Phase.Break)) },
    SnapshotCase("live_breakNoAyah") { Live(onAir(PlaceShown.None, Phase.Break)) },
    // L6b: the reciter's connection dropped, and the live waits; and the line that says he is back.
    SnapshotCase("live_reciterAway", fullMatrix = true, screen = SnapshotScreen.Page) {
        Live(onAir(fixed(FixedWhy.LastRecited), Phase.ReciterAway))
    },
    SnapshotCase("live_reciterBack") {
        Live(onAir(fixed(FixedWhy.LastRecited), Phase.Break), said = LiveSaid.ReciterIsBack)
    },
    // L6a: the phone's own connection dropped, reciting and in a break; and the line of its return.
    SnapshotCase("live_returning", fullMatrix = true, screen = SnapshotScreen.Page) {
        Live(onAir(wheel(1)), returning = true)
    },
    SnapshotCase("live_returningBreak") { Live(onAir(fixed(FixedWhy.Chosen), Phase.Break), returning = true) },
    SnapshotCase("live_returned") { Live(onAir(wheel(1)), said = LiveSaid.Returned) },
    // The sound, as whatever plays it will say of itself: being joined, and failed.
    SnapshotCase("live_soundJoining") { Live(onAir(wheel(1)), sound = SoundState.Joining) },
    SnapshotCase("live_soundFailed", fullMatrix = true, screen = SnapshotScreen.Page) {
        Live(onAir(wheel(1)), sound = SoundState.Failed(Cause.Service))
    },
    // The voice, as the ring, the bars and the wheel's head live with it: silent, in the middle, at its loudest.
    SnapshotCase("live_soundOn") { Live(onAir(wheel(1)), sound = SoundState.On()) },
    SnapshotCase("live_voiceMiddle") { Live(onAir(wheel(1)), sound = SoundState.On(), heard = recites(0.5f)) },
    SnapshotCase("live_voiceLoud", fullMatrix = true, screen = SnapshotScreen.Page) {
        Live(onAir(wheel(1)), sound = SoundState.On(), heard = recites(1f))
    },
    // The reciter's mark beside the band, with his voice, while the person browses.
    SnapshotCase("live_voiceBrowsing") {
        Live(onAir(LiveSamples.wheel(0, reciter = 1)), sound = SoundState.On(), heard = recites(1f))
    },
    // The reciter closed his microphone while he recites: said plainly, with nobody drawn as heard.
    SnapshotCase("live_recitingMuted", fullMatrix = true, screen = SnapshotScreen.Page) {
        Live(onAir(wheel(1), stage = listOf(reciter.copy(micOpen = false)) + nine.drop(1)), sound = SoundState.On())
    },
    // A break: somebody else speaks, and has the strip's first place; and everyone, with two who speak at once.
    SnapshotCase("live_breakSpeaks", fullMatrix = true, screen = SnapshotScreen.Page) {
        val live = onAir(fixed(FixedWhy.Chosen), Phase.Break, stage = withOpenMic)
        Live(live, sound = SoundState.On(), heard = speak(nine[3] to 0.8f))
    },
    SnapshotCase("live_peopleBreakSpeak") {
        Live(
            onAir(fixed(FixedWhy.Chosen), Phase.Break, stage = withOpenMic),
            people = true,
            sound = SoundState.On(),
            heard = speak(nine[3] to 0.8f, nine[0] to 0.4f),
        )
    },
    // It stopped with nothing failed: another sound of the app began, or the person listens on another phone.
    SnapshotCase("live_soundOther") {
        Live(onAir(wheel(1)), sound = SoundState.Stopped(SoundStop.OtherSound))
    },
    SnapshotCase("live_soundElsewhere") {
        Live(onAir(fixed(FixedWhy.Chosen), Phase.Break), sound = SoundState.Stopped(SoundStop.OtherPhone))
    },
    // The phone's own leave for the devices of its network: the sheet before its question, and what stands after it
    // was refused.
    SnapshotCase("live_soundNetwork", fullMatrix = true, screen = SnapshotScreen.Page) {
        Live(onAir(wheel(1)), sound = SoundState.NeedsLocalNetwork, askingNetwork = true)
    },
    SnapshotCase("live_soundNetworkRefused") { Live(onAir(wheel(1)), sound = SoundState.NeedsLocalNetwork) },
    // L6: entering, with the live's state known from the schedule and without it.
    SnapshotCase("live_entering", fullMatrix = true, screen = SnapshotScreen.Page) {
        Page(LivePage.Entering(Phase.Reciting))
    },
    SnapshotCase("live_enteringUnknown") { Page(LivePage.Entering(), title = null) },
    // The answers' point 13: ten seconds with no answer; and a failure, with its cause's own line.
    SnapshotCase("live_notEntered", fullMatrix = true) { Page(LivePage.NotEntered(null)) },
    SnapshotCase("live_notEnteredOffline", fullMatrix = true) {
        Page(LivePage.NotEntered(Problem.of(Cause.Offline)))
    },
    SnapshotCase("live_notEnteredService") { Page(LivePage.NotEntered(Problem.of(Cause.Service))) },
    SnapshotCase("live_notEnteredAgain") {
        Page(LivePage.NotEntered(Problem.of(Cause.Unexpected, again = true)))
    },
    SnapshotCase("live_notEnteredGone") { Page(LivePage.NotEntered(Problem.of(Cause.Gone))) },
    // A live that has not begun: to come, and about to begin.
    SnapshotCase("live_notBegun", fullMatrix = true) { Page(LivePage.NotBegun(soon = false)) },
    SnapshotCase("live_aboutToBegin") { Page(LivePage.NotBegun(soon = true)) },
    // The phone stopped trying.
    SnapshotCase("live_connectionLost", fullMatrix = true, screen = SnapshotScreen.Page) {
        Page(LivePage.ConnectionLost(Cause.Lost))
    },
    // L5 as far as it is built: that the live ended, and how.
    SnapshotCase("live_ended", fullMatrix = true, screen = SnapshotScreen.Page) {
        Page(LivePage.Ended(EndReason.ByTheReciter))
    },
    SnapshotCase("live_endedReciterAway", fullMatrix = true) { Page(LivePage.Ended(EndReason.ReciterAway)) },
    SnapshotCase("live_endedNotBegun") { Page(LivePage.Ended(EndReason.NotBegun)) },
    // L6d, and a refusal no listener should meet.
    SnapshotCase("live_removed", fullMatrix = true) { Page(LivePage.Removed) },
    SnapshotCase("live_refused") { Page(LivePage.Refused(Refusal.NotInTheLive)) },
)

private const val TITLE = "تلاوة المساء"

private val reciter = OnStage(PersonId("ahmad"), "أحمد", 12, micOpen = true, isReciter = true)

/** Nine on the stage: the reciter, then eight more, some with a picture and some with their letter. */
private val nine = listOf(reciter) + listOf(
    "خالد" to 9,
    "هدى" to null,
    "سارة" to 25,
    "نور" to 30,
    "عمر" to null,
    "ليلى" to 33,
    "يوسف" to 7,
    "مريم" to 22,
).mapIndexed { index, (name, picture) ->
    OnStage(PersonId("person-$index"), name, picture, micOpen = false, isReciter = false)
}

/** The wheel following the reciter on the [index]th of the sample ayahs. */
private fun wheel(index: Int) = LiveSamples.wheel(index)

/** The nine in a break in which the fourth was let speak, and opened their microphone. */
private val withOpenMic = nine.mapIndexed { index, person -> if (index == 3) person.copy(micOpen = true) else person }

/** The reciter, as loud as [level]. */
private fun recites(level: Float) = VoicesHeard(levels = mapOf(reciter.id to level))

/** Who speaks in a break and how loud, the first of them in the strip's first place. */
private fun speak(vararg loud: Pair<OnStage, Float>): VoicesHeard {
    val levels = loud.associate { (person, level) -> person.id to level }
    return VoicesHeard(levels, speaking = levels.keys, first = loud.first().first.id)
}

/** The fixed ayah of a break: the second of the sample ayahs. */
private fun fixed(why: FixedWhy?) = LiveSamples.wheel(1, fixed = why)

private fun onAir(
    place: PlaceShown,
    phase: Phase = Phase.Reciting,
    stage: List<OnStage> = nine,
    listeners: Int = 1420,
    chatOpen: Boolean = false,
    head: PlaceHead = PlaceHead.ByHand,
) = OnAirLive(phase, listeners, stage, seats = 9, chatOpen = chatOpen, place = place, head = head)

@Composable
private fun Live(
    live: OnAirLive,
    returning: Boolean = false,
    people: Boolean = false,
    said: LiveSaid? = null,
    sound: SoundState = SoundState.NotBuilt,
    askingNetwork: Boolean = false,
    heard: VoicesHeard = VoicesHeard(),
) = LiveScreen(
    LiveUiState(
        TITLE,
        LivePage.OnAir(live, returning),
        signedIn = true,
        sound = sound,
        askingNetwork = askingNetwork,
        people = people,
        said = said,
    ),
    {},
    heard = remember { mutableStateOf(heard) },
    still = true,
)

@Composable
private fun Page(page: LivePage, title: String? = TITLE) = LiveScreen(LiveUiState(title, page), {}, still = true)

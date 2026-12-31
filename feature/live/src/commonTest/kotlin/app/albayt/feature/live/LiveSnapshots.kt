package app.albayt.feature.live

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.PlaceInMushaf
import app.albayt.core.domain.PortionInMushaf
import app.albayt.core.domain.SoundState
import app.albayt.core.domain.SoundStop
import app.albayt.core.live.Ayah
import app.albayt.core.live.EndReason
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.PlaceHead
import app.albayt.core.live.Portion
import app.albayt.core.live.Refusal
import app.albayt.core.live.SubjectId
import app.albayt.core.model.AyahKey
import app.albayt.core.realtime.Subject
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen
import app.albayt.feature.live.LiveSaid.Pressed
import kotlin.time.Duration.Companion.seconds

/**
 * The listener's page of a live (design v10 L3a, L3c to L3h, L4c, L5, L6, L6a, L6b, L6d, X2), in every state it
 * has, over a build that has the service and a live on air: no published build shows any of it. Light and dark at 100,
 * 130 and 200 %; the states the board draws also at 320 dp, on a phone on its side (Z3) and on a tablet (Z6). The live,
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
    // The head in the tracking's own states, while the Mac hears him: finding the place with none to show, unsure and
    // stopped over the last sure ayah, and following a lock.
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
    // Before the portion was read, and for one that names no ayah: the sheet as the board draws it.
    SnapshotCase("live_peopleNoPortion") { Live(onAir(wheel(1)), people = true, portion = null) },
    // L4d: the fixed ayah, and what stands in the chat's place while it is off. With it on: ListenerChatSnapshots.
    SnapshotCase("live_break", fullMatrix = true, screen = SnapshotScreen.Page) {
        Live(onAir(fixed(FixedWhy.Chosen), Phase.Break))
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
    // L3g: the hand while the live is recited: plain, sent with its line, on its way, off while the phone returns; and
    // over a full stage, and a request that did not come through.
    SnapshotCase("live_hand", fullMatrix = true, screen = SnapshotScreen.Page) { Hand(HandIs.Down) },
    SnapshotCase("live_handSent", fullMatrix = true, screen = SnapshotScreen.Page) {
        Hand(HandIs.Up, LiveSaid.HandSent(stageFull = false))
    },
    SnapshotCase("live_handSentFull") { Hand(HandIs.Up, LiveSaid.HandSent(stageFull = true), Phase.Break) },
    SnapshotCase("live_handOnItsWay") { Hand(HandIs.OnItsWay) },
    SnapshotCase("live_handReturning") { Hand(HandIs.Up, returning = true) },
    SnapshotCase("live_handNotSent", fullMatrix = true) {
        Hand(HandIs.Down, LiveSaid.NotDone(Pressed.RaiseHand, Problem.of(Cause.Service)))
    },
    SnapshotCase("live_handGone") { Hand(HandIs.Down, LiveSaid.HandGone, Phase.Break) },
    // L3a and L3d: the button names the ayah in the band, the reciter's or the one the person rolled to; alone in a
    // build with no sound, off while the phone returns, and over the row of a person on the stage.
    SnapshotCase("live_askBrowsing", fullMatrix = true, screen = SnapshotScreen.Page) { Asking(band = 0) },
    SnapshotCase("live_askAlone") { Asking(standing = Standing.None) },
    SnapshotCase("live_askReturning") { Asking(returning = true) },
    SnapshotCase("live_askSeated", fullMatrix = true, screen = SnapshotScreen.Page) {
        Asking(standing = Standing.Seated(OwnMicrophoneIs.HeldClosed))
    },
    // L3e: a subject chosen; none yet; one asked before; and two subjects with no line of their own, as an older
    // service sends them.
    SnapshotCase("live_askSheet", fullMatrix = true, screen = SnapshotScreen.Page) {
        Asking(band = 0, sheet = askSheet.copy(chosen = subjects[0].id))
    },
    SnapshotCase("live_askSheetNone") { Asking(band = 0, sheet = askSheet) },
    SnapshotCase("live_askSheetAsked") {
        Asking(band = 0, sheet = askSheet.copy(asked = setOf(subjects[0].id), chosen = subjects[2].id))
    },
    SnapshotCase("live_askSheetPlain") {
        Asking(band = 0, sheet = askSheet.copy(subjects = subjects.take(3).map { it.copy(about = null) }))
    },
    // L3f: it arrived, with the way to take it back; and what else is said of one.
    SnapshotCase("live_askSent", fullMatrix = true, screen = SnapshotScreen.Page) {
        Asking(said = LiveSaid.QuestionSent(askSheet.about, subjects[0].name, 5.seconds))
    },
    SnapshotCase("live_askBefore") { Asking(said = LiveSaid.QuestionAskedBefore) },
    SnapshotCase("live_askStays") { Asking(said = LiveSaid.QuestionStays) },
    SnapshotCase("live_askNotSent") {
        Asking(said = LiveSaid.NotDone(Pressed.SendQuestion, Problem.of(Cause.Service)))
    },
    // X2: accepted, and the phone not asked yet.
    SnapshotCase("live_seatAsks", fullMatrix = true, screen = SnapshotScreen.Page) {
        Seat(OwnMicrophoneIs.Closed, sheet = SeatSheet.AskMicrophone)
    },
    // L4c: on the stage in a break: accepted, with the microphone open; open again as the recitation paused; the same
    // two where it could not open then; opening; open, silent and with a voice; and open while somebody else speaks.
    SnapshotCase("live_seatAccepted", fullMatrix = true, screen = SnapshotScreen.Page) {
        Seat(OwnMicrophoneIs.Open, LiveSaid.AcceptedOpen)
    },
    SnapshotCase("live_seatPause", fullMatrix = true, screen = SnapshotScreen.Page) {
        Seat(OwnMicrophoneIs.Open, LiveSaid.NowOpen)
    },
    SnapshotCase("live_seatAcceptedClosed") { Seat(OwnMicrophoneIs.Closed, LiveSaid.Accepted) },
    SnapshotCase("live_seatMayOpen") { Seat(OwnMicrophoneIs.Closed, LiveSaid.MayOpen) },
    SnapshotCase("live_seatOpening") { Seat(OwnMicrophoneIs.Opening) },
    SnapshotCase("live_seatOpen") { Seat(OwnMicrophoneIs.Open) },
    SnapshotCase("live_seatSpeaks", fullMatrix = true, screen = SnapshotScreen.Page) {
        Seat(OwnMicrophoneIs.Open, heard = speak(me to 0.8f))
    },
    SnapshotCase("live_seatOtherSpeaks") { Seat(OwnMicrophoneIs.Open, heard = speak(seated[0] to 0.8f)) },
    SnapshotCase("live_seatPeople") { Seat(OwnMicrophoneIs.Open, people = true, heard = speak(me to 0.8f)) },
    // Refused at the phone's question: once, and for good.
    SnapshotCase("live_seatRefusedOnce") { Seat(OwnMicrophoneIs.RefusedOnce) },
    SnapshotCase("live_seatRefused", fullMatrix = true, screen = SnapshotScreen.Page) {
        Seat(OwnMicrophoneIs.RefusedForGood)
    },
    SnapshotCase("live_seatOtherPhone") { Seat(OwnMicrophoneIs.OnAnotherPhone) },
    // The recitation went on over an open microphone; and the seat while he recites, once that was read.
    SnapshotCase("live_seatRecitation", fullMatrix = true, screen = SnapshotScreen.Page) {
        Seat(OwnMicrophoneIs.HeldClosed, LiveSaid.ClosedForRecitation, Phase.Reciting)
    },
    SnapshotCase("live_seatHeld") { Seat(OwnMicrophoneIs.HeldClosed, phase = Phase.Reciting) },
    // What closes a microphone or ends a seat, each in its line.
    SnapshotCase("live_seatMuted") { Seat(OwnMicrophoneIs.Closed, LiveSaid.Muted) },
    SnapshotCase("live_seatAway") { Seat(OwnMicrophoneIs.Closed, LiveSaid.ClosedAway) },
    SnapshotCase("live_seatCall") { Seat(OwnMicrophoneIs.Closed, LiveSaid.ClosedByCall) },
    SnapshotCase("live_seatCut") { Seat(OwnMicrophoneIs.NoSound, LiveSaid.ClosedByCut) },
    SnapshotCase("live_seatReturned") { Seat(OwnMicrophoneIs.Closed, LiveSaid.ReturnedClosed) },
    SnapshotCase("live_seatTakenDown") { Hand(HandIs.Down, LiveSaid.TakenDown, Phase.Break) },
    SnapshotCase("live_seatGone") { Hand(HandIs.Down, LiveSaid.SeatGone, Phase.Break) },
    SnapshotCase("live_seatNotOpened", fullMatrix = true) {
        Seat(OwnMicrophoneIs.Closed, LiveSaid.NotDone(Pressed.OpenMicrophone, Problem.of(Cause.Service)))
    },
    // «غادر المنصة», asked once, on its way, and done.
    SnapshotCase("live_seatLeave", fullMatrix = true, screen = SnapshotScreen.Page) {
        Seat(OwnMicrophoneIs.Open, sheet = SeatSheet.LeaveStage)
    },
    SnapshotCase("live_seatLeaving") { Seat(OwnMicrophoneIs.NoSound, leaving = true) },
    SnapshotCase("live_seatLeft") { Hand(HandIs.Down, LiveSaid.CameDown, Phase.Break) },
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
    // The phone says that it has no connection: the page goes on by itself when one is back, and says so.
    SnapshotCase("live_notEnteredWaits") { Page(LivePage.NotEntered(Problem.of(Cause.Offline), waits = true)) },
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
    SnapshotCase("live_connectionLostWaits") { Page(LivePage.ConnectionLost(Cause.Lost, waits = true)) },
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

internal val reciter = OnStage(PersonId("ahmad"), "أحمد", 12, micOpen = true, isReciter = true)

/** Nine on the stage: the reciter, then eight more, some with a picture and some with their letter. */
internal val nine = listOf(reciter) + listOf(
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
internal fun wheel(index: Int) = LiveSamples.wheel(index)

/** The nine in a break in which the fourth was let speak, and opened their microphone. */
private val withOpenMic = nine.mapIndexed { index, person -> if (index == 3) person.copy(micOpen = true) else person }

/** What the pictured live recites: the third hizb, where its wheel stands. */
private val thirdHizb = PortionInMushaf(
    Portion.Hizb(3),
    PlaceInMushaf(AyahKey(2, 142), "البقرة", 22),
    PlaceInMushaf(AyahKey(2, 202), "البقرة", 31),
)

/** The person holding this phone, on the stage. */
internal val me = OnStage(PersonId("me"), "ليلى", 33, micOpen = true, isReciter = false, isMe = true)

/** The stage they were let onto: the reciter, his microphone open, one more, and themselves. */
private val seated = listOf(reciter, nine[1], me)

/** The reciter, as loud as [level]. */
private fun recites(level: Float) = VoicesHeard(levels = mapOf(reciter.id to level))

/** Who speaks in a break and how loud, the first of them in the strip's first place. */
internal fun speak(vararg loud: Pair<OnStage, Float>): VoicesHeard {
    val levels = loud.associate { (person, level) -> person.id to level }
    return VoicesHeard(levels, speaking = levels.keys, first = loud.first().first.id)
}

/** The fixed ayah of a break: the second of the sample ayahs. */
internal fun fixed(why: FixedWhy?) = LiveSamples.wheel(1, fixed = why)

internal fun onAir(
    place: PlaceShown,
    phase: Phase = Phase.Reciting,
    stage: List<OnStage> = nine,
    listeners: Int = 1420,
    chatOpen: Boolean = false,
    head: PlaceHead = PlaceHead.ByHand,
) = OnAirLive(phase, listeners, stage, seats = 9, chatOpen = chatOpen, place = place, head = head)

/** The foot of somebody who listens, with [hand] as it is, while he recites or in a break. */
@Composable
private fun Hand(hand: HandIs, said: LiveSaid? = null, phase: Phase = Phase.Reciting, returning: Boolean = false) =
    Live(
        if (phase == Phase.Reciting) onAir(wheel(1)) else onAir(fixed(FixedWhy.Chosen), phase),
        returning = returning,
        said = said,
        sound = SoundState.On(),
        standing = Standing.Listens(hand),
    )

/** While he recites, with the button of a question: the wheel's [band] on one of the sample ayahs. */
@Composable
private fun Asking(
    band: Int = 1,
    standing: Standing = Standing.Listens(HandIs.Down),
    sheet: AskSheet? = null,
    said: LiveSaid? = null,
    returning: Boolean = false,
) = Live(
    onAir(LiveSamples.wheel(band, reciter = 1), stage = if (standing is Standing.Seated) seated else nine),
    returning = returning,
    said = said,
    sound = SoundState.On(),
    standing = standing,
    askSheet = sheet,
    asks = true,
)

/** The board's four subjects, each with its line (L3e). They are the owner's data. */
private val subjects = listOf(
    Subject(SubjectId("words"), "شرح كلمات", "معنى كلمة في الآية"),
    Subject(SubjectId("meaning"), "تأويل", "المراد بالآية"),
    Subject(SubjectId("related"), "آيات متصلة", "آيات أخرى في معناها"),
    Subject(SubjectId("reading"), "التلاوة", "نطق أو وقف"),
)
private val askSheet = AskSheet(AskedAbout(Ayah(2, 142), "البقرة"), subjects)

/** ... and of somebody on the stage. */
@Composable
private fun Seat(
    microphone: OwnMicrophoneIs,
    said: LiveSaid? = null,
    phase: Phase = Phase.Break,
    sheet: SeatSheet? = null,
    people: Boolean = false,
    leaving: Boolean = false,
    heard: VoicesHeard = VoicesHeard(),
) = Live(
    onAir(if (phase == Phase.Reciting) wheel(1) else fixed(FixedWhy.Chosen), phase, stage = seated),
    people = people,
    said = said,
    sound = SoundState.On(maySpeak = true, microphoneOpen = microphone == OwnMicrophoneIs.Open),
    heard = heard,
    standing = Standing.Seated(microphone, leaving),
    seatSheet = sheet,
)

@Composable
internal fun Live(
    live: OnAirLive,
    returning: Boolean = false,
    people: Boolean = false,
    said: LiveSaid? = null,
    sound: SoundState = SoundState.NotBuilt,
    askingNetwork: Boolean = false,
    heard: VoicesHeard = VoicesHeard(),
    standing: Standing = Standing.None,
    seatSheet: SeatSheet? = null,
    askSheet: AskSheet? = null,
    asks: Boolean = standing != Standing.None,
    tools: ToolsAre? = null,
    portion: PortionInMushaf? = thirdHizb,
) = LiveScreen(
    LiveUiState(
        TITLE,
        LivePage.OnAir(live, returning),
        signedIn = true,
        sound = sound,
        askingNetwork = askingNetwork,
        people = people,
        standing = standing,
        seatSheet = seatSheet,
        asks = asks,
        askSheet = askSheet,
        tools = tools,
        said = said,
        portion = portion,
    ),
    {},
    heard = remember { mutableStateOf(heard) },
    still = true,
)

@Composable
private fun Page(page: LivePage, title: String? = TITLE) = LiveScreen(LiveUiState(title, page), {}, still = true)

package app.albayt.feature.live

import androidx.compose.runtime.Composable
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.SoundState
import app.albayt.core.live.Ayah
import app.albayt.core.live.MessageId
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.Reported
import app.albayt.core.model.PageFont
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen
import kotlin.time.Duration.Companion.seconds

/**
 * The page of whoever runs a live they do not recite (design v10 M1, M2, M2b, M3 by hand, M5, M7, M8), over the
 * listener's own ([liveSnapshots]): light and dark at 100, 130 and 200 %, and what the board draws also at 320 dp, on
 * a phone on its side and on a tablet.
 */
internal val toolsSnapshots = listOf(
    // M1: «اذهب إلى آية», the flag with three reports, the two that move the place, the hand with three who ask, «اسأل»
    // and «نكز القارئ». In every other picture nothing was reported, and there is no flag.
    SnapshotCase("tools_reciting", fullMatrix = true, screen = SnapshotScreen.Page) {
        Running(running.copy(reports = theReports))
    },
    // Nobody asks, and there is no ayah before the first; no place that anybody set; and while the phone returns.
    SnapshotCase("tools_first") { Running(running.copy(requests = emptyList(), goesBack = false), band = 0) },
    SnapshotCase("tools_noPlace") {
        Live(
            onAir(PlaceShown.None),
            standing = listens,
            tools = running.copy(goesBack = false, goesOn = false, nudges = false),
        )
    },
    SnapshotCase("tools_returning") { Running(returning = true) },
    // One who runs the live from the stage: their own microphone stands under the tools.
    SnapshotCase("tools_seated", fullMatrix = true, screen = SnapshotScreen.Page) {
        Running(standing = Standing.Seated(OwnMicrophoneIs.HeldClosed), stage = nine.take(3) + me)
    },
    // M2b: a word of the ayah that is recited was pressed.
    SnapshotCase("tools_word", fullMatrix = true, screen = SnapshotScreen.Page) {
        Running(running.copy(marked = MarkedWord(Ayah(2, 143), WORD)))
    },
    // M2: the nudge went, with the way to take it back; at the ayah alone; and one pressed too soon after another.
    SnapshotCase("tools_nudged", fullMatrix = true, screen = SnapshotScreen.Page) {
        Running(said = LiveSaid.Nudged(Ayah(2, 143), WORD, 5.seconds))
    },
    SnapshotCase("tools_nudgedAyah") { Running(said = LiveSaid.Nudged(Ayah(2, 143), word = null, 5.seconds)) },
    SnapshotCase("tools_nudgeSoon") { Running(said = LiveSaid.NudgeTooSoon) },
    // A break: the hand stays the way to the stage, beside what a listener has.
    SnapshotCase("tools_break", fullMatrix = true, screen = SnapshotScreen.Page) { InABreak(running) },
    // M5: who asks and who is on the stage; the requests off while he recites; a full stage; nobody asks, with the
    // moderator's own request sent; and one who is on the stage themselves.
    SnapshotCase("tools_stage", fullMatrix = true, screen = SnapshotScreen.Page) {
        InABreak(running.copy(stage = true))
    },
    SnapshotCase("tools_stageReciting", fullMatrix = true) { Running(running.copy(stage = true)) },
    SnapshotCase("tools_stageFull", fullMatrix = true) {
        InABreak(running.copy(stage = true), stage = nine.map { if (it.id == speaks.id) speaks else it })
    },
    SnapshotCase("tools_stageNobodyAsks") {
        InABreak(running.copy(stage = true, requests = emptyList()), standing = Standing.Listens(HandIs.Up))
    },
    SnapshotCase("tools_stageSeated") {
        InABreak(
            running.copy(stage = true),
            stage = listOf(reciter, me, speaks),
            standing = Standing.Seated(OwnMicrophoneIs.Open),
        )
    },
    // A person of the stage, and removing them asked once more.
    SnapshotCase("tools_person", fullMatrix = true, screen = SnapshotScreen.Page) {
        InABreak(running.copy(stage = true, about = AboutPerson(speaks.id)))
    },
    SnapshotCase("tools_remove") {
        InABreak(running.copy(stage = true, about = AboutPerson(speaks.id, removing = true)))
    },
    // What did not come through is said over the sheet in which it was pressed.
    SnapshotCase("tools_notDone") {
        InABreak(
            running.copy(stage = true, about = AboutPerson(speaks.id)),
            said = LiveSaid.NotDone(LiveSaid.Pressed.OnTheStage, Problem.of(Cause.Service)),
        )
    },
    // M3, while the place is moved by hand. Nothing is typed yet: the two steps, and where the place is now. An ayah is
    // named: it stands whole, over the button that takes the live to it. The live is at it already; there is no such
    // place; and why the live did not get there.
    SnapshotCase("tools_goTo", fullMatrix = true, screen = SnapshotScreen.Page) { GoingTo(GoToSheet()) },
    SnapshotCase("tools_goToAyah", fullMatrix = true, screen = SnapshotScreen.Page) { GoingTo(to144) },
    SnapshotCase("tools_goToHere") {
        GoingTo(GoToSheet("١٤٣", Named.An(LiveSamples.verses[1], PageFont.Fallback, isThere = true)))
    },
    SnapshotCase("tools_goToNone") { GoingTo(GoToSheet("البقرة ٣٠٠", Named.Nothing)) },
    SnapshotCase("tools_goToFailed") { GoingTo(to144.copy(problem = Problem.of(Cause.Service))) },
    // M7: two messages, the first of them hidden, and a person; the last of them answered; and removing one of them,
    // asked once more. In a break the flag has a row of its own, over the hand's.
    SnapshotCase("tools_reports", fullMatrix = true, screen = SnapshotScreen.Page) {
        InABreak(running.copy(reports = theReports, reportsSheet = ReportsSheet()))
    },
    SnapshotCase("tools_reportsNone") { InABreak(running.copy(reportsSheet = ReportsSheet())) },
    SnapshotCase("tools_reportsRemove") {
        InABreak(running.copy(reports = theReports, reportsSheet = ReportsSheet(removing = theReports.first())))
    },
    SnapshotCase("tools_breakFlag") { InABreak(running.copy(reports = theReports)) },
    // M8: the reciter is away. The chat and the end are theirs, over the chat's field, or over the hand with the chat
    // off; none of it while their own phone finds its way back; and the end, asked once more.
    SnapshotCase("tools_away", fullMatrix = true, screen = SnapshotScreen.Page) {
        WithTheChat(awayWith(theChat()), running.copy(away = AwayIs(), reports = theReports))
    },
    SnapshotCase("tools_awayNoChat") { Away(running.copy(away = AwayIs())) },
    SnapshotCase("tools_awayReturning") { Away(running.copy(away = AwayIs()), returning = true) },
    SnapshotCase("tools_awayEnd") { Away(running.copy(away = AwayIs(ending = true))) },
    // With the chat on: its button joins the hand while he recites (L3i), and in a break the hand is beside its field
    // (L4a). And M6, what whoever runs the live may do with a message, with what is said once it was done.
    SnapshotCase("tools_chatButton", fullMatrix = true, screen = SnapshotScreen.Page) {
        WithTheChat(recitesWith(theChat().copy(unread = 3)))
    },
    SnapshotCase("tools_chat", fullMatrix = true, screen = SnapshotScreen.Page) { WithTheChat(aBreakWith(theChat())) },
    SnapshotCase("tools_chatSeated") {
        WithTheChat(aBreakWith(theChat(), Standing.Seated(OwnMicrophoneIs.Closed)))
    },
    SnapshotCase("tools_chatMenu", fullMatrix = true) {
        val acts = listOf(ChatAct.Reply, ChatAct.Delete, ChatAct.StopWriting, ChatAct.Remove)
        WithTheChat(aBreakWith(theChat().copy(menu = ChatMenu(sarasMessage, acts))))
    },
    SnapshotCase("tools_chatDone") {
        val done = ChatSaid.Done(ChatAct.StopWriting, sarasMessage.by)
        WithTheChat(aBreakWith(theChat()).copy(said = LiveSaid.InChat(done)))
    },
)

/** The place in ayah 143 of the word that is pressed, from the first. */
private const val WORD = 4

private val listens = Standing.Listens(HandIs.Down)

private val running = ToolsAre(
    requests = listOf(
        JoinRequest(PersonId("huda"), "هدى", null, minutes = 5),
        JoinRequest(PersonId("zayd"), "زيد", 9, minutes = 3),
        JoinRequest(PersonId("reem"), "ريم", null, minutes = 0),
    ),
    seats = 9,
    place = LiveSamples.verses[1],
    goesBack = true,
    goesOn = true,
    nudges = true,
)

/** What waits in «البلاغات»: a message that three reported, which is hidden; one that one did; and a person. */
internal val theReports = listOf(
    ReportIs(
        Reported.AMessage(MessageId("7")),
        Writer(PersonId("karim"), "كريم", 4),
        reports = 3,
        words = "تابعوا قناتي ، فيها كل جديد.",
        hidden = true,
        acts = ReportAct.entries,
    ),
    ReportIs(
        Reported.AMessage(MessageId("9")),
        Writer(PersonId("rami"), "رامي", null),
        reports = 1,
        words = "كلام خارج موضوع الآيات.",
        acts = ReportAct.entries,
    ),
    ReportIs(
        Reported.APerson(PersonId("nur")),
        Writer(PersonId("nur"), "نور", 30),
        reports = 2,
        acts = listOf(ReportAct.Keep, ReportAct.StopWriting, ReportAct.Remove),
    ),
)

private val to144 = GoToSheet("البقرة ١٤٤", Named.An(LiveSamples.verses[2], PageFont.Fallback))

/** One of the stage whose microphone is open. */
private val speaks = nine[3].copy(micOpen = true)

@Composable
private fun Running(
    tools: ToolsAre = running,
    band: Int = 1,
    said: LiveSaid? = null,
    returning: Boolean = false,
    standing: Standing = listens,
    stage: List<OnStage> = nine,
) = Live(
    onAir(wheel(band), stage = stage),
    returning = returning,
    said = said,
    sound = SoundState.On(),
    standing = standing,
    tools = tools,
)

@Composable
private fun GoingTo(sheet: GoToSheet) = Running(running.copy(goTo = sheet))

@Composable
private fun Away(tools: ToolsAre, returning: Boolean = false) = Live(
    onAir(fixed(FixedWhy.LastRecited), Phase.ReciterAway, stage = listOf(reciter, speaks, nine[1], nine[2])),
    returning = returning,
    sound = SoundState.On(),
    standing = listens,
    tools = tools,
)

@Composable
private fun InABreak(
    tools: ToolsAre,
    stage: List<OnStage> = listOf(reciter, speaks, nine[1], nine[2]),
    standing: Standing = listens,
    said: LiveSaid? = null,
) = Live(
    onAir(fixed(FixedWhy.Chosen), Phase.Break, stage = stage),
    said = said,
    sound = SoundState.On(),
    heard = speak(speaks to 0.8f),
    standing = standing,
    tools = tools,
)

@Composable
private fun WithTheChat(state: LiveUiState, tools: ToolsAre = running) =
    LiveScreen(state.copy(tools = tools), onIntent = {}, still = true)

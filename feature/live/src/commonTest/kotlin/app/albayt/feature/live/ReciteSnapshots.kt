package app.albayt.feature.live

import androidx.compose.runtime.Composable
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.PlaceInMushaf
import app.albayt.core.domain.PortionInMushaf
import app.albayt.core.live.Ayah
import app.albayt.core.live.EndReason
import app.albayt.core.live.MessageId
import app.albayt.core.live.Moment
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.Portion
import app.albayt.core.live.Reaction
import app.albayt.core.live.Refusal
import app.albayt.core.live.SubjectId
import app.albayt.core.model.AyahKey
import app.albayt.core.model.PageFont
import app.albayt.core.model.ReaderPage
import app.albayt.core.realtime.Subject
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen
import app.albayt.core.ui.ScreenState
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * The reciter's page of his live (design v10 S2, S3, S3b, S4, S7) in every state it has, over a build that holds a
 * live's sound: no published build shows any of it. Light and dark at 100, 130 and 200 %; the frames the board draws
 * also at 320 dp, on a phone on its side and on a tablet. The live and its numbers are the board's; the page is the
 * Mushaf's page 22, line by line, in Digital Khatt; whatever pulses is held still.
 */
internal val reciteSnapshots = listOf(
    // S2: the microphone not asked for, allowed, refused; the press on its way; and a beginning that failed.
    SnapshotCase("recite_check", fullMatrix = true, screen = SnapshotScreen.Page) { Check(level = 0.6f) },
    SnapshotCase("recite_checkSilent") { Check(level = 0f) },
    // Something else has the microphone: there is no level to draw.
    SnapshotCase("recite_checkNoLevel") { Check() },
    SnapshotCase("recite_checkAsks", fullMatrix = true, screen = SnapshotScreen.Page) {
        Check(microphone = PhoneLeave.NotAsked)
    },
    SnapshotCase("recite_checkRefused", fullMatrix = true, screen = SnapshotScreen.Page) {
        Check(microphone = PhoneLeave.Refused)
    },
    // The second leave, where the voice server is on the house's own Wi-Fi.
    SnapshotCase("recite_checkNetworkAsks", fullMatrix = true) { Check(network = PhoneLeave.NotAsked) },
    SnapshotCase("recite_checkNetworkRefused") { Check(network = PhoneLeave.Refused) },
    SnapshotCase("recite_checkNetwork") { Check(network = PhoneLeave.Allowed) },
    SnapshotCase("recite_checkBeginning") { Check(RecitePage.Check(beginning = true)) },
    SnapshotCase("recite_checkFailed", fullMatrix = true) {
        Check(RecitePage.Check(failed = Tried(Problem.of(Cause.Offline))))
    },
    SnapshotCase("recite_checkNoAnswer") { Check(RecitePage.Check(failed = Tried(null))) },
    SnapshotCase("recite_checkVoiceAway") { Check(RecitePage.Check(failed = Tried(null, voiceAway = true))) },
    // S3: reciting with the ayah lit and his voice filling the microphone; and before he has said where he is.
    SnapshotCase("recite_reciting", fullMatrix = true, screen = SnapshotScreen.Page) { Live(reciting(), voice = 0.6f) },
    SnapshotCase("recite_silent") { Live(reciting()) },
    SnapshotCase("recite_silenceNoticed", fullMatrix = true) { Live(reciting().copy(silent = true)) },
    // Who listens: nobody yet, in words where the bar has room for them; and nobody any more.
    SnapshotCase("recite_nobodyYet", fullMatrix = true) {
        Live(reciting().copy(listeners = 0, heardNow = true), voice = 0.4f)
    },
    SnapshotCase("recite_nobodyNow") { Live(reciting().copy(listeners = 0, someoneCame = true), voice = 0.6f) },
    SnapshotCase("recite_oneListens") { Live(reciting().copy(listeners = 1, someoneCame = true), voice = 0.6f) },
    SnapshotCase("recite_loud") { Live(reciting(), voice = 1f) },
    SnapshotCase("recite_heardNow") { Live(reciting().copy(heardNow = true), voice = 0.4f) },
    // His own microphone, closed by him; and an ayah he has just pressed, lit before the live answers.
    SnapshotCase("recite_closedByHim", fullMatrix = true) { Live(reciting(Heard.ClosedByHim)) },
    SnapshotCase("recite_going") { Live(reciting().copy(going = AyahKey(2, 144)), voice = 0.6f) },
    SnapshotCase("recite_noPlace") { Live(reciting().copy(place = null)) },
    // S3b: the pressed ayah with its two acts beside it.
    SnapshotCase("recite_pressed") { Live(reciting(), pressed = AyahKey(2, 144)) },
    // S3c: a moderator nudged him at a word, with the wavy line under it and whose it is; at the ayah alone; and with a
    // service that does not say whose; and beside the line of a press of his own.
    SnapshotCase("recite_nudged", fullMatrix = true, screen = SnapshotScreen.Page) {
        Live(reciting(), voice = 0.6f, nudge = atAWord)
    },
    SnapshotCase("recite_nudgedAyah") { Live(reciting(), nudge = atAWord.copy(word = null)) },
    // The leaf turned already: the word is not in front of him, and the line names its ayah.
    SnapshotCase("recite_nudgedElsewhere") { Live(reciting(), nudge = atAWord.copy(ayah = AyahKey(2, 141))) },
    SnapshotCase("recite_nudgedNoName") { Live(reciting(), nudge = atAWord.copy(name = null)) },
    SnapshotCase("recite_nudgedAndSaid", fullMatrix = true) {
        Live(reciting(), said = ReciteSaid.NotDone(Problem.of(Cause.Service)), nudge = atAWord)
    },
    SnapshotCase("recite_busy") { Live(reciting(), busy = true) },
    SnapshotCase("recite_willShow") { Live(reciting(), said = ReciteSaid.WillShow(place(144))) },
    // Not heard for the seconds that mend by themselves: a line in the foot.
    SnapshotCase("recite_joining", fullMatrix = true) { Live(reciting(Heard.Joining)) },
    SnapshotCase("recite_cut", fullMatrix = true, screen = SnapshotScreen.Page) {
        Live(reciting(Heard.Cut).copy(returning = true))
    },
    // Not heard, and it waits for him or has lasted: the foot's whole place, for every reason.
    SnapshotCase("recite_joiningLasts") { Live(unheard(Heard.Joining)) },
    SnapshotCase("recite_cutLasts") { Live(unheard(Heard.Cut).copy(returning = true)) },
    SnapshotCase("recite_noLeave") { Live(unheard(Heard.NoLeave)) },
    SnapshotCase("recite_phoneRefuses", fullMatrix = true, screen = SnapshotScreen.Page) {
        Live(unheard(Heard.PhoneRefuses), leaves = PhoneLeaves(PhoneLeave.Refused))
    },
    SnapshotCase("recite_microphoneClosed", fullMatrix = true) { Live(unheard(Heard.MicrophoneClosed)) },
    SnapshotCase("recite_needsNetwork", fullMatrix = true) {
        Live(unheard(Heard.NeedsLocalNetwork), leaves = PhoneLeaves(PhoneLeave.Allowed, PhoneLeave.NotAsked))
    },
    SnapshotCase("recite_otherPhone") { Live(unheard(Heard.OtherPhone)) },
    SnapshotCase("recite_stopped") { Live(unheard(Heard.Stopped)) },
    SnapshotCase("recite_soundFailed", fullMatrix = true) { Live(unheard(Heard.Failed(Problem.of(Cause.Service)))) },
    // S4: the break, with the ayah the listeners are shown and with none; and its sound failing.
    SnapshotCase("recite_break", fullMatrix = true, screen = SnapshotScreen.Page) { Live(aBreak()) },
    SnapshotCase("recite_breakSpeaking") { Live(aBreak().copy(heard = Heard.Yes), voice = 0.6f) },
    // S5: the room with its voices and its requests, a full stage, and he alone in it; and a person's acts.
    SnapshotCase("recite_room", fullMatrix = true, screen = SnapshotScreen.Page) { Room(inTheRoom()) },
    SnapshotCase("recite_roomFull", fullMatrix = true) { Room(aFullRoom()) },
    SnapshotCase("recite_roomAlone") { Room(inTheRoom().copy(stage = listOf(ahmad), requests = emptyList())) },
    SnapshotCase("recite_roomPerson", fullMatrix = true) { Room(inTheRoom(), AboutPerson(PersonId("sara"))) },
    SnapshotCase("recite_roomRemove") { Room(inTheRoom(), AboutPerson(PersonId("sara"), removing = true)) },
    // S5 with the chat on: what is read and written, nothing yet, and closed on what he was writing.
    SnapshotCase("recite_roomChat", fullMatrix = true, screen = SnapshotScreen.Page) {
        Room(inTheRoom(), chat = aChat())
    },
    SnapshotCase("recite_roomChatEmpty") { Room(inTheRoom(), chat = aChat().copy(lines = emptyList(), draft = "")) },
    SnapshotCase("recite_roomChatClosed") {
        Room(inTheRoom(), chat = ChatIs(draft = "نبدأ من الآية", writing = Writing.ClosedOnWords))
    },
    // S3d: the chat over the page while he recites, on and off; M6: a message's ⋮, and removing its writer.
    SnapshotCase("recite_chatSheet", fullMatrix = true, screen = SnapshotScreen.Page) { Sheet(aChat()) },
    SnapshotCase("recite_chatSheetOff") { Sheet(ChatIs()) },
    // What came of it is said over the sheet.
    SnapshotCase("recite_chatStopped") { Sheet(aChat(), ReciteSaid.DoneInChat(ChatAct.StopWriting, "سارة")) },
    // An answer and a name, as he reads them; and he answers one himself.
    SnapshotCase("recite_roomChatAnswers", fullMatrix = true) {
        val chat = aChat().let { it.copy(lines = it.lines + anAnswer, draft = "", typed = 0) }
        Room(inTheRoom(), chat = chat.copy(replyingTo = anAnswer.quote))
    },
    SnapshotCase("recite_chatMenu", fullMatrix = true) { Room(inTheRoom(), chat = aChat().copy(menu = aMenu)) },
    SnapshotCase("recite_chatRemove") {
        Room(inTheRoom(), chat = aChat().copy(menu = aMenu.copy(removing = true)))
    },
    // S6: the questions by ayah, one subject alone, and none; S6b: an ayah of them on the page with its card.
    SnapshotCase("recite_questions", fullMatrix = true, screen = SnapshotScreen.Page) { Asked() },
    SnapshotCase("recite_questionsUnder") { Asked(SubjectId("reading")) },
    SnapshotCase("recite_questionsNone") { Asked(live = inTheRoom()) },
    SnapshotCase("recite_answering", fullMatrix = true, screen = SnapshotScreen.Page) {
        Asked(place = BreakPlace.Page)
    },
    SnapshotCase("recite_endWithQuestions") { Live(withQuestions(), sheet = LeavingSheet.End) },
    SnapshotCase("recite_breakWaits") { Live(inTheRoom()) },
    SnapshotCase("recite_breakNoAyah") { Live(aBreak().copy(shown = null)) },
    SnapshotCase("recite_breakSoundFailed") { Live(aBreak().copy(heard = Heard.Failed(Problem.of(Cause.Lost)))) },
    SnapshotCase("recite_returnedInBreak") { Live(aBreak(), said = ReciteSaid.Returned(inBreak = true)) },
    SnapshotCase("recite_returned") { Live(reciting(), said = ReciteSaid.Returned(inBreak = false)) },
    SnapshotCase("recite_notDone") { Live(reciting(), said = ReciteSaid.NotDone(Problem.of(Cause.Service))) },
    // S7, and the question that takes its place with no connection.
    SnapshotCase("recite_end", fullMatrix = true, screen = SnapshotScreen.Page) {
        Live(aBreak(), sheet = LeavingSheet.End)
    },
    SnapshotCase("recite_leaveCut", fullMatrix = true) {
        Live(reciting(Heard.Cut).copy(returning = true), sheet = LeavingSheet.LeaveCut)
    },
    // The Mushaf page while it is read, and one that could not be.
    SnapshotCase("recite_pageLoading") { Live(reciting(), page = ScreenState.Loading) },
    SnapshotCase("recite_pageError") { Live(reciting(), page = ScreenState.Offline(null)) },
    // What is said in the live's place.
    SnapshotCase("recite_loading") { Page(RecitePage.Loading) },
    SnapshotCase("recite_lost", fullMatrix = true) { Page(RecitePage.Lost(Tried(Problem.of(Cause.Lost)))) },
    SnapshotCase("recite_lostNoAnswer") { Page(RecitePage.Lost(Tried(null))) },
    SnapshotCase("recite_ended", fullMatrix = true) { Page(RecitePage.Ended(EndReason.ByTheReciter, 42.minutes)) },
    SnapshotCase("recite_endedAway") { Page(RecitePage.Ended(EndReason.ReciterAway, 1.minutes)) },
    SnapshotCase("recite_endedByModerator") { Page(RecitePage.Ended(EndReason.ByAModerator, 2.minutes)) },
    SnapshotCase("recite_endedUnknown") { Page(RecitePage.Ended(null)) },
    SnapshotCase("recite_roleGone", fullMatrix = true) { Page(RecitePage.RoleGone) },
    SnapshotCase("recite_notHis") { Page(RecitePage.Refused(Refusal.NotTheReciter)) },
    SnapshotCase("recite_noRole") { Page(RecitePage.Refused(Refusal.NotAReciter)) },
    SnapshotCase("recite_needsAccount") { Page(RecitePage.Refused(Refusal.NeedsAccount)) },
    SnapshotCase("recite_refused") { Page(RecitePage.Refused(Refusal.Removed)) },
    SnapshotCase("recite_noVoice") { Page(RecitePage.NoVoice) },
)

internal fun place(ayah: Int) = PlaceInMushaf(AyahKey(2, ayah), "البقرة", 22)

internal val hizb3 = PortionInMushaf(Portion.Hizb(3), place(142), place(202))

/** The fourth word of the ayah he is at, by one of the two who run the live. */
internal val atAWord = HisNudge(AyahKey(2, 143), word = 4, PersonId("layla"), "ليلى")

/** The reciter himself, who is on the stage for as long as the live runs. */
private val ahmad = OnStage(PersonId("ahmad"), "أحمد", 12, micOpen = true, isReciter = true)

internal fun reciting(heard: Heard = Heard.Yes) = RecitedLive(
    phase = Phase.Reciting,
    listeners = 1420,
    onAirFor = 12.minutes + 40.seconds,
    heard = heard,
    place = place(143),
)

/** The same with nobody hearing him, for longer than it may be quiet about. */
internal fun unheard(heard: Heard) = reciting(heard).copy(unheard = true)

internal fun aBreak() = RecitedLive(
    phase = Phase.Break,
    listeners = 1420,
    onAirFor = 42.minutes,
    heard = Heard.InBreak,
    shown = place(143),
    stage = listOf(ahmad.copy(micOpen = false)),
)

private fun seat(id: String, name: String?, picture: Int? = null, open: Boolean = false) =
    OnStage(PersonId(id), name, picture, open, isReciter = false)

/** A break with four on the stage, one of whom speaks, and three who ask to join. */
internal fun inTheRoom() = aBreak().copy(
    heard = Heard.Yes,
    stage = listOf(ahmad, seat("sara", "سارة", 25, open = true), seat("omar", "عمر"), seat("nour", "نور", 30)),
    requests = listOf(
        JoinRequest(PersonId("huda"), "هدى", null, minutes = 4),
        JoinRequest(PersonId("zayd"), "زيد", 9, minutes = 1),
        JoinRequest(PersonId("reem"), "ريم", null, minutes = 0),
    ),
)

internal val words = Subject(SubjectId("words"), "شرح كلمات")
private val meaning = Subject(SubjectId("meaning"), "تأويل")
private val related = Subject(SubjectId("related"), "آيات متصلة")
private val reading = Subject(SubjectId("reading"), "التلاوة")

private fun asked(ayah: Int, shown: Boolean, vararg counts: Pair<Subject, Int>) =
    AskedAyah(Ayah(2, ayah), place(ayah), counts.map { (subject, count) -> SubjectCount(subject, count) }, shown)

/** The board's own numbers: thirty-four asked about three ayahs, and the first of them is shown. */
internal fun withQuestions() = inTheRoom().copy(
    heard = Heard.InBreak,
    shown = place(143),
    questions = Questions(
        ayahs = listOf(
            asked(143, true, words to 9, meaning to 8, related to 3, reading to 1),
            asked(145, false, words to 5, meaning to 2, related to 1),
            asked(144, false, meaning to 3, reading to 2),
        ),
        subjects = listOf(words to 14, meaning to 13, related to 4, reading to 3)
            .map { (subject, count) -> SubjectCount(subject, count) },
    ),
)

/** S6b: the ayah that is shown was pressed in the questions, and its page opened beside the one he recites from. */
internal fun ReciteUiState.openedByAQuestion(nth: Int = 1) = copy(
    place = BreakPlace.Page,
    mushaf = mushaf.copy(aside = live?.shown?.let { Aside(it.key, it.page, nth) }),
)

/** All nine, and a request that has to wait; one of them has chosen no name. */
internal fun aFullRoom() = inTheRoom().copy(
    stage = inTheRoom().stage + listOf(
        seat("yusuf", "يوسف", 7),
        seat("maryam", "مريم عبد الرحمن", 22),
        seat("khalid", "خالد"),
        seat("layla", "ليلى", 33),
        seat("nameless", null),
    ),
)

internal fun mushafOf(page: ScreenState<ReaderPage>) =
    LiveMushaf(
        opening = 22,
        pages = mapOf(22 to page),
        fonts = listOf(1, 22).associateWith { PageFont.Fallback },
        inFront = 22,
    )

@Composable
private fun Check(
    page: RecitePage.Check = RecitePage.Check(),
    microphone: PhoneLeave = PhoneLeave.Allowed,
    network: PhoneLeave? = null,
    level: Float? = null,
) = Recite(
    ReciteUiState("تلاوة الصباح والمساء", hizb3, page, onThisNetwork = network != null),
    PhoneLeaves(microphone, network ?: PhoneLeave.Allowed),
    before = level,
)

@Composable
private fun Live(
    live: RecitedLive,
    leaves: PhoneLeaves = PhoneLeaves(PhoneLeave.Allowed),
    voice: Float = 0f,
    pressed: AyahKey? = null,
    sheet: LeavingSheet? = null,
    said: ReciteSaid? = null,
    busy: Boolean = false,
    page: ScreenState<ReaderPage> = ScreenState.Content(LiveSamples.page22),
    nudge: HisNudge? = null,
) = Recite(
    ReciteUiState(
        title = "تلاوة الصباح والمساء",
        portion = hizb3,
        page = RecitePage.OnAir(live),
        mushaf = mushafOf(page).copy(pressed = pressed),
        sheet = sheet,
        busy = busy,
        said = said,
        nudge = nudge,
    ),
    leaves,
    voice,
)

/** What four people wrote, two of whom run the live, and what he is writing now. */
internal fun aChat() = ChatIs(
    isOpen = true,
    lines = listOf(
        said("1", "ليلى", 33, "بدأت الاستراحة. اكتبوا أسئلتكم عن آيات اليوم.", LivePart.Moderator).copy(likes = 12),
        said("2", "سارة", 25, "هل الصبر في الآية ١٥٣ عام في كل أمر؟").copy(likes = 3, reaction = Reaction.Like),
        // How many did not like it is his to know, who runs the live.
        said("3", "يوسف", null, "أسمعكم بوضوح من ماليزيا.").copy(dislikes = 2),
        said("4", "أحمد", 12, "أجيب عن أسئلة الآية ١٥٣ الآن.", LivePart.Reciter)
            .copy(mine = true, likes = 5, mayReact = false),
        said("5", "مريم عبد الرحمن", 22, "جزاكم الله خيرًا"),
    ),
    draft = "نقرأ الآية ثم",
    typed = 13,
    writing = Writing.Open,
)

/** An answer to Sara, that names who answered her before. */
internal val anAnswer = said("6", "يوسف", null, "وهو في الآية ١٥٥ كذلك ، كما قال @أحمد").copy(
    quote = Quoted(MessageId("2"), Writer(PersonId("2"), "سارة", 25), "هل الصبر في الآية ١٥٣ عام في كل أمر؟"),
    names = listOf(32..36),
)

private fun said(id: String, name: String, picture: Int?, text: String, part: LivePart? = null) =
    ChatLine.Message(
        MessageId(id),
        Writer(PersonId(id), name, picture, part),
        text,
        Moment(73_440_000),
        mayReact = true,
    )

private val aMenu =
    ChatMenu(said("2", "سارة", 25, ""), listOf(ChatAct.Reply, ChatAct.Delete, ChatAct.StopWriting, ChatAct.Remove))

/** The chat's sheet over the page he recites from. */
@Composable
private fun Sheet(chat: ChatIs, said: ReciteSaid? = null) = Recite(
    ReciteUiState(
        title = "تلاوة الصباح والمساء",
        portion = hizb3,
        page = RecitePage.OnAir(reciting().copy(place = place(143))),
        mushaf = mushafOf(ScreenState.Content(LiveSamples.page22)),
        chat = chat,
        chatSheet = true,
        said = said,
    ),
)

@Composable
private fun Room(live: RecitedLive, about: AboutPerson? = null, chat: ChatIs = ChatIs()) = Recite(
    ReciteUiState(
        title = "تلاوة الصباح والمساء",
        portion = hizb3,
        page = RecitePage.OnAir(live),
        mushaf = mushafOf(ScreenState.Content(LiveSamples.page22)),
        place = BreakPlace.Room,
        about = about,
        chat = chat,
    ),
    voices = RoomVoices(setOf(PersonId("sara"))) { if (it.value == "sara") 0.7f else 0f },
)

@Composable
private fun Asked(
    subject: SubjectId? = null,
    live: RecitedLive = withQuestions(),
    place: BreakPlace = BreakPlace.Questions,
) = Recite(
    ReciteUiState(
        title = "تلاوة الصباح والمساء",
        portion = hizb3,
        page = RecitePage.OnAir(live),
        mushaf = mushafOf(ScreenState.Content(LiveSamples.page22)),
        place = place,
        subject = subject,
    ).let { if (place == BreakPlace.Page) it.openedByAQuestion() else it },
)

@Composable
private fun Page(page: RecitePage) = Recite(ReciteUiState("تلاوة الصباح والمساء", hizb3, page))

@Composable
private fun Recite(
    state: ReciteUiState,
    leaves: PhoneLeaves = PhoneLeaves(PhoneLeave.Allowed),
    voice: Float = 0f,
    before: Float? = null,
    voices: RoomVoices = RoomVoices(),
) = ReciteScreen(
    state,
    leaves,
    PhoneAsks({}, {}),
    {},
    level = { voice },
    before = { before },
    voices = voices,
    still = true,
)

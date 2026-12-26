package app.albayt.feature.account

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.Look
import app.albayt.core.live.RequestRefusal
import app.albayt.core.live.RequestState
import app.albayt.core.live.Role
import app.albayt.core.platform.AppVersion
import app.albayt.core.realtime.RequestForm
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * The request to become a reciter (ADR 0054; docs/specs/screens/account.md, "The request to recite"), which no
 * frame of the design draws: the row of حسابي, the person's own page in each of the request's states, the rows of
 * those who answer, their list, and one request with its two questions. Light and dark at 100, 130 and 200 %, also at
 * 320 dp; the pages also on a phone on its side and on a tablet.
 */
internal val recitingSnapshots = listOf(
    // حسابي: «اطلب أن تتلو» for a member, and «طلبك أن تتلو» with where the request stands.
    SnapshotCase("account_reciting_ask", fullMatrix = true, screen = SnapshotScreen.Page) {
        AccountScreen(AccountUiState(member, reciting = RecitingRow.Ask), {})
    },
    SnapshotCase("account_reciting_writing") { AccountScreen(account(RequestState.BeingWritten), {}) },
    SnapshotCase("account_reciting_sent", fullMatrix = true) { AccountScreen(account(RequestState.Sent), {}) },
    SnapshotCase("account_reciting_talked") { AccountScreen(account(RequestState.InConversation), {}) },
    SnapshotCase("account_reciting_declined") { AccountScreen(account(RequestState.Declined), {}) },
    // Accepted: the person is a reciter now, and still has the row, to read the answer.
    SnapshotCase("account_reciting_accepted", fullMatrix = true) {
        val reciter = member.copy(role = Role.Reciter)
        AccountScreen(AccountUiState(reciter, reciting = RecitingRow.Mine(RequestState.Accepted)), {})
    },

    // «طلبك أن تتلو», with no request: what one is, and «ابدأ الطلب».
    SnapshotCase("reciting_intro", fullMatrix = true, screen = SnapshotScreen.Page) {
        RecitingRequestScreen(mine(RecitingStage.None), {})
    },
    // Whether a notice comes to this phone, said where the page speaks of the answer: not on this phone now (turned
    // off, or the phone does not allow it), and never, in a build whose service tells no phone.
    SnapshotCase("reciting_intro_not_told_here", fullMatrix = true) {
        RecitingRequestScreen(mine(RecitingStage.None).copy(notice = NoticeLine.NotOnThisPhone), {})
    },
    SnapshotCase("reciting_intro_never_told") {
        RecitingRequestScreen(mine(RecitingStage.None).copy(notice = NoticeLine.Never), {})
    },
    SnapshotCase("reciting_sent_not_told_here", fullMatrix = true) {
        RecitingRequestScreen(mine(sent(open())).copy(notice = NoticeLine.NotOnThisPhone), {})
    },
    SnapshotCase("reciting_sent_never_told") {
        RecitingRequestScreen(mine(sent(open())).copy(notice = NoticeLine.Never), {})
    },
    // The sheet before the phone's own question, once, after the first request was sent.
    SnapshotCase("reciting_sent_leave_asked", fullMatrix = true) {
        RecitingRequestScreen(mine(sent(open())).copy(notice = NoticeLine.NotOnThisPhone), {})
        NoticeLeaveSheet(visible = true, onAllow = {}, onLater = {}, reducedMotion = true)
    },
    SnapshotCase("reciting_beginning") {
        RecitingRequestScreen(mine(RecitingStage.None).copy(work = RecitingWork.Beginning), {}, reducedMotion = true)
    },
    SnapshotCase("reciting_begin_offline", fullMatrix = true) {
        RecitingRequestScreen(mine(RecitingStage.None).failed(RecitingWork.Beginning, Cause.Offline), {})
    },
    SnapshotCase("reciting_begin_one_at_a_time") {
        RecitingRequestScreen(mine(RecitingStage.None).copy(refused = RequestRefusal.OneAtATime), {})
    },
    SnapshotCase("reciting_taken_back", fullMatrix = true) {
        RecitingRequestScreen(mine(RecitingStage.None).copy(takenBack = true), {})
    },
    // While the service is asked, as the page is before the wait has lasted; and when it could not be asked.
    SnapshotCase("reciting_asking") { RecitingRequestScreen(mine(RecitingStage.Asking), {}) },
    SnapshotCase("reciting_unknown_offline", fullMatrix = true) {
        RecitingRequestScreen(mine(RecitingStage.Unknown(Problem.of(Cause.Offline))), {})
    },
    SnapshotCase("reciting_unknown_service") {
        RecitingRequestScreen(mine(RecitingStage.Unknown(Problem.of(Cause.Service))), {})
    },
    SnapshotCase("reciting_unknown_unexpected_again") {
        RecitingRequestScreen(mine(RecitingStage.Unknown(Problem.of(Cause.Unexpected, again = true))), {})
    },
    // A page that is not this person's: the rules' reason, and nothing else.
    SnapshotCase("reciting_closed_role", fullMatrix = true) {
        RecitingRequestScreen(RecitingRequestUiState(closed = RequestRefusal.HoldsARole), {})
    },
    SnapshotCase("reciting_closed_account") {
        RecitingRequestScreen(RecitingRequestUiState(closed = RequestRefusal.NeedsAccount), {})
    },

    // Being written: the four questions, each with why it is asked.
    SnapshotCase("reciting_writing_empty", fullMatrix = true, screen = SnapshotScreen.Page) {
        RecitingRequestScreen(mine(RecitingStage.Writing, RequestForm()), {})
    },
    SnapshotCase("reciting_writing", fullMatrix = true) { RecitingRequestScreen(mine(RecitingStage.Writing), {}) },
    SnapshotCase("reciting_writing_long") { RecitingRequestScreen(mine(RecitingStage.Writing, long), {}) },
    SnapshotCase("reciting_draft_not_kept", fullMatrix = true) {
        val state = mine(RecitingStage.Writing).copy(draftFailed = Problem.of(Cause.Storage))
        RecitingRequestScreen(state, {})
    },
    SnapshotCase("reciting_sending") {
        RecitingRequestScreen(mine(RecitingStage.Writing).copy(work = RecitingWork.Sending), {}, reducedMotion = true)
    },
    SnapshotCase("reciting_send_offline", fullMatrix = true) {
        RecitingRequestScreen(mine(RecitingStage.Writing).failed(RecitingWork.Sending, Cause.Offline), {})
    },
    SnapshotCase("reciting_send_service") {
        RecitingRequestScreen(mine(RecitingStage.Writing).failed(RecitingWork.Sending, Cause.Service), {})
    },
    SnapshotCase("reciting_discard_question", fullMatrix = true) {
        RecitingRequestScreen(mine(RecitingStage.Writing).copy(takingBack = true), {})
    },

    // Sent, and in conversation.
    SnapshotCase("reciting_sent", fullMatrix = true, screen = SnapshotScreen.Page) {
        RecitingRequestScreen(mine(sent(open())), {})
    },
    SnapshotCase("reciting_talked", fullMatrix = true) {
        val state = mine(sent(open(talked = true))).copy(conversation = talk, composer = Composer("مساء السبت أيضًا"))
        RecitingRequestScreen(state, {})
    },
    SnapshotCase("reciting_say_sending") {
        val sending = Composer("نعم", sending = true)
        val state = mine(sent(open(talked = true))).copy(conversation = talk, composer = sending)
        RecitingRequestScreen(state, {}, reducedMotion = true)
    },
    SnapshotCase("reciting_say_offline", fullMatrix = true) {
        val composer = Composer("مساء السبت أيضًا", failed = Problem.of(Cause.Offline))
        RecitingRequestScreen(mine(sent(open(talked = true))).copy(conversation = talk, composer = composer), {})
    },
    SnapshotCase("reciting_say_lost") {
        val composer = Composer("نعم", failed = Problem.of(Cause.Lost))
        RecitingRequestScreen(mine(sent(open())).copy(composer = composer), {})
    },
    SnapshotCase("reciting_take_back_question", fullMatrix = true) {
        RecitingRequestScreen(mine(sent(open())).copy(takingBack = true), {})
    },
    SnapshotCase("reciting_taking_back") {
        RecitingRequestScreen(mine(sent(open())).copy(work = RecitingWork.TakingBack), {}, reducedMotion = true)
    },
    SnapshotCase("reciting_take_back_offline", fullMatrix = true) {
        RecitingRequestScreen(mine(sent(open())).failed(RecitingWork.TakingBack, Cause.Offline), {})
    },
    // An answer came first, on a phone that had not heard of it.
    SnapshotCase("reciting_refused_over", fullMatrix = true) {
        RecitingRequestScreen(mine(sent(open())).copy(refused = RequestRefusal.Over), {})
    },
    // The service could not be asked again: what the phone last knew, and a line that says so.
    SnapshotCase("reciting_stale_offline", fullMatrix = true) {
        RecitingRequestScreen(mine(sent(open(talked = true))).copy(stale = Problem.of(Cause.Offline)), {})
    },
    SnapshotCase("reciting_long_lines") {
        RecitingRequestScreen(mine(sent(open(talked = true)), long).copy(conversation = longTalk), {})
    },

    // Answered.
    SnapshotCase("reciting_accepted", fullMatrix = true, screen = SnapshotScreen.Page) {
        RecitingRequestScreen(mine(sent(RequestStanding.Accepted(at(today)))).copy(conversation = talk), {})
    },
    SnapshotCase("reciting_declined", fullMatrix = true) {
        RecitingRequestScreen(mine(sent(declined(SENTENCE))).copy(conversation = talk), {})
    },
    SnapshotCase("reciting_declined_no_sentence") { RecitingRequestScreen(mine(sent(declined(null))), {}) },
    SnapshotCase("reciting_declined_may_ask_again", fullMatrix = true) {
        val week = declined(SENTENCE, on = today.minusDays(9))
        RecitingRequestScreen(mine(sent(week)), {})
    },
    SnapshotCase("reciting_declined_another_year") {
        val late = LocalDate(2026, 12, 30)
        val at = ChangeTime(late, LocalTime(9, 12), late)
        RecitingRequestScreen(mine(sent(RequestStanding.Declined(null, at, LocalDate(2027, 1, 6), false))), {})
    },
    // The phone believed the week had passed, and the service said it had not.
    SnapshotCase("reciting_declined_not_yet") {
        val state = mine(sent(declined(null, on = today.minusDays(9)))).copy(refused = RequestRefusal.NotYet)
        RecitingRequestScreen(state, {})
    },

    // The rows of those who answer: an owner's, in «إدارة البيت», and a «مشرف أول»'s, in الإعدادات.
    SnapshotCase("house_requests", fullMatrix = true, screen = SnapshotScreen.Page) {
        HouseScreen(owners(requests = 3), {})
    },
    SnapshotCase("house_requests_none") { HouseScreen(owners(requests = 0), {}) },
    SnapshotCase("house_requests_one") { HouseScreen(owners(requests = 1), {}) },
    SnapshotCase("house_requests_two") { HouseScreen(owners(requests = 2), {}) },
    SnapshotCase("house_requests_eleven") { HouseScreen(owners(requests = 11), {}) },
    SnapshotCase("settings_requests_senior", fullMatrix = true, screen = SnapshotScreen.Page) {
        SettingsScreen(settings(HouseWay.Roles, requests = 2), {})
    },
    SnapshotCase("settings_requests_none") { SettingsScreen(settings(HouseWay.Roles, requests = 0), {}) },
    // A build whose service keeps requests and has no owner's page yet: the row stands alone.
    SnapshotCase("settings_requests_alone") { SettingsScreen(settings(null, requests = 1), {}) },

    // «طلبات التلاوة».
    SnapshotCase("requests", fullMatrix = true, screen = SnapshotScreen.Page) {
        RequestsScreen(RequestsUiState(requests = RequestList.Known(rows)), {})
    },
    SnapshotCase("requests_waiting_only") {
        RequestsScreen(RequestsUiState(requests = RequestList.Known(rows.take(2))), {})
    },
    SnapshotCase("requests_empty", fullMatrix = true) {
        RequestsScreen(RequestsUiState(requests = RequestList.Known(emptyList()), notice = NoticeLine.Arrives), {})
    },
    // A phone that is not told now, and a build whose service tells no phone: no notice is promised.
    SnapshotCase("requests_empty_not_told_here") {
        val none = RequestList.Known(emptyList())
        RequestsScreen(RequestsUiState(requests = none, notice = NoticeLine.NotOnThisPhone), {})
    },
    SnapshotCase("requests_empty_never_told") {
        RequestsScreen(RequestsUiState(requests = RequestList.Known(emptyList())), {})
    },
    SnapshotCase("requests_asking") { RequestsScreen(RequestsUiState(), {}) },
    SnapshotCase("requests_offline", fullMatrix = true) {
        RequestsScreen(RequestsUiState(requests = RequestList.Failed(Problem.of(Cause.Offline))), {})
    },
    SnapshotCase("requests_service") {
        RequestsScreen(RequestsUiState(requests = RequestList.Failed(Problem.of(Cause.Service))), {})
    },
    SnapshotCase("requests_stale_offline", fullMatrix = true) {
        RequestsScreen(RequestsUiState(requests = RequestList.Known(rows), stale = Problem.of(Cause.Offline)), {})
    },
    SnapshotCase("requests_long", fullMatrix = true) {
        val longest = rows[0].copy(name = PersonName.Chosen(LONG_NAME), firstWords = firstWords(LONG_ANSWER))
        val nameless = rows[1].copy(name = PersonName.NotChosen, picture = null, firstWords = "")
        RequestsScreen(RequestsUiState(requests = RequestList.Known(listOf(longest, nameless))), {})
    },
    SnapshotCase("requests_closed", fullMatrix = true) {
        RequestsScreen(RequestsUiState(closed = RequestRefusal.OnlyThoseWhoAnswer), {})
    },
    SnapshotCase("requests_closed_account") {
        RequestsScreen(RequestsUiState(closed = RequestRefusal.NeedsAccount), {})
    },

    // One request, for one who answers it.
    SnapshotCase("request", fullMatrix = true, screen = SnapshotScreen.Page) {
        RequestAnswerScreen(answer(open()), {})
    },
    SnapshotCase("request_talked", fullMatrix = true) {
        RequestAnswerScreen(answer(open(talked = true)).copy(conversation = theirTalk), {})
    },
    SnapshotCase("request_say_offline") {
        val composer = Composer("متى يناسبك؟", failed = Problem.of(Cause.Offline))
        RequestAnswerScreen(answer(open()).copy(composer = composer), {})
    },
    SnapshotCase("request_accept_question", fullMatrix = true) {
        RequestAnswerScreen(answer(open()).copy(accepting = AcceptSheet()), {})
    },
    SnapshotCase("request_accepting") {
        RequestAnswerScreen(answer(open()).copy(accepting = AcceptSheet(busy = true)), {}, reducedMotion = true)
    },
    SnapshotCase("request_accept_offline", fullMatrix = true) {
        RequestAnswerScreen(answer(open()).copy(accepting = AcceptSheet(failed = Problem.of(Cause.Offline))), {})
    },
    SnapshotCase("request_accept_long_name") {
        val shown = sara(open()).copy(name = PersonName.Chosen(LONG_NAME))
        RequestAnswerScreen(answer(open()).copy(stage = shown, accepting = AcceptSheet()), {})
    },
    SnapshotCase("request_decline_question", fullMatrix = true) {
        RequestAnswerScreen(answer(open()).copy(declining = DeclineSheet()), {})
    },
    SnapshotCase("request_decline_sentence", fullMatrix = true) {
        RequestAnswerScreen(answer(open()).copy(declining = DeclineSheet(SENTENCE)), {})
    },
    SnapshotCase("request_declining") {
        val sheet = DeclineSheet(SENTENCE, busy = true)
        RequestAnswerScreen(answer(open()).copy(declining = sheet), {}, reducedMotion = true)
    },
    SnapshotCase("request_decline_offline", fullMatrix = true) {
        val sheet = DeclineSheet(SENTENCE, failed = Problem.of(Cause.Offline))
        RequestAnswerScreen(answer(open()).copy(declining = sheet), {})
    },
    SnapshotCase("request_accepted", fullMatrix = true) {
        RequestAnswerScreen(answer(RequestStanding.Accepted(at(today))).copy(conversation = theirTalk), {})
    },
    SnapshotCase("request_declined", fullMatrix = true) {
        RequestAnswerScreen(answer(declined(SENTENCE)).copy(conversation = theirTalk), {})
    },
    SnapshotCase("request_declined_no_sentence") { RequestAnswerScreen(answer(declined(null)), {}) },
    // «اقبل» refused by the rule that gives any role; and an answer that another gave first.
    SnapshotCase("request_refused_role_not_given", fullMatrix = true) {
        RequestAnswerScreen(answer(open()).copy(refused = RequestRefusal.RoleNotGiven), {})
    },
    SnapshotCase("request_refused_over") {
        RequestAnswerScreen(answer(declined(null)).copy(refused = RequestRefusal.Over), {})
    },
    SnapshotCase("request_gone", fullMatrix = true) {
        RequestAnswerScreen(RequestAnswerUiState(stage = AnswerStage.Gone), {})
    },
    SnapshotCase("request_gone_refused") {
        RequestAnswerScreen(RequestAnswerUiState(stage = AnswerStage.Gone, refused = RequestRefusal.NoRequest), {})
    },
    SnapshotCase("request_asking") { RequestAnswerScreen(RequestAnswerUiState(), {}) },
    SnapshotCase("request_unknown_offline", fullMatrix = true) {
        RequestAnswerScreen(RequestAnswerUiState(stage = AnswerStage.Unknown(Problem.of(Cause.Offline))), {})
    },
    SnapshotCase("request_stale_offline") {
        RequestAnswerScreen(answer(open()).copy(stale = Problem.of(Cause.Offline)), {})
    },
    SnapshotCase("request_closed", fullMatrix = true) {
        RequestAnswerScreen(RequestAnswerUiState(closed = RequestRefusal.OnlyThoseWhoAnswer), {})
    },
    SnapshotCase("request_long", fullMatrix = true) {
        val shown = sara(open(talked = true)).copy(name = PersonName.Chosen(LONG_NAME), picture = 7)
        val lines = longTalk.map { it.copy(mine = !it.mine) }
        RequestAnswerScreen(answer(open()).copy(stage = shown, form = long, conversation = lines), {})
    },
    SnapshotCase("request_nameless") {
        val shown = sara(open()).copy(name = PersonName.NotChosen, picture = null)
        RequestAnswerScreen(answer(open()).copy(stage = shown, accepting = AcceptSheet()), {})
    },
)

private val today = LocalDate(2026, 12, 26)

private fun LocalDate.minusDays(days: Int) = LocalDate.fromEpochDays(toEpochDays() - days)

private fun at(day: LocalDate, hour: Int = 9, minute: Int = 12) = ChangeTime(day, LocalTime(hour, minute), today)

private const val LONG_NAME = "عبد الرحمن بن عبد العزيز الأول"
private const val SENTENCE = "نرجو أن تعود بعد أن تتمّ جزء عمّ على معلّم."
private const val LONG_ANSWER =
    "أتلو منذ سنوات في حلقة الحي كل أسبوع ، وأحب أن أتلو هنا سورة البقرة كاملة على مدى شهر ، " +
        "لكل من يريد أن يختم معنا ، كبارًا وصغارًا ، في المساء بعد العشاء ، وفي الفجر لمن يستيقظ ، " +
        "وأن يتابع معي كل من يحضر في مصحفه صفحة صفحة."

private val member = AccountWho.Member(
    name = "سلمى",
    picture = null,
    role = Role.Member,
    number = "48217730",
    since = LocalDate(2026, 3, 14),
)

private fun account(state: RequestState) = AccountUiState(member, reciting = RecitingRow.Mine(state))

/** A request as a person would write it, with the time zone it was sent with. */
private val written = RequestForm(
    wouldRecite = "جزء عمّ ، لمن يبدأ الحفظ",
    lookingFor = "أن أتلو لمن يستمع ويتابع في مصحفه",
    recitedBefore = "في حلقة الحي ، كل أسبوع",
    suitableTimes = "مساء الجمعة والسبت ، بعد العشاء",
    timeZone = "Asia/Amman",
)

private val long = written.copy(wouldRecite = LONG_ANSWER, lookingFor = LONG_ANSWER, recitedBefore = LONG_ANSWER)

/** As on a phone that is told of its person's account, which a signed-in person's phone is once it allows it. */
private fun mine(stage: RecitingStage, form: RequestForm = written) =
    RecitingRequestUiState(stage = stage, form = form, timeZone = "Asia/Amman", notice = NoticeLine.Arrives)

private fun RecitingRequestUiState.failed(at: RecitingWork, cause: Cause) =
    copy(failed = Problem.of(cause), failedAt = at)

private fun sent(standing: RequestStanding) = RecitingStage.Sent(standing)

private fun open(talked: Boolean = false) = RequestStanding.Open(talked, at(today))

/** Declined on [on], so asking again is possible a week later. */
private fun declined(sentence: String?, on: LocalDate = today.minusDays(1)): RequestStanding.Declined {
    val again = LocalDate.fromEpochDays(on.toEpochDays() + 7)
    return RequestStanding.Declined(sentence, at(on, 18, 30), again, mayAskAgain = again <= today)
}

/** The conversation as the person reads it, and as one who answers does. */
private val talk = listOf(
    SaidLine(mine = true, "السلام عليكم ، هل أضيف شيئًا إلى الطلب؟", at(today.minusDays(1), 19, 5)),
    SaidLine(mine = false, "وعليكم السلام. متى يناسبك أن نكتب إليك؟", at(today, 8, 40)),
)

private val theirTalk = talk.map { it.copy(mine = !it.mine) }

private val longTalk = listOf(
    SaidLine(mine = true, LONG_ANSWER, at(today, 9, 12)),
    SaidLine(mine = false, LONG_ANSWER, at(today, 9, 40)),
)

private fun owners(requests: Int) =
    HouseUiState(accounts = AccountsCount.Known(2140), lastChange = at(today), requests = requests)

private fun settings(way: HouseWay?, requests: Int) = SettingsUiState(
    look = Look(),
    update = UpdateRow(AppVersion(1000, "1.0"), selfUpdating = true),
    moonReminders = false,
    signedIn = true,
    house = way,
    requests = requests,
)

private val rows = listOf(
    RequestRow(
        person = "sara",
        name = PersonName.Chosen("سارة"),
        picture = 25,
        since = LocalDate(2026, 5, 6),
        firstWords = written.wouldRecite,
        state = RequestState.Sent,
        at = at(today),
    ),
    RequestRow(
        person = "omar",
        name = PersonName.Chosen("عمر"),
        picture = null,
        since = LocalDate(2026, 12, 2),
        firstWords = "سورة الكهف كل جمعة",
        state = RequestState.InConversation,
        at = at(today.minusDays(1), 19, 5),
    ),
    RequestRow(
        person = "nour",
        name = PersonName.Chosen("نور"),
        picture = 30,
        since = LocalDate(2026, 10, 3),
        firstWords = "قصار السور للصغار",
        state = RequestState.Accepted,
        at = at(LocalDate(2026, 12, 21)),
    ),
    RequestRow(
        person = "layla",
        name = PersonName.Chosen("ليلى"),
        picture = 33,
        since = LocalDate(2025, 12, 30),
        firstWords = "سورة يس",
        state = RequestState.Declined,
        at = at(LocalDate(2026, 12, 9)),
    ),
)

/** One request as one who answers sees it: سارة's. */
private fun answer(standing: RequestStanding) =
    RequestAnswerUiState(stage = sara(standing), form = written, told = true)

private fun sara(standing: RequestStanding) =
    AnswerStage.Shown(PersonName.Chosen("سارة"), 25, LocalDate(2026, 5, 6), standing)

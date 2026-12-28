package app.albayt.feature.dhikr

import androidx.compose.runtime.Composable
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.LiveHeard
import app.albayt.core.domain.WhyNotHeard
import app.albayt.core.live.LiveId
import app.albayt.core.live.Repeat
import app.albayt.core.live.Weekday
import app.albayt.core.model.HeardNow
import app.albayt.core.model.HeardPlace
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * ذِكر's live part and the page of every live (design v10 W2, W2b, W2c, E3, X1), each in every state it has, over
 * a build that has the service: no published build shows any of it. Light and dark at 100, 130 and 200 %; the
 * states the board draws also at 320 dp, on a phone on its side and on a tablet. The lives, their titles and the
 * people are made up; whatever pulses is held still.
 */
internal val liveSnapshots = listOf(
    // W2: a live on air, with the next one as a row. The radio is on air too, as the board draws it.
    SnapshotCase("dhikr_liveOnAir", fullMatrix = true, screen = SnapshotScreen.Page) {
        Live(LivePart.Known(listOf(evening), listOf(dawn, friday), now, zone), radio = radioOnAir)
    },
    // The same in a build that has a sound for a live: the card's two buttons, and no line under them.
    SnapshotCase("dhikr_liveOnAirHeard", fullMatrix = true, screen = SnapshotScreen.Page) { Hears(LiveHeard.None) },
    // W2d: it is heard where the person is, at the ayah the service says; and the card's other lines meanwhile.
    SnapshotCase("dhikr_liveListening", fullMatrix = true, screen = SnapshotScreen.Page) {
        Hears(heard(HeardNow.Reciting(HeardPlace("البقرة", 152))))
    },
    SnapshotCase("dhikr_liveListeningJoining") { Hears(heard(HeardNow.Joining)) },
    SnapshotCase("dhikr_liveListeningBreak") { Hears(heard(HeardNow.Break)) },
    SnapshotCase("dhikr_liveListeningAway") { Hears(heard(HeardNow.ReciterAway)) },
    SnapshotCase("dhikr_liveListeningReturning") { Hears(heard(HeardNow.Returning)) },
    // It is not heard, and why: the line under the buttons, which stay where they were.
    SnapshotCase("dhikr_liveNotHeard", fullMatrix = true) {
        Hears(LiveHeard.Over(evening.id, WhyNotHeard.Failed(Cause.Offline)))
    },
    SnapshotCase("dhikr_liveNotHeardElsewhere") { Hears(LiveHeard.Over(evening.id, WhyNotHeard.OtherPhone)) },
    SnapshotCase("dhikr_liveNotHeardNetwork") { Hears(LiveHeard.Over(evening.id, WhyNotHeard.NeedsLocalNetwork)) },
    SnapshotCase("dhikr_livePutOut") { Hears(LiveHeard.Over(evening.id, WhyNotHeard.Removed)) },
    // The sheet before the phone's own question about the devices of its network.
    SnapshotCase("dhikr_liveNetworkAsked", fullMatrix = true) {
        Hears(LiveHeard.Over(evening.id, WhyNotHeard.NeedsLocalNetwork), asking = true)
    },
    // W2b: nothing on air; the next live with «ذكّرني», then the week's others.
    SnapshotCase("dhikr_liveComing", fullMatrix = true, screen = SnapshotScreen.Page) {
        Live(LivePart.Known(emptyList(), listOf(dawn, monday, friday), now, zone))
    },
    // A reminder is asked for: the card's button and a row's bell say so, and a card says what it brings.
    SnapshotCase("dhikr_liveReminded", fullMatrix = true) {
        Live(LivePart.Known(emptyList(), listOf(dawn.copy(reminded = true), monday.copy(reminded = true)), now, zone))
    },
    // The same where the phone does not let the app notify; and a choice on its way holds the button.
    SnapshotCase("dhikr_liveNotifyOff", fullMatrix = true) {
        Live(LivePart.Known(emptyList(), listOf(dawn.copy(reminded = true)), now, zone), mayNotify = false)
    },
    // The person turned «أخبار حسابك» off on this phone; and nothing tells this phone now.
    SnapshotCase("dhikr_liveNoticesOff", fullMatrix = true) {
        Live(
            LivePart.Known(emptyList(), listOf(dawn.copy(reminded = true)), now, zone),
            state = ScheduleUiState(told = Told.TurnedOff),
        )
    },
    SnapshotCase("dhikr_liveNotTold") {
        Live(
            LivePart.Known(emptyList(), listOf(dawn.copy(reminded = true)), now, zone),
            state = ScheduleUiState(told = Told.NotTold),
        )
    },
    // A visitor: no «ذكّرني» on the card or the rows, and a card that says a reminder needs an account; with the way
    // in where the build offers one, on trial.
    SnapshotCase("dhikr_liveVisitor", fullMatrix = true, screen = SnapshotScreen.Page) {
        Live(coming, state = ScheduleUiState(viewer = Viewer(wayIn = true, onTrial = true)))
    },
    SnapshotCase("dhikr_liveVisitorNoWayIn") { Live(coming, state = ScheduleUiState(viewer = Viewer())) },
    // S0: the line of whoever may set a live. A reciter with two lives set; an owner with none.
    SnapshotCase("dhikr_liveMine", fullMatrix = true, screen = SnapshotScreen.Page) {
        Live(
            LivePart.Known(emptyList(), listOf(dawn.copy(mine = true), monday, friday.copy(mine = true)), now, zone),
            state = ScheduleUiState(viewer = Viewer(signedIn = true, recites = true)),
        )
    },
    SnapshotCase("dhikr_liveMineNone", fullMatrix = true) {
        Live(coming, state = ScheduleUiState(viewer = Viewer(signedIn = true, recites = true, owner = true)))
    },
    SnapshotCase("dhikr_liveBusy") {
        Live(LivePart.Known(emptyList(), listOf(dawn), now, zone), state = ScheduleUiState(busy = setOf(dawn.id)))
    },
    // One live to come and no other; a live whose hour is near; one that is further than the week, with «الكل».
    SnapshotCase("dhikr_liveOnlyOne") { Live(LivePart.Known(emptyList(), listOf(soon), now, zone)) },
    SnapshotCase("dhikr_liveLater") { Live(LivePart.Known(emptyList(), listOf(dawn, later), now, zone)) },
    // On air with nothing to come, a reciter with no name and a surah the bundled text does not name.
    SnapshotCase("dhikr_liveOnAirAlone") {
        val unnamed = evening.copy(reciter = null, announced = Announced.Surah(null))
        Live(LivePart.Known(listOf(unnamed), emptyList(), now, zone))
    },
    // Nothing on air and nothing announced (the map of stage 5, point 44).
    SnapshotCase("dhikr_liveNone", fullMatrix = true) { Live(LivePart.Known(emptyList(), emptyList(), now, zone)) },
    // E3: the schedule is not known, with no connection; and with a service that does not answer (point 31).
    SnapshotCase("dhikr_liveOffline", fullMatrix = true, screen = SnapshotScreen.Page) {
        Live(LivePart.Unknown(Cause.Offline), radio = RadioAir.NoConnection)
    },
    SnapshotCase("dhikr_liveService", fullMatrix = true) { Live(LivePart.Unknown(Cause.Service)) },
    SnapshotCase("dhikr_liveUnexpected") { Live(LivePart.Unknown(Cause.Unexpected)) },
    // X1: the sheet before the phone's own question.
    SnapshotCase("dhikr_liveLeave", fullMatrix = true, screen = SnapshotScreen.Page) {
        Live(coming, state = ScheduleUiState(asking = dawn.id), mayNotify = false)
    },
    // The one line over the page: a reminder that was not kept, a live that has begun, a live that has gone.
    SnapshotCase("dhikr_liveNotKept", fullMatrix = true) {
        Live(coming, state = ScheduleUiState(said = ScheduleSaid.NotKept(Problem.of(Cause.Offline))))
    },
    SnapshotCase("dhikr_liveBegan") { Live(coming, state = ScheduleUiState(said = ScheduleSaid.LiveBegan)) },
    SnapshotCase("dhikr_liveGone") { Live(coming, state = ScheduleUiState(said = ScheduleSaid.LiveGone)) },
    SnapshotCase("dhikr_liveNeedsAccount") {
        Live(coming, state = ScheduleUiState(viewer = Viewer(), said = ScheduleSaid.NeedsAccount))
    },

    // «مواعيد البث»: every live, on air first; then its other states.
    SnapshotCase("liveSchedule", fullMatrix = true, screen = SnapshotScreen.Page) {
        val coming = listOf(dawn.copy(reminded = true), monday, friday, later, range)
        Schedule(LivePart.Known(listOf(evening), coming, now, zone))
    },
    SnapshotCase("liveSchedule_empty", fullMatrix = true) {
        Schedule(LivePart.Known(emptyList(), emptyList(), now, zone))
    },
    SnapshotCase("liveSchedule_offline", fullMatrix = true) { Schedule(LivePart.Unknown(Cause.Offline)) },
    SnapshotCase("liveSchedule_service") { Schedule(LivePart.Unknown(Cause.Service)) },
    SnapshotCase("liveSchedule_notifyOff") {
        Schedule(LivePart.Known(emptyList(), listOf(dawn.copy(reminded = true), monday), now, zone), mayNotify = false)
    },
    SnapshotCase("liveSchedule_leave") {
        Schedule(coming, state = ScheduleUiState(asking = monday.id), mayNotify = false)
    },
    SnapshotCase("liveSchedule_visitor") {
        Schedule(coming, state = ScheduleUiState(viewer = Viewer(wayIn = true)))
    },
    SnapshotCase("liveSchedule_notKept") {
        Schedule(coming, state = ScheduleUiState(said = ScheduleSaid.NotKept(Problem.of(Cause.Service, again = true))))
    },

    // S1, «بث جديد»: as it opens, with nothing written; whole, with a surah, a later day and chosen weekdays.
    SnapshotCase("livePlan", fullMatrix = true, screen = SnapshotScreen.Page) { Plan(plan) },
    SnapshotCase("livePlan_whole", fullMatrix = true, screen = SnapshotScreen.Page) { Plan(whole) },
    // «أيام محددة» with the day's own weekday alone; a title past its longest; an hour that has passed; every day.
    SnapshotCase("livePlan_ownDay") { Plan(whole.copy(days = setOf(Weekday.Friday))) },
    SnapshotCase("livePlan_longTitle") { Plan(whole.copy(title = "ت".repeat(61))) },
    SnapshotCase("livePlan_passed", fullMatrix = true) { Plan(whole.copy(day = today, hour = 20, passed = true)) },
    SnapshotCase("livePlan_daily") { Plan(whole.copy(repeat = RepeatKind.Daily, kind = PortionKind.Juz, number = 30)) },
    // A surah the bundled text does not name; the last hizb and the first hour, where a stepper has nowhere to go.
    SnapshotCase("livePlan_ends") {
        Plan(plan.copy(kind = PortionKind.Hizb, number = 60, title = "ختم", day = today, hour = 0, minute = 55))
    },
    SnapshotCase("livePlan_surahUnnamed") { Plan(whole.copy(surah = null)) },
    // On its way; refused; failed, with its cause and a way to try again.
    SnapshotCase("livePlan_busy") { Plan(whole.copy(busy = true)) },
    SnapshotCase("livePlan_notAReciter") { Plan(whole.copy(said = PlanSaid.NotAReciter)) },
    SnapshotCase("livePlan_notSet", fullMatrix = true) {
        Plan(whole.copy(said = PlanSaid.NotSet(Problem.of(Cause.Offline))))
    },
    SnapshotCase("livePlan_notSetService") {
        Plan(whole.copy(said = PlanSaid.NotSet(Problem.of(Cause.Service, again = true))))
    },
    // A live its person set: its plan, «احفظ التغيير» and «ألغِ هذا البث»; the question before; one that is gone.
    SnapshotCase("livePlan_mine", fullMatrix = true, screen = SnapshotScreen.Page) { Plan(mine) },
    SnapshotCase(
        "livePlan_cancel",
        fullMatrix = true,
        screen = SnapshotScreen.Page,
    ) { Plan(mine.copy(cancelling = true)) },
    SnapshotCase("livePlan_cancelNear") { Plan(mine.copy(cancelling = true, near = true)) },
    SnapshotCase("livePlan_notCancelled") {
        Plan(mine.copy(said = PlanSaid.NotCancelled(Problem.of(Cause.Lost))))
    },
    SnapshotCase("livePlan_begun") { Plan(mine.copy(said = PlanSaid.Begun)) },
    SnapshotCase("livePlan_gone", fullMatrix = true) { Plan(mine.copy(gone = true, said = PlanSaid.Gone)) },
    SnapshotCase("livePlan_loading") { Plan(mine.copy(ready = false)) },

    // In a build that has a sound for a live (S0's «ابدأ», S1's «الآن»): the line of a live about to begin and of one
    // on air; a new live for now, and for later; and the page of one already set.
    SnapshotCase("dhikr_mineReady", fullMatrix = true, screen = SnapshotScreen.Page) {
        Live(LivePart.Known(emptyList(), listOf(soon.copy(mine = true), monday), now, zone), state = reciter)
    },
    SnapshotCase("dhikr_mineOnAir", fullMatrix = true, screen = SnapshotScreen.Page) {
        Live(LivePart.Known(listOf(evening.copy(mine = true)), listOf(monday), now, zone), state = reciter)
    },
    SnapshotCase("livePlan_now", fullMatrix = true, screen = SnapshotScreen.Page) {
        Plan(plan.copy(begins = true, atOnce = true, title = "تلاوة الليل"))
    },
    SnapshotCase("livePlan_later", fullMatrix = true) { Plan(whole.copy(begins = true)) },
    SnapshotCase("livePlan_mineHeard") { Plan(mine.copy(begins = true)) },
)

private val zone = TimeZone.UTC

/** A Friday, at nine in the evening. */
private val now = Instant.parse("2027-01-01T21:00:00Z")
private val radioOnAir = RadioAir.Playing(surah = "البقرة", next = "آل عمران")

private val evening = LiveOnAir(LiveId("evening"), "تلاوة المساء", "أحمد", Announced.Hizb(3), listeners = 1420)
private val dawn = LiveToCome(
    id = LiveId("dawn"),
    title = "تلاوة الفجر",
    reciter = "أنس",
    announced = Announced.Hizb(1),
    at = now + 9.hours,
    repeat = Repeat.Daily,
    soon = false,
    reminded = false,
)
private val monday = dawn.copy(
    id = LiveId("monday"),
    title = "تلاوة: سورة يس",
    reciter = "يوسف",
    announced = Announced.Surah("يس"),
    at = now + 2.days + 22.hours,
    repeat = Repeat.Once,
)
private val friday = dawn.copy(
    id = LiveId("friday"),
    title = "تلاوة الجمعة",
    reciter = "فاطمة",
    announced = Announced.Surah("الكهف"),
    at = now + 6.days + 23.hours,
    repeat = Repeat.OnDays(setOf(Weekday.Friday)),
)
private val later = dawn.copy(
    id = LiveId("later"),
    title = "تلاوة الصباح والمساء من سورة البقرة إلى آخر سورة آل عمران",
    reciter = "عبد الرحمن بن عبد العزيز الأول",
    announced = Announced.Juz(30),
    at = now + 16.days,
    repeat = Repeat.OnDays(setOf(Weekday.Monday, Weekday.Thursday, Weekday.Saturday)),
)
private val range = dawn.copy(
    id = LiveId("range"),
    title = "آيات الصيام",
    reciter = null,
    announced = Announced.Range("البقرة", 183, "البقرة", 187),
    at = now + 20.days,
    repeat = Repeat.Once,
)
private val soon =
    dawn.copy(id = LiveId("soon"), title = "تلاوة المساء", at = now + 8.minutes, repeat = Repeat.Once, soon = true)
private val reciter = ScheduleUiState(viewer = Viewer(signedIn = true, recites = true), canBeHeard = true)
private val coming = LivePart.Known(emptyList(), listOf(dawn, monday, friday), now, zone)

@Composable
private fun Live(
    part: LivePart,
    state: ScheduleUiState = ScheduleUiState(),
    radio: RadioAir = RadioAir.Stopped,
    mayNotify: Boolean = true,
) = DhikrScreen(DhikrUiState(radio), {}, still = true, live = state.copy(part = part), mayNotify = mayNotify)

/** The evening's live on the air, in a build that has a sound for it, as this phone hears it. */
@Composable
private fun Hears(heard: LiveHeard, asking: Boolean = false) = Live(
    LivePart.Known(listOf(evening), listOf(dawn, friday), now, zone),
    state = ScheduleUiState(canBeHeard = true, heard = heard, askingNetwork = asking),
)

private fun heard(now: HeardNow) = LiveHeard.On(evening.id, evening.title, now)

private val today = LocalDate(2027, 1, 1)
private val plan = LivePlanUiState(longest = 60, today = today, day = today, hour = 22, minute = 0)
private val whole = plan.copy(
    kind = PortionKind.Surah,
    number = 18,
    surah = "الكهف",
    title = "تلاوة الجمعة",
    day = LocalDate(2027, 1, 8),
    hour = 20,
    minute = 30,
    repeat = RepeatKind.Days,
    days = setOf(Weekday.Friday, Weekday.Monday),
)
private val mine = whole.copy(live = LiveId("friday"))

@Composable
private fun Plan(state: LivePlanUiState) = LivePlanScreen(state, {}, still = true)

@Composable
private fun Schedule(part: LivePart, state: ScheduleUiState = ScheduleUiState(), mayNotify: Boolean = true) =
    ScheduleScreen(state.copy(part = part), {}, mayNotify = mayNotify, still = true)

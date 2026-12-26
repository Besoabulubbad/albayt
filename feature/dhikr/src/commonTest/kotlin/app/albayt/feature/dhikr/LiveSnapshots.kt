package app.albayt.feature.dhikr

import androidx.compose.runtime.Composable
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.LiveId
import app.albayt.core.live.Repeat
import app.albayt.core.live.Weekday
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen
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
    // W2b: nothing on air; the next live with «ذكّرني», then the week's others.
    SnapshotCase("dhikr_liveComing", fullMatrix = true, screen = SnapshotScreen.Page) {
        Live(LivePart.Known(emptyList(), listOf(dawn, monday, friday), now, zone))
    },
    // A reminder is asked for: the card's button and a row's bell say so, and a card says that none is sent yet.
    SnapshotCase("dhikr_liveReminded", fullMatrix = true) {
        Live(LivePart.Known(emptyList(), listOf(dawn.copy(reminded = true), monday.copy(reminded = true)), now, zone))
    },
    // The same where the phone does not let the app notify; and a choice on its way holds the button.
    SnapshotCase("dhikr_liveNotifyOff", fullMatrix = true) {
        Live(LivePart.Known(emptyList(), listOf(dawn.copy(reminded = true)), now, zone), mayNotify = false)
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
    SnapshotCase("liveSchedule_notKept") {
        Schedule(coming, state = ScheduleUiState(said = ScheduleSaid.NotKept(Problem.of(Cause.Service, again = true))))
    },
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
private val coming = LivePart.Known(emptyList(), listOf(dawn, monday, friday), now, zone)

@Composable
private fun Live(
    part: LivePart,
    state: ScheduleUiState = ScheduleUiState(),
    radio: RadioAir = RadioAir.Stopped,
    mayNotify: Boolean = true,
) = DhikrScreen(DhikrUiState(radio), {}, still = true, live = state.copy(part = part), mayNotify = mayNotify)

@Composable
private fun Schedule(part: LivePart, state: ScheduleUiState = ScheduleUiState(), mayNotify: Boolean = true) =
    ScheduleScreen(state.copy(part = part), {}, mayNotify = mayNotify, still = true)

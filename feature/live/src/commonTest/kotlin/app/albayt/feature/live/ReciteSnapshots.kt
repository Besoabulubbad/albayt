package app.albayt.feature.live

import androidx.compose.runtime.Composable
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.PlaceInMushaf
import app.albayt.core.domain.PortionInMushaf
import app.albayt.core.live.EndReason
import app.albayt.core.live.Phase
import app.albayt.core.live.Portion
import app.albayt.core.live.Refusal
import app.albayt.core.model.AyahKey
import app.albayt.core.model.PageFont
import app.albayt.core.model.ReaderPage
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
    SnapshotCase("recite_check", fullMatrix = true, screen = SnapshotScreen.Page) { Check() },
    SnapshotCase("recite_checkAsks", fullMatrix = true, screen = SnapshotScreen.Page) {
        Check(microphone = MicrophoneLeave.NotAsked)
    },
    SnapshotCase("recite_checkRefused", fullMatrix = true, screen = SnapshotScreen.Page) {
        Check(microphone = MicrophoneLeave.Refused)
    },
    SnapshotCase("recite_checkBeginning") { Check(RecitePage.Check(beginning = true)) },
    SnapshotCase("recite_checkFailed", fullMatrix = true) {
        Check(RecitePage.Check(failed = Tried(Problem.of(Cause.Offline))))
    },
    SnapshotCase("recite_checkNoAnswer") { Check(RecitePage.Check(failed = Tried(null))) },
    SnapshotCase("recite_checkVoiceAway") { Check(RecitePage.Check(failed = Tried(null, voiceAway = true))) },
    // S3: reciting with the ayah lit; and before he has said where he is.
    SnapshotCase("recite_reciting", fullMatrix = true, screen = SnapshotScreen.Page) { Live(reciting()) },
    SnapshotCase("recite_noPlace") { Live(reciting().copy(place = null)) },
    // S3b: the pressed ayah with its two acts beside it.
    SnapshotCase("recite_pressed") { Live(reciting(), pressed = AyahKey(2, 144)) },
    SnapshotCase("recite_busy") { Live(reciting(), busy = true) },
    SnapshotCase("recite_willShow") { Live(reciting(), said = ReciteSaid.WillShow(place(144))) },
    // Not heard, for every reason, each with what can be done.
    SnapshotCase("recite_joining", fullMatrix = true) { Live(reciting(Heard.Joining)) },
    SnapshotCase("recite_noLeave") { Live(reciting(Heard.NoLeave)) },
    SnapshotCase("recite_phoneRefuses", fullMatrix = true, screen = SnapshotScreen.Page) {
        Live(reciting(Heard.PhoneRefuses), microphone = MicrophoneLeave.Refused)
    },
    SnapshotCase("recite_microphoneClosed", fullMatrix = true) { Live(reciting(Heard.MicrophoneClosed)) },
    SnapshotCase("recite_needsNetwork") { Live(reciting(Heard.NeedsLocalNetwork)) },
    SnapshotCase("recite_otherPhone") { Live(reciting(Heard.OtherPhone)) },
    SnapshotCase("recite_stopped") { Live(reciting(Heard.Stopped)) },
    SnapshotCase("recite_soundFailed", fullMatrix = true) { Live(reciting(Heard.Failed(Problem.of(Cause.Service)))) },
    SnapshotCase("recite_cut", fullMatrix = true, screen = SnapshotScreen.Page) {
        Live(reciting(Heard.Cut).copy(returning = true))
    },
    // S4: the break, with the ayah the listeners are shown and with none; and its sound failing.
    SnapshotCase("recite_break", fullMatrix = true, screen = SnapshotScreen.Page) { Live(aBreak()) },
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

internal fun reciting(heard: Heard = Heard.Yes) = RecitedLive(
    phase = Phase.Reciting,
    listeners = 1420,
    onAirFor = 12.minutes + 40.seconds,
    heard = heard,
    place = place(143),
)

internal fun aBreak() = RecitedLive(
    phase = Phase.Break,
    listeners = 1420,
    onAirFor = 42.minutes,
    heard = Heard.InBreak,
    shown = place(143),
)

internal fun mushafOf(page: ScreenState<ReaderPage>) =
    LiveMushaf(
        opening = 22,
        pages = mapOf(22 to page),
        fonts = listOf(1, 22).associateWith { PageFont.Fallback },
    )

@Composable
private fun Check(
    page: RecitePage.Check = RecitePage.Check(),
    microphone: MicrophoneLeave = MicrophoneLeave.Allowed,
) = Recite(ReciteUiState("تلاوة الصباح والمساء", hizb3, page), microphone)

@Composable
private fun Live(
    live: RecitedLive,
    microphone: MicrophoneLeave = MicrophoneLeave.Allowed,
    pressed: AyahKey? = null,
    sheet: LeavingSheet? = null,
    said: ReciteSaid? = null,
    busy: Boolean = false,
    page: ScreenState<ReaderPage> = ScreenState.Content(LiveSamples.page22),
) = Recite(
    ReciteUiState(
        title = "تلاوة الصباح والمساء",
        portion = hizb3,
        page = RecitePage.OnAir(live),
        mushaf = mushafOf(page).copy(pressed = pressed),
        sheet = sheet,
        busy = busy,
        said = said,
    ),
    microphone,
)

@Composable
private fun Page(page: RecitePage) = Recite(ReciteUiState("تلاوة الصباح والمساء", hizb3, page))

@Composable
private fun Recite(state: ReciteUiState, microphone: MicrophoneLeave = MicrophoneLeave.Allowed) =
    ReciteScreen(state, microphone, PhoneAsks({}, {}), {}, still = true)

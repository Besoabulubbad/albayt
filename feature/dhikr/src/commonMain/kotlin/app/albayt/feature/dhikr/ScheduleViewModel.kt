package app.albayt.feature.dhikr

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsEvent
import app.albayt.core.analytics.ScreenName
import app.albayt.core.analytics.ScreenStateCode
import app.albayt.core.common.AppClock
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.LiveBeside
import app.albayt.core.domain.LiveHeard
import app.albayt.core.domain.Radio
import app.albayt.core.domain.WhyNotHeard
import app.albayt.core.live.LiveId
import app.albayt.core.live.Phase
import app.albayt.core.live.Portion
import app.albayt.core.model.HeardNow
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.LiveCard
import app.albayt.core.realtime.Notices
import app.albayt.core.realtime.NoticesState
import app.albayt.core.realtime.Schedule
import app.albayt.core.realtime.ScheduleRefusal
import app.albayt.core.realtime.ScheduleState
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionState
import app.albayt.core.ui.ProblemButton
import app.albayt.core.ui.ScreenViewModel
import app.albayt.core.ui.lines
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * The live's part of ذِكر, and the page of every live («الكل»), over the seam's schedule (design v10 W2, W2b, W2c,
 * E3, X1; docs/specs/realtime.md, "The schedule"). One ViewModel serves both: they show the same schedule, cut two
 * ways, and a reminder asked on one is on the other at once.
 *
 * - **It shows what the schedule says, and never more.** A build with no service is told "not here", and nothing of
 *   a live is drawn. A schedule that cannot be known is said with its cause; what was last known is not shown in
 *   its place, since a live that was on air then may be over now.
 * - **On air** is a live the rules call running: reciting, in a break, or waiting for a reciter who dropped. A live
 *   that ended and keeps its chat is neither on air nor to come, and is not listed: its page comes with the live's
 *   own screens.
 * - **The schedule is asked again whenever the page comes on screen** (the map of stage 5, point 42), and the
 *   lines' "today" and "in nine hours" are counted from that moment, and again each minute while the page stands.
 * - **«ذكّرني» is the service's to keep,** for the person who is signed in (ADR 0054, amended): the bell and the
 *   button follow the schedule, not the press. Where the phone does not let the app notify, turning one on asks
 *   first (X1): «اسمح» keeps the choice and opens the phone's own question; «ليس الآن» keeps nothing. One choice at
 *   a time for a live. The service then tells that person's phones a little before the hour, and again when the
 *   live begins. A visitor is offered none: a reminder is sent to the phone of an account.
 * - **Who looks** is the session's to say ([Viewer]): whoever may recite has the line that sets a live (S0), and a
 *   live they set is marked theirs.
 * - **The page follows the seam's state,** which may move by itself: the real service says when the schedule moved.
 *   That word may be lost, and it is not sent for the count of who listens, so the schedule is asked again with each
 *   minute's beat while the page stands, as it is whenever the page comes on screen.
 * - **A refusal is said in its own words,** and a failure in its cause's, with «أعد المحاولة» where that can help.
 * - **How long that line stays** (the design's answers of 30 December 2026). One with «أعد المحاولة» stays until
 *   the button is pressed, the page is left ([ScheduleIntent.SaidRead]), or there is nothing left for it to mend:
 *   the schedule says the reminder is as it was asked, or the live is no longer among those to come. One with
 *   nothing to press goes by itself after [SAID_FOR].
 * - **«استمع» hears a live where the person is** (W2d; docs/specs/live-heard-beside.md): [LiveBeside] holds it for the
 *   whole app, so it goes on when this page is left, and the card shows it whoever asked for it. Where the phone may
 *   not reach the devices of its network yet, a sheet says why first (X1's manner), and the phone's yes listens again.
 *
 * Counted (tracking plan): `live_remind` with `on`, when a choice was kept; and the dead end of [screen], `offline`
 * or `error` while the schedule cannot be known and, on the page of every live, `empty` when it holds none, each
 * once in a visit. Never which live, who recites or when.
 */
// The three areas of the seam it shows, the live that is heard, the surahs' names, the clock, the counts, whose dead
// ends, and the beat.
@Suppress("LongParameterList")
class ScheduleViewModel(
    private val schedule: Schedule,
    session: Session,
    notices: Notices,
    private val beside: LiveBeside,
    private val radio: Radio,
    private val clock: AppClock,
    private val analytics: Analytics,
    /** The screen whose dead ends these are: ذِكر, or the page of every live. */
    private val screen: ScreenName,
    /** A beat each time the lines should be read against the clock again: each minute, unless a test holds it. */
    beats: Flow<Unit> = everyMinute(),
) : ScreenViewModel<ScheduleUiState, ScheduleIntent, ScheduleEffect>(
    ScheduleUiState(
        part = quick(schedule.state.value),
        viewer = viewer(session.state.value),
        told = told(notices.state.value),
        canBeHeard = beside.canBeHeard,
        heard = beside.state.value,
    ),
) {

    /** The last choice that was not kept: what «أعد المحاولة» asks again. */
    private var asked: Pair<LiveId, Boolean>? = null

    /** The time of a line that has nothing to press, while it runs. */
    private var saidGoes: Job? = null
    private var failures = 0
    private val deadEnds = HashSet<ScreenStateCode>()

    /** The live «استمع» was last pressed for on this page: the sheet about the phone's network is for that press. */
    private var pressed: LiveId? = null

    /** How often in a row a live could not be heard, as the live's own page counts it. */
    private var soundFailures = 0

    init {
        // Who looks decides what is offered: a reminder to someone signed in, the reciter's line to who may recite.
        // A live's «mine» follows it, so the schedule is read again for whoever is there now.
        //
        // A reading takes time (each surah it names is read from the phone), so the two are read as one, and only
        // the newest reading is shown: one begun for the schedule as it was, or before the person was known, is
        // dropped when a newer begins. Read apart, the older could end last and stay on the page, and a reciter
        // whose live was on air was left without the line that takes him back to it.
        launch {
            combine(schedule.state, session.state) { lives, who -> lives to who }.collectLatest { (lives, who) ->
                val made = part(lives, who)
                setState { copy(viewer = viewer(who), part = made) }
                if (nothingLeftToMend(lives)) forget()
            }
        }
        launch { notices.state.collect { state -> setState { copy(told = told(state)) } } }
        launch { beside.state.collect(::hears) }
        // The lines say "in nine hours": they follow the phone's clock while the page stands. So does the schedule:
        // what the service said by itself may be lost, so it is asked again with each beat, quietly.
        launch {
            beats.collect {
                setState { copy(part = part.at(clock.now())) }
                if (currentState.part != LivePart.NotHere) launch { schedule.refresh() }
            }
        }
    }

    @Suppress("CyclomaticComplexMethod") // one line for each thing the page asks: the list is the point
    override fun handle(intent: ScheduleIntent) {
        when (intent) {
            ScheduleIntent.Back -> sendEffect(ScheduleEffect.Back)
            ScheduleIntent.Shown -> shown()
            ScheduleIntent.OpenAll -> sendEffect(ScheduleEffect.OpenAll)
            ScheduleIntent.Retry -> retry()
            is ScheduleIntent.Remind -> remind(intent)
            ScheduleIntent.Allow -> allowed()
            ScheduleIntent.NotNow -> setState { copy(asking = null) }
            ScheduleIntent.OpenNotifySettings -> sendEffect(ScheduleEffect.AskLeave)
            ScheduleIntent.RetryRemind -> asked?.let { (live, on) -> keep(live, on) }
            ScheduleIntent.SaidRead -> forget()
            ScheduleIntent.SignIn -> sendEffect(ScheduleEffect.OpenSignIn)
            ScheduleIntent.OpenNews -> sendEffect(ScheduleEffect.OpenNews)
            ScheduleIntent.NewLive -> if (currentState.viewer.recites) sendEffect(ScheduleEffect.OpenPlan(null))
            is ScheduleIntent.OpenMine -> sendEffect(ScheduleEffect.OpenPlan(intent.live))
            is ScheduleIntent.Open -> sendEffect(ScheduleEffect.OpenLive(intent.live))
            is ScheduleIntent.Listen -> {
                pressed = intent.live
                listen(intent.live)
            }
            ScheduleIntent.StopListening -> beside.stop()
            is ScheduleIntent.AllowNetwork -> {
                setState { copy(askingNetwork = false) }
                sendEffect(ScheduleEffect.AskNetwork(intent.orSettings))
            }
            ScheduleIntent.NetworkLater -> setState { copy(askingNetwork = false) }
            is ScheduleIntent.NetworkAnswered -> if (intent.allowed) hearsAfterAll()
            is ScheduleIntent.Recite -> if (currentState.canBeHeard) sendEffect(ScheduleEffect.OpenRecite(intent.live))
        }
    }

    private fun listen(live: LiveId) =
        beside.listen(live, (currentState.part as? LivePart.Known)?.onAir?.firstOrNull { it.id == live }?.title)

    /** The phone lets the app reach its network: the live whose sound waited for that is listened to, with no press. */
    private fun hearsAfterAll() {
        val waits = currentState.heard as? LiveHeard.Over ?: return
        if (waits.why == WhyNotHeard.NeedsLocalNetwork) listen(waits.live)
    }

    /**
     * What this phone hears, for its card. The sheet about the phone's network is for a press on this page alone: a
     * live that was asked for elsewhere says there what it is missing.
     */
    private fun hears(now: LiveHeard) {
        val over = now as? LiveHeard.Over
        val again = over?.why is WhyNotHeard.Failed && soundFailures++ > 0
        if (now is LiveHeard.On && now.now != HeardNow.Joining) soundFailures = 0
        val needsLeave = over?.why == WhyNotHeard.NeedsLocalNetwork && over.live == pressed
        setState { copy(heard = now, failedAgain = again, askingNetwork = needsLeave) }
    }

    /** «ذكّرني», or taking it back: turning one on asks first where the phone does not let the app notify (X1). */
    private fun remind(intent: ScheduleIntent.Remind) {
        if (intent.on && !intent.mayNotify) {
            setState { copy(asking = intent.live, said = null) }
        } else {
            keep(intent.live, intent.on)
        }
    }

    /** «اسمح», on the sheet: the reminder is kept, and the phone's own question is opened. */
    private fun allowed() {
        val live = currentState.asking ?: return
        setState { copy(asking = null) }
        sendEffect(ScheduleEffect.AskLeave)
        keep(live, on = true)
    }

    /** The page is on screen: its lines are counted from now, and the schedule is asked again, quietly. */
    private fun shown() {
        if (currentState.part == LivePart.NotHere) return
        setState { copy(part = part.at(clock.now())) }
        // What it answers is in the schedule's own state: nothing more is said of this ask.
        launch { schedule.refresh() }
    }

    private fun retry() {
        if (currentState.refreshing || currentState.part == LivePart.NotHere) return
        setState { copy(refreshing = true) }
        launch {
            schedule.refresh()
            setState { copy(refreshing = false) }
        }
    }

    private fun keep(live: LiveId, on: Boolean) {
        if (live in currentState.busy) return
        asked = live to on
        say(null)
        setState { copy(busy = busy + live) }
        write {
            val said = when (val answer = schedule.remind(live, on)) {
                is Answer.Done -> {
                    failures = 0
                    asked = null
                    analytics.log(AnalyticsEvent.LiveRemind(on))
                    null
                }
                is Answer.Refused -> {
                    asked = null
                    when (answer.why) {
                        ScheduleRefusal.NoSuchLive -> ScheduleSaid.LiveGone
                        ScheduleRefusal.AlreadyBegun -> ScheduleSaid.LiveBegan
                        ScheduleRefusal.NeedsAccount -> ScheduleSaid.NeedsAccount
                    }
                }
                is Answer.Failed -> ScheduleSaid.NotKept(Problem.of(answer.cause, again = failures++ > 0))
            }
            setState { copy(busy = busy - live) }
            say(said)
        }
    }

    /**
     * Says [said] over the page, or takes the line away. A line with nothing to press goes by itself; one that
     * offers «أعد المحاولة» waits for the person.
     */
    private fun say(said: ScheduleSaid?) {
        saidGoes?.cancel()
        setState { copy(said = said) }
        if (said == null || said.mends) return
        saidGoes = launch {
            delay(SAID_FOR)
            setState { if (this.said == said) copy(said = null) else this }
        }
    }

    /** Takes the line away with what it offered: «أعد المحاولة» has nothing to ask again. */
    private fun forget() {
        asked = null
        failures = 0
        say(null)
    }

    /**
     * Whether the line that offers to try a reminder again has nothing left to mend, by what the schedule now says:
     * the reminder is as it was asked (the answer was lost, not the choice), or the live is no longer to come.
     */
    private fun nothingLeftToMend(state: ScheduleState): Boolean {
        val (live, on) = asked ?: return false
        if (currentState.said?.mends != true || state !is ScheduleState.Known) return false
        val card = state.lives.firstOrNull { it.id == live }
        return card == null || !card.phase.toCome || card.reminded == on
    }

    /** Work of this page that failed and that nothing caught, while a choice was on its way: it was not kept. */
    override fun failed(cause: Cause) {
        if (currentState.busy.isEmpty()) return super.failed(cause)
        setState { copy(busy = emptySet()) }
        say(ScheduleSaid.NotKept(Problem.of(cause, again = failures++ > 0)))
    }

    /** The schedule as the page shows it, with its surahs named; and its dead end counted, once in a visit. */
    private suspend fun part(state: ScheduleState, who: SessionState): LivePart {
        val part = when (state) {
            ScheduleState.NotHere -> LivePart.NotHere
            ScheduleState.Loading -> LivePart.Loading
            is ScheduleState.Unknown -> LivePart.Unknown(state.cause)
            is ScheduleState.Known -> LivePart.Known(
                onAir = state.lives.filter { it.phase.running }.map { it.onAir(who) },
                coming = state.lives.filter { it.phase.toCome }.map { it.toCome(who) },
                now = clock.now(),
                zone = clock.timeZone,
            )
        }
        deadEnd(part)?.let { code -> if (deadEnds.add(code)) analytics.log(AnalyticsEvent.ScreenState(screen, code)) }
        return part
    }

    private fun deadEnd(part: LivePart): ScreenStateCode? = when (part) {
        is LivePart.Unknown -> if (part.cause == Cause.Offline) ScreenStateCode.Offline else ScreenStateCode.Error
        // ذِكر with no live in its schedule is no dead end: its radio is there. The page of every live is one.
        is LivePart.Known -> ScreenStateCode.Empty.takeIf {
            screen == ScreenName.LiveSchedule && part.onAir.isEmpty() && part.coming.isEmpty()
        }
        LivePart.NotHere, LivePart.Loading -> null
    }

    private suspend fun LiveCard.onAir(who: SessionState) =
        LiveOnAir(id, title, reciter.name, announced(portion), listeners, mine(who))

    private suspend fun LiveCard.toCome(who: SessionState) = LiveToCome(
        id = id,
        title = title,
        reciter = reciter.name,
        announced = announced(portion),
        at = at?.let { Instant.fromEpochMilliseconds(it.ms) },
        repeat = repeat,
        soon = phase == Phase.AboutToBegin,
        reminded = reminded,
        mine = mine(who),
    )

    private fun LiveCard.mine(who: SessionState): Boolean = reciter.id == (who as? SessionState.SignedIn)?.account?.id

    private suspend fun announced(portion: Portion): Announced = when (portion) {
        is Portion.Hizb -> Announced.Hizb(portion.number)
        is Portion.Juz -> Announced.Juz(portion.number)
        is Portion.Surah -> Announced.Surah(radio.surahName(portion.number))
        is Portion.Range -> Announced.Range(
            fromSurah = radio.surahName(portion.from.surah),
            fromAyah = portion.from.ayah,
            toSurah = radio.surahName(portion.to.surah),
            toAyah = portion.to.ayah,
        )
    }

    private companion object {
        /**
         * How long a line with nothing to press stays: the design's six seconds for a failure said with the alert
         * mark, two more than a confirmation.
         */
        val SAID_FOR = 6.seconds

        /** Whether the line offers «أعد المحاولة»: as the page draws it, from the problem's own lines. */
        val ScheduleSaid.mends: Boolean
            get() = this is ScheduleSaid.NotKept && problem.lines()?.button == ProblemButton.Retry

        /** A beat a minute, for as long as it is listened to. */
        fun everyMinute(): Flow<Unit> = flow {
            while (true) {
                delay(1.minutes)
                emit(Unit)
            }
        }

        fun viewer(session: SessionState): Viewer = when (session) {
            is SessionState.SignedIn -> session.account.role.let { role ->
                Viewer(signedIn = true, recites = role.recites, owner = role.isOwner)
            }
            is SessionState.SignedOut -> Viewer(wayIn = session.offered.isNotEmpty(), onTrial = session.onTrial)
            is SessionState.SigningIn -> Viewer()
        }

        fun told(notices: NoticesState): Told = when {
            notices !is NoticesState.Here || notices.failed != null -> Told.NotTold
            !notices.wanted -> Told.TurnedOff
            else -> Told.Arrives
        }

        /** A live that is still to come: announced, or about to begin. One that ended is on no card. */
        val Phase.toCome: Boolean get() = this == Phase.Scheduled || this == Phase.AboutToBegin

        /** The same schedule, read at another moment of the phone's clock. */
        fun LivePart.at(now: Instant): LivePart = if (this is LivePart.Known) copy(now = now) else this

        /**
         * What the page opens with, before the surahs are named: whether there is a schedule at all, so that a
         * build with no service draws nothing from its first frame.
         */
        fun quick(state: ScheduleState): LivePart = when (state) {
            ScheduleState.NotHere -> LivePart.NotHere
            is ScheduleState.Unknown -> LivePart.Unknown(state.cause)
            ScheduleState.Loading, is ScheduleState.Known -> LivePart.Loading
        }
    }
}

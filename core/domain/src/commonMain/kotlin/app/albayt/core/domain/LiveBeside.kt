package app.albayt.core.domain

import app.albayt.core.audio.SurahNames
import app.albayt.core.common.Cause
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.common.net
import app.albayt.core.live.Ayah
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveNumbers
import app.albayt.core.live.Phase
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.Refusal
import app.albayt.core.live.Way
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.Lives
import app.albayt.core.realtime.SeenLive
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

/** The live this phone hears, as whatever controls it outside its own page shows it (W2d, W2e). */
sealed interface LiveHeard {
    /** None is heard and none is on its way. */
    data object None : LiveHeard

    /** [live] is heard, or on its way: [now] is what there is to say of it. */
    data class On(val live: LiveId, val title: String?, val now: HeardNow) : LiveHeard

    /** [live] was asked for or heard, and is not: [why]. It is said until a live is asked for again. */
    data class Over(val live: LiveId, val why: WhyNotHeard) : LiveHeard
}

/** What a phone that listens to a live is told of it. */
sealed interface HeardNow {
    /** Its sound is on its way. */
    data object Joining : HeardNow

    /** He recites, at [at] where the service has a place; never one the phone found by itself. */
    data class Reciting(val at: HeardPlace?) : HeardNow

    data object Break : HeardNow

    /** The reciter's connection dropped, and the live waits for him. */
    data object ReciterAway : HeardNow

    /** This phone's own connection dropped, and it is on its way back. */
    data object Returning : HeardNow
}

/** An ayah's address as a line names it: its surah's name, from the bundled text, and its number. */
data class HeardPlace(val surah: String, val ayah: Int)

/** Why a live that was asked for is not heard. */
sealed interface WhyNotHeard {
    /** It could not be joined, or was lost and did not come back: said in the cause's own line. */
    data class Failed(val cause: Cause) : WhyNotHeard

    /** The voice server closed the live's room, and the live goes on as far as this phone knows. */
    data object RoomClosed : WhyNotHeard

    /** The same person hears it on another phone of theirs, which took this one's place. */
    data object OtherPhone : WhyNotHeard

    /** The voice server is on the phone's own network, and the person has not let the app reach devices there. */
    data object NeedsLocalNetwork : WhyNotHeard

    /** Whoever runs the live put this person out of it. */
    data object Removed : WhyNotHeard
}

/**
 * How this phone is in a live it listens to (docs/specs/live-heard-beside.md): inside, which is the live's own page,
 * or beside, which is everywhere else in the app and outside it. It is one connection to the service that changes its
 * way ([Way]) and one sound that does not notice, so going from one to the other has no gap. One for the app.
 *
 * - **«استمع»** ([listen]) hears a live where the person is: its sound and nothing else.
 * - **The live's page** ([page]) has it while it is open. Closed while the live is heard, the live goes on beside;
 *   closed in any other case, it is left.
 * - **[stop]** leaves it.
 * - **The service is asked one thing after the other, and what was asked for last is what stands.** Back and
 *   «افتح البث» within a tenth of a second are two askings that may pass each other on the way; here the second waits
 *   for the first to be answered, and one that is no longer wanted is not asked at all.
 * - **Beside, whatever ends the sound ends the listening:** a recitation or the radio that was started, the live's
 *   end, being put out of it, another phone of theirs, or a connection that did not come back. The service is told, so
 *   that nobody who hears nothing is counted as listening, and [state] says why where there is something to say.
 * - **An asking that did not arrive is asked again** while the phone is in the live: a listener who went back without
 *   a connection is beside once it is there.
 *
 * It is asked from the main thread and keeps its state there, as [LiveSound] does. A reciter's own live is never
 * here: whoever recites it is on the reciter's page, or away.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LiveBeside(
    private val lives: Lives,
    private val sound: LiveSound,
    private val names: SurahNames,
    session: Session,
    dispatchers: DispatcherProvider,
) {
    /** What was asked for last. Each asking is one of its own, also when it asks for the same. */
    private sealed interface Wish {
        val live: LiveId

        /** To hear it where the person is; [title] as the control that asked knows it. */
        class Beside(override val live: LiveId, val title: String?) : Wish {
            /** The service has this phone beside the live, and its sound was asked for: what is heard is this live. */
            val isHeard = MutableStateFlow(false)
        }

        class Inside(override val live: LiveId, val page: Page) : Wish {
            val answer = CompletableDeferred<Answer<Unit, Refusal>?>()
        }

        /** To be in no live; [live] is the one to leave. */
        class Out(override val live: LiveId) : Wish
    }

    /** What ends the listening beside. */
    private sealed interface End {
        /** This phone went into another live by that live's own page, and has left this one with that. */
        data object GaveWay : End
        class Over(val why: WhyNotHeard?) : End
    }

    /** What nothing caught does not leave a card saying for ever that the sound is on its way. */
    private val scope = CoroutineScope(SupervisorJob() + dispatchers.main + net { failed(it) })
    private val wish = MutableStateFlow<Wish?>(null)
    private val last = MutableStateFlow<LiveHeard.Over?>(null)
    private var asking: Job? = null
    private var watching: Job? = null

    /** Whether this build has a sound for a live. With none there is nothing to hear beside, and [state] says so. */
    val canBeHeard: Boolean get() = sound.state.value != SoundState.NotBuilt

    val state: StateFlow<LiveHeard> = combine(wish, last, ::Pair)
        .flatMapLatest { (wish, last) ->
            when (wish) {
                null, is Wish.Out -> flowOf(last ?: LiveHeard.None)
                is Wish.Beside -> besideNow(wish)
                is Wish.Inside -> insideNow(wish)
            }
        }
        .distinctUntilChanged()
        .stateIn(scope, SharingStarted.Eagerly, LiveHeard.None)

    init {
        // What was said to one person is not the next one's to read.
        scope.launch {
            session.state.map { (it as? SessionState.SignedIn)?.account?.id }.distinctUntilChanged().drop(1)
                .collect { last.value = null }
        }
    }

    /** Hears [live] where the person is. Whatever else the app plays is stopped, another live among it. */
    fun listen(live: LiveId, title: String? = null) {
        if ((wish.value as? Wish.Beside)?.live == live) return
        comingTo(live)
        wants(Wish.Beside(live, title))
    }

    /** The live is left, wherever it is heard. A page of its own that stands open is told ([Page.isStopped]). */
    fun stop() {
        val now = wish.value?.takeIf { it !is Wish.Out } ?: return
        (now as? Wish.Inside)?.page?.stopped()
        over(now, null)
    }

    /** The page of [live] is open: the live is its own from its first [Page.enter] until it is [Page.closed]. */
    fun page(live: LiveId): Page = Page(live)

    /** A live's own page, as this knows it. */
    inner class Page internal constructor(private val live: LiveId) {
        private val left = MutableStateFlow(false)

        /** The live was left from outside this page ([stop]): there is nothing more to show on it. */
        val isStopped: StateFlow<Boolean> = left.asStateFlow()

        /** The live is this page's, and nothing has taken it since: neither another live's page nor [listen]. */
        val hasTheLive: Boolean get() = (wish.value as? Wish.Inside)?.page === this

        internal fun stopped() {
            left.value = true
        }

        /**
         * Enters the live, or comes inside from beside it, and answers what the rules said: null where no answer came
         * in their ten seconds. Whoever waits here is let go without an answer once something asked for later has
         * taken its place.
         */
        suspend fun enter(): Answer<Unit, Refusal>? {
            left.value = false
            comingTo(live)
            val mine = Wish.Inside(live, this)
            wants(mine)
            return mine.answer.await()
        }

        /** The page is gone. Whatever took the live from it since is not touched. */
        fun closed() {
            if ((wish.value as? Wish.Inside)?.page !== this) return
            // At once, whatever the service still has to answer: nobody beside a live is on its stage.
            scope.launch { sound.closeMicrophone() }
            if (isHeard(live)) {
                val mine = Wish.Beside(live, seen(live, lives.state.value)?.view?.title)
                wants(mine)
                // It is heard already: nothing has to be answered first.
                follow(mine)
            } else {
                sound.leave(live)
                wants(Wish.Out(live))
            }
        }
    }

    // What is asked of the service.

    /** [live] is asked for: what was said of the last one is over, and the sound of another live with it. */
    private fun comingTo(live: LiveId) {
        last.value = null
        wish.value?.live?.takeIf { it != live }?.let(sound::leave)
    }

    private fun wants(next: Wish) {
        watching?.cancel()
        (wish.value as? Wish.Inside)?.answer?.cancel()
        wish.value = next
        if (asking?.isActive != true) asking = scope.launch { ask() }
    }

    /**
     * What was asked for last, once what was asked before it has been answered, until nothing else is wanted. What did
     * not arrive while the phone is in that live is asked again, ever more seldom, unless something else is wanted.
     */
    private suspend fun ask() {
        var asked: Wish? = null
        var misses = 0
        while (true) {
            val next = wish.value
            if (next == null || next === asked) return
            val hasArrived = when (next) {
                is Wish.Out -> leave(next.live)
                is Wish.Beside -> beside(next)
                is Wish.Inside -> inside(next)
            }
            if (!hasArrived && seen(next.live, lives.state.value) != null) {
                misses = minOf(misses + 1, MISSES)
                withTimeoutOrNull(AGAIN * misses) { wish.first { it !== next } }
            } else {
                misses = 0
                asked = next
            }
        }
    }

    /** A leaving that does not reach the service is, to the service, a phone that dropped: it is asked once. */
    private suspend fun leave(live: LiveId): Boolean {
        withTimeoutOrNull(LEAVES_WITHIN) { lives.ask(live, PresenceAsk.Leave) }
        return true
    }

    private suspend fun enter(live: LiveId, way: Way): Answer<Unit, Refusal>? =
        withTimeoutOrNull(NUMBERS.joiningGivesUpAfter) { lives.ask(live, PresenceAsk.Enter(way)) }

    /** Whether the rules answered it, as [beside] says of its own. */
    private suspend fun inside(next: Wish.Inside): Boolean = try {
        val answer = enter(next.live, Way.Inside)
        next.answer.complete(answer)
        answer.isAnswered
    } finally {
        // What failed with nothing caught leaves nobody waiting.
        next.answer.complete(Answer.Failed(Cause.Unexpected))
    }

    private suspend fun beside(next: Wish.Beside): Boolean {
        // Before the service takes the seat: its order to the voice server must find nothing open.
        sound.closeMicrophone()
        val answer = enter(next.live, Way.Card)
        if (wish.value !== next) return answer.isAnswered
        when (answer) {
            is Answer.Done -> follow(next)
            is Answer.Refused -> when (answer.why) {
                Refusal.AlreadySo -> follow(next)
                Refusal.Removed -> over(next, WhyNotHeard.Removed)
                // It is over, or has not begun: the schedule says so, where the person pressed.
                Refusal.LiveEnded, Refusal.NotBegun -> over(next, null)
                else -> over(next, WhyNotHeard.Failed(Cause.Unexpected))
            }
            // Heard already, by a page that was open: it goes on, and the service is asked again.
            is Answer.Failed, null -> if (seen(next.live, lives.state.value) == null) {
                over(next, WhyNotHeard.Failed((answer as? Answer.Failed)?.cause ?: Cause.Lost))
            }
        }
        return answer.isAnswered
    }

    // What is heard beside.

    /** [mine] is heard from now on, until something ends it. */
    private fun follow(mine: Wish.Beside) {
        // By a page that closed over it, it is followed already.
        if (watching?.isActive == true) return
        watching = scope.launch {
            when (val end = hear(mine)) {
                End.GaveWay -> gaveWay(mine)
                is End.Over -> over(mine, end.why)
            }
        }
    }

    /** The live's sound is joined where it is not on or on its way, and what ends it is waited for. */
    private suspend fun hear(mine: Wish.Beside): End = coroutineScope {
        // It says that it is joining before it waits for anything, so nothing older is taken for what it says now.
        val joining = if (isOn(mine.live)) {
            null
        } else {
            launch(start = CoroutineStart.UNDISPATCHED) { sound.join(mine.live) }
        }
        mine.isHeard.value = true
        val end = combine(lives.state, sound.state) { link, heard -> endOf(mine.live, link) ?: endOf(heard) }
            .mapNotNull { it }
            .first()
        joining?.cancel()
        end
    }

    private fun endOf(live: LiveId, link: LiveLink): End? {
        val of = when (link) {
            LiveLink.Out -> return End.Over(null)
            is LiveLink.Joining -> link.live
            is LiveLink.In -> link.seen.view.id
            is LiveLink.Returning -> link.seen.view.id
            is LiveLink.Lost -> link.live
        }
        val view = seen(live, link)?.view
        return when {
            of != live -> End.GaveWay
            link is LiveLink.Lost -> End.Over(WhyNotHeard.Failed(link.cause).takeIf { link.cause != Cause.Gone })
            view == null -> null
            view.me.removed -> End.Over(WhyNotHeard.Removed)
            !view.phase.running -> End.Over(null)
            else -> null
        }
    }

    private fun endOf(heard: SoundState): End? = when (heard) {
        SoundState.Joining, is SoundState.On -> null
        SoundState.NotBuilt, SoundState.Off -> End.Over(null)
        SoundState.NeedsLocalNetwork -> End.Over(WhyNotHeard.NeedsLocalNetwork)
        is SoundState.Failed -> End.Over(WhyNotHeard.Failed(heard.cause))
        is SoundState.Stopped -> End.Over(
            when (heard.why) {
                // They hear what they started.
                SoundStop.OtherSound -> null
                SoundStop.OtherPhone -> WhyNotHeard.OtherPhone
                SoundStop.RoomClosed -> WhyNotHeard.RoomClosed
            },
        )
    }

    private fun over(mine: Wish, why: WhyNotHeard?) {
        if (wish.value !== mine) return
        sound.leave(mine.live)
        last.value = why?.let { LiveHeard.Over(mine.live, it) }
        wants(Wish.Out(mine.live))
    }

    /** The other live's page asks the service for itself. Only a sound that is still of this live ends here. */
    private fun gaveWay(mine: Wish.Beside) {
        if (wish.value !== mine) return
        sound.leave(mine.live)
        wish.value = null
    }

    private fun failed(cause: Cause) {
        (wish.value as? Wish.Beside)?.let { over(it, WhyNotHeard.Failed(cause)) }
    }

    // What is said of it.

    /** Whether the sound this phone is in, or on its way into, is [live]'s. */
    private fun isOn(live: LiveId): Boolean =
        sound.live == live && sound.state.value.let { it is SoundState.On || it == SoundState.Joining }

    /** Whether [live] is heard on this phone, or on its way, by somebody who only listens. */
    private fun isHeard(live: LiveId): Boolean {
        val view = seen(live, lives.state.value)?.view ?: return false
        return isOn(live) && view.phase.running && !view.me.removed && !view.me.isReciter
    }

    private fun besideNow(wish: Wish.Beside): Flow<LiveHeard> =
        combine(lives.state, sound.state, wish.isHeard) { link, heard, isHeard ->
            val seen = seen(wish.live, link)
            // Of a sound that has just ended nothing more is said: what ends the listening says why.
            told(seen, link, if (isHeard) heard else SoundState.Joining)
                ?.copy(title = seen?.view?.title ?: wish.title, live = wish.live)
        }.filterNotNull().distinctUntilChanged().mapLatest(::named)

    /** A page that is open says by itself why it hears nothing. */
    private fun insideNow(wish: Wish.Inside): Flow<LiveHeard> =
        combine(lives.state, sound.state) { link, heard ->
            seen(wish.live, link)?.takeIf { isOn(wish.live) }
                ?.let { told(it, link, heard) }
                ?.copy(live = wish.live)
        }.distinctUntilChanged().mapLatest { told -> told?.let { named(it) } ?: LiveHeard.None }

    /** A live as it is heard, before its surah is named. */
    private data class Told(
        val live: LiveId?,
        val title: String?,
        /** What the live is at; null while its sound is on its way. */
        val phase: Phase?,
        val place: Ayah?,
        val returning: Boolean,
    )

    private fun told(seen: SeenLive?, link: LiveLink, heard: SoundState): Told? {
        val on = heard as? SoundState.On
        if (on == null && heard != SoundState.Joining) return null
        val phase = seen?.view?.phase?.takeIf { it.running && on != null }
        return Told(
            live = null,
            title = seen?.view?.title,
            phase = phase,
            place = seen?.view?.place.takeIf { phase == Phase.Reciting },
            returning = link is LiveLink.Returning || on?.returning == true,
        )
    }

    private suspend fun named(told: Told): LiveHeard {
        val now = when {
            told.returning -> HeardNow.Returning
            told.phase == Phase.Reciting -> HeardNow.Reciting(
                told.place?.let { at -> names.of(at.surah)?.let { HeardPlace(it, at.ayah) } },
            )
            told.phase == Phase.Break -> HeardNow.Break
            told.phase == Phase.ReciterAway -> HeardNow.ReciterAway
            else -> HeardNow.Joining
        }
        return LiveHeard.On(checkNotNull(told.live), told.title, now)
    }

    private companion object {
        val NUMBERS = LiveNumbers()

        /** How long a leaving is waited for before what was asked for after it is asked. */
        val LEAVES_WITHIN = 5.seconds

        /** The wait after an asking that did not arrive: once more as long after each that follows it, up to six. */
        val AGAIN = 5.seconds
        const val MISSES = 6

        /** The rules answered, whatever they said. */
        val Answer<Unit, Refusal>?.isAnswered: Boolean get() = this != null && this !is Answer.Failed

        /** [live] as this phone was last sent it, while it is in it or on its way back. */
        fun seen(live: LiveId, link: LiveLink): SeenLive? = when (link) {
            is LiveLink.In -> link.seen
            is LiveLink.Returning -> link.seen
            LiveLink.Out, is LiveLink.Joining, is LiveLink.Lost -> null
        }?.takeIf { it.view.id == live }
    }
}

package app.albayt.core.realtime.standin

import app.albayt.core.common.Cause
import app.albayt.core.live.Asker
import app.albayt.core.live.Audience
import app.albayt.core.live.DeviceId
import app.albayt.core.live.Holder
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveNumbers
import app.albayt.core.live.LocalDay
import app.albayt.core.live.Moment
import app.albayt.core.live.Opening
import app.albayt.core.live.PartAccess
import app.albayt.core.live.PartId
import app.albayt.core.live.PersonId
import app.albayt.core.live.Plan
import app.albayt.core.live.Portion
import app.albayt.core.live.Repeat
import app.albayt.core.live.RequestAsk
import app.albayt.core.live.RequestOutcome
import app.albayt.core.live.Weekday
import app.albayt.core.live.decideRequest
import app.albayt.core.live.hears
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.RequestForm
import app.albayt.core.realtime.Said
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.VoiceName
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.concurrent.Volatile
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * The service, standing in for itself: accounts, roles, a schedule, the requests to become a reciter and the lives,
 * kept in memory. It is for tests and for a developer's build, and for nothing that is handed out.
 *
 * - **It decides nothing.** Every request is handed to the rules of `:core:live`, so what it refuses is what the
 *   service will refuse, for the same reason.
 * - **It is deterministic.** It has no clock and no chance of its own: time passes when it is told so ([pass]), and
 *   what is drawn (an account's number) is drawn from [seed].
 * - **It can be made to fail and to be slow** ([failWith], [slow]), so that a screen can be built for every state.
 * - **It starts with people** ([Cast]), a schedule, and one live that can be walked through ([script]).
 *
 * A phone is asked for with [phone]; each is a [app.albayt.core.realtime.Realtime] of its own, signed out until
 * someone signs in on it.
 */
class StandInHouse(
    start: Moment = START,
    numbers: LiveNumbers = LiveNumbers(),
    seed: Int = 1,
) {
    internal val ledger = Ledger(start, numbers, seed)
    private val lock = Mutex()
    private val phones = ArrayList<StandInPhone>()

    @Volatile
    private var failing: Cause? = null

    /** How long every request waits before it is answered. */
    @Volatile
    var slow: Duration = Duration.ZERO

    /**
     * Whether a live says what the people of its stage are called in its voice room ([voiceOf]). A house whose live is
     * heard from a real voice server does not: the names there are that server's trial's, and not this house's.
     */
    var namesVoices: Boolean by ledger::namesVoices

    /** The moment it is, on the service's clock. */
    val now: Moment get() = ledger.now

    /** The live [script] walks through: set by [Cast.reciter], for twenty minutes after the first moment. */
    val scriptedLive: LiveId

    /** The one scripted live, step by step. */
    val script: LiveScript

    /** Everything the service sent to a phone from outside the app, in order. */
    val pushed: List<Pushed> get() = ledger.pushed.toList()

    init {
        Cast.everyone.forEach(ledger::seat)
        // "Until the page exists: «دراسة» is open for everyone" (ADR 0040). PROPOSED (the map of stage 5,
        // point 24): the parts are the ones the app has, which is this one.
        ledger.parts[STUDY] = PartAccess.Everyone
        val day = ledger.today
        val scripted = start + UNTIL_SCRIPTED
        scriptedLive = seed(
            Cast.reciter,
            Plan(
                title = "تلاوة المساء",
                portion = Portion.Hizb(SCRIPTED_HIZB),
                day = LocalDay((scripted.ms / Ledger.DAY_MS).toInt()),
                minute = ((scripted.ms % Ledger.DAY_MS) / Ledger.MINUTE_MS).toInt(),
            ),
        )
        seed(Cast.otherReciter, Plan("تلاوة الفجر", Portion.Hizb(1), day + 1, DAWN, Repeat.Daily))
        // An owner recites too, with no other role (the owner, 26 December 2026): Friday's live is an owner's.
        seed(
            Cast.owner,
            Plan("تلاوة الجمعة", Portion.Surah(FRIDAY_SURAH), day.next(Weekday.Friday), EVENING, FRIDAYS),
        )
        script = LiveScript(this, scriptedLive)
    }

    private fun seed(reciter: CastMember, plan: Plan): LiveId {
        val by = Asker(reciter.id, reciter.role, DeviceId("script:${reciter.id.value}"))
        val opened = ledger.open(by, plan, Ledger.momentOf(plan)) as? Opening.Opened
        return checkNotNull(opened) { "the rules did not open a live of the stand-in's own schedule" }.state.id
    }

    /**
     * [member] has already sent a request to recite, with [said] as what was written in its conversation since: the
     * person first, then the house and the person in turn. It is what a developer's build starts with, so that
     * those who answer have a request to answer. Each step is the rules' own, taken as a person takes it; one they
     * refuse is not forced. Asked before any phone is made.
     */
    fun withRequest(member: CastMember, form: RequestForm, said: List<String> = emptyList()): StandInHouse {
        val person = Holder(member.id, member.role)
        val house = Holder(Cast.owner.id, Cast.owner.role)
        val steps = listOf(person to RequestAsk.Start, person to RequestAsk.Send) +
            said.indices.map { (if (it % 2 == 0) person else house) to RequestAsk.Write }
        var kept: KeptRequest? = null
        for ((index, step) in steps.withIndex()) {
            val (by, ask) = step
            val done = decideRequest(kept?.request, person, by, ask, ledger.now, ledger.numbers)
                as? RequestOutcome.Done ?: break
            val line = said.getOrNull(index - 2)?.let { Said(by.id == member.id, it, ledger.now) }
            val before = kept ?: KeptRequest(done.request, form)
            kept = before.copy(request = done.request, conversation = before.conversation + listOfNotNull(line))
            ledger.requests[member.id] = kept
        }
        return this
    }

    /**
     * A phone in this house, signed out. [offered] are the ways to sign in its build has. Asking for the same name
     * again gives the same phone.
     */
    fun phone(
        name: String,
        offered: Set<SignInProvider> = SignInProvider.entries.toSet(),
    ): StandInPhone = phones.firstOrNull { it.device.value == name }
        ?: StandInPhone(this, DeviceId(name), offered).also {
            phones += it
            it.show(ledger, emptyList())
        }

    /** The account of one of the cast as it is now, or null when it was deleted. */
    fun accountOf(member: CastMember): Account? = ledger.people[member.id]?.account

    /**
     * From now on every request fails with [cause], one of the nine, and every phone's schedule says it cannot be
     * known; null mends it. Nobody is signed out or taken out of a live by it.
     */
    suspend fun failWith(cause: Cause?) {
        failing = cause
        lock.withLock { publish() }
    }

    /** Time passes: everything it brings is done, each at its own moment. */
    suspend fun pass(time: Duration) = lock.withLock {
        ledger.pass(time)
        publish()
    }

    /** Lets time pass by itself, a [tick] at a time, until it is cancelled: for a developer's build. */
    suspend fun keepTime(tick: Duration = 1.seconds): Nothing {
        while (true) {
            delay(tick)
            pass(tick)
        }
    }

    /**
     * The scripted live plays by itself, for a developer's build: after [hold], in which the live is still to come,
     * its steps are taken one every [every], from its announcement to its end. The last step of the script, the two
     * hours after which a kept chat closes, is not taken: it would carry the house two hours on. Time jumps where
     * a step waits for it (to ten minutes before the live's hour, at the first one), as the script does anywhere.
     */
    suspend fun play(hold: Duration, every: Duration) {
        delay(hold)
        while (script.next != null && script.next != LiveScript.CHAT_CLOSES) {
            script.step()
            delay(every)
        }
    }

    /** A request from [phone]: slow if told to be, failed if told to fail, and otherwise the service's work. */
    internal suspend fun <T, W> asked(phone: StandInPhone, work: Ledger.() -> Answer<T, W>): Answer<T, W> {
        val wait = slow
        if (wait > Duration.ZERO) delay(wait)
        val cause = if (phone.cut) Cause.Offline else failing
        if (cause != null) return Answer.Failed(cause)
        return lock.withLock { ledger.work().also { publish() } }
    }

    /** Work of the service that no phone asked for: the script's people, a connection seen to drop. */
    internal suspend fun <T> served(work: Ledger.() -> T): T = lock.withLock { ledger.work().also { publish() } }

    /** Every phone is shown the house as it is now, and hears what was told since the last time. */
    private fun publish() {
        val heard = ledger.heard.toList()
        ledger.heard.clear()
        val failing = failing
        phones.forEach { phone ->
            val asker = phone.asker(ledger)
            val mine = heard.filter { told ->
                val to = told.tell.to
                val named = to is Audience.OnlyTo && to.person == asker.id
                val inIt = phone.following == told.after.id &&
                    (told.before.hears(to, asker.id) || told.after.hears(to, asker.id))
                named || inIt
            }
            phone.show(ledger, mine.map { it.tell.what }, failing)
        }
    }

    companion object {
        /** Friday, 1 January 2027, at six in the evening of the service's clock. */
        val START = Moment(1_798_826_400_000)

        /** What [person] is called in the voice room of [live]: a name of that room, as the service's is. */
        fun voiceOf(person: PersonId, live: LiveId): VoiceName = VoiceName("voice-of-${person.value}-in-${live.value}")

        /** «دراسة», the one part of the app that can be opened today. */
        val STUDY = PartId("study")

        /** How long a pass into the voice lets its holder in. The service's own number; this one is the stand-in's. */
        val PASS_LASTS = 10.minutes

        private const val SCRIPTED_HIZB = 3
        private val UNTIL_SCRIPTED = 20.minutes
        private const val DAWN = 5 * 60
        private const val EVENING = 20 * 60
        private const val FRIDAY_SURAH = 18
        private val FRIDAYS = Repeat.OnDays(setOf(Weekday.Friday))

        private fun LocalDay.next(weekday: Weekday): LocalDay =
            (1..Weekday.entries.size).map { this + it }.first { it.weekday == weekday }
    }
}

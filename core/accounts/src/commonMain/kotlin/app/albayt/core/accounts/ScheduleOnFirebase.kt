package app.albayt.core.accounts

import app.albayt.core.common.Cause
import app.albayt.core.live.Ayah
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveView
import app.albayt.core.live.Moment
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.Plan
import app.albayt.core.live.Portion
import app.albayt.core.live.Refusal
import app.albayt.core.live.Repeat
import app.albayt.core.live.Role
import app.albayt.core.live.Weekday
import app.albayt.core.live.reminderRefusal
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.Face
import app.albayt.core.realtime.LiveCard
import app.albayt.core.realtime.Schedule
import app.albayt.core.realtime.ScheduleRefusal
import app.albayt.core.realtime.ScheduleState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * The lives' schedule on Firebase (docs/specs/realtime.md, "The schedule, on Firebase"; ADR 0054, amended): the
 * seam's [Schedule] over the function `house`, asked as the session, the account and the requests to recite are.
 *
 * - **The service decides, every time.** Who may set a live, change it or cancel it, and who may be reminded, are
 *   the function's to judge, with the shared rules; a refusal is its own word, passed on.
 * - **A phone nobody is signed in on asks nobody** (ADR 0057): it has no schedule at all, as a build with no service
 *   has none, and what the rules answer a visitor is given from the same shared rules.
 * - **Reading is an ask.** No phone reads the database. The schedule is asked for at a sign-in, at each start and
 *   each return to the app, by a page that comes on screen and stands there ([refresh]), when a word of a live
 *   arrives, and at the service's word that the schedule moved ([ScheduleWord]). With that word lost, a live another
 *   person set is on this phone at its next asking.
 * - **What was last known stays beside a cause,** so that a page may say which, and is forgotten with the person.
 * - **The hour is the reciter's own.** A plan is sent with the name of the phone's time zone ([zone]); the service
 *   works out the moment of its day and minute there, and keeps the zone so that a live that repeats keeps his hour
 *   when clocks change.
 *
 * [me] is who is signed in, or null; [ask] is one request to `house` as that person; [ended] is told when the
 * service no longer knows them.
 */
@Suppress("TooManyFunctions") // the six requests, the reading, and what each sends and reads
internal class ScheduleOnFirebase(
    private val me: () -> Account?,
    private val ask: suspend (JsonObject) -> Asked,
    private val ended: suspend () -> Unit,
    private val zone: () -> String,
) : Schedule {

    private val gate = Mutex()
    private val shown = MutableStateFlow<ScheduleState>(ScheduleState.NotHere)
    override val state: StateFlow<ScheduleState> = shown

    /** Whose schedule is shown, and what the service last said of it. */
    private var whose: PersonId? = null
    private var last: ScheduleState.Known? = null

    /** Who is signed in changed: nothing of one person's schedule is shown to the next, or to nobody. */
    fun follow(account: Account?) {
        if (account?.id == whose) return
        whose = account?.id
        last = null
        shown.value = if (account == null) ScheduleState.NotHere else ScheduleState.Loading
    }

    /**
     * What a notice of the live [id] says, by the schedule as it stands: what was announced and who recites. Null
     * when the service just said the schedule and the live is not on it: it is gone, and nothing is said of it. When
     * the schedule cannot be known the notice is still owed, with what was last known of the live, or without.
     */
    fun wordsOf(id: String): LiveWords? {
        val card = last?.lives?.firstOrNull { it.id.value == id }
        return when {
            card != null -> LiveWords(card.title, card.reciter.name)
            shown.value is ScheduleState.Known -> null
            else -> LiveWords(null, null)
        }
    }

    /**
     * Asks the service for the schedule, quietly. The state says what it answered: the schedule, or that it cannot
     * be known and why, beside what was last known. The cause, or null when it answered.
     */
    suspend fun again(): Cause? = gate.withLock {
        val who = me() ?: return Cause.Unexpected
        val asked = ask(SCHEDULE)
        // Whoever was signed in when it was asked is the one it is shown to, and nobody else.
        if (me()?.id != who.id || whose != who.id) return Cause.Unexpected
        when (asked) {
            is Asked.Done -> {
                val known = known(asked.given)
                if (known == null) unknown(Cause.Unexpected) else show(known)
            }
            is Asked.Refused -> unknown(Cause.Unexpected)
            is Asked.Unknown -> Cause.Unexpected.also { ended() }
            is Asked.Failed -> unknown(asked.cause)
        }
    }

    /**
     * What a live is to this phone, which is in it: its card says the same at once, without another asking. One that
     * is over is on no card.
     */
    suspend fun sees(view: LiveView) {
        val who = me() ?: return
        changed(who) { known ->
            known.copy(
                lives = known.lives.mapNotNull { card ->
                    when {
                        card.id != view.id -> card
                        view.phase == Phase.Ended -> null
                        else -> card.copy(phase = view.phase, listeners = view.listeners)
                    }
                },
            )
        }
    }

    private fun show(known: ScheduleState.Known): Cause? {
        last = known
        shown.value = known
        return null
    }

    private fun unknown(cause: Cause): Cause {
        shown.value = ScheduleState.Unknown(cause, last)
        return cause
    }

    override suspend fun refresh(): Answer<Unit, Nothing> =
        again()?.let { Answer.Failed(it) } ?: Answer.Done(Unit)

    override suspend fun remind(live: LiveId, on: Boolean): Answer<Unit, ScheduleRefusal> {
        val who = me() ?: return aVisitor(on)
        val asked = ask(
            buildJsonObject {
                put("ask", "remind")
                put("live", live.value)
                put("on", on)
            },
        )
        return reminder(asked) {
            // The service keeps it now: the card says so, without the whole schedule being asked for again.
            changed(who) { known ->
                known.copy(lives = known.lives.map { if (it.id == live) it.copy(reminded = on) else it })
            }
        }
    }

    override suspend fun tellOfEveryLive(on: Boolean): Answer<Unit, ScheduleRefusal> {
        val who = me() ?: return aVisitor(on)
        val asked = ask(
            buildJsonObject {
                put("ask", "everyLive")
                put("on", on)
            },
        )
        return reminder(asked) { changed(who) { it.copy(everyLive = on) } }
    }

    private suspend fun reminder(asked: Asked, done: suspend () -> Unit): Answer<Unit, ScheduleRefusal> = when (asked) {
        is Asked.Done -> Answer.Done(Unit).also { done() }
        is Asked.Refused -> {
            val why = ScheduleRefusal.entries.firstOrNull { it.name == asked.why }
            // A live the service no longer has is on this phone's schedule no more.
            if (why == ScheduleRefusal.NoSuchLive || why == ScheduleRefusal.AlreadyBegun) again()
            why?.let { Answer.Refused(it) } ?: Answer.Failed(Cause.Unexpected)
        }
        is Asked.Unknown -> Answer.Refused(ScheduleRefusal.NeedsAccount).also { ended() }
        is Asked.Failed -> Answer.Failed(asked.cause)
    }

    /** What the service has kept is shown at once, to the person it was kept for. */
    private suspend fun changed(who: Account, change: (ScheduleState.Known) -> ScheduleState.Known) = gate.withLock {
        val known = last
        if (known != null && me()?.id == who.id && whose == who.id) show(change(known))
    }

    /** The rules' answer to a phone nobody is signed in on, which the function is never asked for. */
    private fun aVisitor(on: Boolean): Answer<Nothing, ScheduleRefusal> =
        Answer.Refused(reminderRefusal(Role.Visitor, Phase.Scheduled, on) ?: ScheduleRefusal.NeedsAccount)

    override suspend fun set(plan: Plan, at: Moment?): Answer<LiveId, Refusal> {
        me() ?: return Answer.Refused(Refusal.NeedsAccount)
        val asked = ask(
            buildJsonObject {
                put("ask", "setLive")
                put("plan", plan.asSaid())
                put("zone", zone())
                put("now", at == null)
            },
        )
        return planned(asked) { given -> given.word("live")?.let(::LiveId) }
    }

    override suspend fun change(live: LiveId, plan: Plan, at: Moment): Answer<Unit, Refusal> {
        me() ?: return Answer.Refused(Refusal.NeedsAccount)
        val asked = ask(
            buildJsonObject {
                put("ask", "changeLive")
                put("live", live.value)
                put("plan", plan.asSaid())
                put("zone", zone())
            },
        )
        return planned(asked) { }
    }

    override suspend fun cancel(live: LiveId): Answer<Unit, Refusal> {
        me() ?: return Answer.Refused(Refusal.NeedsAccount)
        val asked = ask(
            buildJsonObject {
                put("ask", "cancelLive")
                put("live", live.value)
            },
        )
        return planned(asked) { }
    }

    /**
     * The answer to setting, changing or cancelling a live. Granted or refused, the schedule is asked for again
     * before the answer is given, so that the state has changed first: a live that was set is on it, one that was
     * cancelled is not, and one the service refused for being over or begun is as the service has it.
     */
    private suspend fun <T> planned(asked: Asked, read: (JsonObject) -> T?): Answer<T, Refusal> = when (asked) {
        is Asked.Done -> {
            val value = read(asked.given)
            again()
            value?.let { Answer.Done(it) } ?: Answer.Failed(Cause.Unexpected)
        }
        is Asked.Refused -> {
            again()
            Refusal.entries.firstOrNull { it.name == asked.why }?.let { Answer.Refused(it) }
                ?: Answer.Failed(Cause.Unexpected)
        }
        is Asked.Unknown -> Answer.Refused(Refusal.NeedsAccount).also { ended() }
        is Asked.Failed -> Answer.Failed(asked.cause)
    }

    // What is sent, in the function's own words (`firebase/functions/src/accounts/lives.ts`).

    private fun Plan.asSaid(): JsonObject = buildJsonObject {
        put("title", title)
        putJsonObject("portion") { portion(portion) }
        put("day", day.epochDay)
        put("minute", minute)
        val repeat = repeat
        put(
            "repeat",
            when (repeat) {
                Repeat.Once -> ONCE
                Repeat.Daily -> DAILY
                is Repeat.OnDays -> ON_DAYS
            },
        )
        putJsonArray("days") {
            (repeat as? Repeat.OnDays)?.days.orEmpty().sortedBy { it.ordinal }.forEach { add(JsonPrimitive(it.name)) }
        }
    }

    private fun JsonObjectBuilder.portion(portion: Portion) {
        when (portion) {
            is Portion.Hizb -> numbered(HIZB, portion.number)
            is Portion.Juz -> numbered(JUZ, portion.number)
            is Portion.Surah -> numbered(SURAH, portion.number)
            is Portion.Range -> {
                put("kind", RANGE)
                putJsonObject("from") { ayah(portion.from) }
                putJsonObject("to") { ayah(portion.to) }
            }
        }
    }

    private fun JsonObjectBuilder.numbered(kind: String, number: Int) {
        put("kind", kind)
        put("number", number)
    }

    private fun JsonObjectBuilder.ayah(ayah: Ayah) {
        put("surah", ayah.surah)
        put("ayah", ayah.ayah)
    }

    // What is read of an answer. An answer that is not what it must be is no answer: nothing is guessed from it.

    private fun known(given: JsonObject): ScheduleState.Known? {
        val lives = (given["lives"] as? JsonArray)?.map { (it as? JsonObject)?.let(::cardOf) ?: return null }
        val every = (given["everyLive"] as? JsonPrimitive)?.booleanOrNull
        val asOf = given.long("asOf")
        return if (lives == null || every == null || asOf == null) {
            null
        } else {
            ScheduleState.Known(
                lives,
                every,
                Moment(asOf),
            )
        }
    }

    @Suppress("ReturnCount") // each thing a card must have, or the answer is not one
    private fun cardOf(said: JsonObject): LiveCard? {
        val id = said.word("id") ?: return null
        val title = said.word("title") ?: return null
        val portion = (said["portion"] as? JsonObject)?.let(::portionOf) ?: return null
        val reciter = said["reciter"] as? JsonObject ?: return null
        val phase = Phase.entries.firstOrNull { it.name == said.word("phase") } ?: return null
        return LiveCard(
            id = LiveId(id),
            title = title,
            portion = portion,
            reciter = Face(PersonId(reciter.word("id") ?: return null), reciter.word("name"), reciter.whole("picture")),
            at = said.long("at")?.let(::Moment),
            repeat = repeatOf(said) ?: return null,
            phase = phase,
            listeners = said.whole("listeners") ?: return null,
            reminded = (said["reminded"] as? JsonPrimitive)?.booleanOrNull ?: return null,
        )
    }

    private fun portionOf(said: JsonObject): Portion? {
        val number = said.whole("number")
        return when (said.word("kind")) {
            HIZB -> number?.let { Portion.Hizb(it) }
            JUZ -> number?.let { Portion.Juz(it) }
            SURAH -> number?.let { Portion.Surah(it) }
            RANGE -> {
                val from = (said["from"] as? JsonObject)?.let(::ayahOf)
                val to = (said["to"] as? JsonObject)?.let(::ayahOf)
                if (from == null || to == null) null else Portion.Range(from, to)
            }
            else -> null
        }
    }

    private fun ayahOf(said: JsonObject): Ayah? {
        val surah = said.whole("surah")
        val ayah = said.whole("ayah")
        return if (surah == null || ayah == null) null else Ayah(surah, ayah)
    }

    private fun repeatOf(said: JsonObject): Repeat? = when (said.word("repeat")) {
        ONCE -> Repeat.Once
        DAILY -> Repeat.Daily
        ON_DAYS -> (said["days"] as? JsonArray)
            ?.map { day -> Weekday.entries.firstOrNull { it.name == (day as? JsonPrimitive)?.content } ?: return null }
            ?.let { Repeat.OnDays(it.toSet()) }
        else -> null
    }

    private companion object {
        val SCHEDULE = buildJsonObject { put("ask", "schedule") }

        const val ONCE = "Once"
        const val DAILY = "Daily"
        const val ON_DAYS = "OnDays"
        const val HIZB = "Hizb"
        const val JUZ = "Juz"
        const val SURAH = "Surah"
        const val RANGE = "Range"
    }
}

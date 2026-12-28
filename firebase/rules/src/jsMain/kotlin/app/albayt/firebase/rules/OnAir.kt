@file:OptIn(ExperimentalJsExport::class)

package app.albayt.firebase.rules

import app.albayt.core.live.Ask
import app.albayt.core.live.DeviceId
import app.albayt.core.live.Event
import app.albayt.core.live.LiveNumbers
import app.albayt.core.live.LiveState
import app.albayt.core.live.Outcome
import app.albayt.core.live.PersonId
import app.albayt.core.live.PlaceWord
import app.albayt.core.live.StageAsk
import app.albayt.core.live.SubjectId
import app.albayt.core.live.Tell
import app.albayt.core.live.VoiceNeed
import app.albayt.core.live.VoiceOrderKind
import app.albayt.core.live.ayahFromWord
import app.albayt.core.live.crossing.Tree
import app.albayt.core.live.crossing.asTree
import app.albayt.core.live.crossing.askFrom
import app.albayt.core.live.crossing.audienceFrom
import app.albayt.core.live.crossing.liveStateFrom
import app.albayt.core.live.crossing.noticeFrom
import app.albayt.core.live.decide
import app.albayt.core.live.forget
import app.albayt.core.live.hears
import app.albayt.core.live.named
import app.albayt.core.live.names
import app.albayt.core.live.offering
import app.albayt.core.live.placeSet
import app.albayt.core.live.seenBy
import app.albayt.core.live.voiceFollows
import app.albayt.core.live.word

// A live that runs, as a function asks the rules about it (docs/specs/realtime.md, "A live, on Firebase"). Nothing is
// decided here. A live crosses whole, as `:core:live` itself writes and reads it (`crossing`), and what is asked of
// it, what is told and what a phone is sent cross by the same writing.
//
// Every function that moves a live is handed, beside it:
// - "holders": who holds the voice server's leave to speak, by their accounts' ids;
// - "silent": the phones the service has not heard from, as [{"person","phone","at"}], "at" being the last moment it
//   did. Their connections dropped then, and the rules are told so before anything else.
// and answers what the voice server is owed for what time alone did ("owed"), with who holds its leave after it
// ("held"); and for a request, what must be done before it is granted ("needs") and who holds the leave then
// ("holders"). "room" is "MakeRoom" for a live that begins, and for one whose reciter returns, since the voice
// server may have been away meanwhile and its rooms with it; and "CloseRoom" for one that is over.

private fun asJs(value: Any?): dynamic = when (value) {
    null -> null
    is Map<*, *> -> {
        val made: dynamic = js("({})")
        for ((name, field) in value) made[name.unsafeCast<String>()] = asJs(field)
        made
    }
    is Collection<*> -> value.map { asJs(it) }.toTypedArray()
    is Long -> value.toDouble()
    else -> value
}

private fun fromJs(value: dynamic): Any? = when {
    value == null -> null
    js("Array").isArray(value).unsafeCast<Boolean>() -> value.unsafeCast<Array<dynamic>>().map { fromJs(it) }
    jsTypeOf(value) == "object" -> names(value).associateWith { fromJs(value[it]) }
    else -> value
}

private fun treeOf(said: String): Tree = fromJs(read(said)).unsafeCast<Tree>()

internal fun whole(live: String): LiveState =
    liveStateFrom(treeOf(live)) ?: throw IllegalArgumentException("not a live as it is kept")

internal fun tells(tell: List<Tell>): Array<dynamic> =
    tell.map { asJs(it.to.asTree() + it.what.asTree()) }.toTypedArray()

private fun needs(needs: List<VoiceNeed>): Array<dynamic> =
    needs.map { json("kind" to it.kind.name, "person" to it.person.value) }.toTypedArray()

private fun people(ids: Set<PersonId>): Array<String> = ids.map { it.value }.toTypedArray()

/** [live] with the dropped phones and the time that passed told to it. */
private fun brought(live: LiveState, silent: String, nowMs: Double): Outcome.Done {
    var state = live
    val told = ArrayList<Tell>()
    val dropped = read(silent).unsafeCast<Array<dynamic>>().map {
        Event.Dropped(
            PersonId(it.person.unsafeCast<String>()),
            DeviceId(it.phone.unsafeCast<String>()),
            moment(it.at.unsafeCast<Double>()),
        )
    }
    for (event in dropped.sortedBy { it.at } + Event.TimePassed(moment(nowMs))) {
        val outcome = state.decide(event)
        state = outcome.state
        told += outcome.tell
    }
    return Outcome.Done(state, told)
}

private fun room(before: LiveState, after: LiveState): String? = when {
    !before.phase.running && after.phase.running -> VoiceOrderKind.MakeRoom.name
    before.phase.running && !after.phase.running -> VoiceOrderKind.CloseRoom.name
    before.reciterLostAt != null && after.phase.running && after.reciterLostAt == null -> VoiceOrderKind.MakeRoom.name
    else -> null
}

/** What came of something nobody waits for: time, a role changed elsewhere, an account deleted. */
private fun moved(before: LiveState, after: Outcome, tell: List<Tell>, holders: Set<PersonId>): dynamic {
    val voice = after.state.voiceFollows(before, holders)
    return json(
        "live" to asJs(after.state.asTree()),
        "tell" to tells(tell),
        "owed" to needs(voice.needs),
        "held" to people(voice.holders),
        "room" to room(before, after.state),
    )
}

private fun Array<String>.ids(): Set<PersonId> = map(::PersonId).toSet()

/**
 * A live that has not begun, as the schedule keeps it (`Lives.kt`), whole: what its first request is judged on. It
 * has the question [subjects] as an owner has them now, by their ids (O7), and keeps them once it begins.
 */
@JsExport
fun wholeLive(plan: String, subjects: Array<String>): String =
    text(asJs(planned(read(plan)).offering(subjects.map(::SubjectId).toSet()).asTree()))

/** The schedule's own record of [live], which its card is drawn from (`Lives.kt`). */
@JsExport
fun planOfLive(live: String): String = text(liveAsKept(whole(live)))

/** What the passing of time and the [silent] phones have done to [live] by [nowMs]. */
@JsExport
fun onAirAt(live: String, holders: Array<String>, silent: String, nowMs: Double): String {
    val before = whole(live)
    val now = brought(before, silent, nowMs)
    return text(moved(before, now, now.tell, holders.ids()))
}

/**
 * [ask] of [live], by [byId] from [phone]. With "refused" when the rules said no: the live is then as the time of the
 * request had left it, and "needs" is empty.
 */
@JsExport
@Suppress("LongParameterList") // who asks, the live with what the service knows beside it, the request, its moment
fun onAirAsk(
    live: String,
    holders: Array<String>,
    silent: String,
    byId: String,
    byRole: String,
    phone: String,
    ask: String,
    nowMs: Double,
): String {
    val asked: Ask = askFrom(treeOf(ask)) ?: throw IllegalArgumentException("not a request of the rules'")
    val before = whole(live)
    val now = brought(before, silent, nowMs)
    val outcome = now.state.decide(Event.Asked(asker(byId, byRole, phone), asked, moment(nowMs)))
    if (outcome is Outcome.Refused) {
        val said = moved(before, outcome, now.tell + outcome.tell, holders.ids())
        said.refused = outcome.why.name
        said.needs = emptyArray<String>()
        said.holders = said.held
        return text(said)
    }
    val said = moved(before, now, now.tell + outcome.tell, holders.ids())
    val voice = outcome.state.voiceFollows(now.state, said.held.unsafeCast<Array<String>>().ids())
    // A microphone a moderator closes is closed on the voice server; its person's leave stays, and they may open it.
    val muted = listOfNotNull((asked as? StageAsk.Mute)?.let { VoiceNeed(VoiceOrderKind.Mute, it.person) })
    said.live = asJs(counted(now.state, outcome).asTree())
    said.needs = needs(voice.needs + muted)
    said.holders = people(voice.holders)
    said.room = room(before, outcome.state)
    return text(said)
}

/**
 * Blocking a person changes no live, but it changes what its asker is sent of it, so it is counted as a change is:
 * a phone takes only what has a higher number than it holds.
 */
private fun counted(before: LiveState, outcome: Outcome): LiveState {
    val uncounted = outcome.state.revision == before.revision && outcome.tell.isNotEmpty()
    return if (uncounted) outcome.state.copy(revision = before.revision + 1) else outcome.state
}

/**
 * The Mac that hears the reciter of [live] took [ayah] (`67:6`) for his place, standing on [count] places put by a
 * person; or, with no [ayah], asks only how the live stands. With "refused" when the rules did not take it.
 */
@JsExport
@Suppress("LongParameterList")
fun onAirHeard(
    live: String,
    holders: Array<String>,
    silent: String,
    count: Int,
    ayah: String?,
    nowMs: Double,
): String {
    val before = whole(live)
    val now = brought(before, silent, nowMs)
    if (ayah == null) return text(moved(before, now, now.tell, holders.ids()))
    val heard = ayahFromWord(ayah) ?: throw IllegalArgumentException("not an ayah's address")
    val outcome = now.state.decide(Event.PlaceHeard(count, heard, moment(nowMs)))
    val said = moved(before, outcome, now.tell + outcome.tell, holders.ids())
    if (outcome is Outcome.Refused) said.refused = outcome.why.name
    return text(said)
}

/**
 * What the reciter of [live] carries in its room for the place (docs/specs/realtime.md, "The wheel that follows him"):
 * `{"portion":"Surah 67","set":"8 67:5 reciting 214"}`.
 */
@JsExport
fun placeWords(live: String): String = whole(live).let {
    text(json(PlaceWord.PORTION to it.plan.portion.word(), PlaceWord.SET to it.placeSet().word()))
}

/** The ayah a listener of [live] is shown, and its count: what alone moves without the live's number. */
@JsExport
fun placeShown(live: String): String = whole(live).let {
    text(json("place" to asJs(it.shownToListeners?.asTree()), "placeCount" to it.placeCount))
}

/** [person] now holds [role], given or taken somewhere else: it takes effect in [live] at once. */
@JsExport
@Suppress("LongParameterList")
fun onAirRole(
    live: String,
    holders: Array<String>,
    silent: String,
    person: String,
    role: String,
    nowMs: Double,
): String {
    val before = whole(live)
    val now = brought(before, silent, nowMs)
    val changed = now.state.decide(Event.RoleChanged(PersonId(person), role(role), moment(nowMs)))
    return text(moved(before, changed, now.tell + changed.tell, holders.ids()))
}

/** [person]'s account was deleted: nothing of them stays in [live]. */
@JsExport
fun onAirForget(live: String, holders: Array<String>, silent: String, person: String, nowMs: Double): String {
    val before = whole(live)
    val now = brought(before, silent, nowMs)
    val left = now.state.forget(PersonId(person), moment(nowMs))
    return text(moved(before, left, now.tell + left.tell, holders.ids()))
}

/**
 * [live] as [byId]'s [phone] is sent it at [nowMs], with the ids of everyone it names and what of [said] this person
 * hears: `{"view","named","told"}`. [said] is what the service kept of what was told, each `{"to","who","what",…}`.
 * Whomever that names is named too: a moderator who nudged, to the reciter.
 */
@JsExport
@Suppress("LongParameterList")
fun onAirSeen(
    live: String,
    byId: String,
    byRole: String,
    phone: String,
    blocked: Array<String>,
    said: String,
    nowMs: Double,
): String {
    val state = whole(live).decide(Event.TimePassed(moment(nowMs))).state
    val by = asker(byId, byRole, phone)
    val view = state.seenBy(by, blocked.ids())
    val heard = read(said).unsafeCast<Array<dynamic>>().filter { each ->
        val to = audienceFrom(fromJs(each).unsafeCast<Tree>())
        to != null && state.hears(to, by.id)
    }
    val names = heard.mapNotNull { noticeFrom(fromJs(it).unsafeCast<Tree>())?.names }
    return text(
        json("view" to asJs(view.asTree()), "named" to people(view.named + names), "told" to heard.toTypedArray()),
    )
}

/** Whether [ask] is a request of the rules', whole. */
@JsExport
fun isAsk(ask: String): Boolean = (fromJs(read(ask)) as? Map<*, *>)?.let { askFrom(it.unsafeCast<Tree>()) } != null

/** The rules' numbers the service itself waits by, in milliseconds. */
@JsExport
fun onAirNumbers(): String = LiveNumbers().let {
    text(
        json(
            "reciterAwayAfter" to it.reciterAwayAfter.inWholeMilliseconds.toDouble(),
            "connectionGivesUpAfter" to it.connectionGivesUpAfter.inWholeMilliseconds.toDouble(),
        ),
    )
}

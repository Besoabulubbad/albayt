@file:OptIn(ExperimentalJsExport::class)

package app.albayt.firebase.rules

import app.albayt.core.live.PersonId
import app.albayt.core.live.ReciterRequest
import app.albayt.core.live.RequestAsk
import app.albayt.core.live.RequestOutcome
import app.albayt.core.live.RequestState
import app.albayt.core.live.decideRequest as ruleOfRequests

private val asks: Map<String, RequestAsk> = listOf(
    RequestAsk.Start, RequestAsk.Send, RequestAsk.Read, RequestAsk.Write, RequestAsk.OpenRoom, RequestAsk.CloseRoom,
    RequestAsk.EnterRoom, RequestAsk.Accept, RequestAsk.Decline, RequestAsk.TakeBack,
).associateBy { it.toString() }

/** The steps of a request to become a reciter, by their names in the rules. */
@JsExport
fun requestAsks(): Array<String> = asks.keys.toTypedArray()

/** A kept request as the rules need it. A call on a `dynamic` is JavaScript's, so it is read field by field. */
private fun kept(person: PersonId, was: dynamic): ReciterRequest = ReciterRequest(
    person = person,
    state = RequestState.valueOf(was.state.unsafeCast<String>()),
    since = moment(was.since.unsafeCast<Double>()),
    roomOpen = was.roomOpen == true,
)

/**
 * [decideRequest][ruleOfRequests]. [request] is the person's current or last request as
 * `{"state","since","roomOpen"}`, or null when there is none. The answer is
 * `{"done":{"state","since","roomOpen"},"tell":[{"to","what"}],"role":{"by","of","from","to","at"}|null}` or
 * `{"refused":"NotYours","role":"OnlyAnOwner"|null}`.
 */
@JsExport
@Suppress("LongParameterList")
fun decideRequest(
    request: String?,
    personId: String,
    personRole: String,
    byId: String,
    byRole: String,
    ask: String,
    atMs: Double,
): String {
    val kept = if (request == null) null else kept(PersonId(personId), read(request))
    val step = asks[ask] ?: throw IllegalArgumentException("not a step of a request: $ask")
    val outcome = ruleOfRequests(kept, holder(personId, personRole), holder(byId, byRole), step, moment(atMs))
    return when (outcome) {
        is RequestOutcome.Refused -> text(json("refused" to outcome.why.name, "role" to outcome.role?.name))
        is RequestOutcome.Done -> text(
            json(
                "done" to json(
                    "state" to outcome.request.state.name,
                    "since" to ms(outcome.request.since),
                    "roomOpen" to outcome.request.roomOpen,
                ),
                "tell" to outcome.tell.map { json("to" to it.to.name, "what" to it.what.name) }.toTypedArray(),
                "role" to outcome.role?.let {
                    json(
                        "by" to it.by.value,
                        "of" to it.of.value,
                        "from" to it.from.name,
                        "to" to it.to.name,
                        "at" to ms(it.at),
                    )
                },
            ),
        )
    }
}

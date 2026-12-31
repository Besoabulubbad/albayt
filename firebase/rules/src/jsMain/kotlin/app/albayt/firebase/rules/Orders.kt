@file:OptIn(ExperimentalJsExport::class)

package app.albayt.firebase.rules

import app.albayt.core.live.VoiceAnswer
import app.albayt.core.live.VoiceNumbers
import app.albayt.core.live.VoiceOrderKind

// The service's orders to the voice server (ADR 0059), as the functions and the program beside that server ask the
// rules about them. Nothing is decided here.

private val numbers = VoiceNumbers()

/**
 * Every kind of order by its name: `{"MakeRoom":{"person":false,"number":true,"place":false,"undoneBy":"CloseRoom"|
 * null},…}`: whether it names one person, whether it carries the number of the live's state, whether it carries what
 * the service says of the place, and what is ordered when it got no answer.
 */
@JsExport
fun voiceOrderKinds(): String {
    val said = json()
    for (kind in VoiceOrderKind.entries) {
        said[kind.name] = json(
            "person" to kind.namesAPerson,
            "number" to kind.carriesANumber,
            "place" to kind.carriesAPlace,
            "undoneBy" to kind.undoneBy?.name,
        )
    }
    return text(said)
}

/** What an order may be answered, by the names in the rules. */
@JsExport
fun voiceAnswers(): Array<String> = VoiceAnswer.entries.map { it.name }.toTypedArray()

/** The numbers of the orders, in milliseconds, by their names in [VoiceNumbers]. */
@JsExport
fun voiceNumbers(): String = text(
    json(
        "answeredWithin" to numbers.answeredWithin.inWholeMilliseconds.toDouble(),
        "carriedOutWithin" to numbers.carriedOutWithin.inWholeMilliseconds.toDouble(),
        "aliveEvery" to numbers.aliveEvery.inWholeMilliseconds.toDouble(),
        "silentAfter" to numbers.silentAfter.inWholeMilliseconds.toDouble(),
        "signInFor" to numbers.signInFor.inWholeMilliseconds.toDouble(),
        "orderKeptFor" to numbers.orderKeptFor.inWholeMilliseconds.toDouble(),
    ),
)

/** Whether an order written at [writtenAtMs] may no longer be carried out at [nowMs]. */
@JsExport
fun orderTooOld(writtenAtMs: Double, nowMs: Double): Boolean = numbers.tooOld(moment(writtenAtMs), moment(nowMs))

/** Whether the program last heard from at [heardAtMs] (null: never) counts as there at [nowMs]. */
@JsExport
fun voiceIsThere(heardAtMs: Double?, nowMs: Double): Boolean =
    numbers.isThere(heardAtMs?.let(::moment), moment(nowMs))

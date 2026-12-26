@file:OptIn(ExperimentalJsExport::class)

package app.albayt.firebase.rules

import app.albayt.core.live.Asker
import app.albayt.core.live.DeviceId
import app.albayt.core.live.Holder
import app.albayt.core.live.LiveNumbers
import app.albayt.core.live.Moment
import app.albayt.core.live.PersonId
import app.albayt.core.live.Role
import app.albayt.core.live.RoleOutcome
import app.albayt.core.live.changeRole as ruleOfRoles

// The rules of `:core:live`, as a Cloud Function asks them. Nothing is decided here: each function hands what it was
// given to the rule and says the rule's answer in text. A role, a request and a refusal cross by their names in the
// rules, a moment as milliseconds in a number, and anything with parts as JSON, because only simple types cross
// from Kotlin to JavaScript. A word the rules do not know (a role that is not one) throws, and the function that
// asked fails: it is never read as some other role.

internal fun role(name: String): Role = Role.valueOf(name)

internal fun holder(id: String, role: String): Holder = Holder(PersonId(id), role(role))

internal fun moment(ms: Double): Moment = Moment(ms.toLong())

internal fun ms(moment: Moment): Double = moment.ms.toDouble()

/** The seven roles by their names, lowest first. */
@JsExport
fun roles(): Array<String> = Role.entries.map { it.name }.toTypedArray()

/**
 * [changeRole][ruleOfRoles]: `{"given":{"by","of","from","to","at"},"quiet"}` or `{"refused":"NotYourOwn"}`.
 */
@JsExport
fun changeRole(byId: String, byRole: String, ofId: String, ofRole: String, to: String, atMs: Double): String =
    when (val outcome = ruleOfRoles(holder(byId, byRole), holder(ofId, ofRole), role(to), moment(atMs))) {
        is RoleOutcome.Refused -> text(json("refused" to outcome.why.name))
        is RoleOutcome.Given -> text(json("given" to line(outcome), "quiet" to outcome.quiet))
    }

private fun line(given: RoleOutcome.Given): dynamic = json(
    "by" to given.change.by.value,
    "of" to given.change.of.value,
    "from" to given.change.from.name,
    "to" to given.change.to.name,
    "at" to ms(given.change.at),
)

/** The roles [byId] may give [ofId] now (`canBe` of the seam): every role [changeRole][ruleOfRoles] would give. */
@JsExport
fun canBe(byId: String, byRole: String, ofId: String, ofRole: String): Array<String> {
    val by = holder(byId, byRole)
    val of = holder(ofId, ofRole)
    return Role.entries.filter { ruleOfRoles(by, of, it, Moment(0)) is RoleOutcome.Given }.map { it.name }
        .toTypedArray()
}

/** When the people who asked are reminded of a live set for [atMs]: the rules' own ten minutes before. */
@JsExport
fun remindAtMs(atMs: Double): Double = ms(moment(atMs) - LiveNumbers().remindBefore)

internal fun asker(id: String, role: String, device: String): Asker = Asker(PersonId(id), role(role), DeviceId(device))

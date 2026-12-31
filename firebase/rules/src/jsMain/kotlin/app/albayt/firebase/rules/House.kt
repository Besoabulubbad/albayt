@file:OptIn(ExperimentalJsExport::class)

package app.albayt.firebase.rules

import app.albayt.core.live.Announcement
import app.albayt.core.live.PartAccess
import app.albayt.core.live.PartAsk
import app.albayt.core.live.PartId
import app.albayt.core.live.PartOutcome
import app.albayt.core.live.PersonId
import app.albayt.core.live.QuestionSubject
import app.albayt.core.live.SubjectDraft
import app.albayt.core.live.SubjectId
import app.albayt.core.live.ToldLine
import app.albayt.core.live.asKept
import app.albayt.core.live.announcementAsKept as ruleOfKeptLines
import app.albayt.core.live.announcementRefusal as ruleOfTheLine
import app.albayt.core.live.changePart as ruleOfParts
import app.albayt.core.live.subjectsRefusal as ruleOfSubjects
import app.albayt.core.live.tellingRefusal as ruleOfTelling

// What an owner sets of the house beyond roles (O6 to O8): a part opened and closed, the question subjects, and the
// announcement line. Each is the rule's own answer, said in text.

private const val CLOSED = "Closed"
private const val CHOSEN = "Chosen"
private const val EVERYONE = "Everyone"

private fun people(of: dynamic): Set<PersonId> =
    if (of == null) emptySet() else of.unsafeCast<Array<String>>().map(::PersonId).toSet()

/** A part's state from `{"access","people"}`. A word that is no state throws: it is never read as another. */
private fun access(said: dynamic): PartAccess = when (val word = said.access.unsafeCast<String?>()) {
    CLOSED -> PartAccess.Closed
    CHOSEN -> PartAccess.Chosen(people(said.people))
    EVERYONE -> PartAccess.Everyone
    else -> throw IllegalArgumentException("not a part's state: $word")
}

private fun said(access: PartAccess): dynamic = when (access) {
    PartAccess.Closed -> json("access" to CLOSED, "people" to emptyArray<String>())
    is PartAccess.Chosen -> json("access" to CHOSEN, "people" to access.people.map { it.value }.toTypedArray())
    PartAccess.Everyone -> json("access" to EVERYONE, "people" to emptyArray<String>())
}

/**
 * [changePart][ruleOfParts]. [was] is the part as it is kept, `{"access","people"}`, or null when there is no such
 * part. [ask] is `{"to":{"access","people"}}` for the part's own state, or `{"person","open"}` for one person's
 * switch. [accounts] are those of the people named who have an account.
 *
 * The answer is `{"refused":"NoSuchPart"}`, `{"same":true}` when it is so already, or
 * `{"access":{"access","people"},"line":{"by","part","step","of"|null,"at"}}`.
 */
@JsExport
@Suppress("LongParameterList")
fun changePart(
    byId: String,
    byRole: String,
    part: String,
    was: String?,
    ask: String,
    atMs: Double,
    accounts: Array<String>,
): String {
    val asked = read(ask)
    val what = if (asked.to != null) {
        PartAsk.To(access(asked.to))
    } else {
        PartAsk.ForOne(PersonId(asked.person.unsafeCast<String>()), asked.open == true)
    }
    val kept = was?.let { access(read(it)) }
    val known = accounts.map(::PersonId).toSet()
    return when (
        val outcome = ruleOfParts(
            holder(byId, byRole),
            PartId(part),
            kept,
            what,
            moment(atMs),
        ) { it in known }
    ) {
        is PartOutcome.Refused -> text(json("refused" to outcome.why.name))
        PartOutcome.AsItWas -> text(json("same" to true))
        is PartOutcome.Changed -> text(
            json(
                "access" to said(outcome.access),
                "line" to json(
                    "by" to outcome.change.by.value,
                    "part" to outcome.change.part.value,
                    "step" to outcome.change.step.name,
                    "of" to outcome.change.of?.value,
                    "at" to ms(outcome.change.at),
                ),
            ),
        )
    }
}

private fun subjects(said: String): List<QuestionSubject> = read(said).unsafeCast<Array<dynamic>>().map {
    QuestionSubject(
        SubjectId(it.id.unsafeCast<String>()),
        it.name.unsafeCast<String>(),
        it.about.unsafeCast<String>(),
    )
}

private fun drafts(said: String): List<SubjectDraft> = read(said).unsafeCast<Array<dynamic>>().map {
    SubjectDraft(
        it.id.unsafeCast<String?>()?.let(::SubjectId),
        it.name.unsafeCast<String>(),
        it.about.unsafeCast<String>(),
    )
}

/**
 * [subjectsRefusal][ruleOfSubjects]: [kept] and [read] are `[{"id","name","about"}]`, and [to] the same with a null
 * id for a subject that is new. The refusal's name, or null when the list is allowed.
 */
@JsExport
fun subjectsRefusal(byRole: String, kept: String, read: String, to: String): String? =
    ruleOfSubjects(role(byRole), subjects(kept), subjects(read), drafts(to))?.name

/** [to] as it is kept, in the order asked: `[{"id"|null,"name","about"}]`. Giving a new one its id is the service's. */
@JsExport
fun subjectsAsKept(to: String): String = text(
    drafts(to).map { it.asKept() }
        .map { json("id" to it.id?.value, "name" to it.name, "about" to it.about) }.toTypedArray(),
)

@JsExport
fun announcementRefusal(byRole: String, line: String, shown: Boolean): String? =
    ruleOfTheLine(role(byRole), line, shown)?.name

@JsExport
fun announcementAsKept(line: String): String = ruleOfKeptLines(line)

/** [tellingRefusal][ruleOfTelling]: [lastText] is null when no line was ever sent, and [lastAtMs] is then not read. */
@JsExport
@Suppress("LongParameterList") // the line as it is kept, as it was read and as it was last sent
fun tellingRefusal(
    byRole: String,
    text: String,
    shown: Boolean,
    read: String,
    lastText: String?,
    lastAtMs: Double,
    nowMs: Double,
): String? {
    val last = lastText?.let { ToldLine(it, moment(lastAtMs)) }
    return ruleOfTelling(role(byRole), Announcement(text, shown), read, last, moment(nowMs))?.name
}

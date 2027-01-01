package app.albayt.core.accounts

import app.albayt.core.live.Announcement
import app.albayt.core.live.Moment
import app.albayt.core.live.PartAccess
import app.albayt.core.live.PartChange
import app.albayt.core.live.PartId
import app.albayt.core.live.PartStep
import app.albayt.core.live.PersonId
import app.albayt.core.live.QuestionSubject
import app.albayt.core.live.SubjectDraft
import app.albayt.core.live.SubjectId
import app.albayt.core.live.ToldLine
import app.albayt.core.realtime.Face
import app.albayt.core.realtime.PartLine
import app.albayt.core.realtime.PartRow
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

// What the function `house` says of what an owner sets (`firebase/functions/src/accounts/owners.ts`), read into the
// seam's own types and written back in the same words. An answer that is not what it must be is no answer: nothing
// is guessed from it. The same words are what the phone keeps of the house, so that what was read is read again.

internal const val CLOSED = "Closed"
internal const val CHOSEN = "Chosen"
internal const val EVERYONE = "Everyone"

/** In a line of the record: where an account was deleted, and where the service itself gave the role. */
internal const val GONE = "(deleted)"
internal const val THE_SERVICE = "(server)"

/** Nobody's face stands where an account was deleted, or where the service itself gave the role. */
internal fun faceOf(id: PersonId, said: JsonObject, name: String, picture: String): Face? =
    if (id.value == GONE || id.value == THE_SERVICE) null else Face(id, said.word(name), said.whole(picture))

internal fun accessWord(access: PartAccess): String = when (access) {
    PartAccess.Closed -> CLOSED
    is PartAccess.Chosen -> CHOSEN
    PartAccess.Everyone -> EVERYONE
}

internal fun partsOf(said: JsonObject): List<PartRow>? =
    said.map { (id, part) -> PartRow(PartId(id), accessOf(part) ?: return null) }

private fun accessOf(said: JsonElement): PartAccess? = when ((said as? JsonObject)?.word("access")) {
    CLOSED -> PartAccess.Closed
    EVERYONE -> PartAccess.Everyone
    CHOSEN -> (said["people"] as? JsonArray)
        ?.mapNotNull { (it as? JsonPrimitive)?.takeIf { id -> id.isString }?.content }
        ?.let { people -> PartAccess.Chosen(people.map(::PersonId).toSet()) }
    else -> null
}

internal fun partsSaid(parts: List<PartRow>): JsonObject = buildJsonObject {
    for (part in parts) {
        putJsonObject(part.id.value) {
            put("access", accessWord(part.access))
            putJsonArray("people") {
                (part.access as? PartAccess.Chosen)?.people?.forEach { add(JsonPrimitive(it.value)) }
            }
        }
    }
}

/** The record's lines about a part, newest first as the service gives them; null when one cannot be read. */
internal fun partLinesOf(said: JsonArray): List<PartLine>? =
    said.map { (it as? JsonObject)?.let(::partLineOf) ?: return null }

@Suppress("ReturnCount") // each thing a line must have, or the answer is not one
private fun partLineOf(said: JsonObject): PartLine? {
    val by = PersonId(said.word("by") ?: return null)
    val part = said.word("part") ?: return null
    val step = PartStep.entries.firstOrNull { it.name == said.word("step") } ?: return null
    val of = said.word("of")?.let(::PersonId)
    val change = PartChange(by, PartId(part), step, of, Moment(said.long("at") ?: return null))
    return PartLine(
        change,
        faceOf(by, said, "byName", "byPicture"),
        of?.let { faceOf(it, said, "ofName", "ofPicture") },
    )
}

internal fun partLinesSaid(lines: List<PartLine>): JsonArray = buildJsonArray {
    for (line in lines) {
        add(
            buildJsonObject {
                put("by", line.change.by.value)
                put("part", line.change.part.value)
                put("step", line.change.step.name)
                put("of", line.change.of?.value)
                put("at", line.change.at.ms)
                put("byName", line.by?.name)
                put("byPicture", line.by?.picture)
                put("ofName", line.of?.name)
                put("ofPicture", line.of?.picture)
            },
        )
    }
}

internal fun subjectsOf(said: JsonArray): List<QuestionSubject>? = said.map {
    val one = it as? JsonObject ?: return null
    QuestionSubject(
        SubjectId(one.word("id") ?: return null),
        one.word("name") ?: return null,
        one.word("about") ?: return null,
    )
}

internal fun subjectsSaid(subjects: List<QuestionSubject>): JsonArray =
    draftsSaid(subjects.map { SubjectDraft(it.id, it.name, it.about) })

internal fun draftsSaid(drafts: List<SubjectDraft>): JsonArray = buildJsonArray {
    for (draft in drafts) {
        add(
            buildJsonObject {
                put("id", draft.id?.value)
                put("name", draft.name)
                put("about", draft.about)
            },
        )
    }
}

internal fun announcementOf(said: JsonObject): Announcement? {
    val shown = (said["shown"] as? JsonPrimitive)?.takeIf { !it.isString }?.content?.toBooleanStrictOrNull()
    // A service from before the line could be sent does not speak of it: it was not.
    val told = (said["told"] as? JsonPrimitive)?.content == "true"
    val last = (said["last"] as? JsonPrimitive)?.takeIf { !it.isString }?.longOrNull
    return Announcement(said.word("text") ?: return null, shown ?: return null, told, last?.let(::Moment))
}

internal fun announcementSaid(announcement: Announcement): JsonObject = buildJsonObject {
    put("text", announcement.text)
    put("shown", announcement.shown)
    put("told", announcement.told)
    put("last", announcement.lastSent?.ms)
}

/** The ids of the parts in `{"open":[...]}`. */
internal fun openOf(said: JsonArray): Set<PartId> =
    said.mapNotNull { (it as? JsonPrimitive)?.takeIf { part -> part.isString }?.content }.map(::PartId).toSet()

/** The announcement line as `open` says it: its words, or nothing; unknown when the answer does not speak of it. */
internal fun shownLineOf(given: JsonObject): Said<String?>? = when (val line = given["line"]) {
    null -> null
    is JsonNull -> Said(null)
    else -> (line as? JsonPrimitive)?.takeIf { it.isString }?.let { Said(it.content) }
}

/** The line that is shown now with when it was sent to the phones; null when there is none, or it was not sent. */
internal fun toldLineOf(given: JsonObject): ToldLine? {
    val text = shownLineOf(given)?.value
    val at = (given["told"] as? JsonPrimitive)?.takeIf { !it.isString }?.longOrNull
    return if (text != null && at != null) ToldLine(text, Moment(at)) else null
}

/** Something the service said, which may be "nothing": apart from not having been told. */
internal data class Said<T>(val value: T)

internal fun parsedObject(said: String): JsonObject? = try {
    Json.parseToJsonElement(said) as? JsonObject
} catch (@Suppress("SwallowedException") e: SerializationException) {
    null
}

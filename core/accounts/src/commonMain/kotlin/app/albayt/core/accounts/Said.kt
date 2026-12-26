package app.albayt.core.accounts

import app.albayt.core.live.Role
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

// How what the service said is read: by field, as the kind of thing it must be, or as nothing.

/** A field that holds text, or null: for a field that is not there, is empty of a value, or holds a number. */
internal fun JsonObject.word(field: String): String? =
    (get(field) as? JsonPrimitive)?.takeIf { it !is JsonNull && it.isString }?.content

/** A field that holds a whole number, or null. */
internal fun JsonObject.whole(field: String): Int? = (get(field) as? JsonPrimitive)?.takeIf { !it.isString }?.intOrNull

/** A field that holds a moment or another long whole number, or null. */
internal fun JsonObject.long(field: String): Long? = (get(field) as? JsonPrimitive)?.takeIf { !it.isString }?.longOrNull

/** The role the rules call [word], or null for a word that is no role of this app's. */
internal fun roleNamed(word: String?): Role? = Role.entries.firstOrNull { it.name == word }

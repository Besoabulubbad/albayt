package app.albayt.core.accounts

import app.albayt.core.live.crossing.Tree
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

// A live crosses between the phone and the service by one writing, which is `:core:live`'s (`crossing`). Here it is
// handed to the app's JSON, and nothing of it is written again.

internal fun Tree.asJson(): JsonObject = JsonObject(mapValues { json(it.value) })

private fun json(value: Any?): JsonElement = when (value) {
    null -> JsonNull
    is String -> JsonPrimitive(value)
    is Boolean -> JsonPrimitive(value)
    is Number -> JsonPrimitive(value)
    is Collection<*> -> JsonArray(value.map(::json))
    is Map<*, *> -> JsonObject(value.entries.associate { (name, field) -> name.toString() to json(field) })
    else -> error("a kind of value that does not cross")
}

internal fun JsonObject.asTree(): Tree = mapValues { value(it.value) }

private fun value(json: JsonElement): Any? = when (json) {
    JsonNull -> null
    is JsonPrimitive ->
        if (json.isString) json.content else json.booleanOrNull ?: json.longOrNull ?: json.doubleOrNull
    is JsonArray -> json.map(::value)
    is JsonObject -> json.asTree()
}

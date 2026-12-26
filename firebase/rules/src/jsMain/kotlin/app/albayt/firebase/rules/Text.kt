package app.albayt.firebase.rules

// JSON at the module's edge, by JavaScript's own `JSON`: this module names no library.

internal fun json(vararg fields: Pair<String, Any?>): dynamic {
    val made: dynamic = js("({})")
    for ((name, value) in fields) made[name] = value
    return made
}

internal fun text(value: dynamic): String = JSON.stringify(value)

internal fun read(text: String): dynamic = JSON.parse(text)

/** The names of an object's own fields; none for what is not an object. */
internal fun names(of: dynamic): Array<String> =
    if (of == null) emptyArray() else js("Object").keys(of).unsafeCast<Array<String>>()

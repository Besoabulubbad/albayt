package app.albayt.core.firebase

/**
 * On the iPhone nothing is reported yet (ADR 0048, owed), and a trace cannot be handed from one error to another:
 * what is left is the kind of error and the kinds of its causes.
 */
internal actual fun wordless(error: Throwable, depth: Int): Wordless {
    val cause = error.cause?.takeIf { it !== error && depth < DEPTH }
    val kind = error::class.qualifiedName ?: error::class.simpleName.orEmpty()
    return Wordless(kind, cause?.let { wordless(it, depth + 1) })
}

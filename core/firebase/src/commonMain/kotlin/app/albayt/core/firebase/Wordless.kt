package app.albayt.core.firebase

/**
 * An error with its words taken out (tracking plan, rule 12): what is left is the kind of error it was, its place in
 * the code, and the same for what caused it. It is the only thing the app hands to crash reporting, for a crash and
 * for an error it caught and did not expect: no message at any depth, no suppressed error, no field of the error's
 * own.
 */
internal class Wordless(kind: String, cause: Wordless?) : Throwable(kind, cause)

/**
 * [error] as its kind and its place in the code, and the same for what caused it, to a depth of [DEPTH]. An error's
 * message can name where in the Quran the reader was or hold something they typed, so none is carried, and neither
 * are the errors it suppressed.
 */
internal expect fun wordless(error: Throwable, depth: Int = 0): Wordless

/** How many causes down an error is followed. */
internal const val DEPTH = 8

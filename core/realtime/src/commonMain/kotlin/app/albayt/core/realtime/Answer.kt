package app.albayt.core.realtime

import app.albayt.core.common.Cause

/**
 * What a request to the service comes back as. There are three answers and no fourth: nothing here throws, and
 * nothing here is a string.
 *
 * - [Done]: it was asked and granted.
 * - [Refused]: it was asked, and the rules said no. [Refused.why] is the rules' own reason, of the type the area
 *   names, so a screen says exactly why and never guesses.
 * - [Failed]: it could not be asked, or no answer came. [Failed.cause] is one of the app's nine causes
 *   (docs/specs/errors.md), so it is said in the one sentence that cause has everywhere.
 *
 * A request a screen should never have sent (words with nothing in them, a thing that was never there and has no
 * reason of its own in the rules) is answered as the cause "unexpected": it is a fault of the app, not of the
 * person.
 */
sealed interface Answer<out T, out W> {
    data class Done<T>(val value: T) : Answer<T, Nothing>
    data class Refused<W>(val why: W) : Answer<Nothing, W>
    data class Failed(val cause: Cause) : Answer<Nothing, Nothing>
}

/** The value of a granted request, or null. */
fun <T> Answer<T, *>.valueOrNull(): T? = (this as? Answer.Done)?.value

/** Why the rules refused, or null. */
fun <W> Answer<*, W>.refusalOrNull(): W? = (this as? Answer.Refused)?.why

/** The cause of a request that failed, or null. */
fun Answer<*, *>.causeOrNull(): Cause? = (this as? Answer.Failed)?.cause

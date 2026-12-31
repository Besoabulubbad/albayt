package app.albayt.core.common

/**
 * Whether [thrown], or what caused it, is the phone saying that it has no room left: its database, or its file
 * system, in words that mean nothing else. What only might be that is not taken for it (a cause is never guessed).
 */
internal expect fun saysNoRoom(thrown: Throwable): Boolean

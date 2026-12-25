package app.albayt.core.common

import platform.Foundation.NSLog

internal actual fun logProblem(line: String) {
    // The line is an argument, never the format: a kind's name is not read for `%`.
    NSLog("%@: %@", LOG_TAG, line)
}

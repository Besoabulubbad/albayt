package app.albayt.core.firebase

import android.content.Context

/**
 * Keeps words out of crash reports (tracking plan, rule 12). An error's message can name where in the Quran the
 * reader was ("page 44", a verse's key) or hold something they typed, and a crash report would carry it. So, in a
 * build that reports crashes, an error that stops the app is handed on as its kind and where in the code it
 * happened, and nothing else: no message, at any depth.
 *
 * Called once as the app starts, after Firebase has set up its own handling of crashes, which this stands before.
 * A developer's build is left alone, so its errors are read in full.
 */
fun keepWordsOutOfCrashReports(context: Context) {
    if (!context.countsUsage()) return
    val next = Thread.getDefaultUncaughtExceptionHandler()
    if (next is WithoutWords) return
    Thread.setDefaultUncaughtExceptionHandler(WithoutWords(next))
}

internal class WithoutWords(private val next: Thread.UncaughtExceptionHandler?) : Thread.UncaughtExceptionHandler {
    override fun uncaughtException(thread: Thread, error: Throwable) {
        next?.uncaughtException(thread, wordless(error))
    }
}

internal actual fun wordless(error: Throwable, depth: Int): Wordless {
    val cause = error.cause?.takeIf { it !== error && depth < DEPTH }
    return Wordless(error.javaClass.name, cause?.let { wordless(it, depth + 1) }).also { bare ->
        bare.stackTrace = error.stackTrace
    }
}

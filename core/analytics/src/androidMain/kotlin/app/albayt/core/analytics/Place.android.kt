package app.albayt.core.analytics

internal actual fun firstFrame(error: Throwable): String? = error.stackTrace.firstOrNull()?.toString()

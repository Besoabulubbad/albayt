package app.albayt.core.common

import android.util.Log

internal actual fun logProblem(line: String) {
    Log.w(LOG_TAG, line)
}

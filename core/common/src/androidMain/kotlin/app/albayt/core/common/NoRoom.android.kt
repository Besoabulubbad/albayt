package app.albayt.core.common

import android.database.sqlite.SQLiteFullException
import android.system.ErrnoException
import android.system.OsConstants

internal actual fun saysNoRoom(thrown: Throwable): Boolean =
    generateSequence(thrown) { it.cause }.take(DEEP).any {
        it is SQLiteFullException || (it is ErrnoException && it.errno == OsConstants.ENOSPC)
    }

/** How far down the causes are followed: a cause that leads back to itself ends here. */
private const val DEEP = 8

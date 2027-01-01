package app.albayt.core.data

import app.albayt.core.common.AppClock
import app.albayt.core.database.Erasing
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/** A clock that stands at [millis] until the test moves it. */
internal class SetClock(var millis: Long = 1_000) : AppClock {
    override val timeZone: TimeZone = TimeZone.UTC
    override fun now(): Instant = Instant.fromEpochMilliseconds(millis)
}

/** What was asked of the erasing, in order. */
internal class RecordedErasing : Erasing {
    val asked = mutableListOf<String>()
    override fun overwriteWhatIsRemoved() {
        asked += "overwrite"
    }

    override fun emptyTheLog() {
        asked += "empty the log"
    }
}

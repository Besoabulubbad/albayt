package app.albayt.core.domain

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsEvent
import app.albayt.core.analytics.MinutesBucket
import app.albayt.core.analytics.PlayMode
import app.albayt.core.analytics.StopReason
import app.albayt.core.audio.RecitationStop
import app.albayt.core.audio.RecitationUsage
import kotlin.time.Duration

/**
 * Listening as it is counted (tracking plan, Q7): `audio_play` when a recitation starts and `audio_stop` when it is
 * over, with why and for how long it sounded. One of each for every recitation, whichever screen or control started
 * or stopped it, since the player itself tells. A recitation that gave way to the radio is counted as stopped for
 * another sound. Nothing of what was recited is sent.
 */
class ListeningCounts(private val analytics: Analytics) : RecitationUsage {

    override fun started(selection: Boolean) =
        analytics.log(AnalyticsEvent.AudioPlay(if (selection) PlayMode.Selection else PlayMode.Ayah))

    override fun stopped(why: RecitationStop, listened: Duration) {
        val reason = when (why) {
            RecitationStop.User -> StopReason.User
            RecitationStop.Finished -> StopReason.Finished
            RecitationStop.SleepTimer -> StopReason.SleepTimer
            RecitationStop.OtherSound -> StopReason.OtherSound
            RecitationStop.Error -> StopReason.Error
        }
        analytics.log(AnalyticsEvent.AudioStop(MinutesBucket.of(listened.inWholeMinutes.toInt()), reason))
    }
}

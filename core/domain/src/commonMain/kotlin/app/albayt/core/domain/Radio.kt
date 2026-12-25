package app.albayt.core.domain

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsEvent
import app.albayt.core.analytics.MinutesBucket
import app.albayt.core.analytics.RadioFrom
import app.albayt.core.analytics.StopReason
import app.albayt.core.audio.SurahNames
import app.albayt.core.audio.radio.FIRST_STATION
import app.albayt.core.audio.radio.RadioChoices
import app.albayt.core.audio.radio.RadioPlayer
import app.albayt.core.audio.radio.RadioStop
import app.albayt.core.audio.radio.RadioUsage
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.model.AyahKey
import app.albayt.core.model.RadioState
import app.albayt.core.model.SleepTimer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.time.Duration

/**
 * The radio for the screens (design v10 R1, W2c, the dock), as [Listening] is for the recitation: the app's one
 * station, joined where it is on air, or stopped. There is no pause, no seeking and no speed (brief §6.2).
 *
 * Starting it stops a recitation that plays, and a recitation that starts stops it (ADR 0038, "One sound"); what
 * was stopped does not come back by itself.
 *
 * What is on air is worked out on the phone, from the station's table and the clock (ADR 0052): nothing is asked of
 * anyone to know it.
 */
class Radio(
    private val player: RadioPlayer,
    private val names: SurahNames,
    private val counts: RadioCounts,
    private val choices: DeviceRadioChoices,
) {

    /** Off, loading, playing with the surah on air and the one after it, failed, or without a connection. */
    val state: StateFlow<RadioState> = player.state

    /**
     * Joins the station at the present. [from] is the control that asked (tracking plan, `radio_play`): it is
     * counted when a listening begins with this ask, and not when the radio was already under way.
     */
    fun play(from: RadioFrom) {
        if (player.start(FIRST_STATION)) counts.started(from)
    }

    fun stop() = player.stop()

    /** «الكهف» for the line that says what is on air. */
    suspend fun surahName(surah: Int): String? = names.of(surah)

    /**
     * The ayah on air at this moment, for «افتح السورة التي تُتلى»: where the Mushaf is opened. The surah's first
     * ayah when the surah's timings are not on the phone and cannot be fetched. Never shown as a number on the
     * radio's screens, and never sent.
     */
    suspend fun verseOnAir(): AyahKey? = player.verseOnAir(FIRST_STATION)

    /** «مؤقت النوم», the radio's own: off until the person chooses. */
    val sleepTimer: Flow<SleepTimer> = choices.sleepTimer

    /**
     * The time left before the timer stops the radio, in whole seconds; null while none counts (the radio is off,
     * or the timer is). At zero the radio stops with the ayah on air.
     */
    val sleepLeft: StateFlow<Duration?> = player.sleepLeft

    /**
     * Chooses the timer. While the radio plays the new time counts from now, and «off» ends the count; otherwise it
     * counts from the next time the radio is started.
     */
    suspend fun setSleepTimer(timer: SleepTimer) {
        choices.setSleepTimer(timer)
        player.sleepTimerChanged()
    }
}

/**
 * The radio as it is counted (tracking plan, Q8): `radio_play` when a listening begins, with the control that
 * started it, and `radio_stop` when it is over, with why and for how long it sounded. One of each for a listening.
 * Nothing of what was on air and nothing of the station is sent. A station has no end of its own, so `finished` is
 * never given.
 */
class RadioCounts(private val analytics: Analytics) : RadioUsage {

    fun started(from: RadioFrom) = analytics.log(AnalyticsEvent.RadioPlay(from))

    override fun stopped(why: RadioStop, listened: Duration) {
        val reason = when (why) {
            RadioStop.User -> StopReason.User
            RadioStop.SleepTimer -> StopReason.SleepTimer
            RadioStop.OtherSound -> StopReason.OtherSound
            RadioStop.Error -> StopReason.Error
        }
        analytics.log(AnalyticsEvent.RadioStop(MinutesBucket.of(listened.inWholeMinutes.toInt()), reason))
    }
}

/**
 * The radio's «مؤقت النوم» as it is kept on the phone, and as the radio's player asks for it when a listening
 * starts. It is the radio's own: the recitation's timer is another choice («إعدادات القراءة»), and neither changes
 * the other (the map of stage 4, point 34: each sound has its own).
 */
class DeviceRadioChoices(private val preferences: PreferencesRepository) : RadioChoices {

    /** Off until the person chooses; what is kept and is not a choice counts as never chosen. */
    val sleepTimer: Flow<SleepTimer> = preferences.observe(SLEEP_TIMER).map { saved ->
        SleepTimer.entries.firstOrNull { it.minutes.toString() == saved } ?: SleepTimer.Off
    }

    /** Only a choice is kept: off is what holds without one. */
    suspend fun setSleepTimer(timer: SleepTimer) = when (timer) {
        SleepTimer.Off -> preferences.remove(SLEEP_TIMER)
        else -> preferences.put(SLEEP_TIMER, "${timer.minutes}")
    }

    override suspend fun sleepTimer(): SleepTimer = sleepTimer.first()

    private companion object {
        const val SLEEP_TIMER = "radio.sleepTimer"
    }
}

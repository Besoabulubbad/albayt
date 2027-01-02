package app.albayt.core.domain

import app.albayt.core.analytics.SettingValue
import app.albayt.core.audio.ListeningChoices
import app.albayt.core.audio.RecitationPlayer
import app.albayt.core.common.AppResult
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.model.AyahKey
import app.albayt.core.model.ListenUntil
import app.albayt.core.model.MushafParts
import app.albayt.core.model.PlayScope
import app.albayt.core.model.Reciter
import app.albayt.core.model.SleepTimer
import app.albayt.core.quran.ContentReader
import app.albayt.core.quran.QuranReader
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.time.Duration

/**
 * «استمع حتى» and «مؤقت النوم» as they are kept on the device (design v10 Q5), and as the player asks for them when
 * a recitation starts. Where a surah, a hizb or a quarter ends is read from the Mushaf's own data: the surahs'
 * lengths and the hizbs' quarters, the same that the index lists.
 *
 * A chosen ayah is for one listening. Once a recitation has reached it, or starts past it, the choice is given up
 * and «استمع حتى» is the whole Quran again, so what the setting says is always what the recitation will do.
 */
class DeviceListeningChoices(
    private val preferences: PreferencesRepository,
    private val quran: QuranReader,
    private val content: ContentReader,
) : ListeningChoices {

    private var known: MushafParts? = null

    /** The whole Quran until the person chooses; what is kept and is not a choice counts as never chosen. */
    val until: Flow<ListenUntil> = preferences.observe(UNTIL).map(::untilOf)

    /** Off until the person chooses. */
    val sleepTimer: Flow<SleepTimer> = preferences.observe(SLEEP_TIMER).map { saved ->
        SleepTimer.entries.firstOrNull { it.minutes.toString() == saved } ?: SleepTimer.Off
    }

    /** Who is heard (ADR 0076): علي جابر until the person chooses. */
    val reciter: Flow<Reciter> = preferences.observe(RECITER).map(Reciter::of)

    override suspend fun reciter(): Reciter = reciter.first()

    suspend fun setReciter(reciter: Reciter) = when (reciter) {
        Reciter.Default -> preferences.remove(RECITER)
        else -> preferences.put(RECITER, reciter.code)
    }

    /** Only a choice is kept: the whole Quran is what holds without one. */
    suspend fun setUntil(until: ListenUntil) = when (until) {
        ListenUntil.WholeQuran -> preferences.remove(UNTIL)
        ListenUntil.SurahEnd -> preferences.put(UNTIL, SURAH_END)
        ListenUntil.HizbEnd -> preferences.put(UNTIL, HIZB_END)
        ListenUntil.QuarterEnd -> preferences.put(UNTIL, QUARTER_END)
        is ListenUntil.Ayah -> preferences.put(UNTIL, "$AYAH${until.key}")
    }

    suspend fun setSleepTimer(timer: SleepTimer) = when (timer) {
        SleepTimer.Off -> preferences.remove(SLEEP_TIMER)
        else -> preferences.put(SLEEP_TIMER, "${timer.minutes}")
    }

    /** The Mushaf's parts, read once; null when the bundled data cannot be read. */
    suspend fun parts(): MushafParts? = known ?: run {
        val surahs = (quran.surahs() as? AppResult.Success)?.value
        val hizbs = (content.hizbs() as? AppResult.Success)?.value
        if (surahs.isNullOrEmpty() || hizbs.isNullOrEmpty()) null else MushafParts(surahs, hizbs).also { known = it }
    }

    override suspend fun lastAyah(from: AyahKey): AyahKey? {
        var until = until.first()
        if (until is ListenUntil.Ayah) {
            val key = until.key
            if (key >= from && parts()?.contains(key) != false) return key
            // The chosen ayah is behind this recitation (or what was kept is no ayah of the Mushaf): it is given up.
            setUntil(ListenUntil.Default)
            until = ListenUntil.Default
        }
        return parts()?.end(until, from)
    }

    override suspend fun goesRound(): Boolean = until.first() == ListenUntil.WholeQuran

    override suspend fun sleepTimer(): SleepTimer = sleepTimer.first()

    override suspend fun reached(last: AyahKey) {
        if (until.first() == ListenUntil.Ayah(last)) setUntil(ListenUntil.Default)
    }

    private fun untilOf(saved: String?): ListenUntil = when {
        saved == SURAH_END -> ListenUntil.SurahEnd
        saved == HIZB_END -> ListenUntil.HizbEnd
        saved == QUARTER_END -> ListenUntil.QuarterEnd
        saved != null && saved.startsWith(AYAH) -> ayahOf(saved.removePrefix(AYAH))
        else -> null
    } ?: ListenUntil.Default

    /** `2:255` as a chosen ayah; null when it is not an ayah's address. */
    private fun ayahOf(address: String): ListenUntil? {
        val numbers = address.split(':').mapNotNull(String::toIntOrNull)
        val valid = numbers.size == 2 && numbers[0] in 1..AyahKey.SURAH_COUNT && numbers[1] >= 1
        return if (valid) ListenUntil.Ayah(AyahKey(numbers[0], numbers[1])) else null
    }

    private companion object {
        const val UNTIL = "listening.until"
        const val RECITER = "listening.reciter"
        const val SLEEP_TIMER = "listening.sleepTimer"
        const val SURAH_END = "surah_end"
        const val HIZB_END = "hizb_end"
        const val QUARTER_END = "quarter_end"
        const val AYAH = "ayah:"
    }
}

/** What came of choosing «استمع حتى». */
sealed interface UntilAnswer {
    /** Kept on the device, and taken by the recitation under way from the ayah being recited. */
    data object Kept : UntilAnswer

    /** Refused: the chosen ayah is before [reciting], the ayah being recited. Nothing changed. */
    data class Behind(val reciting: AyahKey) : UntilAnswer

    /** Refused: there is no such ayah in the Mushaf. Nothing changed. */
    data object NotAnAyah : UntilAnswer
}

/**
 * The listening rows of reading settings (design v10 Q5; ADR 0076) for the screens: what is chosen, the choosing, and
 * the time left on a timer that is counting. A change is kept on the device and reaches the recitation under way.
 */
class ListeningSettings(private val choices: DeviceListeningChoices, private val player: RecitationPlayer) {

    /** «استمع حتى»: the surah's end until the person chooses. */
    val until: Flow<ListenUntil> = choices.until

    /** «مؤقت النوم»: off until the person chooses. */
    val sleepTimer: Flow<SleepTimer> = choices.sleepTimer

    /** «القارئ»: who is heard, and whose surahs are downloaded. */
    val reciter: Flow<Reciter> = choices.reciter

    /** Chooses the reciter; a recitation under way goes on with them from the ayah being recited. */
    suspend fun setReciter(reciter: Reciter) {
        if (reciter == choices.reciter()) return
        choices.setReciter(reciter)
        player.reciterChanged()
    }

    /**
     * The time left before the timer stops the recitation under way, in whole seconds; null while none counts (no
     * recitation, or the timer is off). At zero the recitation stops with the ayah being recited.
     */
    val sleepLeft: StateFlow<Duration?> = player.sleepLeft

    /**
     * Chooses where a recitation that runs on stops. A recitation under way takes it from the ayah being recited. A
     * chosen ayah must be in the Mushaf, and not before the ayah being recited.
     */
    suspend fun setUntil(until: ListenUntil): UntilAnswer {
        if (until is ListenUntil.Ayah) {
            if (choices.parts()?.contains(until.key) == false) return UntilAnswer.NotAnAyah
            reciting()?.let { at -> if (until.key < at) return UntilAnswer.Behind(at) }
        }
        choices.setUntil(until)
        player.untilChanged()
        return UntilAnswer.Kept
    }

    /**
     * Chooses the timer. For a recitation under way the new time counts from now, and «off» ends the count; otherwise
     * it counts from the next time a recitation is started.
     */
    suspend fun setSleepTimer(timer: SleepTimer) {
        choices.setSleepTimer(timer)
        player.sleepTimerChanged()
    }

    /** The ayah being recited by a recitation that «استمع حتى» governs: one that runs on and is under way. */
    private fun reciting(): AyahKey? =
        player.state.value.takeIf { it.scope is PlayScope.FromHere && it.ended == null && !it.failed }?.current
}

/** The choice's code for `setting_change` (tracking plan): never the ayah that was chosen. */
val ListenUntil.settingValue: SettingValue
    get() = when (this) {
        ListenUntil.WholeQuran -> SettingValue.WholeQuran
        ListenUntil.SurahEnd -> SettingValue.SurahEnd
        ListenUntil.HizbEnd -> SettingValue.HizbEnd
        ListenUntil.QuarterEnd -> SettingValue.QuarterEnd
        is ListenUntil.Ayah -> SettingValue.ChosenAyah
    }

/** The choice's code for `setting_change` (tracking plan). */
val SleepTimer.settingValue: SettingValue
    get() = when (this) {
        SleepTimer.Off -> SettingValue.Off
        SleepTimer.Fifteen -> SettingValue.Minutes15
        SleepTimer.Thirty -> SettingValue.Minutes30
        SleepTimer.Sixty -> SettingValue.Minutes60
    }

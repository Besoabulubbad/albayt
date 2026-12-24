package app.albayt.feature.mushaf

import app.albayt.core.audio.RecitationPlayer
import app.albayt.core.common.AppClock
import app.albayt.core.common.AppResult
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.domain.DeviceListeningChoices
import app.albayt.core.domain.Listening
import app.albayt.core.domain.ListeningSettings
import app.albayt.core.model.AyahKey
import app.albayt.core.model.Diyaa
import app.albayt.core.model.Door
import app.albayt.core.model.Hizb
import app.albayt.core.model.Slide
import app.albayt.core.quran.ContentReader
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

// What the two listening rows stand on in the reader's tests: the app's own settings and player, as it wires them,
// over a sound and a clock the test moves.

/**
 * The hizbs of [readerQuran]'s one surah: two, the second from 2:142. The quarter that holds the ayahs the test
 * recitation has (2:40 to 2:42) ends at 2:41.
 */
internal object ReaderHizbs : ContentReader {
    override suspend fun hizbs(): AppResult<List<Hizb>> = AppResult.Success(
        listOf(
            Hizb(1, 1, AyahKey(2, 1), AyahKey(2, 141), listOf(1, 26, 42, 75).map { AyahKey(2, it) }),
            Hizb(2, 1, AyahKey(2, 142), AyahKey(2, 286), listOf(142, 177, 203, 233).map { AyahKey(2, it) }),
        ),
    )
    override suspend fun doors(): AppResult<List<Door>> = error("unused")
    override suspend fun slides(): AppResult<List<Slide>> = error("unused")
    override suspend fun diyaa(): AppResult<Diyaa> = error("unused")
}

/** The test's own time as the clock, so «مؤقت النوم» counts as the test moves time. */
internal class SchedulerClock(private val scheduler: TestCoroutineScheduler) : AppClock {
    override val timeZone: TimeZone = TimeZone.UTC
    override fun now(): Instant = Instant.fromEpochMilliseconds(START_MS + scheduler.currentTime)

    private companion object {
        const val START_MS = 1_800_000_000_000
    }
}

/**
 * Listening as the app wires it: the choices kept in [prefs], the player that asks for them and counts the timer on
 * the test's clock, and the two things the reader is given, [listening] and [settings]. The sound is where the test
 * puts it ([engine]): an ayah of the test recitation is ten seconds long.
 */
internal class ListeningKit(scope: TestScope, prefs: PreferencesRepository = Prefs()) {
    private val quran = readerQuran()
    val engine = Engine()
    val choices = DeviceListeningChoices(prefs, quran, ReaderHizbs)
    val player = RecitationPlayer(
        Recitations(),
        engine,
        scope.backgroundScope,
        tickMs = LOOK_MS,
        choices = choices,
        clock = SchedulerClock(scope.testScheduler),
    )
    val settings = ListeningSettings(choices, player)
    val listening = Listening(player, quran)

    companion object {
        /** How often the player looks at the sound. */
        const val LOOK_MS = 100L
    }
}

/** «استمع حتى» and «مؤقت النوم» with nothing chosen and nothing recited, for the tests that are about other things. */
internal fun TestScope.listeningSettings(): ListeningSettings = ListeningKit(this).settings

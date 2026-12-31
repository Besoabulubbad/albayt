package app.albayt.core.domain

import app.albayt.core.data.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * The small settings a phone already holds are read by today's app as the person left them (docs/testing/README.md,
 * "Changing what the app keeps"). Each is kept as a word under a key, and published versions have written these keys
 * and these words since the version named beside them. `KeptDataTest` in `:core:data` proves the rows survive an
 * update; this proves they still mean what they meant. A key or a stored word that changes (a renamed choice is
 * enough) fails here: keep reading the old word, or carry it forward in a migration.
 */
class KeptValuesTest {

    private val kept = Prefs(
        "reader.margins" to "Normal", // v0.1.0
        "reader.theme" to "Dark", // v0.1.0
        "app.appearance" to "Light", // v0.1.0
        "app.textScale" to "1.3", // v0.1.0
        "app.earlyVersions" to "on", // v0.1.2
        "app.updateLeaveAsked" to "on", // v0.1.7
        "moon.remind.kinds" to "Crescent,FullMoon,Eclipses", // v0.4.0
        "moon.remind.moments" to "moment-1\u001F1798761600000\u001Fالقمر\u001Fالليلة" +
            "\u001Emoment-2\u001F1798848000000\u001Fالقمر\u001Fغدًا", // v0.4.0
        "daily.begun" to "1", // v0.24.1
        "daily.times" to "dawn,Dawn,1,Notice,-;morning,Morning,0,None,-;evening,Evening,1,Alarm,1080;" +
            "own1,Own,1,Notice,1260", // v0.24.1
        "daily.place" to "3,25", // v0.24.1
        "daily.done" to "2,1799553600000", // v0.24.1
        "daily.snooze" to "0", // v0.25.1: kept only once the person turned «بعد عشر دقائق» off
        "app.replyHintShown" to "on", // v0.25.1
        "app.updateNotices" to "off", // v0.25.2
    )

    @Test
    fun the_reading_settings_are_the_person_s() = runTest {
        val settings = ReaderSettings(kept)
        assertEquals(PageMargins.Normal, settings.margins.first())
        assertEquals(PageTheme.Dark, settings.theme.first())
    }

    @Test
    fun the_app_s_look_and_its_two_answers_are_the_person_s() = runTest {
        val settings = AppSettings(kept)
        assertEquals(Look(Appearance.Light, textScale = 1.3f), settings.look.first())
        assertTrue(settings.earlyVersions.first())
        assertTrue(settings.updateLeaveAsked.first())
        assertTrue(settings.replyHintShown.first())
        assertEquals(false, settings.updateNotices.first())
    }

    @Test
    fun the_moon_s_reminders_are_the_person_s() = runTest {
        val choices = MoonReminderSettings(kept).choices.first()
        assertEquals(MoonReminderKind.entries.toSet(), choices.kinds)
        assertEquals(
            listOf(
                ChosenMoment("moment-1", Instant.fromEpochMilliseconds(1_798_761_600_000), "القمر", "الليلة"),
                ChosenMoment("moment-2", Instant.fromEpochMilliseconds(1_798_848_000_000), "القمر", "غدًا"),
            ),
            choices.moments,
        )
    }

    @Test
    fun the_daily_reading_is_the_person_s() = runTest {
        val reading = DailyReadingStore(kept).kept.first()
        assertTrue(reading.begun)
        assertEquals(
            listOf(
                DailyTime("dawn", DailyKind.Dawn),
                DailyTime("morning", DailyKind.Morning, on = false, call = DailyCall.None),
                DailyTime("evening", DailyKind.Evening, call = DailyCall.Alarm, own = 1080),
                DailyTime("own1", DailyKind.Own, own = 1260),
            ),
            reading.times,
        )
        assertEquals(DailyPlace(hizb = 3, page = 25), reading.place)
        assertEquals(listOf(DailyDone(2, Instant.fromEpochMilliseconds(1_799_553_600_000))), reading.done)
        assertEquals(false, reading.snooze)
    }

    /** Every choice a published version could have written is still a choice, under the word it was written as. */
    @Test
    fun every_word_a_choice_was_kept_as_is_still_that_choice() {
        assertEquals(listOf("Narrow", "Normal"), PageMargins.entries.map { it.name })
        assertEquals(listOf("System", "Light", "Dark"), PageTheme.entries.map { it.name })
        assertEquals(listOf("System", "Light", "Dark"), Appearance.entries.map { it.name })
        assertEquals(listOf("NotAsked", "Allowed", "WifiOnly"), MobileData.entries.map { it.name })
        assertEquals(listOf("Crescent", "FullMoon", "Eclipses"), MoonReminderKind.entries.map { it.name })
        assertEquals(listOf("Dawn", "Morning", "Evening", "Own"), DailyKind.entries.map { it.name })
        assertEquals(listOf("None", "Notice", "Alarm"), DailyCall.entries.map { it.name })
        assertEquals(listOf("dawn", "morning", "evening"), DailyRules.standing.map { it.id })
    }

    private class Prefs(vararg kept: Pair<String, String>) : PreferencesRepository {
        private val values = MutableStateFlow(kept.toMap())
        override fun observe(key: String): Flow<String?> = values.map { it[key] }
        override suspend fun put(key: String, value: String) {
            values.value += key to value
        }
        override suspend fun remove(key: String) {
            values.value -= key
        }
    }
}

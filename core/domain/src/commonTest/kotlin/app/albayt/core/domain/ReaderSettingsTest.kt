package app.albayt.core.domain

import app.albayt.core.data.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The reading settings (design v10 Q5): what a person chose is kept, and what is kept is always a real choice. */
class ReaderSettingsTest {

    private val preferences = Prefs()
    private val settings = ReaderSettings(preferences)

    @Test
    fun before_anything_is_chosen_the_margins_are_narrow_the_page_follows_the_app_and_the_bars_hide() = runTest {
        assertEquals(PageMargins.Narrow, settings.margins.first())
        assertEquals(PageTheme.System, settings.theme.first())
        assertEquals(true, settings.hideBars.first())
        assertEquals(true, settings.keepScreenOn.first(), "as Q5 draws its switch")
    }

    @Test
    fun the_screen_is_let_go_once_the_person_says_so_and_held_again_when_asked_to() = runTest {
        settings.setKeepScreenOn(false)
        assertEquals(false, ReaderSettings(preferences).keepScreenOn.first(), "kept on the device")
        assertEquals(true, settings.hideBars.first(), "one switch does not turn the other")
        settings.setKeepScreenOn(true)
        assertEquals(true, ReaderSettings(preferences).keepScreenOn.first())
    }

    @Test
    fun the_bars_stay_once_the_person_says_so_and_hide_again_when_asked_to() = runTest {
        settings.setHideBars(false)
        assertEquals(false, ReaderSettings(preferences).hideBars.first(), "kept on the device")
        settings.setHideBars(true)
        assertEquals(true, ReaderSettings(preferences).hideBars.first())
    }

    @Test
    fun the_margins_and_the_page_s_colour_are_kept() = runTest {
        settings.setMargins(PageMargins.Normal)
        settings.setTheme(PageTheme.Dark)
        val again = ReaderSettings(preferences)
        assertEquals(PageMargins.Normal, again.margins.first())
        assertEquals(PageTheme.Dark, again.theme.first())
    }

    @Test
    fun a_tap_opens_the_ayah_s_tools_until_its_study_is_chosen() = runTest {
        assertEquals(false, settings.tapOpensStudy.first())
        settings.setTapOpensStudy(true)
        assertEquals(true, ReaderSettings(preferences).tapOpensStudy.first(), "kept on the device")
        settings.setTapOpensStudy(false)
        assertEquals(false, ReaderSettings(preferences).tapOpensStudy.first())
    }

    @Test
    fun a_value_that_is_not_a_choice_falls_back_to_what_was_never_chosen() = runTest {
        preferences.put("reader.margins", "Wide")
        preferences.put("reader.theme", "Sepia")
        preferences.put("reader.hideBars", "sometimes")
        preferences.put("reader.keepScreenOn", "dim")
        assertEquals(PageMargins.Narrow, settings.margins.first())
        assertEquals(PageTheme.System, settings.theme.first())
        assertEquals(true, settings.hideBars.first())
        assertEquals(true, settings.keepScreenOn.first())
    }

    /** Preferences in memory. */
    private class Prefs : PreferencesRepository {
        private val values = MutableStateFlow<Map<String, String>>(emptyMap())
        override fun observe(key: String): Flow<String?> = values.map { it[key] }
        override suspend fun put(key: String, value: String) {
            values.value = values.value + (key to value)
        }
        override suspend fun remove(key: String) {
            values.value = values.value - key
        }
    }
}

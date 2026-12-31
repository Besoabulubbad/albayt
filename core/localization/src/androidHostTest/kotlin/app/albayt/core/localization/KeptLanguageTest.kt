package app.albayt.core.localization

import android.content.Context
import android.os.LocaleList
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.util.Locale
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The app's language is the person's choice, Arabic until then, whatever the phone speaks (ADR 0014). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "en-rUS")
class KeptLanguageTest {

    private val phone: Context get() = RuntimeEnvironment.getApplication()

    @Test
    fun a_phone_in_english_is_spoken_to_in_arabic_until_its_person_chooses() {
        val kept = KeptLanguage(phone)
        assertEquals(AppLanguage.Arabic, kept.language.value)
        speak(kept.language.value)
        assertEquals("ar", Locale.getDefault().language)
        assertEquals(AppLanguage.Arabic, spokenLanguage())
    }

    @Test
    fun a_choice_is_kept_and_a_language_nobody_offers_is_not_taken_from_the_file() {
        KeptLanguage(phone).choose(AppLanguage.English)
        assertEquals(AppLanguage.English, KeptLanguage(phone).language.value)
        File(phone.createDeviceProtectedStorageContext().filesDir, "language").writeText("xx")
        assertEquals(AppLanguage.Arabic, KeptLanguage(phone).language.value)
    }

    @Test
    fun a_window_changes_the_phone_s_language_and_nothing_else_of_it() {
        val window = checkNotNull(phone.speaking(AppLanguage.Arabic))
        assertEquals("ar", window.locales[0].language)
        assertEquals(0f, window.fontScale, "the size of text stays the phone's")
        val inside = phone.createConfigurationContext(window).resources.configuration
        assertEquals(phone.resources.configuration.uiMode, inside.uiMode)
        assertEquals(phone.resources.configuration.fontScale, inside.fontScale)
    }

    @Test
    @Config(qualifiers = "ar-rJO")
    fun a_phone_in_arabic_keeps_its_own_arabic() {
        assertNull(phone.speaking(AppLanguage.Arabic))
        speak(AppLanguage.Arabic)
        assertEquals("ar-JO", Locale.getDefault().toLanguageTag())
    }

    @Test
    fun the_person_is_asked_at_the_first_use_until_they_answer_and_not_again() {
        val kept = KeptLanguage(phone, firstUse = { true })
        assertTrue(kept.asks.value)
        assertTrue(KeptLanguage(phone, firstUse = { true }).asks.value, "closed without an answer, it asks again")
        kept.choose(AppLanguage.Arabic)
        assertFalse(kept.asks.value)
        assertFalse(KeptLanguage(phone, firstUse = { true }).asks.value)
    }

    @Test
    fun a_phone_that_had_the_app_before_the_question_is_not_asked_and_stays_in_arabic() {
        val kept = KeptLanguage(phone, firstUse = { false })
        assertFalse(kept.asks.value)
        assertEquals(AppLanguage.Arabic, kept.language.value)
    }

    @Test
    fun what_is_said_outside_a_page_keeps_its_language_when_android_gives_the_process_the_phones_again() {
        speak(AppLanguage.Arabic)
        LocaleList.setDefault(LocaleList.forLanguageTags("en-US"))
        assertEquals(AppLanguage.Arabic, spokenLanguage())
        assertEquals("ar", phone.inAppLanguage().resources.configuration.locales[0].language)
    }
}

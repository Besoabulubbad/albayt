package app.albayt.app.shared

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.localization.AppLanguage
import app.albayt.core.localization.KeptLanguage
import app.albayt.core.localization.LanguageChoice
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

/**
 * The language as a person meets it (ADR 0014; the owner, 31 December 2026): asked at the first use, before anything
 * else of the app is there; one press opens the app in it; and الإعدادات changes it, there and back.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LanguageJourneyTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var kept: KeptLanguage

    @After
    fun close() = stopKoin()

    @Test
    fun a_new_phone_is_asked_first_and_arabic_opens_the_app_in_arabic() {
        open(firstUse = true)
        see(QUESTION)
        gone("قُرآن")
        tap(ARABIC)
        see("قُرآن")
        see("ذِكر")
        gone(QUESTION)
        assertEquals(AppLanguage.Arabic, kept.language.value)
    }

    @Test
    fun english_opens_the_app_in_english_and_the_settings_bring_arabic_back() {
        open(firstUse = true)
        see(QUESTION)
        tap(ENGLISH)
        see("Quran")
        gone("قُرآن")
        tap("My account")
        tap("Settings")
        see("Appearance")
        tap(ARABIC)
        see("المظهر")
        gone("Appearance")
        tap(ENGLISH)
        see("Appearance")
    }

    @Test
    fun a_phone_that_had_the_app_is_not_asked() {
        open(firstUse = false)
        see("قُرآن")
        gone(QUESTION)
    }

    private fun open(firstUse: Boolean) {
        val app = RuntimeEnvironment.getApplication()
        kept = KeptLanguage(app, firstUse = { firstUse })
        val phone = module {
            single<Context> { app }
            single<LanguageChoice> { kept }
        }
        startKoin {
            allowOverride(true)
            modules(appModules + phone)
        }
        WorkManagerTestInitHelper.initializeTestWorkManager(app, WorkManagerSetup.configuration())
        compose.setContent { App() }
    }

    private fun see(text: String) = compose.waitUntil(WAIT) {
        compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
    }

    private fun gone(text: String) = compose.waitUntil(WAIT) {
        compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isEmpty()
    }

    private fun tap(text: String) {
        see(text)
        compose.onNodeWithText(text).performClick()
    }

    private companion object {
        const val QUESTION = "Which language should the pages be in?"
        const val ARABIC = "العربية"
        const val ENGLISH = "English"
        const val WAIT = 20_000L
    }
}

package app.albayt.feature.account

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.domain.Look
import app.albayt.core.platform.AppVersion
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/**
 * «تحديثات البيت» under «التحديث» (the answers, round 4, point 6; docs/specs/screens/account.md): on while the person
 * has not turned it off and the phone lets the app notify; a press says what the phone allows, so that the page can
 * ask first; and where the person turned it on and the phone refuses, the row says so and leads to the phone's
 * settings.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class UpdateNoticesRowTest {

    @get:Rule
    val compose = createComposeRule()

    private var choice by mutableStateOf<Boolean?>(null)
    private var phoneNotifies by mutableStateOf(true)
    private var selfUpdating by mutableStateOf(true)
    private val sent = mutableListOf<SettingsIntent>()

    private fun show() {
        compose.setContent {
            val state = SettingsUiState(
                look = Look(),
                update = UpdateRow(AppVersion(25_001, "0.25.1"), selfUpdating),
                updateNotices = choice,
            )
            AppTheme { SettingsScreen(state, { sent += it }, phoneNotifies = phoneNotifies) }
        }
        compose.waitForIdle()
    }

    private fun saying(words: String): Int =
        compose.onAllNodes(hasText(words, substring = true), useUnmergedTree = true).fetchSemanticsNodes().size

    /** Whether the row's switch is on; null where the row has no switch. */
    private fun switch(): Boolean? {
        compose.waitForIdle()
        val row = compose.onAllNodes(hasText(TITLE)).fetchSemanticsNodes().single()
        return when (row.config.getOrNull(SemanticsProperties.StateDescription)) {
            "مفعّل" -> true
            "مغلق" -> false
            else -> null
        }
    }

    @Test
    fun it_is_on_while_nobody_turned_it_off_and_the_phone_lets_the_app_notify() {
        show()
        assertEquals(1, saying(TEXT))
        assertEquals(true, switch(), "never chosen, and the phone allows it")
        choice = true
        assertEquals(true, switch())
        choice = false
        assertEquals(false, switch(), "turned off in the app")
        choice = null
        phoneNotifies = false
        assertEquals(false, switch(), "never chosen, and the phone does not allow it: off, with nothing said")
        assertEquals(0, saying(REFUSED))
    }

    @Test
    fun a_press_says_what_the_phone_allows_so_that_the_page_can_ask_first() {
        phoneNotifies = false
        show()
        compose.onNodeWithText(TITLE).performScrollTo().performClick()
        assertEquals(listOf<SettingsIntent>(SettingsIntent.ChooseUpdateNotices(on = true, phoneAllows = false)), sent)

        sent.clear()
        phoneNotifies = true
        compose.waitForIdle()
        compose.onNodeWithText(TITLE).performClick()
        assertEquals(listOf<SettingsIntent>(SettingsIntent.ChooseUpdateNotices(on = false, phoneAllows = true)), sent)
    }

    @Test
    fun turned_on_where_the_phone_refuses_the_row_says_so_and_leads_to_the_phones_settings() {
        choice = true
        phoneNotifies = false
        show()
        assertEquals(1, saying(REFUSED))
        assertEquals(0, saying(TEXT))
        assertEquals(null, switch(), "a switch could not be on here: the way to the settings stands in its place")
        compose.onNodeWithText(OPEN_SETTINGS).performScrollTo().performClick()
        assertEquals(listOf<SettingsIntent>(SettingsIntent.OpenNotifySettings), sent)

        // Back from the phone's settings with the leave given, the row is the switch again, on.
        phoneNotifies = true
        assertEquals(true, switch())
        assertEquals(0, saying(REFUSED))
    }

    @Test
    fun a_copy_that_its_store_updates_has_no_such_row() {
        selfUpdating = false
        show()
        assertEquals(0, saying(TITLE))
    }

    private companion object {
        const val TITLE = "تحديثات البيت"
        const val TEXT = "إشعار حين يتوفر إصدار جديد ، وحين يكتمل تحديثه."
        const val REFUSED = "الإشعارات متوقفة في إعدادات الهاتف."
        const val OPEN_SETTINGS = "افتح الإعدادات"
    }
}

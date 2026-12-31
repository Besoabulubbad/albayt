package app.albayt.feature.account

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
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
 * «التحديث» in a copy that its store updates (the store's build, the iPhone app; docs/specs/screens/account.md): it
 * says which version it is and who brings the next. It asked nobody, so it never says that it is the newest, and it
 * offers nothing that only the app which updates itself has.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class StoreCopyTest {

    @get:Rule
    val compose = createComposeRule()

    private fun saying(words: String): Int =
        compose.onAllNodes(hasText(words, substring = true), useUnmergedTree = true).fetchSemanticsNodes().size

    private fun shown(selfUpdating: Boolean) {
        val state = SettingsUiState(Look(), UpdateRow(AppVersion(22_000, "0.22.0"), selfUpdating))
        compose.setContent { AppTheme { SettingsScreen(state, {}) } }
        compose.waitForIdle()
    }

    @Test
    fun it_says_its_version_and_who_brings_the_next_and_claims_nothing() {
        shown(selfUpdating = false)
        assertEquals(1, saying("الإصدار ٠٫٢٢٫٠"))
        assertEquals(1, saying("يصلك الجديد من المتجر الذي نزّلت منه البيت."))
        listOf("البيت محدَّث", "افحص الآن", "النسخ المبكرة").forEach { assertEquals(0, saying(it), it) }
    }

    @Test
    fun the_app_that_updates_itself_is_as_it_was() {
        shown(selfUpdating = true)
        assertEquals(1, saying("الإصدار ٠٫٢٢٫٠"))
        listOf("البيت محدَّث", "افحص الآن", "النسخ المبكرة").forEach { assertEquals(1, saying(it), it) }
        assertEquals(0, saying("المتجر"))
    }
}

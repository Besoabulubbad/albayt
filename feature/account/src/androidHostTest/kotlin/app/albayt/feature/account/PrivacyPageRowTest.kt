package app.albayt.feature.account

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavBackStack
import app.albayt.core.analytics.Analytics
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.data.UsageStore
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.domain.UsageCounting
import app.albayt.core.navigation.HomeKey
import app.albayt.core.navigation.StackNavigator
import app.albayt.core.platform.AppVersion
import app.albayt.core.platform.NoAppUpdates
import app.albayt.core.realtime.NoService
import app.albayt.core.testing.FakeKeptApart
import app.albayt.core.testing.RecordingSink
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/**
 * The row of the public privacy page, last on «ما نحفظه عنك» (docs/specs/screens/account.md): it is there in every
 * build, a press opens exactly that page in the phone's browser, and a phone with no browser is given its address.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class PrivacyPageRowTest {

    @get:Rule
    val compose = createComposeRule()

    private val opened = mutableListOf<String>()

    /** The phone's browser, standing in: it does [open] with the address it is given. */
    private class Browser(private val open: (String) -> Unit) : UriHandler {
        override fun openUri(uri: String) = open(uri)
    }

    private object NothingKept : PreferencesRepository {
        override fun observe(key: String): Flow<String?> = flowOf(null)
        override suspend fun put(key: String, value: String) = Unit
        override suspend fun remove(key: String) = Unit
    }

    /** The page as the app opens it, on a phone whose browser does [open]. */
    private fun page(counts: Boolean = true, open: (String) -> Unit) {
        val viewModel = WhatWeKeepViewModel(
            UsageCounting(Analytics(RecordingSink(counts)), UsageStore(NothingKept, FakeKeptApart())),
            NoAppUpdates(AppVersion(1000, "1.0")),
            NoService.session,
            NoService.notices,
            NoService.schedule,
        )
        compose.setContent {
            CompositionLocalProvider(LocalUriHandler provides Browser(open)) {
                AppTheme { WhatWeKeepRoute(StackNavigator(NavBackStack(HomeKey)), viewModel) }
            }
        }
        compose.waitForIdle()
    }

    private fun row() = compose.onNode(hasText("صفحة الخصوصية") and button)

    @Test
    fun a_press_opens_the_public_page_in_a_build_that_counts() = opensThePage(counts = true)

    @Test
    fun and_in_one_that_counts_nothing() = opensThePage(counts = false)

    private fun opensThePage(counts: Boolean) {
        page(counts) { opened += it }
        row().performScrollTo().assertHeightIsAtLeast(48.dp).assert(hasText("تُفتح في متصفحك.", substring = true))
        row().performClick()
        compose.waitForIdle()
        assertEquals(listOf("https://besoabulubbad.github.io/albayt/privacy/"), opened)
        row().assert(hasText("تُفتح في متصفحك.", substring = true))
    }

    @Test
    fun a_phone_where_nothing_opens_a_page_is_given_its_address() {
        page { throw IllegalArgumentException("Can't open $it.") }
        row().performScrollTo().performClick()
        compose.waitForIdle()
        row().assert(hasText("تعذّر فتحها ، لا متصفح في هاتفك.", substring = true))
        row().assert(hasText("besoabulubbad.github.io/albayt/privacy", substring = true))
    }

    private companion object {
        val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    }
}

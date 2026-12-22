package app.qurancommunity.app.shared

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import app.qurancommunity.core.audio.download.RecitationDownloader
import app.qurancommunity.core.designsystem.AppTheme
import app.qurancommunity.core.navigation.AppNavKey
import app.qurancommunity.core.navigation.DownloadsKey
import app.qurancommunity.feature.quranhub.QuranIndexRoute
import app.qurancommunity.feature.quranhub.QuranIndexViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/**
 * The card about the downloads in القرآن (owner, 2026-12-22): there while nothing is downloaded, gone once something is
 * or once it is closed, and «التنزيلات» stays one tap away.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class DownloadsInvitationTest {

    @get:Rule
    val compose = createComposeRule()

    private val opened = mutableListOf<AppNavKey>()
    private var visit by mutableIntStateOf(0)

    @Before
    fun open() {
        startKoin { modules(appModules + module { single<Context> { RuntimeEnvironment.getApplication() } }) }
        compose.setContent {
            AppTheme {
                // A new visit to the page, as after closing the app.
                key(visit) {
                    val model = remember { GlobalContext.get().get<QuranIndexViewModel>() }
                    QuranIndexRoute(RecordingNavigator(opened), model)
                }
            }
        }
    }

    @After
    fun close() = stopKoin()

    @Test
    fun closing_the_card_hides_it_for_good_and_the_downloads_stay_in_reach() {
        card(shown = true)
        compose.onNodeWithContentDescription("أخفِ هذه البطاقة").performClick()
        card(shown = false)
        visit++
        compose.waitUntil(WAIT) { compose.onAllNodesWithText("البقرة").fetchSemanticsNodes().isNotEmpty() }
        card(shown = false)
        compose.onNodeWithContentDescription("التنزيلات").performClick()
        compose.waitForIdle()
        assertEquals(listOf<AppNavKey>(DownloadsKey), opened)
    }

    @Test
    fun it_leaves_with_the_first_surah_asked_for_and_comes_back_when_nothing_is_left() {
        card(shown = true)
        val downloader = GlobalContext.get().get<RecitationDownloader>()
        runBlocking { downloader.ask(listOf(SURAH)) }
        card(shown = false)
        runBlocking { downloader.cancel(listOf(SURAH)) }
        card(shown = true)
    }

    private fun card(shown: Boolean) {
        compose.waitUntil(WAIT) { compose.onAllNodesWithText(CARD).fetchSemanticsNodes().isNotEmpty() == shown }
    }

    private companion object {
        const val CARD = "استمع دون اتصال"
        const val SURAH = 112
        const val WAIT = 10_000L
    }
}

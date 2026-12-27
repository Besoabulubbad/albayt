package app.albayt.app.shared

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.analytics.AnalyticsSink
import app.albayt.core.data.SearchHistoryRepository
import app.albayt.core.platform.AfterInstall
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.AppVersion
import app.albayt.core.platform.CheckOutcome
import app.albayt.core.platform.InstallStart
import app.albayt.core.platform.LastCheck
import app.albayt.core.platform.UpdateState
import app.albayt.core.quran.SearchQuery
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.expectingFailure
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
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
import kotlin.test.assertEquals

/**
 * Nothing the net takes is silent (docs/specs/errors.md, version 2), in the real shell. A press whose work throws
 * what nothing caught does not close the app; where the page has no words of its own for it, the shell says
 * «حدث خلل لم نتوقعه.» in a line over the page, for the line's time; where the page says its own failure, there is
 * no second line.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class UnansweredLineJourneyTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val updater = BreakingUpdater()
    private val history = BreakingHistory()
    private val sent = RecordingSink()

    private fun open() {
        val app = RuntimeEnvironment.getApplication()
        val planted = module {
            single<Context> { app }
            single<AppUpdates> { updater }
            single<SearchHistoryRepository> { history }
            single<AnalyticsSink> { sent }
        }
        startKoin { modules(appModules + planted) }
        WorkManagerTestInitHelper.initializeTestWorkManager(app, WorkManagerSetup.configuration())
        compose.setContent { App() }
    }

    @After
    fun close() = stopKoin()

    @Test
    fun a_failure_on_a_page_with_no_words_for_it_is_said_by_the_shell_in_one_line_that_goes() {
        open()
        tap("حسابي")
        tap("الإعدادات")
        see("البيت محدَّث")
        gone(UNEXPECTED)
        expectingFailure { failures ->
            // الإعدادات has no words of its own for a check that throws what nothing caught.
            updater.breaks = true
            tap("افحص الآن")
            see(UNEXPECTED)
            assertEquals(listOf("the check threw"), failures.seen.map { it.message })
            // The page under the line is as it was: the app did not close, and nothing was taken from the page.
            see("البيت محدَّث")
            see("افحص الآن")
            // A second failure while the line stands takes its place: one line, never two.
            tap("افحص الآن")
            compose.until(WAIT) { failures.seen.size == 2 }
            assertEquals(1, compose.onAllNodesWithText(UNEXPECTED).fetchSemanticsNodes().size)
            // And it goes by itself, after the line's time.
            gone(UNEXPECTED)
        }
        see("البيت محدَّث")
        // Said twice, counted once in a run: the shell's own problem, whatever page it stood over.
        assertEquals(listOf("problem{kind=unexpected, part=app}"), sent.events.filter { it.startsWith("problem") })
    }

    @Test
    fun a_page_that_says_its_own_failure_shows_only_its_own_words() {
        open()
        tap("قُرآن")
        tap(SEARCH)
        expectingFailure { failures ->
            history.breaks = true
            val field = compose.onNode(hasContentDescription(SEARCH) and hasSetTextAction())
            field.performTextInput("رحمة")
            field.performImeAction()
            // The search has its own words: what could not be done, why, and the one button.
            see("تعذّر البحث.")
            see("أعد المحاولة")
            compose.until(WAIT) { failures.seen.isNotEmpty() }
            compose.waitForIdle()
            assertEquals(1, compose.onAllNodesWithText(UNEXPECTED).fetchSemanticsNodes().size, "no second line")
        }
        // Counted as the search's problem, where it was said, and not as the shell's too.
        assertEquals(listOf("problem{kind=unexpected, part=search}"), sent.events.filter { it.startsWith("problem") })
    }

    private fun tap(text: String) {
        see(text)
        compose.onAllNodes(hasText(text) or hasContentDescription(text))[0].performClick()
    }

    private fun see(text: String) {
        compose.waitUntil(WAIT) {
            compose.onAllNodes(hasText(text) or hasContentDescription(text)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun gone(text: String) {
        compose.waitUntil(WAIT) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty() }
    }

    /** An updater that has nothing new, and whose check throws what nothing catches once it [breaks]. */
    private class BreakingUpdater : AppUpdates {
        var breaks = false
        override val supported = true
        override val running = AppVersion(1000, "0.1.0")
        override val state = MutableStateFlow<UpdateState>(UpdateState.UpToDate)
        override val checking = MutableStateFlow(false)
        override val installing = MutableStateFlow(false)
        override val afterInstall = MutableStateFlow(AfterInstall.OpensAgain)
        override val lastCheck = MutableStateFlow<LastCheck?>(null)
        override val installAsked = MutableStateFlow(false)

        override suspend fun check(): CheckOutcome {
            check(!breaks) { "the check threw" }
            return CheckOutcome.UpToDate
        }

        override fun download() = Unit
        override fun install(): InstallStart = InstallStart.NotReady
        override fun openInstallPermission() = Unit
        override fun installTaken() = Unit
    }

    /** Recent searches that keep nothing, and cannot keep one once they [breaks]. */
    private class BreakingHistory : SearchHistoryRepository {
        var breaks = false
        override fun recent(): Flow<List<SearchQuery>> = flowOf(emptyList())

        override suspend fun record(query: SearchQuery) {
            check(!breaks) { "the search cannot be kept" }
        }

        override suspend fun remove(query: SearchQuery) = Unit
        override suspend fun clear() = Unit
    }

    private companion object {
        const val WAIT = 10_000L
        const val UNEXPECTED = "حدث خلل لم نتوقعه."
        const val SEARCH = "ابحث ، أو اكتب سورة وآية"
    }
}

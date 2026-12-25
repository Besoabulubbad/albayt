package app.albayt.app.shared

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.analytics.AnalyticsSink
import app.albayt.core.data.UsageStore
import app.albayt.core.testing.RecordingSink
import kotlinx.coroutines.runBlocking
import org.junit.After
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
import kotlin.test.assertFalse

/**
 * Usage counts as a person meets them (ADR 0039; design v10 H1f and A9), in the real shell over a place that keeps
 * what would have been sent: counting is on from the first opening, the line tells of it from the second, and the
 * switch in «ما نحفظه عنك» stops it and forgets the phone.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class UsageJourneyTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val sent = RecordingSink()

    /** Opens the app. [openedBefore] is how many times it was opened before this one. */
    private fun open(openedBefore: Int = 1, sink: RecordingSink = sent) {
        val app = RuntimeEnvironment.getApplication()
        startKoin {
            modules(appModules + module { single<Context> { app } } + module { single<AnalyticsSink> { sink } })
        }
        WorkManagerTestInitHelper.initializeTestWorkManager(app, WorkManagerSetup.configuration())
        val store = GlobalContext.get().get<UsageStore>()
        runBlocking { repeat(openedBefore) { store.opened() } }
        compose.setContent { App() }
    }

    @After
    fun close() = stopKoin()

    @Test
    fun the_first_opening_counts_and_shows_no_line() {
        open(openedBefore = 0)
        see("قُرآن")
        until { "screen_view{screen_name=main, from=launch}" in sent.events }
        assertEquals(true, sent.enabled)
        gone(LINE)
    }

    @Test
    fun from_the_second_opening_the_line_tells_of_counting_until_it_is_answered() {
        open()
        see(LINE)
        see(
            "أعداد مجهولة ، وتقارير الأعطال ، وكلمات بحث لم نجد لها نتيجة. " +
                "لا اسم ولا مدينة ولا ما تقرأ. وتوقفه متى شئت.",
        )
        see("قُرآن") // the line never blocks the page

        tap("حسنًا")
        gone(LINE)
        assertEquals(true, sent.enabled, "the button closes the line and does not change the switch")
    }

    @Test
    fun the_line_opens_the_page_where_the_switch_is_and_does_not_return() {
        open()
        tap("افتح الإعداد")
        see("ما نحفظه عنك")
        see("ساعدنا بتحسين البيت")
        until { "screen_view{screen_name=what_we_keep, from=main}" in sent.events }

        back()
        see("قُرآن")
        gone(LINE)
    }

    @Test
    fun the_switch_stops_the_counting_forgets_the_phone_and_says_which_it_is() {
        open()
        tap("حسابي")
        tap("الإعدادات")
        see("الخصوصية")
        tap("ما نحفظه عنك")
        val row = hasText("ساعدنا بتحسين البيت")
        until { compose.onAllNodes(row and hasStateDescription("مفعّل")).fetchSemanticsNodes().size == 1 }
        see("نعدّ ما يُستخدم في البيت بأعداد مجهولة ، لنحسّنه. يعمل الآن ، وتوقفه من هنا متى شئت.")

        val before = sent.events.size
        tap("ساعدنا بتحسين البيت")
        until { compose.onAllNodes(row and hasStateDescription("مغلق")).fetchSemanticsNodes().size == 1 }
        see("نعدّ ما يُستخدم في البيت بأعداد مجهولة ، لنحسّنه. متوقف الآن ، وتشغّله من هنا متى شئت.")
        assertEquals(false, sent.enabled)
        assertEquals(1, sent.forgotten)

        // Nothing more is counted, on this page or the next.
        back()
        see("الخصوصية")
        compose.waitForIdle()
        assertEquals(before, sent.events.size)

        // The line told of counting; with counting off it has nothing to tell.
        back()
        back()
        see("قُرآن")
        gone(LINE)
    }

    @Test
    fun the_way_from_about_reaches_the_same_page() {
        open()
        tap("حسنًا")
        tap("حسابي")
        tap("عن البيت")
        tap("ما نحفظه عنك")
        see("على هاتفك")
        see("ما نعدّه")
    }

    @Test
    fun a_build_that_counts_nothing_never_says_that_it_counts() {
        open(sink = RecordingSink(counts = false))
        see("قُرآن")
        gone(LINE)
        tap("حسابي")
        tap("الإعدادات")
        tap("ما نحفظه عنك")
        see("على هاتفك")
        gone("ما نعدّه")
        assertFalse(compose.onAllNodesWithText("ساعدنا بتحسين البيت").fetchSemanticsNodes().isNotEmpty())
    }

    private fun tap(text: String) {
        see(text)
        compose.onNodeWithText(text).performClick()
    }

    private fun back() {
        see("رجوع")
        compose.onNodeWithContentDescription("رجوع").performClick()
    }

    private fun see(text: String) {
        compose.waitUntil(WAIT) {
            compose.onAllNodes(hasText(text) or hasContentDescription(text)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun until(condition: () -> Boolean) {
        compose.waitUntil(WAIT) {
            compose.waitForIdle()
            condition()
        }
    }

    private fun gone(text: String) {
        compose.waitUntil(WAIT) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty() }
    }

    private companion object {
        const val WAIT = 10_000L
        const val LINE = "نعدّ ما يُستخدم في البيت ، لنحسّنه"
    }
}

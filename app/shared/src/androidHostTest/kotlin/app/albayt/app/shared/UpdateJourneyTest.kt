package app.albayt.app.shared

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.platform.AppRelease
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.AppVersion
import app.albayt.core.platform.CheckOutcome
import app.albayt.core.platform.InstallStart
import app.albayt.core.platform.UpdateFailure
import app.albayt.core.platform.UpdateState
import kotlinx.coroutines.flow.MutableStateFlow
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
 * The update as a person meets it (design v10 U1 to U5), in the real shell over an updater the test moves by hand:
 * the line under the main page's head through its states, the sheet before Android's question, and the page that
 * locks the app when the update is required.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class UpdateJourneyTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val release = AppRelease(
        version = AppVersion(1001, "0.1.1"),
        url = "https://example.org/albayt.apk",
        size = 8_812_345,
        sha256 = "a".repeat(64),
        notes = "",
        lowestAllowed = 0,
    )
    private val updater = HandUpdater()

    private fun open(state: UpdateState) {
        updater.state.value = state
        val app = RuntimeEnvironment.getApplication()
        startKoin {
            modules(appModules + module { single<Context> { app } } + module { single<AppUpdates> { updater } })
        }
        WorkManagerTestInitHelper.initializeTestWorkManager(app, WorkManagerSetup.configuration())
        compose.setContent { App() }
    }

    @After
    fun close() = stopKoin()

    @Test
    fun the_app_asks_for_the_latest_version_when_it_opens_and_shows_no_line_without_one() {
        open(UpdateState.UpToDate)
        see("قُرآن")
        compose.waitUntil(WAIT) { updater.checks == 1 }
        gone("تحديث متوفر")
    }

    @Test
    fun an_update_goes_from_the_line_to_the_installer_and_the_first_time_asks_leave() {
        open(UpdateState.Available(release, required = false))
        see("تحديث متوفر")
        see("الإصدار ٠٫١٫١")
        see("قُرآن") // the line never blocks the page

        tap("حدّث")
        assertEquals(1, updater.downloads)
        updater.state.value = UpdateState.Downloading(release, required = false, fraction = 0.4f)
        see("يُنزَّل التحديث ، ٤٠٪")
        see("أكمل ما تفعل ، ونخبرك حين يجهز.")

        updater.state.value = UpdateState.Ready(release, required = false)
        see("التحديث جاهز")
        updater.installs = InstallStart.NeedsPermission
        tap("ثبّت")
        see("اسمح للبيت بتثبيت التحديث")
        tap("ليس الآن")
        gone("اسمح للبيت بتثبيت التحديث")
        see("التحديث جاهز") // the fetched update and its line stay

        tap("ثبّت")
        tap("تابع")
        gone("اسمح للبيت بتثبيت التحديث")
        assertEquals(1, updater.permissionOpened)
    }

    @Test
    fun a_stopped_update_says_why_and_tries_again() {
        open(UpdateState.Failed(release, required = false, UpdateFailure.NoSpace))
        see("تعذّر التحديث")
        see("لا مساحة كافية على هاتفك.")
        tap("أعد المحاولة")
        assertEquals(1, updater.downloads)
        updater.state.value = UpdateState.Failed(release, required = false, UpdateFailure.BadFile)
        see("الملف لم يجتز الفحص ، سننزّله من جديد.")
        updater.state.value = UpdateState.Failed(release, required = false, UpdateFailure.NoConnection)
        see("لا اتصال الآن.")
    }

    @Test
    fun a_required_update_is_the_only_thing_on_screen_until_it_is_installed() {
        open(UpdateState.Available(release, required = true))
        see("حدّث البيت لتكمل")
        see("هذه النسخة لم تعد تعمل. التحديث يأخذ دقيقة.")
        see("الإصدار ٠٫١٫١ ، ٨٫٤ م.ب")
        gone("قُرآن")
        gone("دخول")
        // Back opens nothing behind it.
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        see("حدّث البيت لتكمل")

        tap("حدّث")
        assertEquals(1, updater.downloads)
        updater.state.value = UpdateState.Downloading(release, required = true, fraction = 0.4f)
        see("يُنزَّل التحديث ، ٤٠٪")
        gone("حدّث")
        updater.state.value = UpdateState.Failed(release, required = true, UpdateFailure.NoConnection)
        see("لا اتصال الآن.")
        tap("أعد المحاولة")
        updater.state.value = UpdateState.Ready(release, required = true)
        updater.installs = InstallStart.Started
        tap("ثبّت")
        assertEquals(1, updater.installCalls)
        gone("قُرآن")

        // Installed: the app runs the new version, and the lock is gone.
        updater.state.value = UpdateState.UpToDate
        see("قُرآن")
    }

    private fun tap(text: String) {
        see(text)
        compose.onNodeWithText(text).performClick()
    }

    private fun see(text: String) {
        compose.waitUntil(WAIT) {
            compose.onAllNodes(hasText(text) or hasContentDescription(text)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun gone(text: String) {
        compose.waitUntil(WAIT) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty() }
    }

    /** An updater whose state the test sets, and which counts what the screens ask of it. */
    private class HandUpdater : AppUpdates {
        override val supported = true
        override val running = AppVersion(1000, "0.1.0")
        override val state = MutableStateFlow<UpdateState>(UpdateState.UpToDate)
        var checks = 0
        var downloads = 0
        var installCalls = 0
        var installs = InstallStart.Started
        var permissionOpened = 0

        override suspend fun check(): CheckOutcome {
            checks++
            return CheckOutcome.UpToDate
        }

        override fun download() {
            downloads++
        }

        override fun install(): InstallStart {
            installCalls++
            return installs
        }

        override fun openInstallPermission() {
            permissionOpened++
        }
    }

    private companion object {
        const val WAIT = 10_000L
    }
}

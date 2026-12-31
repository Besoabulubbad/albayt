package app.albayt.app.shared

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.platform.AfterInstall
import app.albayt.core.platform.AppRelease
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.AppVersion
import app.albayt.core.platform.CheckOutcome
import app.albayt.core.platform.EarlyVersions
import app.albayt.core.platform.InstallStart
import app.albayt.core.platform.LastCheck
import app.albayt.core.platform.UpdateFailure
import app.albayt.core.platform.UpdateNotices
import app.albayt.core.platform.UpdateState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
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
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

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
        notes = "القمر: أسماء الشهور بترتيبها في السنة",
        lowestAllowed = 0,
    )
    private val updater = HandUpdater()

    /** What becomes of the app after its update, as the person is told before Android closes it. */
    private val told = mapOf(
        AfterInstall.OpensAgain to "يُغلق البيت ويفتح من جديد.",
        AfterInstall.OpensOrNotice to "يُغلق البيت ويفتح من جديد ، أو يظهر إشعار يفتحه.",
        AfterInstall.OpensOrStays to "يُغلق البيت ويفتح من جديد ، أو يُفتح من أيقونته.",
        AfterInstall.NoticeOpens to "يُغلق البيت ، ثم يظهر إشعار يفتحه.",
        AfterInstall.StaysClosed to "يُغلق البيت ويبقى مغلقًا ، ويُفتح من أيقونته.",
    )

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
        until { updater.checks == 1 }
        gone("تحديث متوفر")
    }

    @Test
    fun an_update_goes_from_the_line_to_the_installer_and_the_first_time_asks_leave() {
        open(UpdateState.Available(release, required = false))
        see("تحديث متوفر")
        see("الإصدار ٠٫١٫١")
        see("القمر: أسماء الشهور بترتيبها في السنة") // what the version brings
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
    fun install_pressed_on_the_notification_opens_the_app_which_installs_as_its_own_button_does() {
        // «ثبّت» on the notification (U6) opened the app: the updater says so, once the checked file is here.
        updater.installs = InstallStart.NeedsPermission
        updater.installAsked.value = true
        open(UpdateState.Ready(release, required = false))
        // The first time, the sheet before Android's question comes first (U3), with nothing pressed in the app.
        see("اسمح للبيت بتثبيت التحديث")
        assertEquals(1, updater.installCalls)
        assertEquals(false, updater.installAsked.value, "taken once: it does not ask again by itself")
        tap("ليس الآن")
        gone("اسمح للبيت بتثبيت التحديث")
        see("التحديث جاهز") // the fetched update and its line stay
        assertEquals(1, updater.installCalls)

        // Once Android lets the app install, the same press goes straight to Android's own question.
        updater.installs = InstallStart.Started
        updater.installAsked.value = true
        until { updater.installCalls == 2 }
        gone("اسمح للبيت بتثبيت التحديث")
        assertEquals(false, updater.installAsked.value)
    }

    @Test
    fun the_row_in_the_settings_shows_the_same_update_and_installs_the_same_way() {
        open(UpdateState.UpToDate)
        tap("حسابي")
        tap("الإعدادات")
        see("البيت محدَّث")
        val before = updater.checks
        tap("افحص الآن")
        until { updater.checks == before + 1 }

        updater.checking.value = true
        see("نبحث عن تحديث")
        updater.checking.value = false
        updater.state.value = UpdateState.Available(release, required = false)
        see("الإصدار ٠٫١٫١ ، ٨٫٤ م.ب")
        see("في هذا الإصدار")
        see("القمر: أسماء الشهور بترتيبها في السنة")
        tap("حدّث")
        assertEquals(1, updater.downloads)

        updater.state.value = UpdateState.Ready(release, required = false)
        updater.installs = InstallStart.NeedsPermission
        tap("ثبّت")
        // The first time, the sheet before Android's question comes first, from wherever «ثبّت» was pressed.
        see("اسمح للبيت بتثبيت التحديث")
        tap("تابع")
        assertEquals(1, updater.permissionOpened)
    }

    @Test
    fun early_versions_are_chosen_in_the_settings_and_each_change_asks_at_once() {
        open(UpdateState.UpToDate)
        // What the app's own update reads when it decides which places to ask.
        val early = GlobalContext.get().get<EarlyVersions>()
        assertEquals(false, runBlocking { early.chosen() }, "off until the person turns it on")
        tap("حسابي")
        tap("الإعدادات")
        see("تصلك كل نسخة قبل الجميع ، فتكثر التحديثات.")
        val row = hasText("النسخ المبكرة")
        compose.onNode(row and hasStateDescription("مغلق")).assertExists()

        val before = updater.checks
        tap("النسخ المبكرة")
        until { updater.checks == before + 1 }
        until { compose.onAllNodes(row and hasStateDescription("مفعّل")).fetchSemanticsNodes().size == 1 }
        assertEquals(true, runBlocking { early.chosen() })

        tap("النسخ المبكرة")
        until { updater.checks == before + 2 }
        assertEquals(false, runBlocking { early.chosen() })
    }

    // Leave to notify of updates (design requests, round 4, point 6)

    @Test
    fun the_first_update_pressed_asks_once_for_leave_to_notify() {
        notificationsAllowed(false)
        open(UpdateState.Available(release, required = false))
        tap("حدّث")
        assertEquals(1, updater.downloads, "the download does not wait for the answer")
        see("نخبرك بتحديثات البيت")
        see("نحتاج إذن الإشعارات لنخبرك حين يتوفر إصدار جديد ، وحين يكتمل تحديثه.")
        tap("ليس الآن")
        gone("نخبرك بتحديثات البيت")

        // Pressed again, after a stop: the app does not ask by itself a second time.
        updater.state.value = UpdateState.Failed(release, required = false, UpdateFailure.NoConnection)
        tap("أعد المحاولة")
        until { updater.downloads == 2 }
        gone("نخبرك بتحديثات البيت")
    }

    @Test
    fun allowing_on_the_sheet_opens_the_phones_own_question() {
        notificationsAllowed(false)
        open(UpdateState.Available(release, required = false))
        tap("حدّث")
        tap("اسمح")
        gone("نخبرك بتحديثات البيت")
        until { shadowOf(compose.activity).lastRequestedPermission != null }
        val asked = shadowOf(compose.activity).lastRequestedPermission.requestedPermissions.toList()
        assertEquals(listOf(Manifest.permission.POST_NOTIFICATIONS), asked)
    }

    /** Seen on an emulator with three buttons at its bottom, 27 December 2026: «ليس الآن» lay under them. */
    @Test
    fun the_answers_of_the_updates_sheets_stand_over_the_phones_bottom_bar() {
        notificationsAllowed(false)
        open(UpdateState.Available(release, required = false))
        see("قُرآن")
        compose.runOnUiThread {
            val bar = (BOTTOM_BAR * compose.activity.resources.displayMetrics.density).toInt()
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, bar))
                .build()
            ViewCompat.dispatchApplyWindowInsets(compose.activity.findViewById<View>(android.R.id.content), insets)
        }
        fun assertOverTheBar() {
            see("ليس الآن")
            compose.waitForIdle()
            val screen = compose.onAllNodes(isRoot()).onFirst().getBoundsInRoot().bottom
            val answer = compose.onNodeWithText("ليس الآن").getBoundsInRoot().bottom
            assertTrue(answer <= screen - BOTTOM_BAR.dp, "«ليس الآن» ends at $answer on a screen of $screen")
        }
        tap("حدّث")
        see("نخبرك بتحديثات البيت")
        assertOverTheBar()
        tap("ليس الآن")
        gone("نخبرك بتحديثات البيت")

        updater.state.value = UpdateState.Ready(release, required = false)
        updater.installs = InstallStart.NeedsPermission
        tap("ثبّت")
        see("اسمح للبيت بتثبيت التحديث")
        assertOverTheBar()
    }

    @Test
    fun a_person_who_already_allows_notifications_is_not_asked() {
        notificationsAllowed(true)
        open(UpdateState.Available(release, required = false))
        tap("حدّث")
        assertEquals(1, updater.downloads)
        compose.waitForIdle()
        gone("نخبرك بتحديثات البيت")
    }

    @Test
    fun the_settings_row_fetches_through_the_same_way_and_asks_the_same_once() {
        notificationsAllowed(false)
        open(UpdateState.Available(release, required = false))
        tap("حسابي")
        tap("الإعدادات")
        see("الإصدار ٠٫١٫١ ، ٨٫٤ م.ب")
        tap("حدّث")
        until { updater.downloads == 1 }
        see("نخبرك بتحديثات البيت")
        tap("ليس الآن")
        gone("نخبرك بتحديثات البيت")
    }

    // «تحديثات البيت», the switch in الإعدادات (the answers, round 4, point 6)

    @Test
    fun the_switch_in_the_settings_asks_first_and_says_so_where_the_phone_refuses() {
        notificationsAllowed(false)
        open(UpdateState.UpToDate)
        tap("حسابي")
        tap("الإعدادات")
        see("إشعار حين يتوفر إصدار جديد ، وحين يكتمل تحديثه.")
        val row = hasText("تحديثات البيت")
        // The phone does not let the app notify, and nobody asked it to: off, with nothing said.
        compose.onNode(row and hasStateDescription("مغلق")).assertExists()
        gone("الإشعارات متوقفة في إعدادات الهاتف.")

        // Turned on without the leave: the sheet asks before the phone does, and «ليس الآن» leaves it off.
        tap("تحديثات البيت")
        see("نخبرك بتحديثات البيت")
        tap("ليس الآن")
        gone("نخبرك بتحديثات البيت")
        compose.onNode(row and hasStateDescription("مغلق")).assertExists()

        // «اسمح» keeps the choice and opens the phone's own question.
        tap("تحديثات البيت")
        tap("اسمح")
        gone("نخبرك بتحديثات البيت")
        until { shadowOf(compose.activity).lastRequestedPermission != null }
        val asked = shadowOf(compose.activity).lastRequestedPermission.requestedPermissions.toList()
        assertEquals(listOf(Manifest.permission.POST_NOTIFICATIONS), asked)
        // The phone has not said yes: the row says that it refuses, with the way to its settings.
        see("الإشعارات متوقفة في إعدادات الهاتف.")
        see("افتح الإعدادات")
    }

    @Test
    fun turned_off_in_the_settings_the_app_tells_of_no_update_by_itself() {
        notificationsAllowed(true)
        open(UpdateState.UpToDate)
        // What the update's notifications read before they say anything by themselves.
        val notices = GlobalContext.get().get<UpdateNotices>()
        assertEquals(true, runBlocking { notices.wanted().first() }, "told until the person turns it off")
        tap("حسابي")
        tap("الإعدادات")
        val row = hasText("تحديثات البيت")
        // الإعدادات is not drawn in the moment of the press that opens it: its row is waited for. Once drawn it is on
        // from its first frame, since the phone's leave is read as the page is made and a choice not yet read counts
        // as on (`UpdateNoticesRow`).
        until { compose.onAllNodes(row and hasStateDescription("مفعّل")).fetchSemanticsNodes().size == 1 }

        tap("تحديثات البيت")
        until { !runBlocking { notices.wanted().first() } }
        until { compose.onAllNodes(row and hasStateDescription("مغلق")).fetchSemanticsNodes().size == 1 }
        gone("نخبرك بتحديثات البيت")

        // On again, where the phone allows it, asks nothing.
        tap("تحديثات البيت")
        until { runBlocking { notices.wanted().first() } }
        gone("نخبرك بتحديثات البيت")
    }

    private fun notificationsAllowed(allowed: Boolean) {
        val manager = RuntimeEnvironment.getApplication().getSystemService(NotificationManager::class.java)
        shadowOf(manager).setNotificationsEnabled(allowed)
    }

    @Test
    fun a_stopped_update_says_why_and_offers_the_way_on_that_can_help() {
        open(UpdateState.Failed(release, required = false, UpdateFailure.NoSpace))
        see("تعذّر التحديث")
        see("لا مساحة كافية على هاتفك.")
        tap("أعد المحاولة")
        assertEquals(1, updater.downloads)
        updater.state.value = UpdateState.Failed(release, required = false, UpdateFailure.BadFile)
        see("الملف لم يجتز الفحص ، سننزّله من جديد.")
        updater.state.value = UpdateState.Failed(release, required = false, UpdateFailure.NoConnection)
        see("لا اتصال الآن.")
        // The place that answered with a refusal: the phone's connection is not said to be at fault.
        updater.state.value = UpdateState.Failed(release, required = false, UpdateFailure.Service)
        see("الخدمة لا تستجيب الآن ، حاول بعد قليل.")
        gone("لا اتصال الآن.")
        tap("أعد المحاولة")
        until { updater.downloads == 2 }

        // An install the phone blocked says so, and its button installs again: the file is here, and fetching it
        // again cannot change what the phone allows.
        updater.state.value = UpdateState.Failed(release, required = false, UpdateFailure.Blocked)
        see("تعذّر التحديث")
        see("لم يسمح هاتفك بتثبيت التحديث.")
        gone("أعد المحاولة")
        updater.installs = InstallStart.Started
        tap("ثبّت")
        assertEquals(1, updater.installCalls)
        // The same in الإعدادات.
        tap("حسابي")
        tap("الإعدادات")
        see("لم يسمح هاتفك بتثبيت التحديث.")
        gone("أعد المحاولة")
        tap("ثبّت")
        until { updater.installCalls == 2 }
        assertEquals(2, updater.downloads, "nothing more was fetched")
    }

    @Test
    fun from_the_press_until_androids_installer_is_done_the_app_says_it_is_installing() {
        open(UpdateState.Ready(release, required = false))
        see("التحديث جاهز")
        see("ثبّت")
        // «ثبّت» was pressed and Android has the file: the line says so, and its button is gone.
        updater.installing.value = true
        see("يُثبَّت التحديث")
        gone("ثبّت")
        gone("التحديث جاهز")
        // The row in the settings says the same.
        tap("حسابي")
        tap("الإعدادات")
        see("يُثبَّت التحديث")
        gone("ثبّت")
        // The person closed Android's question: «ثبّت» is back, here and on the main page.
        updater.installing.value = false
        see("ثبّت")
        see("التحديث جاهز")
        gone("يُثبَّت التحديث")
    }

    // What becomes of the app after its update, by what this phone does: one sentence of the three, everywhere.

    @Test
    fun the_line_says_while_it_installs_what_becomes_of_the_app_in_the_versions_place() {
        open(UpdateState.Ready(release, required = false))
        see("الإصدار ٠٫١٫١")
        told.values.forEach(::gone)
        updater.installing.value = true
        gone("الإصدار ٠٫١٫١")
        told.forEach { (after, line) ->
            updater.afterInstall.value = after
            see(line)
            told.values.filter { it != line }.forEach(::gone)
        }
        updater.installing.value = false
        see("الإصدار ٠٫١٫١")
        told.values.forEach(::gone)
    }

    @Test
    fun the_settings_row_says_it_before_the_press_too_since_androids_question_covers_the_row() {
        open(UpdateState.Ready(release, required = false))
        tap("حسابي")
        tap("الإعدادات")
        listOf(false, true).forEach { installing ->
            updater.installing.value = installing
            told.forEach { (after, line) ->
                updater.afterInstall.value = after
                see("الإصدار ٠٫١٫١. $line")
            }
        }
    }

    @Test
    fun a_required_updates_page_says_it_under_its_button_and_while_it_installs() {
        open(UpdateState.Ready(release, required = true))
        see("ثبّت")
        told.forEach { (after, line) ->
            updater.afterInstall.value = after
            see(line)
        }
        updater.installing.value = true
        see("يُثبَّت التحديث")
        gone("ثبّت")
        see("حدّث البيت لتكمل")
        told.forEach { (after, line) ->
            updater.afterInstall.value = after
            see(line)
        }
        updater.installing.value = false
        see("ثبّت")
    }

    @Test
    fun a_required_update_is_the_only_thing_on_screen_until_it_is_installed() {
        open(UpdateState.Available(release, required = true))
        see("حدّث البيت لتكمل")
        see("هذه النسخة لم تعد تعمل. التحديث يأخذ دقيقة.")
        see("الإصدار ٠٫١٫١ ، ٨٫٤ م.ب")
        gone("قُرآن")
        gone("حسابي")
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
        until { updater.downloads == 2 }
        updater.state.value = UpdateState.Ready(release, required = true)
        updater.installs = InstallStart.Started
        tap("ثبّت")
        assertEquals(1, updater.installCalls)
        gone("قُرآن")

        // The phone blocked it: the page says so, and offers to install again, never to fetch again.
        updater.state.value = UpdateState.Failed(release, required = true, UpdateFailure.Blocked)
        see("لم يسمح هاتفك بتثبيت التحديث.")
        gone("أعد المحاولة")
        tap("ثبّت")
        until { updater.installCalls == 2 }
        assertEquals(2, updater.downloads, "nothing more was fetched")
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

    /**
     * Waits for [condition], letting the app go on between looks: what follows a write to the device comes back to
     * the main thread, which a test must let run.
     */
    private fun until(condition: () -> Boolean) = compose.until(WAIT, condition)

    private fun gone(text: String) {
        compose.waitUntil(WAIT) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty() }
    }

    /** An updater whose state the test sets, and which counts what the screens ask of it. */
    private class HandUpdater : AppUpdates {
        override val supported = true
        override val running = AppVersion(1000, "0.1.0")
        override val state = MutableStateFlow<UpdateState>(UpdateState.UpToDate)
        override val checking = MutableStateFlow(false)
        override val installing = MutableStateFlow(false)
        override val afterInstall = MutableStateFlow(AfterInstall.OpensAgain)
        override val lastCheck = MutableStateFlow<LastCheck?>(null)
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

        override val installAsked = MutableStateFlow(false)

        override fun installTaken() {
            installAsked.value = false
        }
    }

    private companion object {
        const val WAIT = 10_000L

        /** How tall a phone's bottom bar with three buttons is, in dp. */
        const val BOTTOM_BAR = 48
    }
}

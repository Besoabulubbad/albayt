package app.albayt.app.shared

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteFullException
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.data.CollectionsRepository
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.domain.AyahActions
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.model.AyahKey
import app.albayt.core.platform.AfterInstall
import app.albayt.core.platform.AppRelease
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.AppVersion
import app.albayt.core.platform.CheckOutcome
import app.albayt.core.platform.EarlyVersions
import app.albayt.core.platform.InstallStart
import app.albayt.core.platform.LastCheck
import app.albayt.core.platform.UpdateState
import app.albayt.core.testing.underTheNet
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.module.Module
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.io.RandomAccessFile
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * What the person keeps is never lost in silence (docs/specs/errors.md, version 6), in the real shell over real
 * files: a file a newer version made, a damaged one, a phone with no room at the first start and at a press, and a
 * collection that is no longer there.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class WhatIsKeptJourneyTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val app: Context = RuntimeEnvironment.getApplication()
    private val file: File get() = app.getDatabasePath("user.db").also { it.parentFile?.mkdirs() }
    private val updater = Updater()

    private fun open(planted: Module = module { }) {
        startKoin {
            modules(
                appModules + module { single<Context> { app } } + module { single<AppUpdates> { updater } } + planted,
            )
        }
        WorkManagerTestInitHelper.initializeTestWorkManager(app, WorkManagerSetup.configuration())
        compose.setContent { App() }
    }

    @After
    fun close() = stopKoin()

    @Test
    fun a_file_from_a_newer_version_has_its_page_which_leads_to_the_update_and_nothing_of_it_is_touched() {
        SQLiteDatabase.openOrCreateDatabase(file, null).use { it.version = NEWER }
        val before = file.readBytes()
        open()
        see("ما على هاتفك حفظته نسخة أحدث من البيت.")
        see("لم نغيّر فيه شيئًا. حدّث البيت لتجده كما تركته.")
        assertFalse(shows(QURAN))
        // It looked by itself: where everyone's version is, and then in the earlier place too.
        until { updater.checks == 2 }
        assertTrue(runBlocking { GlobalContext.get().get<EarlyVersions>().chosen() })
        see("لم نجد التحديث بعد ، أعد المحاولة بعد قليل.")
        tap(UPDATE)
        until { updater.checks == 3 }

        updater.state.value = UpdateState.Available(release, required = false)
        gone("لم نجد التحديث بعد ، أعد المحاولة بعد قليل.")
        tap(UPDATE)
        assertEquals(1, updater.downloads)
        updater.state.value = UpdateState.Ready(release, required = false)
        tap("ثبّت")
        assertEquals(1, updater.installs)
        assertTrue(before.contentEquals(file.readBytes()), "the file was touched")
    }

    @Test
    fun a_file_that_cannot_be_read_at_all_is_told_once_and_the_app_goes_on() {
        SQLiteDatabase.openOrCreateDatabase(file, null).use { it.execSQL("CREATE TABLE anything (id INTEGER)") }
        RandomAccessFile(file, "rw").use { it.write(ByteArray(100) { 7 }) }
        open()
        see("تلف الملف الذي يحفظ مرجعياتك وإعداداتك.")
        see("لم نستطع قراءة شيء منه ، فبدأنا ملفًا جديدًا. وأبقينا الملف التالف على هاتفك.")
        tap("حسنًا")
        gone("تلف الملف الذي يحفظ مرجعياتك وإعداداتك.")
        see(QURAN)
        val aside = file.parentFile?.list { _, name -> name.startsWith("user.db.damaged-1") }.orEmpty()
        assertEquals(1, aside.size, "the damaged file is not deleted")
    }

    @Test
    fun a_phone_with_no_room_at_the_start_is_told_so_and_the_app_opens_once_there_is_room() {
        val room = Room()
        open(module { single<PreferencesRepository> { room } })
        see(NO_ROOM)
        see("أفرغ مساحة ، ثم أعد المحاولة.")
        tap("أعد المحاولة")
        see(NO_ROOM)
        room.free = true
        tap("أعد المحاولة")
        see(QURAN)
        gone(NO_ROOM)
    }

    @Test
    fun a_collection_that_cannot_be_kept_stays_in_its_sheet_with_why_and_one_that_is_gone_is_said() {
        // The app's own repository over the same file, with the phone's room in the test's hand.
        val real = koinApplication { modules(appModules + module { single<Context> { app } }) }.koin
        open(module { single<CollectionsRepository> { FullPhone(real.get()) } })
        val koin = GlobalContext.get()
        val full = koin.get<CollectionsRepository>() as FullPhone
        runBlocking {
            koin.get<PrepareQuran>()()
            koin.get<AyahActions>().toggleSaved(AyahKey(2, 255))
        }
        tap(QURAN)
        tap("المرجعيات")
        tap("جديدة")
        compose.onNode(hasSetTextAction() and hasContentDescription("اسم الدراسة")).performTextInput(NAME)
        underTheNet {
            tap("ابدأ")
            see("تعذّر الحفظ. $NO_ROOM أفرغ مساحة ، ثم أعد المحاولة.")
        }
        see(NAME)
        // Room was made: the same press, with nothing typed again, and the study opens.
        full.room = true
        tap("ابدأ")
        gone("دراسة جديدة")
        see("خيارات الدراسة")

        val id = runBlocking { full.collections().first().single { it.name == NAME }.id }
        runBlocking { full.delete(id) }
        see("هذه الدراسة لم تعد موجودة.")
        gone("خيارات الدراسة")
    }

    private fun shows(label: String): Boolean =
        compose.onAllNodes(hasText(label) or hasContentDescription(label)).fetchSemanticsNodes().isNotEmpty()

    private fun tap(text: String) {
        see(text)
        compose.onNodeWithText(text).performClick()
    }

    private fun see(label: String) = compose.waitUntil(WAIT) { shows(label) }

    private fun gone(label: String) = compose.waitUntil(WAIT) { !shows(label) }

    private fun until(condition: () -> Boolean) = compose.until(WAIT, condition)

    private val release = AppRelease(
        version = AppVersion(1001, "0.1.1"),
        url = "https://example.org/albayt.apk",
        size = 8_812_345,
        sha256 = "a".repeat(64),
        notes = "",
        lowestAllowed = 0,
    )

    /** The person's settings on a phone that has no room for their file, until some is freed. */
    private class Room : PreferencesRepository {
        @Volatile
        var free = false
        private val kept = MutableStateFlow(emptyMap<String, String>())

        private fun opened() {
            if (!free) throw SQLiteFullException("database or disk is full")
        }

        override fun observe(key: String): Flow<String?> = flow {
            opened()
            kept.collect { emit(it[key]) }
        }

        override suspend fun get(key: String): String? = opened().let { kept.value[key] }
        override suspend fun put(key: String, value: String) = opened().let { kept.value += key to value }
        override suspend fun remove(key: String) = opened().let { kept.value -= key }
    }

    /** The person's collections on a phone with no room for one more, until there is [room]. */
    private class FullPhone(private val real: CollectionsRepository) : CollectionsRepository by real {
        @Volatile
        var room = false

        override suspend fun create(name: String): String {
            if (!room) throw SQLiteFullException("database or disk is full")
            return real.create(name)
        }
    }

    private class Updater : AppUpdates {
        override val supported = true
        override val running = AppVersion(1000, "0.1.0")
        override val state = MutableStateFlow<UpdateState>(UpdateState.UpToDate)
        override val checking = MutableStateFlow(false)
        override val installing = MutableStateFlow(false)
        override val afterInstall = MutableStateFlow(AfterInstall.OpensAgain)
        override val lastCheck = MutableStateFlow<LastCheck?>(null)
        override val installAsked = MutableStateFlow(false)
        var checks = 0
        var downloads = 0
        var installs = 0

        override suspend fun check(): CheckOutcome = CheckOutcome.UpToDate.also { checks++ }

        override fun download() {
            downloads++
        }

        override fun install(): InstallStart = InstallStart.Started.also { installs++ }
        override fun openInstallPermission() = Unit
        override fun installTaken() = Unit
    }

    private companion object {
        const val WAIT = 10_000L
        const val NEWER = 99
        const val QURAN = "قُرآن"
        const val UPDATE = "حدّث"
        const val NO_ROOM = "لا مساحة كافية على هاتفك."
        const val NAME = "دراسة"
    }
}

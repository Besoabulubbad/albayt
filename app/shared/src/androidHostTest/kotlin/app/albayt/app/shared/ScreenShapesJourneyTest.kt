package app.albayt.app.shared

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.domain.PrepareQuran
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
import org.robolectric.annotation.GraphicsMode

/**
 * The real shell on a phone on its side, 800 by 360 (design answers, "Sizes"; the board's Z1, Z2 and Z5): the main
 * page stands in a column of 560 in the middle, with قُرآن beside its rows; the pages behind it keep to the column;
 * a sheet is as wide as the column at most; and the reader, the one exception, fills the width.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w800dp-h360dp-land-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE) // the frame of the Mushaf's first page is drawn into a picture
class ScreenShapesJourneyTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun open() {
        val app = RuntimeEnvironment.getApplication()
        startKoin { modules(appModules + module { single<Context> { app } }) }
        WorkManagerTestInitHelper.initializeTestWorkManager(app, WorkManagerSetup.configuration())
        compose.setContent { App() }
        runBlocking { GlobalContext.get().get<PrepareQuran>()() }
    }

    @After
    fun close() = stopKoin()

    @Test
    fun the_main_page_keeps_to_its_column_with_the_square_beside_its_row() {
        see(QURAN)
        val screen = screen()
        assertEquals("the test's screen is 800 wide", SCREEN, screen.width, HAIR)
        val square = bounds(compose.onNodeWithText(QURAN))
        val row = bounds(compose.onNodeWithText("ذِكر"))
        listOf(row, square).forEach { assertInTheColumn(it) }
        assertTrue("the square is beside the row: $square, $row", square.left >= row.right)
        // Each in its own size: the square a square, the row a row in the middle of the square's height.
        assertEquals(square.width, square.height, HAIR)
        assertTrue("the row is lower than the square: $row, $square", row.height < square.height)
        assertEquals(square.center.y, row.center.y, HAIR)
        assertTrue("the first screen is whole", square.bottom <= screen.bottom)
        // The head ends where the column does.
        assertInTheColumn(bounds(compose.onNodeWithText(ACCOUNT)))
    }

    @Test
    fun the_pages_keep_to_the_column_and_the_reader_fills_the_width() {
        tap(ACCOUNT)
        see("عن البيت")
        assertInTheColumn(bounds(compose.onNodeWithText("الإعدادات")))
        back()

        tap(QURAN)
        see(FIRST_SURAH)
        assertInTheColumn(bounds(compose.onNodeWithContentDescription(MENU)))

        tap(FIRST_SURAH)
        // The reader asks once about its fonts, in a sheet: as wide as a column, in the middle of the whole width.
        see(WIFI_ONLY)
        val answer = bounds(compose.onNodeWithText(WIFI_ONLY))
        assertEquals(SIDE + SHEET_INSIDE, answer.left, HAIR)
        assertEquals(SIDE + COLUMN - SHEET_INSIDE, answer.right, HAIR)
        tap(WIFI_ONLY)
        gone(WIFI_ONLY)

        // The reader's bar runs from one edge of the screen to the other: back at its start, the ⋮ at its end.
        see("الصفحة ١")
        val menu = bounds(compose.onNodeWithContentDescription(READING_SETTINGS))
        assertTrue("the reader's bar reaches past the column: $menu", menu.left < SIDE)
        back()
        see(FIRST_SURAH)
        assertInTheColumn(bounds(compose.onNodeWithContentDescription(MENU)))
    }

    @Test
    fun the_settings_and_each_of_their_pages_keep_to_the_column() {
        tap(ACCOUNT)
        tap(SETTINGS)
        // A row is as wide as its list, so a list that ran past the column would take its rows with it.
        see("التحديث")
        listOf("المظهر", TEXT_FORM, "القمر", "ما نحفظه عنك").forEach { row ->
            assertInTheColumn(bounds(compose.onNodeWithText(row).performScrollTo()))
        }

        compose.onNodeWithText("المظهر").performScrollTo().performClick()
        see("فاتح")
        listOf("حسب الجهاز", "داكن").forEach { assertInTheColumn(bounds(compose.onNodeWithText(it))) }
        back()

        see("التحديث")
        compose.onNodeWithText(TEXT_FORM).performScrollTo().performClick()
        see("نص مشكول")
        listOf("رسم المصحف", "نص بلا تشكيل").forEach { assertInTheColumn(bounds(compose.onNodeWithText(it))) }
        back()

        see("التحديث")
        compose.onNodeWithText("القمر").performScrollTo().performClick()
        see("من البدر")
        listOf("من الهلال", "من البدر").forEach { assertInTheColumn(bounds(compose.onNodeWithText(it))) }
        // The page scrolls on a phone on its side: the way to the reminders is under the count's two lines.
        assertInTheColumn(bounds(compose.onNode(hasText(REMINDERS_ROW)).performScrollTo()))
    }

    private fun assertInTheColumn(box: Rect) =
        assertTrue("inside the column of 560: $box", box.left >= SIDE - HAIR && box.right <= SIDE + COLUMN + HAIR)

    private fun bounds(node: SemanticsNodeInteraction): Rect =
        node.getBoundsInRoot().let { Rect(it.left.value, it.top.value, it.right.value, it.bottom.value) }

    private fun screen(): Rect = bounds(compose.onRoot())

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

    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private companion object {
        const val ACCOUNT = "حسابي"
        const val QURAN = "قُرآن"
        const val FIRST_SURAH = "الفاتحة"
        const val MENU = "خيارات أخرى"
        const val READING_SETTINGS = "إعدادات القراءة"
        const val SETTINGS = "الإعدادات"
        const val TEXT_FORM = "عرض الآيات وأسماء السور"

        /** The row of the moon's reminders on the Moon's page of settings, by its line. */
        const val REMINDERS_ROW = "ليلة الهلال ، والبدر ، والخسوف والكسوف"
        const val WIFI_ONLY = "على Wi-Fi فقط"
        const val SCREEN = 800f
        const val COLUMN = 560f
        const val SIDE = 120f
        const val SHEET_INSIDE = 16f
        const val HAIR = 0.34f
        const val WAIT = 10_000L
    }
}

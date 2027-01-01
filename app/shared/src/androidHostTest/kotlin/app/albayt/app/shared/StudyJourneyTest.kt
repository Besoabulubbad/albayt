package app.albayt.app.shared

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.analytics.AnalyticsSink
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.testing.RecordingSink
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
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertTrue

/**
 * «دراسة» as a person uses it (design v10 Q6, Q8, C1, C1b, C5, Q9; docs/specs/screens/study.md), in the real shell over
 * the real Quran and the app's own kept data: a word found by the search, opened with the places the whole Quran has
 * of it, put in a new study, walked place by place and gone on with where it stopped; and an ayah studied from the
 * reader, whose selection is there on the way back.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE) // the frame of the Mushaf's first page is drawn into a picture
class StudyJourneyTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val app: Context = RuntimeEnvironment.getApplication()
    private val sent = RecordingSink()

    @Before
    fun open() {
        startKoin {
            modules(appModules + module { single<Context> { app } } + module { single<AnalyticsSink> { sent } })
        }
        // The shell asks for the page fonts at its start. The work is taken, with the app's own workers, and held:
        // nothing is fetched while the journey walks.
        WorkManagerTestInitHelper.initializeTestWorkManager(app, WorkManagerSetup.configuration())
        compose.setContent { App() }
        // The app prepares القرآن behind its first screen; here it is waited for, however slow the machine.
        runBlocking { GlobalContext.get().get<PrepareQuran>()() }
    }

    @After
    fun close() = stopKoin()

    @Test
    fun a_word_is_found_studied_put_in_a_study_and_walked_and_the_study_goes_on_where_it_stopped() {
        tap(QURAN)
        tap(SEARCH)
        compose.waitUntil(WAIT) { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size == 1 }
        compose.onNode(hasSetTextAction()).performTextInput("الصلاة")
        tap(STUDY_WORD)

        // Every place of the word in the whole Quran (docs/specs/search-rules.md §10), and its root's.
        see("٨٣ موضعًا في ٧٨ آية")
        see("هذه الصيغة ٨٣")
        tap("الجذر كله ٩٩")
        see("كل صيغة تُدرس وحدها. اضغط صيغة لترى مواضعها.")
        tap("هذه الصيغة ٨٣")

        tap(TO_STUDY)
        tap("دراسة جديدة")
        compose.onNode(hasSetTextAction()).performTextInput(NAME)
        tap("أضف")
        see("كلمة واحدة")
        back()
        gone("دراسة جديدة")

        // On the shelf the study says what it gathers, and it opens on its word.
        back()
        see(SEARCH)
        back()
        tap(SHELF)
        tap(NAME)
        see("الكلمات")
        tap(WORD)
        see("الموضع ١ من ٨٣")
        compose.onNodeWithText("السابق").assertIsNotEnabled()
        tap("التالي")
        see("الموضع ٢ من ٨٣")
        tap("التالي")
        see("الموضع ٣ من ٨٣")
        back()

        see("تابع من حيث توقفت")
        see("توقفت عند ٣", part = true)
        tap("تابع")
        see("الموضع ٣ من ٨٣")
        // Its other ways on: the word's page, from the menu.
        tap("خيارات الموضع")
        tap("كل مواضعها")
        see("٨٣ موضعًا في ٧٨ آية")
        assertTrue(sent.events.none { "صلو" in it || "صَلَ" in it }, "no event says which word")
    }

    @Test
    fun a_search_is_built_in_steps_kept_in_a_study_and_run_again_from_the_shelf() {
        tap(QURAN)
        tap(SEARCH)
        compose.waitUntil(WAIT) { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size == 1 }
        compose.onNode(hasSetTextAction()).performTextInput("الصلاة")
        see("بحث متقدم")
        tap("بحث متقدم")

        // The word typed is the first; its ways say how the Mushaf draws it (docs/specs/search-rules.md §11).
        see("اعرض ٧٨ آية")
        tap("بأي صورة")
        see("ٱلصلوة ٦٥")
        back()
        tap("كلمة أخرى")
        compose.waitUntil(WAIT) { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size == 2 }
        compose.onAllNodes(hasSetTextAction())[1].performTextInput("الزكاة")
        tap("اعرض ٢٦ آية")
        see("٢٦ آية في", part = true)
        see("الصلاة بكل صيغها ، ومعها الزكاة بكل صيغها في الآية نفسها ، في كل القرآن")
        tap("حسب الصيغة")
        tap("احفظ في دراسة")
        tap("احفظ البحث نفسه")
        tap("دراسة جديدة")
        compose.waitUntil(WAIT) { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size == 1 }
        compose.onNode(hasSetTextAction()).performTextInput(NAME)
        tap("أضف")
        see("بحث واحد", part = true)
        back()
        gone("دراسة جديدة")
        see("حُفظ البحث في دراسة «$NAME».")
        back()
        see("بأي صورة")
        back()
        back()
        tap(SHELF)
        tap("بحث متقدم")
        tap("الصلاة مع الزكاة")
        see("٢٦ آية في", part = true)
        assertTrue(sent.events.none { "الصلاة" in it || "الزكاة" in it }, "no event says what was searched for")
    }

    @Test
    fun an_ayah_is_studied_from_the_reader_and_is_still_selected_on_the_way_back() {
        tap(QURAN)
        tap(FIRST_SURAH)
        answerTheReadersQuestion()
        see(OF_ALL)
        select(ayah = 2)
        tap("المزيد")
        tap("ادرس")
        see("الحزب ١", part = true)
        see(AROUND)
        tap("الآية التالية")
        see("الفاتحة ٣")
        back()
        see(OF_ALL)
        see(LISTEN)
    }

    /** Selects an ayah of الفاتحة on the page, as a screen reader's double tap does: the reader takes it as a tap. */
    private fun select(ayah: Int) {
        val spoken = "الفاتحة ، الآية ${DIGITS[ayah]}،"
        until { compose.onAllNodes(hasContentDescription(spoken, substring = true)).fetchSemanticsNodes().size == 1 }
        compose.onNode(hasContentDescription(spoken, substring = true)).performSemanticsAction(SemanticsActions.OnClick)
        see(LISTEN)
    }

    /**
     * The test phone is on mobile data, so the reader asks once about the Mushaf's own fonts. This answer fetches
     * nothing.
     */
    private fun answerTheReadersQuestion() {
        tap(WIFI_ONLY)
        gone(WIFI_ONLY)
    }

    private fun shows(label: String, part: Boolean = false): Boolean =
        compose.onAllNodes(hasText(label, substring = part) or hasContentDescription(label, substring = part))
            .fetchSemanticsNodes().isNotEmpty()

    /** Presses what says [label], or what a screen reader is told is [label]. */
    private fun tap(label: String) {
        see(label)
        compose.onNode(hasText(label) or hasContentDescription(label)).performClick()
    }

    private fun see(label: String, part: Boolean = false) =
        compose.waitUntil("«$label» to show", WAIT) { shows(label, part) }

    private fun gone(label: String) = compose.waitUntil(WAIT) { !shows(label) }

    private fun until(condition: () -> Boolean) = compose.until(WAIT, condition)

    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private companion object {
        const val QURAN = "قُرآن"
        const val SEARCH = "ابحث ، أو اكتب سورة وآية"
        const val STUDY_WORD = "ادرس هذه الكلمة"
        const val TO_STUDY = "إلى دراسة"
        const val WORD = "صَلَوٰة"
        const val NAME = "الصلاة في القرآن"
        const val SHELF = "المرجعيات"
        const val FIRST_SURAH = "الفاتحة"
        const val WIFI_ONLY = "على Wi-Fi فقط"
        const val OF_ALL = "من ٦٠٤"
        const val LISTEN = "استمع"
        const val AROUND = "السياق"
        const val DIGITS = "٠١٢٣٤٥٦٧٨٩"
        const val WAIT = 30_000L
    }
}

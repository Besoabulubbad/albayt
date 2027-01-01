package app.albayt.core.ui

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.localization.AppLanguage
import app.albayt.core.localization.speak
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The words of a failure (docs/specs/errors.md, part 2), read from the app's resources as the app reads them. Every
 * cause has its line and its button in each of the three forms a failure is shown in, in Arabic and in every
 * language the app has; and the lines are the ones the owner accepted, letter for letter.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProblemWordsTest {

    /** The language the app is in, as it says it before its first word. */
    @Before
    fun theAppInArabic() = speak(AppLanguage.Arabic)

    private fun text(resource: StringResource): String = runBlocking { getString(resource) }

    /** The line, the second line and the button's word, as a person reads them. */
    private fun said(lines: ProblemLines?): List<String?> = when (lines) {
        null -> emptyList()
        else -> listOf(text(lines.line), lines.more?.let(::text), lines.button?.let { text(it.label) })
    }

    // The person's to solve: the cause's line with its button

    @Test
    fun each_cause_has_its_line_and_its_button_once_it_is_the_person_s_to_solve() {
        val expected = Cause.entries.associateWith { cause ->
            when (cause) {
                Cause.Offline -> listOf("لا اتصال الآن.", null, RETRY)
                // No longer tried by the app, a connection that was cut is, for the person, no connection.
                Cause.Lost -> listOf("لا اتصال الآن.", null, RETRY)
                Cause.Service -> listOf("الخدمة لا تستجيب الآن ، حاول بعد قليل.", null, RETRY)
                Cause.Storage -> listOf("لا مساحة كافية على هاتفك.", "أفرغ مساحة ، ثم أعد المحاولة.", RETRY)
                Cause.File -> listOf("الملف لم يجتز الفحص ، سننزّله من جديد.", null, RETRY)
                // A leave is named by the screen that asked for it; one that asked for none did not expect this,
                // and never offers «أعد المحاولة» for a leave.
                Cause.Permission -> listOf("حدث خلل لم نتوقعه.", null, null)
                Cause.Unexpected -> listOf("حدث خلل لم نتوقعه.", null, RETRY)
                Cause.Gone -> listOf("لم يعد هذا موجودًا.", null, BACK)
                Cause.Kept -> listOf(
                    "ما على هاتفك حفظته نسخة أحدث من البيت.",
                    "لم نغيّر فيه شيئًا. حدّث البيت لتجده كما تركته.",
                    "حدّث",
                )
            }
        }
        expected.forEach { (cause, words) ->
            assertEquals(words, said(Problem.NeedsPerson(cause).lines()), "$cause")
            assertEquals(words, said(cause.lines()), "$cause, asked for by its cause alone")
            assertFalse(assertNotNull(Problem.NeedsPerson(cause).lines()).toldOnce)
        }
    }

    @Test
    fun what_was_not_expected_says_more_when_trying_again_failed_once_more() {
        assertEquals(
            listOf("حدث خلل لم نتوقعه.", "إن تكرّر ، أغلق البيت وافتحه من جديد.", RETRY),
            said(Problem.NeedsPerson(Cause.Unexpected, again = true).lines()),
        )
        // The other causes have nothing more to say the second time.
        (Cause.entries - Cause.Unexpected).forEach { cause ->
            val first = Problem.NeedsPerson(cause).lines()
            assertEquals(first, Problem.NeedsPerson(cause, again = true).lines(), "$cause")
        }
    }

    // Being solved by the app: the design's line, no button, told once

    @Test
    fun while_the_app_solves_it_only_a_connection_is_said_with_no_button_and_once() {
        val expected = Cause.entries.associateWith { cause ->
            when (cause) {
                Cause.Offline -> "يُكمل وحده حين يعود الاتصال"
                Cause.Lost -> "انقطع الاتصال ، نعيد المحاولة."
                // Solved quietly, or not the app's to solve: nothing is shown.
                Cause.Service, Cause.Storage, Cause.File, Cause.Unexpected -> null
                Cause.Permission, Cause.Gone, Cause.Kept -> null
            }
        }
        expected.forEach { (cause, line) ->
            val lines = Problem.BeingSolved(cause).lines()
            if (line == null) {
                assertNull(lines, "$cause")
            } else {
                assertEquals(listOf(line, null, null), said(lines), "$cause")
                assertTrue(assertNotNull(lines).toldOnce, "$cause: a screen reader is told once, not at each try")
            }
        }
    }

    // Cannot be solved here: the line and the way back

    @Test
    fun what_cannot_be_solved_here_says_the_cause_s_line_and_the_way_back() {
        Cause.entries.forEach { cause ->
            val asked = assertNotNull(Problem.NeedsPerson(cause).lines())
            val here = assertNotNull(Problem.NotHere(cause).lines(), "$cause")
            assertEquals(asked.line, here.line, "$cause: the same line")
            assertEquals(ProblemButton.Back, here.button, "$cause: the way back, and no other button")
            // A second line that tells the person to try again is not said where they cannot.
            if (cause == Cause.Kept) assertEquals(asked.more, here.more) else assertNull(here.more, "$cause")
        }
        assertEquals(listOf("لم يعد هذا موجودًا.", null, BACK), said(Problem.NotHere(Cause.Gone).lines()))
    }

    // The lines that name what they are about

    @Test
    fun the_lines_that_name_their_subject_are_the_accepted_ones_each_under_its_cause() {
        val expected = NamedLine.entries.associateWith { named ->
            when (named) {
                NamedLine.RecitationStopped -> Triple(Cause.Lost, "انقطع الاتصال ، فتوقفت التلاوة.", RETRY)
                NamedLine.RecitationDamaged ->
                    Triple(Cause.File, "ملف التلاوة على هاتفك تالف ، احذفه ونزّله من جديد.", null)
                NamedLine.RecitationWithdrawn -> Triple(Cause.Gone, "لم تعد هذه التلاوة متاحة من مصدرها.", null)
                NamedLine.NotificationsOff ->
                    Triple(Cause.Permission, "الإشعارات متوقفة في إعدادات الهاتف.", SETTINGS)
                NamedLine.LocationRefused ->
                    Triple(Cause.Permission, "إذن الموقع متوقف في إعدادات الهاتف.", SETTINGS)
                NamedLine.LocationOff -> Triple(
                    Cause.Permission,
                    "خدمة الموقع متوقفة في هاتفك ، شغّلها أو اختر مدينتك من القائمة.",
                    SETTINGS,
                )
                NamedLine.InstallRefused -> Triple(Cause.Permission, "لم يسمح هاتفك بتثبيت التحديث.", null)
                NamedLine.CollectionGone -> Triple(Cause.Gone, "هذه المجموعة لم تعد موجودة.", BACK)
                NamedLine.CityGone -> Triple(Cause.Gone, "مدينتك لم تعد في القائمة ، اختر مدينة أخرى.", null)
            }
        }
        expected.forEach { (named, words) ->
            assertEquals(words.first, named.cause, "$named")
            assertEquals(listOf(words.second, null, words.third), said(named.lines), "$named")
        }
        // A refused leave never offers to try again: trying cannot change a leave.
        NamedLine.entries.filter { it.cause == Cause.Permission }.forEach {
            assertFalse(it.lines.button == ProblemButton.Retry, "$it")
        }
    }

    // The four buttons, and every language

    @Test
    fun there_are_four_buttons_and_one_word_for_trying_again() {
        assertEquals(
            mapOf(
                ProblemButton.Retry to RETRY,
                ProblemButton.OpenSettings to SETTINGS,
                ProblemButton.Update to "حدّث",
                ProblemButton.Back to BACK,
            ),
            ProblemButton.entries.associateWith { text(it.label) },
        )
    }

    @Test
    fun every_language_the_app_has_holds_every_line_and_every_button() {
        // The module's own folder is where its tests run.
        val resources = File("src/commonMain/composeResources")
        val languages = resources.listFiles { folder -> folder.isDirectory && folder.name.startsWith("values") }
            .orEmpty()
        assertTrue(languages.any { it.name == "values" }, "Arabic, the app's language, is the unnamed one")
        val string = Regex("<string name=\"([a-z_]+)\">([^<]*)</string>")
        val keys = languages.associate { folder ->
            val strings = string.findAll(File(folder, "strings.xml").readText())
            folder.name to strings.associate { it.groupValues[1] to it.groupValues[2] }
        }
        val arabic = keys.getValue("values")
        assertEquals(LINES_AND_BUTTONS, arabic.size, "the set of lines changed: this test names each of them")
        keys.forEach { (language, strings) ->
            assertEquals(arabic.keys, strings.keys, "$language has every line Arabic has, and no other")
            strings.forEach { (key, value) -> assertTrue(value.isNotBlank(), "$language: $key is empty") }
        }
        // No exclamation mark, and Arabic punctuation only (the copy rules).
        arabic.forEach { (key, value) ->
            listOf("!", "·", ",", "?").forEach { mark -> assertFalse(mark in value, "$key holds «$mark»") }
        }
    }

    private companion object {
        const val RETRY = "أعد المحاولة"
        const val SETTINGS = "افتح الإعدادات"
        const val BACK = "رجوع"

        /**
         * The strings of the set: 12 for the nine causes, 2 while waiting, 8 that name their subject, 1 that puts
         * "could not be kept" before a cause, 4 buttons.
         */
        const val LINES_AND_BUTTONS = 27
    }
}

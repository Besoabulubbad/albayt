package app.albayt.app.shared

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import app.albayt.core.domain.AyahActions
import app.albayt.core.model.AyahKey
import app.albayt.core.model.SoughtWord
import app.albayt.core.model.StudySearch
import app.albayt.core.navigation.AccountKey
import app.albayt.core.navigation.CollectionKey
import app.albayt.core.navigation.DhikrKey
import app.albayt.core.navigation.FindingKey
import app.albayt.core.navigation.HouseAccountsKey
import app.albayt.core.navigation.HouseAirKey
import app.albayt.core.navigation.HouseKey
import app.albayt.core.navigation.HouseRequestKey
import app.albayt.core.navigation.HouseSubjectsKey
import app.albayt.core.navigation.LivePlanKey
import app.albayt.core.navigation.MoonKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.MushafSearchKey
import app.albayt.core.navigation.NoteKey
import app.albayt.core.navigation.QuranHubKey
import app.albayt.core.navigation.RecitingRequestKey
import app.albayt.core.navigation.RootNoteKey
import app.albayt.core.navigation.StudySearchKey
import app.albayt.core.realtime.RequestForm
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.CastMember
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Every page and every sheet of the app that is written on, in the real shell, on the smallest phone at the largest
 * text, with the keyboard up (docs/specs/screens/shell.md, "The keyboard"): the field in use stands above the
 * keyboard, and so does the button that keeps what is written, in sight at once in a sheet and reached by scrolling
 * on a page. And under a sheet that is written on, the page keeps its whole room.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w320dp-h568dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WrittenPagesTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private val phone = PhoneWithAKeyboard(compose)

    @After
    fun close() = phone.close()

    // ---- قُرآن

    @Test
    fun the_search_and_the_words_it_leaves_out() {
        start(study = false)
        phone.open(QuranHubKey, MushafSearchKey())
        field(SEARCH).performTextReplacement("الصبر")
        assertWritten(SEARCH)
        phone.tap("بحث متقدم")
        phone.see("صيغ الكلمة")
        assertWritten("كلمات لا تريدها في الآية", inSight = listOf("اعرض"))
    }

    @Test
    fun the_advanced_search_its_word_left_out_and_from_an_ayah_to_an_ayah() {
        start()
        phone.open(QuranHubKey, StudySearchKey())
        assertWritten("الكلمة")
        phone.open(QuranHubKey, StudySearchKey(StudySearch(SoughtWord("الصلاة")).code))
        choose("دون كلمة")
        phone.see("بتشكيلها")
        assertWritten("دون كلمة")
        phone.back()
        phone.gone("بتشكيلها")
        choose("أين")
        choose("من آية إلى آية")
        assertWritten("من", inSight = listOf("تمّ"))
        assertWritten("إلى", inSight = listOf("تمّ"))
    }

    @Test
    fun a_note() {
        start()
        phone.open(MushafKey(page = 1), NoteKey(surah = 1, fromAyah = 2, toAyah = 4))
        assertWritten("اكتب ملاحظة على هذه الآيات")
    }

    @Test
    fun a_collection_named_in_the_reader_and_the_page_under_it_as_it_was() {
        start()
        phone.open(MushafKey(page = 1))
        phone.see("من ٦٠٤")
        val spoken = hasContentDescription("الفاتحة ، الآية ٢،", substring = true)
        phone.until("the second ayah") { compose.onAllNodes(spoken).fetchSemanticsNodes().size == 1 }
        val page = words()
        assertTrue(page.isNotEmpty())
        compose.onNode(spoken).performSemanticsAction(SemanticsActions.OnClick)
        phone.tap("علامة")
        phone.tap("أضف إلى دراسة")
        phone.tap("دراسة جديدة")
        assertWritten("اسم الدراسة", inSight = listOf("أضف"))
        assertEquals(page, words(), "the Mushaf's page under the sheet")
    }

    @Test
    fun a_collection_named_on_the_shelf_and_on_its_own_page() {
        start()
        runBlocking { GlobalContext.get().get<AyahActions>().newCollection("آيات الحمد", listOf(AyahKey(1, 2))) }
        phone.open(QuranHubKey)
        phone.tap("المرجعيات")
        phone.tap("جديدة")
        assertWritten("اسم الدراسة", inSight = listOf("ابدأ"))
        assertWritten("ما الذي تريد أن تفهمه؟", inSight = listOf("ابدأ"))
        phone.back()
        phone.gone("دراسة جديدة")
        phone.tap("آيات الحمد")
        phone.tap("خيارات الدراسة")
        phone.tap("أعد التسمية")
        assertWritten("اسم الدراسة", inSight = listOf("احفظ"))
    }

    @Test
    fun a_studys_question_a_section_a_finding_and_a_note_on_a_root() {
        start()
        val study = runBlocking {
            val koin = GlobalContext.get()
            koin.get<AyahActions>().newCollection("آيات الحمد", listOf(AyahKey(1, 2)))
            koin.get<AyahActions>().studies().first().single().id
        }
        phone.open(QuranHubKey, CollectionKey(study))
        phone.tap("خيارات الدراسة")
        phone.tap("سؤال الدراسة")
        assertWritten("ما الذي تريد أن تفهمه؟", inSight = listOf("احفظ"))
        phone.back()
        phone.gone("سؤال الدراسة")
        phone.tap("خيارات الفاتحة ٢")
        phone.tap("انقل إلى قسم")
        assertWritten("اسم القسم", inSight = listOf("أضف"))
        phone.open(QuranHubKey, FindingKey(study, "one"))
        assertWritten("اكتب ما خلصت إليه ، بكلماتك.")
        phone.open(QuranHubKey, RootNoteKey("حمد"))
        assertWritten("اكتب ما وجدته عن هذا الجذر في كلام العرب")
    }

    // ---- القمر

    @Test
    fun the_city() {
        start()
        phone.open(MoonKey)
        phone.tap("اختر مدينتك لترى الشروق والغروب")
        assertWritten("ابحث عن مدينة")
    }

    // ---- ذِكر

    @Test
    fun a_lives_title() {
        start(Cast.owner)
        phone.open(DhikrKey, LivePlanKey())
        assertWritten("تلاوة المساء", reached = listOf("التالي: فحص الصوت"))
    }

    // ---- حسابي and «إدارة البيت»

    @Test
    fun the_name_people_see() {
        start(Cast.sara)
        phone.open(AccountKey)
        phone.tap("عدّل")
        assertWritten("الاسم", inSight = listOf("احفظ"))
    }

    @Test
    fun a_request_to_recite_and_its_conversation() {
        start(Cast.sara)
        phone.open(AccountKey, RecitingRequestKey)
        phone.see("اطلب أن تتلو في البيت")
        compose.onNode(hasText("ابدأ الطلب") and button).performScrollTo().performClick()
        phone.until("the four questions") { fields() == QUESTIONS }
        assertWritten(ANSWER, reached = listOf("أرسل الطلب"))
        runBlocking {
            phone.phone.requests.write(FORM)
            phone.phone.requests.send()
        }
        phone.until("the conversation") { fields() == 1 }
        assertWritten("رسالتك", reached = listOf("أرسل"))
    }

    @Test
    fun a_request_s_conversation_and_the_sentence_of_a_no() {
        val hers = phone.house.phone("hers")
        runBlocking {
            hers.signInAs(Cast.nour)
            hers.requests.begin()
            hers.requests.write(FORM)
            hers.requests.send()
        }
        start(Cast.owner)
        phone.open(HouseKey, HouseRequestKey(Cast.nour.id.value))
        phone.until("the conversation") { fields() == 1 }
        assertWritten("رسالتك", reached = listOf("أرسل"))
        compose.onNode(hasText("اعتذر") and button).performScrollTo().performClick()
        assertWritten("جملة لمن طلب ، إن شئت", inSight = listOf("اعتذر", "تراجع"))
    }

    @Test
    fun the_accounts_the_line_and_a_subject() {
        start(Cast.owner)
        phone.open(HouseKey, HouseAccountsKey)
        assertWritten("اسم ، بريد ، أو رقم حساب")
        phone.open(HouseKey, HouseAirKey)
        phone.until("the line") { fields() == 1 }
        compose.onNode(hasSetTextAction()).performScrollTo().performTextReplacement("بث جديد غدًا بعد الفجر")
        assertWritten("سطر واحد يراه الجميع في ذِكر", reached = listOf("احفظ"))
        phone.open(HouseKey, HouseSubjectsKey)
        phone.tap("أضف موضوعًا")
        assertWritten("اسم الموضوع", inSight = listOf("احفظ"))
        assertWritten("سطر يوضّحه", inSight = listOf("احفظ"))
    }

    // ---- What holds of each

    /**
     * The field that says [name] is pressed, and the keyboard comes up. The field in use stands above it, at least as
     * much of it as a finger needs; the buttons [inSight] stand above it whole, with no scrolling, and those to be
     * [reached] once the page is scrolled to them.
     */
    private fun assertWritten(name: String, inSight: List<String> = emptyList(), reached: List<String> = emptyList()) {
        phone.keyboard(0f)
        field(name).performClick()
        phone.until("«$name» in use") { phone.writing() }
        HEIGHTS.forEach(phone::keyboard)
        repeat(FRAMES) { compose.mainClock.advanceTimeByFrame() }
        compose.waitForIdle()
        val room = roomAbove()
        val used = compose.onAllNodes(isFocused() and hasSetTextAction()).onLast().fetchSemanticsNode()
        val seen = used.boundsInRoot
        val enough = minOf(used.size.height.toFloat(), A_FINGER * density())
        assertTrue(
            seen.bottom <= room.bottom + HAIR && seen.top >= room.top - HAIR && seen.height >= enough - HAIR,
            "«$name» is in sight at $seen of ${used.size}, in $room",
        )
        inSight.forEach { assertWhole(it, room, scrolled = false) }
        reached.forEach { assertWhole(it, room, scrolled = true) }
    }

    private fun assertWhole(label: String, room: Rect, scrolled: Boolean) {
        val pressed = compose.onAllNodes(hasText(label, substring = true) and button).onLast()
        if (scrolled) pressed.performScrollTo()
        val node = pressed.fetchSemanticsNode()
        val seen = node.boundsInRoot
        assertTrue(
            seen.top >= room.top - HAIR && seen.bottom <= room.bottom + HAIR && seen.height >= node.size.height - HAIR,
            "«$label» is whole above the keyboard: $seen of ${node.size}, in $room",
        )
    }

    /** A row of the advanced search, which on a phone this small is under what is first in sight. */
    private fun choose(row: String) {
        phone.see(row)
        compose.onNode(hasText(row)).performScrollTo().performClick()
    }

    private fun start(person: CastMember? = null, study: Boolean = true) {
        RuntimeEnvironment.setFontScale(LARGEST)
        phone.start(person, study)
    }

    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

    private fun fields(): Int = compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size

    private fun field(name: String) = hasSetTextAction().and(hasContentDescription(name, substring = true)).let {
        phone.until("the field «$name»") { compose.onAllNodes(it).fetchSemanticsNodes().isNotEmpty() }
        val found = compose.onAllNodes(it)
        val scrolls = compose.onAllNodes(it and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().isNotEmpty()
        found.onLast().also { field -> if (scrolls) field.performScrollTo() }
    }

    /** The screen under the status bar and over the keyboard. */
    private fun roomAbove(): Rect {
        val size = compose.onRoot().fetchSemanticsNode().size
        val bar = STATUS_BAR * density()
        return Rect(0f, bar, size.width.toFloat(), size.height - HEIGHTS.last() * density())
    }

    private fun density() = RuntimeEnvironment.getApplication().resources.displayMetrics.density

    private fun words() = PhoneWithAKeyboard.words.boxes(compose.onRoot().fetchSemanticsNode().size.width)

    private companion object {
        const val SEARCH = "ابحث ، أو اكتب سورة وآية"
        const val ANSWER = "إجابتك"
        const val QUESTIONS = 4
        const val LARGEST = 2f

        /** The keyboard of a phone this small, as it comes up. */
        val HEIGHTS = listOf(60f, 130f, 200f, 253f)
        const val FRAMES = 30

        /** The least a finger needs of a field, in dp. */
        const val A_FINGER = 44f
        const val HAIR = 1f

        val FORM = RequestForm(
            wouldRecite = "جزء عمّ ، لمن يبدأ الحفظ",
            lookingFor = "أن أتلو لمن يستمع ويتابع في مصحفه",
            recitedBefore = "في حلقة الحي ، كل أسبوع",
            suitableTimes = "مساء الجمعة والسبت ، بعد العشاء",
        )
    }
}

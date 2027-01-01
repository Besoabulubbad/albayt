package app.albayt.feature.account

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.live.Announcement
import app.albayt.core.live.AnnouncementRefusal
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.PartStep
import app.albayt.core.live.QuestionSubject
import app.albayt.core.live.SubjectId
import app.albayt.core.live.SubjectsRefusal
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import app.albayt.core.live.Role as HouseRole

/**
 * What an owner sets (design v10 O6 to O8, O4's «مفتوح له» and O5's lines of it; docs/specs/screens/account.md), laid
 * out as it is and read as an eye and a screen reader read it, state by state: what each control is and says, what a
 * press sends, what a closed page holds, and each sentence.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class OwnerSetsPagesTest {

    @get:Rule
    val compose = createComposeRule()

    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private val option = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
    private val segment = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
    private val switch = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)

    private fun saying(words: String): Int = compose.onAllNodes(hasText(words) or hasContentDescription(words))
        .fetchSemanticsNodes().size

    private fun sees(vararg words: String) = words.forEach { assertEquals(1, saying(it), "«$it» once") }

    private fun lacks(vararg words: String) = words.forEach { assertEquals(0, saying(it), "«$it» is not there") }

    // ---- O2: the rows

    @Test
    fun the_owners_page_says_each_thing_the_owner_sets_in_a_line() {
        var state by mutableStateOf(
            HouseUiState(
                accounts = AccountsCount.Known(3),
                parts = listOf(PartShown(study, OpenFor.People, 2)),
                subjects = 2,
                announced = true,
            ),
        )
        val sent = mutableListOf<HouseIntent>()
        compose.setContent { AppTheme { HouseScreen(state, { sent += it }) } }
        compose.onNode(hasText("ما هو مفتوح") and button).assert(hasText("دراسة لأشخاص")).performClick()
        compose.onNode(hasText("مواضيع الأسئلة") and button).assert(hasText("موضوعان")).performClick()
        compose.onNode(hasText("محطات الإذاعة") and button).assert(hasText("محطة واحدة")).performClick()
        compose.onNode(hasText("سطر الإعلان") and button).assert(hasText("ظاهر الآن")).performClick()
        val opened = listOf(HouseIntent.OpenParts, HouseIntent.OpenSubjects, HouseIntent.OpenAir, HouseIntent.OpenAir)
        assertEquals<List<HouseIntent>>(opened, sent)
        state = state.copy(
            parts = listOf(PartShown(study, OpenFor.Nobody, 0)),
            subjects = 6,
            announced = false,
        )
        compose.waitForIdle()
        sees("دراسة مغلقة", "٦ مواضيع", "متوقف")
        // Nothing known: the lines keep their room, and say so only once it could not be asked.
        state = HouseUiState(accounts = AccountsCount.Known(3))
        compose.waitForIdle()
        lacks("لم يُعرف بعد", "متوقف")
        state = state.copy(unasked = true)
        compose.waitForIdle()
        assertEquals(3, saying("لم يُعرف بعد"))
    }

    // ---- O6

    @Test
    fun a_part_is_one_choice_of_three_with_whom_it_is_open_for_and_what_waits() {
        var state by mutableStateOf(parts(OpenFor.Everyone))
        val sent = mutableListOf<PartsIntent>()
        compose.setContent { AppTheme { PartsScreen(state, { sent += it }) } }
        sees(
            "دراسة",
            "في قُرآن",
            "قسم «دراسة» في النسخ المبكرة وحدها الآن. ما تختاره هنا يعمل فيها ، ويبقى يوم يصل إلى الجميع.",
        )
        sees("«لأشخاص» يحتاج دخولهم بحساب. دون اتصال يبقى التطبيق على آخر ما عرفه.")
        compose.onNode(hasText("للجميع") and segment).assertIsSelected()
        listOf("مغلق", "لأشخاص", "للجميع").forEach { word ->
            compose.onNode(hasText(word) and segment).performClick()
        }
        assertEquals<List<PartsIntent>>(OpenFor.entries.map { PartsIntent.Open(study, it) }, sent)

        sent.clear()
        state = parts(OpenFor.People, people = 4)
        compose.waitForIdle()
        lacks("في قُرآن")
        val change = compose.onNode(hasText("٤ أشخاص ، غيّرهم") and button)
        // 44 to see and 48 to touch, as every button of the design system.
        val touch = change.fetchSemanticsNode()
        assertTrue(touch.touchBoundsInRoot.height >= touch.layoutInfo.density.run { TARGET.toPx() }, "a whole target")
        change.performClick()
        assertEquals<List<PartsIntent>>(listOf(PartsIntent.OpenPeople(study)), sent)
        for ((people, words) in mapOf(
            0 to "لا أحد بعد ، اخترهم",
            1 to "شخص واحد ، غيّره",
            2 to "شخصان ، غيّرهما",
            11 to "١١ شخصًا ، غيّرهم",
        )) {
            state = parts(OpenFor.People, people)
            compose.waitForIdle()
            sees(words)
        }
    }

    @Test
    fun what_became_of_a_choice_is_said_in_its_card() {
        var state by mutableStateOf(parts(OpenFor.Nobody).copy(said = PartSaid.Saving(study)))
        val sent = mutableListOf<PartsIntent>()
        compose.setContent { AppTheme { PartsScreen(state, { sent += it }, reducedMotion = true) } }
        sees("جارٍ الحفظ")
        state = state.copy(said = PartSaid.Failed(study, Problem.of(Cause.Offline)))
        compose.waitForIdle()
        lacks("جارٍ الحفظ")
        sees("تعذّر الحفظ ، لا اتصال الآن.")
        compose.onNode(hasText("أعد المحاولة") and button).performClick()
        assertEquals<List<PartsIntent>>(listOf(PartsIntent.RetryChange), sent)
        for ((why, words) in mapOf(
            HouseRefusal.NoSuchPart to "لم يعد هذا القسم في القائمة.",
            HouseRefusal.OpenForEveryone to "القسم مفتوح للجميع الآن ، ولا يُختار له أحد.",
            HouseRefusal.NoSuchPerson to "لم يعد هذا الحساب موجودًا.",
        )) {
            state = state.copy(said = PartSaid.Refused(study, why))
            compose.waitForIdle()
            sees(words)
        }
    }

    @Test
    fun the_question_says_what_the_choice_takes_and_from_whom() {
        var state by mutableStateOf(parts(OpenFor.Everyone))
        val sent = mutableListOf<PartsIntent>()
        compose.setContent { AppTheme { PartsScreen(state, { sent += it }, reducedMotion = true) } }
        fun asks(from: OpenFor, to: OpenFor, vararg words: String) {
            val shown = parts(from, people = if (from == OpenFor.People) 3 else 0)
            state = shown.copy(question = PartQuestion(shown.parts.single(), to))
            compose.waitForIdle()
            sees(*words)
        }
        asks(OpenFor.Everyone, OpenFor.Nobody, "تغلق قسم «دراسة»؟", "يُغلق عن الجميع.", "أغلق القسم", "تراجع")
        asks(
            OpenFor.Everyone,
            OpenFor.People,
            "تجعل قسم «دراسة» لأشخاص؟",
            "يُغلق عن الجميع ، إلا من تفتحه لهم من صفحات حساباتهم.",
            "اجعله لأشخاص",
        )
        asks(
            OpenFor.People,
            OpenFor.Nobody,
            "يُغلق عن كل من فُتح لهم ، وتُمحى قائمتهم. ولفتحه لهم من جديد يُختارون واحدًا واحدًا.",
        )
        asks(
            OpenFor.People,
            OpenFor.Everyone,
            "تفتح قسم «دراسة» للجميع؟",
            "يُفتح للجميع ، وتُمحى قائمة من فُتح لهم. والعودة إلى «لأشخاص» تبدأ بقائمة فارغة.",
        )
        compose.onNode(hasText("افتحه للجميع") and button).performClick()
        compose.onNode(hasText("تراجع") and button).performClick()
        assertEquals<List<PartsIntent>>(listOf(PartsIntent.Answer(true), PartsIntent.Answer(false)), sent)
        state = state.copy(question = state.question?.copy(busy = true))
        compose.waitForIdle()
        listOf("افتحه للجميع", "تراجع").forEach { compose.onNode(hasText(it) and button).assertIsNotEnabled() }
        state = state.copy(question = state.question?.copy(busy = false, failed = Problem.of(Cause.Service)))
        compose.waitForIdle()
        compose.onNode(hasText("أعد المحاولة") and button).assertIsEnabled()
    }

    @Test
    fun the_people_of_a_part_are_rows_and_a_part_that_is_not_for_people_says_what_it_is_now() {
        val sara = PersonLine(
            "33091248",
            PersonName.Chosen("سارة"),
            null,
            HouseRole.Member,
            "سارة الأمل",
            PersonEmail.Hidden,
            opens = true,
        )
        var state by mutableStateOf(
            ChosenUiState(fetching = Fetching.Done, part = study, to = OpenFor.People, people = listOf(sara)),
        )
        val sent = mutableListOf<ChosenIntent>()
        compose.setContent { AppTheme { ChosenScreen(state, { sent += it }) } }
        sees("دراسة ، لأشخاص", "يُفتح القسم لكل حساب ويُغلق عنه من صفحته.")
        compose.onNode(hasText("سارة") and button).assert(hasText("سارة الأمل")).performClick()
        compose.onNode(hasText("اختر من الحسابات") and button).performClick()
        assertEquals<List<ChosenIntent>>(listOf(ChosenIntent.Open("33091248"), ChosenIntent.OpenAccounts), sent)
        state = state.copy(people = emptyList())
        compose.waitForIdle()
        sees("لا أحد بعد", "اختر من الحسابات")
        for ((to, words) in mapOf(OpenFor.Everyone to "القسم مفتوح للجميع الآن", OpenFor.Nobody to "القسم مغلق الآن")) {
            state = state.copy(to = to)
            compose.waitForIdle()
            sees(words, "تُختار الحسابات حين يكون القسم لأشخاص.")
            lacks("اختر من الحسابات")
        }
    }

    // ---- O4, «مفتوح له»

    @Test
    fun a_persons_page_has_a_switch_for_each_part_and_none_for_one_open_for_everyone() {
        var state by mutableStateOf(person(OpenFor.Nobody, theirs = false))
        val sent = mutableListOf<PersonIntent>()
        compose.setContent { AppTheme { PersonScreen(state, { sent += it }) } }
        sees("مفتوح لهذا الحساب", "مغلقة ، وفتحها هنا لهذا الحساب وحده")
        compose.onNode(hasText("دراسة") and switch).performScrollTo().assert(hasStateDescription("مغلق")).performClick()
        state = person(OpenFor.People, theirs = true)
        compose.waitForIdle()
        compose.onNode(hasText("دراسة") and switch).assertHeightIsAtLeast(TARGET).performClick()
        assertEquals<List<PersonIntent>>(
            listOf(PersonIntent.SwitchPart(study, open = true), PersonIntent.SwitchPart(study, open = false)),
            sent,
        )
        state = person(OpenFor.Everyone, theirs = true)
        compose.waitForIdle()
        sees("مفتوحة للجميع")
        assertEquals(0, compose.onAllNodes(switch).fetchSemanticsNodes().size)
        // A «مشرف أول» is given no part, and sees nothing of them.
        state = state.copy(parts = emptyList())
        compose.waitForIdle()
        lacks("مفتوح لهذا الحساب", "دراسة")
    }

    // ---- O5, the lines of a part

    @Test
    fun the_record_says_what_was_done_to_a_part_by_whom_and_for_whom() {
        val at = ChangeTime(LocalDate(2026, 12, 26), LocalTime(9, 12), LocalDate(2026, 12, 26))
        val by = PersonName.Chosen("ليلى")
        val of = PersonName.Chosen("أبو يوسف")
        val lines = mapOf(
            RecordPart(by, study, PartStep.Closed, null, at) to "أُغلق قسم «دراسة»",
            RecordPart(by, study, PartStep.ForPeople, null, at) to "صار قسم «دراسة» لأشخاص",
            RecordPart(by, study, PartStep.ForEveryone, null, at) to "فُتح قسم «دراسة» للجميع",
            RecordPart(by, study, PartStep.OpenedForOne, of, at) to "فُتح قسم «دراسة» لحساب: \u2068أبو يوسف\u2069",
            RecordPart(by, study, PartStep.ClosedForOne, PersonName.Deleted, at) to
                "أُغلق قسم «دراسة» عن حساب: \u2068حساب محذوف\u2069",
            RecordPart(by, null, PartStep.Closed, null, at) to "أُغلق قسم «لا يعرفه هذا الإصدار»",
        )
        compose.setContent { AppTheme { RecordScreen(RecordUiState(entries = lines.keys.toList()), {}) } }
        for (words in lines.values) {
            compose.onNode(hasText(words)).assert(hasText("من قِبل: \u2068ليلى\u2069 ، اليوم ، ٩:١٢ ص"))
        }
    }

    // ---- O7

    @Test
    fun a_subject_has_its_place_and_its_pen_each_said_with_its_name_and_six_have_no_plus() {
        var state by mutableStateOf(subjects(2))
        val sent = mutableListOf<SubjectsIntent>()
        compose.setContent { AppTheme { SubjectsScreen(state, { sent += it }) } }
        sees("يختار السائل واحدًا منها حين يسأل عن آية.", "من موضوعين إلى ستة. التغيير يظهر في البث القادم.")
        sees("السؤال عن آية في البث يأتي في إصدار قادم.")
        for (mark in listOf("غيّر مكان: موضوع ١", "عدّل: موضوع ٢", "أضف موضوعًا")) {
            compose.onNode(hasContentDescription(mark) and button)
                .assertHeightIsAtLeast(TARGET).assertWidthIsAtLeast(TARGET).performClick()
        }
        assertEquals(
            listOf(SubjectsIntent.Move(SubjectId("1")), SubjectsIntent.Edit(SubjectId("2")), SubjectsIntent.Add),
            sent,
        )
        state = subjects(6)
        compose.waitForIdle()
        lacks("أضف موضوعًا")
    }

    @Test
    fun the_writing_sheet_saves_only_what_the_rules_would_take_and_says_why_a_subject_may_not_go() {
        val read = subjects(3).subjects
        var sheet by mutableStateOf<SubjectSheet?>(SubjectSheet.Write(read, id = null))
        val sent = mutableListOf<SubjectsIntent>()
        compose.setContent {
            AppTheme { SubjectsScreen(subjects(3).copy(sheet = sheet), { sent += it }, reducedMotion = true) }
        }
        compose.waitForIdle()
        sees("موضوع جديد", "حتى ٢٤ حرفًا.", "حتى ٤٨ حرفًا ، ويجوز تركه فارغًا.")
        compose.onNode(hasText("احفظ") and button).assertIsNotEnabled()
        lacks("احذف الموضوع")
        compose.onNode(hasSetTextAction() and hasContentDescription("اسم الموضوع")).performTextReplacement("تدبّر")
        assertEquals<List<SubjectsIntent>>(listOf(SubjectsIntent.Name("تدبّر")), sent)

        sheet = SubjectSheet.Write(read, id = SubjectId("1"), name = "غيره", about = "")
        compose.waitForIdle()
        compose.onNode(hasText("احفظ") and button).assertIsEnabled().performClick()
        compose.onNode(hasText("احذف الموضوع") and button).performClick()
        assertEquals(listOf(SubjectsIntent.Confirm, SubjectsIntent.AskRemove), sent.takeLast(2))
        sheet = SubjectSheet.Write(read.take(2), id = SubjectId("1"), name = "غيره", about = "")
        compose.waitForIdle()
        lacks("احذف الموضوع")
        sees("لا يُحذف الآن: أقل ما يكون موضوعان.")

        for ((why, words) in mapOf(
            SubjectsRefusal.SameNameTwice to "في القائمة موضوع بهذا الاسم.",
            SubjectsRefusal.ChangedElsewhere to
                "تغيّرت المواضيع من حساب آخر ، ولم يُحفظ شيء. «احفظ» يحفظ ما كُتب هنا مع المواضيع كما هي الآن.",
            SubjectsRefusal.TooMany to "أكثر ما يكون ستة مواضيع.",
            SubjectsRefusal.TooFew to "أقل ما يكون موضوعان.",
        )) {
            sheet = SubjectSheet.Write(read, SubjectId("1"), "غيره", "", refused = why)
            compose.waitForIdle()
            sees(words)
        }
    }

    @Test
    fun a_place_is_one_press_and_the_removal_is_asked_about() {
        val read = subjects(3).subjects
        var sheet by mutableStateOf<SubjectSheet?>(SubjectSheet.Move(read, read[1]))
        val sent = mutableListOf<SubjectsIntent>()
        compose.setContent {
            AppTheme { SubjectsScreen(subjects(3).copy(sheet = sheet), { sent += it }, reducedMotion = true) }
        }
        compose.waitForIdle()
        assertEquals(3, compose.onAllNodes(option).fetchSemanticsNodes().size, "a place for each subject there is")
        compose.onNode(hasText("الثاني") and option).assertIsSelected().assert(hasText("موضوع ٢"))
        compose.onNode(hasText("الثالث") and option).assertHeightIsAtLeast(TARGET).performClick()
        assertEquals<List<SubjectsIntent>>(listOf(SubjectsIntent.To(2)), sent)

        sheet = SubjectSheet.Remove(read, read[1])
        compose.waitForIdle()
        sees("تحذف الموضوع: \u2068موضوع ٢\u2069؟", "لا يظهر في البث القادم. والبث الجاري يبقى على مواضيعه.")
        compose.onNode(hasText("احذف الموضوع") and button).performClick()
        compose.onNode(hasText("تراجع") and button).performClick()
        assertEquals(listOf(SubjectsIntent.Confirm, SubjectsIntent.Close), sent.takeLast(2))
        sheet = SubjectSheet.Remove(read, read[1], saving = true)
        compose.waitForIdle()
        listOf("احذف الموضوع", "تراجع").forEach { compose.onNode(hasText(it) and button).assertIsNotEnabled() }
    }

    // ---- O8

    @Test
    fun a_line_that_is_shown_is_sent_after_one_question_and_then_says_it_was() {
        var state by mutableStateOf(air("سطر", shown = true))
        val sent = mutableListOf<AirIntent>()
        compose.setContent { AppTheme { AirScreen(state, { sent += it }, reducedMotion = true) } }
        compose.onNode(hasText("أرسله إشعارًا") and button).performScrollTo().performClick()
        assertEquals(listOf<AirIntent>(AirIntent.Tell), sent)
        state = state.copy(asking = true)
        compose.waitForIdle()
        compose.onNode(hasText("تراجع") and button).performClick()
        compose.onNode(hasText("أرسله") and button).performClick()
        assertEquals(listOf(AirIntent.CloseTelling, AirIntent.TellNow), sent.takeLast(2))
        state = state.copy(asking = false, telling = true)
        compose.waitForIdle()
        compose.onNode(hasText("أرسله إشعارًا") and button).assertIsNotEnabled()
        state = air("سطر", shown = true).let { it.copy(kept = it.kept?.copy(told = true)) }
        compose.waitForIdle()
        lacks("أرسله إشعارًا")
        compose.onNode(hasText("أُرسل هذا السطر إشعارًا.")).performScrollTo()

        // Where the service says when, so does the page.
        val (first, second) = LocalDate(2027, 1, 1) to LocalDate(2027, 1, 2)
        val at = LocalTime(9, 41)
        state = state.copy(lastSent = ChangeTime(first, at, first))
        compose.waitForIdle()
        compose.onNode(hasText("أُرسل هذا السطر إشعارًا ، اليوم ٩:٤١ ص.")).performScrollTo()

        // Another line within the day: the press is there, off, and under it from when it is not.
        for ((today, said) in mapOf(
            first to "أُرسل إشعار اليوم. يُرسل التالي بعد ٩:٤١ ص غدًا.",
            second to "أُرسل إشعار أمس. يُرسل التالي بعد ٩:٤١ ص اليوم.",
        )) {
            state = air("غيره", shown = true)
                .copy(lastSent = ChangeTime(first, at, today), nextFrom = ChangeTime(second, at, today))
            compose.waitForIdle()
            compose.onNode(hasText(said)).performScrollTo()
            compose.onNode(hasText("أرسله إشعارًا") and button).assertIsNotEnabled()
        }
    }

    @Test
    fun the_radio_is_one_station_with_nothing_to_press_and_the_line_says_whom_it_reaches() {
        var state by mutableStateOf(air(""))
        val sent = mutableListOf<AirIntent>()
        compose.setContent { AppTheme { AirScreen(state, { sent += it }) } }
        sees("محطات الإذاعة", "سطر الإعلان", "تأتي المحطات مع إصدارات البيت ، فلا تُضاف من هنا ولا تُوقف.")
        val station = compose.onNode(hasText("علي جابر"), useUnmergedTree = true).fetchSemanticsNode()
        assertEquals(null, station.config.getOrNull(SemanticsActions.OnClick))
        lacks("أضف", "احفظ", "أرسله إشعارًا")
        sees("يراه في ذِكر من دخل بحسابه ، حين يفتح البيت أو يعود إليه. ولا يصل إشعارًا إلا بزر الإرسال.")
        sees("حتى ٨٠ حرفًا ، بلا روابط.", "٠ / ٨٠")
        compose.onNode(hasText("أظهر السطر") and switch).assert(hasStateDescription("مغلق")).performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("سطر")
        assertEquals(listOf(AirIntent.Show(true), AirIntent.Typed("سطر")), sent)

        state = state.copy(text = "سطر")
        compose.waitForIdle()
        compose.onNode(hasText("احفظ") and button).performScrollTo().assertIsEnabled().performClick()
        compose.onNode(hasSetTextAction()).performScrollTo().performClick()
        compose.onNode(hasSetTextAction()).performImeAction()
        assertEquals(listOf(AirIntent.Save, AirIntent.Save), sent.takeLast(2), "the button, and the keyboard's own key")
        state = state.copy(text = "albayt.app")
        compose.waitForIdle()
        sees("الروابط لا تُقبل هنا.")
        compose.onNode(hasText("احفظ") and button).assertIsNotEnabled()
        val field = compose.onNode(hasSetTextAction()).fetchSemanticsNode()
        assertNotNull(field.config.getOrNull(SemanticsProperties.Error), "a screen reader is told the field is wrong")
        state = air("").copy(refused = AnnouncementRefusal.NothingToShow)
        compose.waitForIdle()
        sees("لا كلمات تظهر. اكتب السطر أولًا.")
    }

    // ---- What every one of them says where the service was not asked, or the page is not this person's

    @Test
    fun each_page_says_why_it_has_nothing_and_that_what_it_has_is_what_was_last_known() {
        var page by mutableStateOf(0)
        var known by mutableStateOf(false)
        val retries = mutableListOf<Int>()
        val offline = Fetching.Failed(Problem.of(Cause.Offline))
        compose.setContent {
            AppTheme {
                val parts = if (known) parts(OpenFor.Everyone) else PartsUiState()
                val subjects = if (known) subjects(2) else SubjectsUiState()
                val air = if (known) air("سطر") else AirUiState()
                when (page) {
                    0 -> PartsScreen(parts.copy(fetching = offline), { retries += 0 })
                    1 -> SubjectsScreen(subjects.copy(fetching = offline), { retries += 1 })
                    2 -> AirScreen(air.copy(fetching = offline), { retries += 2 })
                    else -> ChosenScreen(
                        ChosenUiState(null, offline, study, OpenFor.People, emptyList<PersonLine>().takeIf { known }),
                        { retries += 3 },
                    )
                }
            }
        }
        for (shown in 0..3) {
            page = shown
            known = false
            compose.waitForIdle()
            sees("تعذّر عرض هذه الصفحة")
            compose.onNode(hasText("أعد المحاولة") and button).performClick()
            known = true
            compose.waitForIdle()
            lacks("تعذّر عرض هذه الصفحة")
            sees("لا اتصال الآن. هذا آخر ما عُرف.")
        }
        assertEquals(listOf(0, 1, 2, 3), retries)
    }

    @Test
    fun a_closed_page_holds_the_rules_reason_and_the_way_back_and_nothing_else() {
        var page by mutableStateOf(0)
        val closed = HouseRefusal.NotForYourRole
        compose.setContent {
            AppTheme {
                when (page) {
                    0 -> PartsScreen(parts(OpenFor.Everyone).copy(closed = closed), {})
                    1 -> SubjectsScreen(
                        subjects(2).copy(closed = closed, sheet = SubjectSheet.Write(emptyList(), null)),
                        {},
                    )
                    2 -> AirScreen(air("سطر سري", shown = true).copy(closed = closed), {})
                    else -> ChosenScreen(ChosenUiState(closed = closed, part = study, people = emptyList()), {})
                }
            }
        }
        for (shown in 0..3) {
            page = shown
            compose.waitForIdle()
            sees("ليس لك دور يفتح هذه الصفحة.")
            lacks("مغلق", "للجميع", "موضوع ١", "أضف موضوعًا", "موضوع جديد")
            lacks("سطر سري", "أظهر السطر", "علي جابر", "اختر من الحسابات")
        }
    }

    private companion object {
        val TARGET = 48.dp
        val study = AppPart.Study

        fun parts(to: OpenFor, people: Int = 0) =
            PartsUiState(fetching = Fetching.Done, parts = listOf(PartShown(study, to, people)))

        fun subjects(count: Int) = SubjectsUiState(
            fetching = Fetching.Done,
            subjects = (1..count).map { QuestionSubject(SubjectId("$it"), "موضوع ${'٠' + it}", "") },
        )

        fun air(line: String, shown: Boolean = false) =
            AirUiState(fetching = Fetching.Done, kept = Announcement(line, shown), text = line)

        fun person(to: OpenFor, theirs: Boolean) = PersonUiState(
            body = PersonBody.Shown(
                PersonShown(
                    name = PersonName.Chosen("خالد"),
                    picture = null,
                    role = HouseRole.Moderator,
                    fullName = "خالد العمر",
                    email = PersonEmail.Hidden,
                    number = "33091248",
                    since = LocalDate(2026, 3, 14),
                    choices = roleChoices,
                ),
            ),
            parts = listOf(PersonPart(study, to, theirs)),
        )
    }
}

package app.albayt.feature.account

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.domain.Look
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.RoleRefusal
import app.albayt.core.platform.AppVersion
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import app.albayt.core.live.Role as HouseRole

/**
 * The pages of «إدارة البيت» (design v10 O1 to O5; docs/specs/screens/account.md), laid out as they are and read as
 * an eye and a screen reader read them: who has the row on top of الإعدادات, what a closed page holds, what a
 * «مشرف أول» is shown of a person, the roles as one choice, the question's words, the line with «تراجع» and its five
 * seconds, every refusal's own sentence, and the record's sentences, which hold for anyone.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class HousePagesTest {

    @get:Rule
    val compose = createComposeRule()

    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private val option = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)

    private fun saying(words: String, whole: Boolean = true): Int = compose.onAllNodes(
        hasText(words, substring = !whole) or hasContentDescription(words, substring = !whole),
    ).fetchSemanticsNodes().size

    /** A name as a sentence holds it: set apart from the words around it. */
    private fun isolated(name: String): String = "⁨$name⁩"

    // ---- O1: the row on top of الإعدادات

    @Test
    fun the_settings_have_the_row_on_top_for_an_owner_and_a_senior_moderator_and_for_nobody_else() {
        val sent = mutableListOf<SettingsIntent>()
        val read = SettingsUiState(Look(), UpdateRow(AppVersion(1000, "1.0"), selfUpdating = true), signedIn = true)
        var state by mutableStateOf(read)
        compose.setContent { AppTheme { SettingsScreen(state, { sent += it }) } }
        compose.waitForIdle()
        // A member, a «مشرف», a «قارئ», a visitor, and every published build.
        listOf("إدارة البيت", "الأدوار").forEach { assertEquals(0, saying(it), "«$it» with no role that has it") }

        state = read.copy(house = HouseWay.Owner)
        compose.waitForIdle()
        val row = compose.onNode(hasText("إدارة البيت") and button)
        row.assert(hasText("الأدوار ، ما هو مفتوح ، الإذاعة")).assertHeightIsAtLeast(TARGET)
        val top = row.fetchSemanticsNode().boundsInRoot
        val next = compose.onNode(hasText("المظهر") and button).fetchSemanticsNode().boundsInRoot
        assertEquals(true, top.bottom <= next.top, "it stands on top: $top, $next")
        row.performClick()

        state = read.copy(house = HouseWay.Roles)
        compose.waitForIdle()
        assertEquals(0, saying("إدارة البيت"), "a «مشرف أول» never sees the owner's page")
        compose.onNode(hasText("الأدوار") and button).assert(hasText("دور المشرف ، ودور القارئ")).performClick()
        assertEquals(listOf<SettingsIntent>(SettingsIntent.OpenHouse, SettingsIntent.OpenHouse), sent)
    }

    // ---- A page that is not this person's to see

    @Test
    fun a_closed_page_holds_the_rules_reason_and_the_way_back_and_nothing_of_anyone() {
        var closed by mutableStateOf(HouseRefusal.NotForYourRole)
        var page by mutableStateOf(0)
        val backs = mutableListOf<Int>()
        compose.setContent {
            AppTheme {
                when (page) {
                    0 -> HouseScreen(HouseUiState(closed, AccountsCount.Known(12)), { backs += 0 })
                    1 -> AccountsScreen(AccountsUiState(closed, browses = true, people = found), { backs += 1 })
                    2 -> PersonScreen(PersonUiState(closed, PersonBody.Shown(khalid)), { backs += 2 })
                    else -> RecordScreen(RecordUiState(closed, listOf(given)), { backs += 3 })
                }
            }
        }
        val nothing = listOf(
            "الحسابات والأدوار", "١٢ حسابًا", "سجل التغييرات ", "خالد", "خالد العمر", "khalid@example.org", "الدور",
            "عضو", "الكل", "اسم ، بريد ، أو رقم حساب",
        )
        for (shown in 0..3) {
            page = shown
            for (why in listOf(HouseRefusal.NotForYourRole, HouseRefusal.NeedsAccount)) {
                closed = why
                compose.waitForIdle()
                val words = if (why == HouseRefusal.NeedsAccount) NEEDS_ACCOUNT else NOT_YOUR_ROLE
                assertEquals(1, saying(words), "page $shown says why, once")
                nothing.forEach { assertEquals(0, saying(it), "page $shown, closed, shows «$it»") }
                assertEquals(0, saying("@", whole = false), "page $shown, closed, shows an address")
            }
            compose.onNode(hasText("رجوع") and button).performClick()
        }
        assertEquals(listOf(0, 1, 2, 3), backs, "the way back, on each")
    }

    // ---- O3 and O3b

    @Test
    fun an_owner_is_shown_emails_and_a_senior_moderator_none_and_a_row_that_leads_nowhere_is_no_button() {
        var state by mutableStateOf(AccountsUiState(browses = true, people = found))
        val sent = mutableListOf<AccountsIntent>()
        compose.setContent { AppTheme { AccountsScreen(state, { sent += it }) } }
        compose.waitForIdle()
        // For an owner: the list's title, its chips, the address, and a hidden one said with the account's number.
        listOf(
            "الحسابات",
            "الكل",
            "مشرفون عامّون",
            "مشرفون",
            "قرّاء",
            "أعضاء",
        ).forEach { assertEquals(1, saying(it), it) }
        compose.onNode(hasText("خالد") and button).assert(hasText("خالد العمر")).assert(hasText("khalid@example.org"))
        compose.onNode(hasText("ليلى") and button).assert(hasText("بريد مخفي ، ٤٨٢١٧٧٣٠"))
        compose.onNode(hasText("خالد") and button).assertHeightIsAtLeast(ACCOUNT_ROW).performClick()
        assertEquals(listOf<AccountsIntent>(AccountsIntent.Open("33091248")), sent)

        // For a «مشرف أول»: another title, the line that says what finds a person, no chip and no email.
        val asSenior = found.all.map { it.copy(email = PersonEmail.NotShown) }
        state = AccountsUiState(words = "ا", people = People.Found(asSenior + owner))
        compose.waitForIdle()
        assertEquals(1, saying("الأدوار"))
        assertEquals(1, saying("ابحث بالاسم أو رقم الحساب ، أو البريد كاملًا."))
        listOf("الحسابات", "الكل", "مشرفون عامّون").forEach { assertEquals(0, saying(it), it) }
        assertEquals(0, saying("@", whole = false), "no address")
        assertEquals(0, saying("بريد مخفي", whole = false), "and nothing says that one is hidden")
        compose.onNode(hasText("خالد") and button).assert(hasText("خالد العمر"))
        // An owner, found: said with the role's tag and the full name, and not to be opened.
        assertEquals(0, compose.onAllNodes(hasText("فاطمة") and button).fetchSemanticsNodes().size)
        compose.onNodeWithText("فاطمة").assert(hasText("مشرف عام")).assert(hasText("فاطمة الزهراء")).performClick()
        assertEquals(1, sent.size, "a press on it asks for nothing")
    }

    @Test
    fun a_search_that_found_nobody_and_a_chip_with_nobody_under_it_say_so() {
        var state by mutableStateOf(AccountsUiState(browses = true, words = "x", people = People.Found(emptyList())))
        compose.setContent { AppTheme { AccountsScreen(state, {}) } }
        compose.waitForIdle()
        assertEquals(1, saying("لم نجد أحدًا"))
        assertEquals(1, saying("ابحث بالاسم أو رقم الحساب ، أو البريد كاملًا."))

        state = AccountsUiState(browses = true, filter = RoleFilter.Reciters, people = found)
        compose.waitForIdle()
        assertEquals(1, saying("لا أحد"))
        assertEquals(0, saying("لم نجد أحدًا"))
        assertEquals(0, saying("خالد"))
    }

    // ---- O4, O4b, O4c

    @Test
    fun the_roles_are_one_choice_among_those_given_with_the_one_held_marked() {
        var state by mutableStateOf(PersonUiState(body = PersonBody.Shown(khalid)))
        val sent = mutableListOf<PersonIntent>()
        compose.setContent { AppTheme { PersonScreen(state, { sent += it }) } }
        compose.waitForIdle()
        assertEquals(4, compose.onAllNodes(option).fetchSemanticsNodes().size, "an owner may give any of the four")
        compose.onNode(option and isSelected()).assert(hasText("مشرف")).assert(hasText("يشرف داخل البث ، ويقرأ الآراء"))
        compose.onNode(option and hasText("قارئ")).assertHeightIsAtLeast(TARGET).performClick()
        assertEquals(listOf<PersonIntent>(PersonIntent.Choose(HouseRole.Reciter)), sent)
        // The head: the full name, the address, and the number with since when.
        assertEquals(1, saying("خالد العمر"))
        assertEquals(1, saying("khalid@example.org"))
        assertEquals(1, saying("رقم الحساب ٣٣٠٩١٢٤٨ ، منذ مارس ٢٠٢٦"))

        // A «مشرف أول»: three, and no address.
        val three = khalid.copy(email = PersonEmail.NotShown, choices = roleChoices - HouseRole.SeniorModerator)
        state = PersonUiState(body = PersonBody.Shown(three))
        compose.waitForIdle()
        assertEquals(3, compose.onAllNodes(option).fetchSemanticsNodes().size)
        assertEquals(0, saying("مشرف أول"))
        assertEquals(0, saying("@", whole = false))

        // While a role is on its way no option answers a press.
        state = state.copy(saving = true)
        compose.waitForIdle()
        assertEquals(1, saying("جارٍ الحفظ"))
        compose.onNode(option and hasText("قارئ")).performClick()
        assertEquals(1, sent.size)
    }

    @Test
    fun the_question_names_the_role_and_the_person_as_they_wrote_their_name_and_speaks_of_the_account() {
        val asked = khalid.copy(name = PersonName.Chosen("أبو يوسف"))
        var question by mutableStateOf(RoleQuestion(HouseRole.Moderator, HouseRole.Member))
        val sent = mutableListOf<PersonIntent>()
        compose.setContent {
            AppTheme {
                PersonScreen(
                    PersonUiState(body = PersonBody.Shown(asked), question = question),
                    { sent += it },
                )
            }
        }
        compose.waitForIdle()
        // The name stands after a colon, in no grammatical case: «أبو يوسف», never «أبي يوسف».
        assertEquals(1, saying("تزيل دور المشرف عن: ${isolated("أبو يوسف")}؟"))
        assertEquals(0, saying("أبي يوسف", whole = false))
        assertEquals(1, saying("تزول عن هذا الحساب أدوات المشرف فورًا ، حتى في بث يجري الآن. ويبقى الحساب بلا دور."))
        compose.onNode(hasText("أزل دور المشرف") and button).performClick()
        compose.onNode(hasText("تراجع") and button).performClick()
        assertEquals(listOf<PersonIntent>(PersonIntent.Answer(take = true), PersonIntent.Answer(take = false)), sent)

        val words = mapOf(
            RoleQuestion(HouseRole.Moderator, HouseRole.Reciter) to
                "تزول عن هذا الحساب أدوات المشرف فورًا ، حتى في بث يجري الآن. ويصير للحساب دور القارئ.",
            RoleQuestion(HouseRole.Reciter, HouseRole.Member) to
                "يزول عن هذا الحساب بدء البث وإدارته فورًا ، حتى في بث يجري الآن. ويبقى الحساب بلا دور.",
            RoleQuestion(HouseRole.Reciter, HouseRole.SeniorModerator) to
                "يزول عن هذا الحساب بدء البث وإدارته فورًا ، حتى في بث يجري الآن. ويصير للحساب دور المشرف الأول.",
            RoleQuestion(HouseRole.SeniorModerator, HouseRole.Moderator) to
                "يزول عن هذا الحساب إعطاء الأدوار وإزالتها فورًا. ويصير للحساب دور المشرف.",
            RoleQuestion(HouseRole.SeniorModerator, HouseRole.Member) to
                "يزول عن هذا الحساب إعطاء الأدوار وأدوات المشرف فورًا ، حتى في بث يجري الآن. ويبقى الحساب بلا دور.",
            RoleQuestion(HouseRole.Owner, HouseRole.Member) to
                "يزول عن هذا الحساب كل ما للمشرف العام فورًا ، حتى في بث يجري الآن ، ويبقى بلا دور. " +
                "والإشراف العام لا يُعطى إلا من الخادم.",
        )
        val titles = mapOf(
            HouseRole.Moderator to "دور المشرف",
            HouseRole.Reciter to "دور القارئ",
            HouseRole.SeniorModerator to "دور المشرف الأول",
            HouseRole.Owner to "الإشراف العام",
        )
        for ((asking, said) in words) {
            question = asking
            compose.waitForIdle()
            val role = titles.getValue(asking.from)
            assertEquals(1, saying("تزيل $role عن: ${isolated("أبو يوسف")}؟"), "$asking")
            assertEquals(1, saying(said), "$asking")
            assertEquals(1, compose.onAllNodes(hasText("أزل $role") and button).fetchSemanticsNodes().size, "$asking")
        }
    }

    @Test
    fun a_role_given_is_said_for_five_seconds_with_the_way_to_undo_it() {
        val sent = mutableListOf<PersonIntent>()
        val given = PersonUiState(
            body = PersonBody.Shown(khalid.copy(role = HouseRole.Reciter)),
            given = RoleGiven(HouseRole.Reciter, before = HouseRole.Member),
        )
        compose.mainClock.autoAdvance = false
        compose.setContent { AppTheme { PersonScreen(given, { sent += it }) } }
        compose.mainClock.advanceTimeBy(FOUR_SECONDS)
        assertEquals(1, saying("أُعطي دور القارئ إلى: ${isolated("خالد")}"))
        assertEquals(emptyList(), sent, "the line still stands after four seconds")
        compose.onNode(hasText("تراجع")).performClick()
        compose.mainClock.advanceTimeByFrame()
        assertEquals(listOf<PersonIntent>(PersonIntent.Undo), sent)
        compose.mainClock.advanceTimeBy(TWO_SECONDS)
        assertEquals(listOf(PersonIntent.Undo, PersonIntent.GivenShown), sent, "and is taken away after five")
    }

    @Test
    fun every_refusal_and_a_role_changed_elsewhere_have_their_own_sentence_under_the_role() {
        var state by mutableStateOf(PersonUiState(body = PersonBody.Shown(khalid)))
        compose.setContent { AppTheme { PersonScreen(state, {}) } }
        val sentences = mapOf(
            RoleRefusal.NotYourOwn to "لا أحد يغيّر دوره بنفسه.",
            RoleRefusal.GivesNothing to "ليس لك دور يعطي الأدوار ويزيلها.",
            RoleRefusal.NeedsAccount to "لم يعد هذا الحساب موجودًا.",
            RoleRefusal.TopOwnerStays to "المشرف العام الأول لا يُزال.",
            RoleRefusal.OnlyTheServer to "المشرف العام يُسمّى على الخادم ، لا من التطبيق.",
            RoleRefusal.OnlyTheTopOwner to "المشرف العام الأول وحده يزيل الإشراف العام.",
            RoleRefusal.AnOwnerBecomesAMember to "إزالة الإشراف العام تترك الحساب بلا دور ، لا غير.",
            RoleRefusal.OnlyAnOwner to "دور المشرف الأول يعطيه المشرف العام ويزيله ، لا غيره.",
            RoleRefusal.AlreadySo to "لهذا الحساب هذا الدور الآن.",
        )
        // Every reason but the one that is a fault of the app, which is said as a failure.
        assertEquals(RoleRefusal.entries.toSet() - RoleRefusal.NotARole, sentences.keys)
        assertEquals(sentences.size, sentences.values.toSet().size, "no two reasons share a sentence")
        for ((why, sentence) in sentences) {
            state = PersonUiState(body = PersonBody.Shown(khalid), refused = why)
            compose.waitForIdle()
            assertEquals(1, saying(sentence), "$why")
        }
        state = PersonUiState(body = PersonBody.Shown(khalid), changedElsewhere = true)
        compose.waitForIdle()
        assertEquals(1, saying("تغيّر دور هذا الحساب من حساب آخر."))
        sentences.values.forEach { assertEquals(0, saying(it), it) }
    }

    @Test
    fun an_owners_page_has_no_roles_to_choose_and_the_button_only_for_the_top_owner() {
        val fatima = khalid.copy(
            name = PersonName.Chosen("فاطمة"),
            role = HouseRole.Owner,
            choices = emptyList(),
            removesOwnership = true,
        )
        var state by mutableStateOf(PersonUiState(body = PersonBody.Shown(fatima)))
        val sent = mutableListOf<PersonIntent>()
        compose.setContent { AppTheme { PersonScreen(state, { sent += it }) } }
        compose.waitForIdle()
        assertEquals(0, compose.onAllNodes(option).fetchSemanticsNodes().size)
        assertEquals(1, saying("يفعل كل شيء في إدارة البيت. يُسمّى على الخادم ، لا من التطبيق."))
        assertEquals(1, saying("يرى هذا الزر المشرف العام الأول وحده."))
        compose.onNode(hasText("أزل الإشراف العام") and button).performClick()
        assertEquals(listOf<PersonIntent>(PersonIntent.AskRemoveOwnership), sent)

        // As another owner sees the same page: no button, and no line about it.
        state = PersonUiState(body = PersonBody.Shown(fatima.copy(removesOwnership = false)))
        compose.waitForIdle()
        assertEquals(0, saying("أزل الإشراف العام"))
        assertEquals(0, saying("يرى هذا الزر المشرف العام الأول وحده."))
        assertEquals(1, saying("يفعل كل شيء في إدارة البيت. يُسمّى على الخادم ، لا من التطبيق."))
    }

    // ---- O5

    @Test
    fun the_records_sentences_say_who_did_what_to_whom_and_when_and_hold_for_anyone() {
        val today = LocalDate(2026, 12, 26)
        fun at(day: LocalDate, hour: Int, minute: Int) = ChangeTime(day, LocalTime(hour, minute), today)
        val abuYusuf = PersonName.Chosen("أبو يوسف")
        val layla = PersonName.Chosen("ليلى")
        val entries = listOf(
            RecordEntry(layla, abuYusuf, HouseRole.Member, HouseRole.Moderator, at(today, 9, 12)),
            RecordEntry(abuYusuf, layla, HouseRole.Moderator, HouseRole.Reciter, at(LocalDate(2026, 12, 25), 19, 5)),
            RecordEntry(
                layla,
                PersonName.Deleted,
                HouseRole.Reciter,
                HouseRole.Member,
                at(LocalDate(2026, 12, 21), 8, 0),
            ),
            RecordEntry(
                PersonName.Deleted,
                abuYusuf,
                HouseRole.Owner,
                HouseRole.Member,
                at(LocalDate(2025, 3, 2), 8, 0),
            ),
            RecordEntry(
                PersonName.NotChosen,
                layla,
                HouseRole.Member,
                HouseRole.Owner,
                at(LocalDate(2025, 3, 1), 8, 0),
            ),
            // The service names an owner from its list: nobody gave it, and nobody was deleted.
            RecordEntry(
                PersonName.TheService,
                abuYusuf,
                HouseRole.Member,
                HouseRole.TopOwner,
                at(LocalDate(2025, 2, 1), 8, 0),
            ),
        )
        compose.setContent { AppTheme { RecordScreen(RecordUiState(entries = entries), {}) } }
        compose.waitForIdle()
        val lines = listOf(
            "أُعطي دور المشرف إلى: ${isolated("أبو يوسف")}" to "من قِبل: ${isolated("ليلى")} ، اليوم ، ٩:١٢ ص",
            "أُعطي دور القارئ بدل دور المشرف إلى: ${isolated("ليلى")}" to
                "من قِبل: ${isolated("أبو يوسف")} ، أمس ، ٧:٠٥ م",
            "أُزيل دور القارئ عن: ${isolated("حساب محذوف")}" to "من قِبل: ${isolated("ليلى")} ، ٢١ ديسمبر",
            "أُزيل الإشراف العام عن: ${isolated("أبو يوسف")}" to "من قِبل: ${isolated("حساب محذوف")} ، ٢ مارس ٢٠٢٥",
            "أُعطي الإشراف العام إلى: ${isolated("ليلى")}" to "من قِبل: ${isolated("حساب بلا اسم")} ، ١ مارس ٢٠٢٥",
            "صار المشرف العام الأول: ${isolated("أبو يوسف")}" to "من قِبل: ${isolated("الخادم")} ، ١ فبراير ٢٠٢٥",
        )
        for ((what, who) in lines) {
            compose.onNodeWithText(what).assert(hasText(who))
        }
        // The same verb whoever acted, and the name as it was written: none of the board's «جعل», «جعلت», «أبا».
        listOf("جعل", "أبا يوسف", "أبي يوسف").forEach { assertEquals(0, saying(it, whole = false), it) }
    }

    @Test
    fun an_empty_record_says_what_will_be_written_in_it() {
        compose.setContent { AppTheme { RecordScreen(RecordUiState(), {}) } }
        compose.waitForIdle()
        assertEquals(1, saying("لا تغيير بعد"))
        assertEquals(1, saying("كل دور يُعطى أو يُزال ، وكل قسم يُفتح أو يُغلق ، يُكتب هنا: لمن ، ومن قِبل من ، ومتى."))
    }

    private companion object {
        const val NOT_YOUR_ROLE = "ليس لك دور يفتح هذه الصفحة."
        const val NEEDS_ACCOUNT = "هذه الصفحة تحتاج دخولًا بحساب."
        const val FOUR_SECONDS = 4_000L
        const val TWO_SECONDS = 2_000L
        val TARGET = 48.dp
        val ACCOUNT_ROW = 56.dp

        fun line(
            name: String,
            role: HouseRole,
            full: String?,
            email: PersonEmail,
            number: String,
            opens: Boolean = true,
        ) = PersonLine(number, PersonName.Chosen(name), picture = null, role, full, email, opens)

        val found = People.Found(
            listOf(
                line("خالد", HouseRole.Moderator, "خالد العمر", PersonEmail.Address("khalid@example.org"), "33091248"),
                line("ليلى", HouseRole.Member, null, PersonEmail.Hidden, "48217730"),
            ),
        )
        val owner =
            line("فاطمة", HouseRole.Owner, "فاطمة الزهراء", PersonEmail.NotShown, "20418835", opens = false)

        val khalid = PersonShown(
            name = PersonName.Chosen("خالد"),
            picture = null,
            role = HouseRole.Moderator,
            fullName = "خالد العمر",
            email = PersonEmail.Address("khalid@example.org"),
            number = "33091248",
            since = LocalDate(2026, 3, 14),
            choices = roleChoices,
        )
        val given = RecordEntry(
            PersonName.Chosen("فاطمة"),
            PersonName.Chosen("خالد"),
            HouseRole.Member,
            HouseRole.Moderator,
            ChangeTime(LocalDate(2026, 12, 26), LocalTime(9, 12), LocalDate(2026, 12, 26)),
        )
    }
}

package app.albayt.app.shared

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.analytics.AnalyticsSink
import app.albayt.core.common.AppClock
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.live.PartAccess
import app.albayt.core.live.PartId
import app.albayt.core.live.RoleRefusal
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.SessionState
import app.albayt.core.realtime.refusalOrNull
import app.albayt.core.realtime.standInModule
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.CastMember
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.realtime.standin.StandInPhone
import app.albayt.core.testing.RecordingSink
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import app.albayt.core.live.Role as HouseRole

/**
 * «إدارة البيت» as the people who have it meet it (design v10 O1 to O5; docs/specs/screens/account.md), in the real
 * shell, with the stand-in for the service bound in the service's place as a developer's build binds it. The
 * stand-in runs the real rules, so what a page may do here is what the service will let it do.
 *
 * - An owner finds a person, gives a role, reads it in the record, and takes it back after the one question.
 * - A «مشرف أول» goes straight to the search, sees no email, and has no way to make an owner or a «مشرف أول».
 * - A member, a «مشرف» and a «قارئ» have no way in.
 * - An owner whose ownership is taken while the page is open finds it closed, and the way in gone.
 *
 * No published build shows any of this: `NavigationJourneyTest` walks الإعدادات over the app's own modules, which
 * bind no service, and finds no such row. And nothing here is counted: everyone who has the page holds a role.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OwnersPageJourneyTest {

    /** The app's screen as `MainActivity` makes it: the app is drawn from the moment the screen is created. */
    class AppScreen : ComponentActivity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            setContent { App() }
        }
    }

    @get:Rule
    val compose = createEmptyComposeRule()

    private val app: Context = RuntimeEnvironment.getApplication()
    private var screen: ActivityController<AppScreen>? = null

    private val switch = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)

    /** The service. Its first moment is Friday, 1 January 2027, at six in the evening of its own clock. */
    private val house = StandInHouse()
    private val phone = house.phone(PHONE)

    /** The phone's clock keeps the service's time, so that "today" on a page is the day a change was made. */
    private val clock = object : AppClock {
        override val timeZone: TimeZone = TimeZone.UTC
        override fun now(): Instant = Instant.fromEpochMilliseconds(house.now.ms)
    }

    @After
    fun close() {
        screen?.pause()?.stop()?.destroy()
        if (GlobalContext.getOrNull() != null) stopKoin()
    }

    @Test
    fun an_owner_finds_a_person_gives_a_role_reads_it_in_the_record_and_takes_it_back() {
        val sent = RecordingSink()
        startAs(Cast.owner, sent)
        compose.waitForIdle()
        val counted = sent.events.toList()
        opensTheOwnersPageFromTheSettings()

        // O3: everyone, with full names and sign-in emails; a hidden email says so, with the account's number.
        tap("الحسابات والأدوار")
        see("الحسابات")
        listOf("الكل", "مشرفون عامّون", "مشرفون", "قرّاء", "أعضاء").forEach(::see)
        listOf("عبد الله", "عبد الله الأمين", "abdullah@example.org").forEach(::see)
        scrollTo("بريد مخفي ، ${digits(numberOf(Cast.layla))}")

        // The field narrows it, by asking the service.
        search("سارة")
        see("سارة الأمل")
        see("sara@example.org")
        gone("عبد الله")

        // O4: who the person is, and the four roles an owner may give.
        tap("سارة الأمل")
        see("حساب")
        see("رقم الحساب ${digits(numberOf(Cast.sara))} ، منذ مايو ٢٠٢٦")
        listOf("الدور", "عضو", "بلا دور", "قارئ", "يبدأ البث ويديره", "مشرف", "مشرف أول").forEach(::see)
        gone("أزل الإشراف العام")

        // Giving asks nothing, and takes effect at the service.
        tap("قارئ")
        until { role(Cast.sara) == HouseRole.Reciter }
        gone("تزيل دور القارئ عن: ${isolated("سارة")}؟")

        // Back on the list, the person's row has the role's tag: the list was asked for again.
        back()
        see("sara@example.org")
        see("قارئ") // the tag: the chip «قرّاء» is another word
        back()

        // O2 says when the newest change was made, and O5 says who did what to whom.
        see("آخر تغيير اليوم")
        tap(RECORD)
        see("أُعطي دور القارئ إلى: ${isolated("سارة")}")
        see("من قِبل: ${isolated("فاطمة")} ، اليوم ، ٦:٠٠ م")
        back()

        takesTheRoleBackAfterTheQuestion()
        back()
        back()
        tap(RECORD)
        see("أُزيل دور القارئ عن: ${isolated("سارة")}")
        see("أُعطي دور القارئ إلى: ${isolated("سارة")}")

        // Nothing of all this was counted: she holds a role.
        compose.waitForIdle()
        assertEquals(counted, sent.events, "a person who holds a role is never counted")
    }

    /** O1 and O2: the row on top of الإعدادات, and the page behind it with the rows whose pages exist. */
    private fun opensTheOwnersPageFromTheSettings() {
        compose.onNodeWithContentDescription(ACCOUNT).performClick()
        tap(SETTINGS)
        see(HOUSE)
        see("الأدوار ، ما هو مفتوح ، الإذاعة")
        tap(HOUSE)
        see("الحسابات والأدوار")
        see("١٢ حسابًا")
        see(RECORD)
        see("لا تغيير بعد")
        listOf(PARTS, "دراسة للجميع", SUBJECTS, "موضوعان", "محطات الإذاعة", LINE, "متوقف").forEach(::see)
    }

    /** O4b: taking a role away is asked about first. «تراجع» changes nothing; the other answer takes it. */
    private fun takesTheRoleBackAfterTheQuestion() {
        tap("الحسابات والأدوار")
        search("سارة")
        tap("سارة الأمل")
        tap("عضو")
        see("تزيل دور القارئ عن: ${isolated("سارة")}؟")
        see("يزول عن هذا الحساب بدء البث وإدارته فورًا ، حتى في بث يجري الآن. ويبقى الحساب بلا دور.")
        tap("تراجع")
        gone("تزيل دور القارئ عن: ${isolated("سارة")}؟")
        compose.waitForIdle()
        assertEquals(HouseRole.Reciter, role(Cast.sara), "«تراجع» changed nothing")

        tap("عضو")
        tap("أزل دور القارئ")
        until { role(Cast.sara) == HouseRole.Member }
        gone("أزل دور القارئ")
    }

    @Test
    fun a_senior_moderator_goes_straight_to_the_search_sees_no_email_and_cannot_make_an_owner() {
        val sent = RecordingSink()
        startAs(Cast.seniorModerator, sent)
        compose.waitForIdle()
        val counted = sent.events.toList()
        compose.onNodeWithContentDescription(ACCOUNT).performClick()
        tap(SETTINGS)

        // O1: for him the row reads «الأدوار», and there is no «إدارة البيت».
        see(ROLES)
        see("دور المشرف ، ودور القارئ")
        gone(HOUSE)
        tap(ROLES)

        // O3b: no list. He types, and sees only who matches, with the full name and no email.
        see("ابحث بالاسم أو رقم الحساب ، أو البريد كاملًا.")
        listOf("عبد الله", "سارة", "الكل", "مشرفون عامّون").forEach(::gone)
        search("سارة")
        see("سارة الأمل")
        noEmailIsShown()
        // The whole email finds its person, and is still not shown beside them.
        search("sara@example.org")
        see("سارة الأمل")
        assertEquals(1, saying("sara@example.org"), "the field holds what he typed, and no row repeats it")
        // A part of it finds nobody.
        search("sara@example")
        see("لم نجد أحدًا")
        gone("سارة الأمل")

        // An owner is found, and the row leads nowhere: the page is not his to open.
        search("فاطمة")
        see("فاطمة الزهراء")
        see("مشرف عام")
        tap("فاطمة الزهراء")
        compose.waitForIdle()
        see("ابحث بالاسم أو رقم الحساب ، أو البريد كاملًا.")
        gone("الدور")

        // A member's page: three roles, and neither «مشرف أول» nor an owner among them.
        search("سارة")
        tap("سارة الأمل")
        listOf("الدور", "عضو", "قارئ", "مشرف").forEach(::see)
        listOf("مشرف أول", "مشرف عام", "أزل الإشراف العام").forEach(::gone)
        noEmailIsShown()
        tap("مشرف")
        until { role(Cast.sara) == HouseRole.Moderator }

        // The service itself refuses what the page does not offer, by the rules' own reasons.
        runBlocking {
            assertEquals(RoleRefusal.OnlyTheServer, phone.house.setRole(Cast.sara.id, HouseRole.Owner).refusalOrNull())
            assertEquals(
                RoleRefusal.OnlyAnOwner,
                phone.house.setRole(Cast.sara.id, HouseRole.SeniorModerator).refusalOrNull(),
            )
        }
        compose.waitForIdle()
        assertEquals(counted, sent.events, "a person who holds a role is never counted")
    }

    @Test
    fun a_member_a_moderator_and_a_reciter_have_no_way_in() {
        for (person in listOf(Cast.sara, Cast.moderator, Cast.reciter)) {
            startAs(person, RecordingSink())
            compose.onNodeWithContentDescription(ACCOUNT).performClick()
            see(person.name)
            tap(SETTINGS)
            see("الخصوصية")
            compose.waitForIdle()
            assertEquals(0, saying(HOUSE), "${person.role}: no «إدارة البيت»")
            assertEquals(0, saying(ROLES), "${person.role}: no «الأدوار»")
            assertEquals(0, saying("الأدوار ، ما هو مفتوح ، الإذاعة"))
            closed()
            runBlocking { phone.session.signOut() }
        }
    }

    /** O6 with O4's «مفتوح له»: the access list of ADR 0040, set in the app and read on other phones. */
    @Test
    fun an_owner_closes_a_part_opens_it_for_one_person_and_reads_both_in_the_record() {
        startAs(Cast.owner, RecordingSink())
        val (sara, nour) = runBlocking {
            house.phone("sara").also { it.signInAs(Cast.sara) } to house.phone("nour").also { it.signInAs(Cast.nour) }
        }
        fun has(phone: StandInPhone) = STUDY in phone.house.state.value.open.orEmpty()
        opensTheOwnersPageFromTheSettings()
        tap(PARTS)
        see("قسم «دراسة» في النسخ المبكرة وحدها الآن. ما تختاره هنا يعمل فيها ، ويبقى يوم يصل إلى الجميع.")

        // Closing it is asked about first. «تراجع» changes nothing; the other answer closes it on every phone.
        press("مغلق")
        see("تغلق قسم «دراسة»؟")
        tap("تراجع")
        gone("تغلق قسم «دراسة»؟")
        assertTrue(has(sara) && has(nour), "«تراجع» changed nothing")
        press("مغلق")
        tap("أغلق القسم")
        until { !has(sara) && !has(nour) }
        gone("أغلق القسم")
        back()
        see("دراسة مغلقة")

        // On one person's page, the switch opens it for them and for nobody else.
        tap("الحسابات والأدوار")
        search("سارة")
        tap("سارة الأمل")
        see("مفتوح لهذا الحساب")
        see("مغلقة ، وفتحها هنا لهذا الحساب وحده")
        compose.onNode(hasText("دراسة") and switch).performScrollTo().performClick()
        until { has(sara) }
        assertFalse(has(nour), "nobody else")
        back()
        back()
        see("دراسة لأشخاص")

        // «غيّره» opens the people it is open for, and a row there opens their page again.
        tap(PARTS)
        tap("شخص واحد ، غيّره")
        see("sara@example.org")
        see("اختر من الحسابات")
        back()
        back()
        tap(RECORD)
        see("فُتح قسم «دراسة» لحساب: ${isolated("سارة")}")
        see("أُغلق قسم «دراسة»")
    }

    /** Q8L: the ways into «دراسة» on a member's phone are locked as an owner closes it, and open again. */
    @Test
    fun a_members_ways_into_the_study_are_locked_while_it_is_closed_and_what_is_kept_is_not() {
        startAs(Cast.sara, RecordingSink())
        val owner = runBlocking { house.phone("owner").also { it.signInAs(Cast.owner) } }
        fun set(access: PartAccess) = assertIs<Answer.Done<Unit>>(runBlocking { owner.house.setPart(STUDY, access) })
        tap("قُرآن")
        tap("المرجعيات")
        see("قارن كلمتين")
        compose.waitForIdle()
        assertEquals(0, saying("قريبًا"))
        set(PartAccess.Closed)
        until { saying("قريبًا") == SHELF_TOOLS }
        // Pressed, a locked row opens nothing: the shelf is still there, with its way to a new study.
        compose.onNodeWithText("قارن كلمتين").performClick()
        compose.waitForIdle()
        assertEquals(SHELF_TOOLS, saying("قريبًا"))
        set(PartAccess.Everyone)
        gone("قريبًا")
        tap("قارن كلمتين")
        see("اكتب كلمتين لتقارن بينهما.")
    }

    /** O7 and O8: what a live offers its listeners from the next one on, and the line everyone is told. */
    @Test
    fun an_owner_adds_a_subject_moves_it_and_shows_a_line_that_a_members_phone_is_told() {
        startAs(Cast.owner, RecordingSink())
        val sara = runBlocking { house.phone("sara").also { it.signInAs(Cast.sara) } }
        fun names() = phone.house.state.value.subjects.orEmpty().map { it.name }
        opensTheOwnersPageFromTheSettings()
        tap(SUBJECTS)
        see("معنى كلمة")
        compose.onNodeWithContentDescription("أضف موضوعًا").performClick()
        see("موضوع جديد")
        compose.onNode(hasSetTextAction() and hasContentDescription("اسم الموضوع")).performTextReplacement("آيات متصلة")
        tap("احفظ")
        until { names() == listOf("معنى كلمة", "في التلاوة", "آيات متصلة") }
        gone("موضوع جديد")
        compose.onNodeWithContentDescription("غيّر مكان: آيات متصلة").performClick()
        tap("الأول")
        until { names() == listOf("آيات متصلة", "معنى كلمة", "في التلاوة") }
        gone("الأول")
        back()
        see("٣ مواضيع")

        tap(LINE)
        see("أظهر السطر")
        compose.onNode(hasSetTextAction()).performScrollTo().performTextReplacement("بث جديد غدًا بعد الفجر")
        compose.onNode(hasText("أظهر السطر") and switch).performScrollTo().performClick()
        until { sara.house.state.value.line == "بث جديد غدًا بعد الفجر" }
        back()
        see("ظاهر الآن")
    }

    /** O8: "when on, everyone sees it at the top of ذِكر". Here, a member's phone. */
    @Test
    fun a_member_reads_the_line_at_the_top_of_dhikr_until_it_is_turned_off() {
        val owner = house.phone("another").also { runBlocking { it.signInAs(Cast.owner) } }
        startAs(Cast.sara, RecordingSink())
        runBlocking { owner.house.setAnnouncement("بث جديد غدًا بعد الفجر", shown = true) }
        gone("بث جديد غدًا بعد الفجر")
        tap("ذِكر")
        see("بث جديد غدًا بعد الفجر")
        runBlocking { owner.house.setAnnouncement("بث جديد غدًا بعد الفجر", shown = false) }
        gone("بث جديد غدًا بعد الفجر")
    }

    /** H1e: "one line under the head says so the next time they open the app", until «تمّ». */
    @Test
    fun a_role_given_while_the_app_was_closed_is_one_line_on_the_main_page_until_it_is_read() {
        // The first start with this account: what it holds is no news.
        startAs(Cast.sara, RecordingSink())
        gone("تمّ")
        closed()
        val another = house.phone("another")
        runBlocking {
            another.signInAs(Cast.owner)
            another.house.setRole(Cast.sara.id, HouseRole.Moderator)
        }
        startAgain()
        see("لك الآن دور المشرف في البيت")
        see("أدوات المشرف داخل البث.")
        tap("تمّ")
        gone("لك الآن دور المشرف في البيت")
        closed()
        startAgain()
        gone("لك الآن دور المشرف في البيت")
        // Taken while the app is open: one quiet line, and nothing about where anything is.
        runBlocking { another.house.setRole(Cast.sara.id, HouseRole.Member) }
        see("لم يعد لك دور المشرف في البيت")
        tap("تمّ")
        gone("لم يعد لك دور المشرف في البيت")
    }

    @Test
    fun an_owner_whose_ownership_is_taken_while_the_page_is_open_finds_it_closed_and_the_way_in_gone() {
        startAs(Cast.owner, RecordingSink())
        compose.onNodeWithContentDescription(ACCOUNT).performClick()
        tap(SETTINGS)
        tap(HOUSE)
        tap("الحسابات والأدوار")
        see("abdullah@example.org")

        // The top owner, on another phone, takes her ownership.
        runBlocking {
            val another = house.phone("another").also { it.signInAs(Cast.topOwner) }
            another.house.setRole(Cast.owner.id, HouseRole.Member)
        }
        see("ليس لك دور يفتح هذه الصفحة.")
        // Nothing of anyone stays on the page.
        listOf("abdullah@example.org", "عبد الله الأمين", "الكل").forEach(::gone)

        // The page under it is closed too, and الإعدادات has the row no longer.
        back()
        see("ليس لك دور يفتح هذه الصفحة.")
        gone("الحسابات والأدوار")
        back()
        see("الخصوصية")
        gone(HOUSE)
    }

    // ---- The app's process

    /** The app starts with [person] signed in on this phone, as a kept sign-in starts it. */
    private fun startAs(person: CastMember, sink: RecordingSink) {
        runBlocking { phone.signInAs(person) }
        start(sink)
    }

    /** The app is opened again on the same phone, with whoever is signed in on it. */
    private fun startAgain() = start(RecordingSink())

    private fun start(sink: RecordingSink) {
        startKoin {
            modules(
                appModules + standInModule(house, PHONE) + module {
                    single<Context> { app }
                    single<AnalyticsSink> { sink }
                    single<AppClock> { clock }
                },
            )
        }
        // The shell asks for the page fonts at its start. The work is taken, with the app's own workers, and held.
        WorkManagerTestInitHelper.initializeTestWorkManager(app, WorkManagerSetup.configuration())
        screen = Robolectric.buildActivity(AppScreen::class.java).setup()
        compose.waitForIdle()
        runBlocking { GlobalContext.get().get<PrepareQuran>()() }
        see(QURAN)
        assertIs<SessionState.SignedIn>(phone.session.state.value)
    }

    /** The app is closed: its screen and everything it held in memory are gone. The service is as it was. */
    private fun closed() {
        screen?.pause()?.stop()?.destroy()
        screen = null
        compose.waitForIdle()
        stopKoin()
    }

    // ---- The steps

    private fun role(of: CastMember): HouseRole = assertNotNull(house.accountOf(of)).role

    private fun numberOf(member: CastMember): String = assertNotNull(house.accountOf(member)).number.digits

    private fun digits(latin: String): String = latin.map { ARABIC_INDIC_ZERO + (it - '0') }.joinToString("")

    /** A name as a sentence holds it: set apart from the words around it. */
    private fun isolated(name: String): String = "⁨$name⁩"

    /** Types [words] in the page's field and presses the keyboard's search key. */
    private fun search(words: String) {
        until { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size == 1 }
        compose.onNode(hasSetTextAction()).performTextReplacement(words)
        compose.onNode(hasSetTextAction()).performImeAction()
        compose.waitForIdle()
    }

    /** No row and no line of the page holds an address: the field may, when he typed one. */
    private fun noEmailIsShown() {
        compose.waitForIdle()
        val field = SemanticsMatcher.keyIsDefined(SemanticsProperties.EditableText)
        val addresses = compose.onAllNodes(hasText("@", substring = true) and !field).fetchSemanticsNodes()
        assertEquals(0, addresses.size, "an email is on the page")
        assertEquals(0, saying("بريد مخفي"), "and nothing says that one is hidden")
    }

    private fun saying(words: String): Int =
        compose.onAllNodes(hasText(words) or hasContentDescription(words)).fetchSemanticsNodes().size

    private fun shows(label: String): Boolean = saying(label) > 0

    private fun tap(text: String) {
        see(text)
        val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
        val radio = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
        val pressed = compose.onAllNodes(hasText(text) and (button or radio)).fetchSemanticsNodes().size
        // A row and an option are read as one with their lines; a word that is no button is pressed as it stands.
        if (pressed > 0) {
            compose.onAllNodes(hasText(text) and (button or radio)).onLast().performClick()
        } else {
            compose.onNodeWithText(text).performClick()
        }
    }

    /** A segment of the page's one choice. */
    private fun press(segment: String) {
        see(segment)
        compose.onNode(
            hasText(segment) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab),
        ).performClick()
    }

    /** Brings the row of the page's list that says [text] onto the screen: a long list builds only what shows. */
    private fun scrollTo(text: String) {
        compose.waitForIdle()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text))
        see(text)
    }

    private fun see(label: String) = compose.waitUntil(WAIT) { shows(label) }

    private fun gone(label: String) = compose.waitUntil(WAIT) { !shows(label) }

    private fun until(condition: () -> Boolean) = compose.until(WAIT, condition)

    private fun back() {
        val activity = checkNotNull(screen).get()
        compose.runOnIdle { activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private companion object {
        /** «بحث متقدم», «قارن كلمتين» and «الآيات المتشابهة». */
        const val SHELF_TOOLS = 3

        const val PHONE = "this-phone"
        const val QURAN = "قُرآن"
        const val ACCOUNT = "حسابي"
        const val SETTINGS = "الإعدادات"
        const val HOUSE = "إدارة البيت"
        const val ROLES = "الأدوار"
        const val RECORD = "سجل التغييرات"
        const val PARTS = "ما هو مفتوح"
        const val SUBJECTS = "مواضيع الأسئلة"
        const val LINE = "سطر الإعلان"
        val STUDY = PartId("study")
        const val ARABIC_INDIC_ZERO = '٠'
        const val WAIT = 30_000L
    }
}

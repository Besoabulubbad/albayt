package app.albayt.app.shared

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTextExactly
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.work.testing.WorkManagerTestInitHelper
import app.albayt.core.analytics.AnalyticsSink
import app.albayt.core.common.AppClock
import app.albayt.core.common.Cause
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.live.Phase
import app.albayt.core.live.Portion
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.LiveCard
import app.albayt.core.realtime.Realtime
import app.albayt.core.realtime.Schedule
import app.albayt.core.realtime.ScheduleState
import app.albayt.core.realtime.serviceModule
import app.albayt.core.realtime.standInModule
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.CastMember
import app.albayt.core.realtime.standin.LiveScript
import app.albayt.core.realtime.standin.Push
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.testing.RecordingSink
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.module.Module
import org.koin.dsl.module
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * ذِكر's live part and the main page's row on air as a person meets them (design v10 W2, W2b, W2c, E3, X1, H1b;
 * docs/specs/screens/dhikr.md), in the real shell, with the stand-in for the service bound in the service's place
 * as a developer's build binds it, and its one scripted live stepped. The stand-in runs the real rules, so what the
 * schedule says here is what the service will say.
 *
 * - Nothing on air: the next live with «ذكّرني» and the week's others, for a member; the sheet before the phone's
 *   own question, «ليس الآن» and then «اسمح»; the reminder kept by the service, said on the page as what it brings
 *   once the phone lets the app notify, and sent ten minutes before the hour; the page of every live.
 * - A visitor: the schedule, no reminder, and the card that says one needs an account, with the way in.
 * - A reciter: his line (S0), a live set from «بث جديد» (S1), seen on ذِكر, changed, and taken off.
 * - The live goes on air: its card on ذِكر, with no button, and «مباشر» on the main page's row. It ends: both go.
 * - The same on a phone that knows of a live only what it last asked, as a real one does: a page that stands open
 *   follows the service's word, with nobody's press and no minute passed.
 * - The schedule cannot be known: E3's words, the service's own line, and «أعد المحاولة».
 * - A person who holds a role sees the same and is not counted.
 * - A build with no service shows none of it, page by page.
 *
 * Nothing here plays a sound: listening to a live comes with the next piece.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LiveScheduleJourneyTest {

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

    /** The service. Its first moment is Friday, 1 January 2027, at six in the evening of its own clock. */
    private val house = StandInHouse()
    private val phone = house.phone(PHONE)
    private val sent = RecordingSink()

    /** The phone's clock keeps the service's time, so that «اليوم» on a page is the service's day. */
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
    fun a_member_asks_to_be_reminded_of_the_next_live_and_meets_the_sheet_before_the_phones_question() {
        notificationsAllowed(false)
        start(signedIn = Cast.sara)
        gone(ON_AIR)

        // W2b: nothing is on air. The next live, how far it is, and who recites; then the week's others.
        tap(DHIKR)
        see("البث القادم")
        see(EVENING)
        see("اليوم ٦:٢٠ م ، بعد ٢٠ دقيقة ، القارئ: ${isolated("أحمد")}")
        see("هذا الأسبوع")
        see(DAWN)
        see("غدًا ٥:٠٠ ص ، القارئ: ${isolated("أنس")}")
        // The Friday's is a week on: it is behind «الكل».
        gone(FRIDAY)
        gone("مباشر الآن")
        gone(NO_WAY_IN)

        // X1: the phone does not let the app notify, so «ذكّرني» asks first. «ليس الآن» keeps nothing.
        tap(REMIND)
        see(LEAVE)
        see("نحتاج إذن الإشعارات لنرسل لك تذكيرًا قبل موعده بقليل ، وآخر حين يبدأ.")
        tap("ليس الآن")
        gone(LEAVE)
        assertEquals(false, card(EVENING).reminded)
        assertEquals(emptyList(), sent.events.filter { it.startsWith("live_remind") })

        // «اسمح»: the service keeps the reminder, the page follows the service, and the phone's own question opens.
        tap(REMIND)
        tap("اسمح")
        until { card(EVENING).reminded }
        see(REMINDED)
        gone(REMIND)
        until { shadowOf(checkNotNull(screen).get()).lastRequestedPermission != null }
        val asked = shadowOf(checkNotNull(screen).get()).lastRequestedPermission.requestedPermissions.toList()
        assertEquals(listOf(Manifest.permission.POST_NOTIFICATIONS), asked)
        assertEquals(listOf("live_remind{on=yes}"), sent.events.filter { it.startsWith("live_remind") })
        // The phone's question was not answered here, so the page says that the reminder is kept and does not reach
        // this phone until the leave is given.
        see("الإشعارات متوقفة في إعدادات الهاتف.")
        see("طلب التذكير محفوظ ، ولا يصل تنبيهه إلى هذا الهاتف حتى تسمح بالإشعارات.")
        gone("نذكّرك بهذا البث")

        // Ten minutes before its hour the stand-in's service sends this person's phones the reminder, and this is
        // one of them.
        runBlocking { house.script.stepTo(LiveScript.ABOUT_TO_BEGIN) }
        until { house.pushed.any { it.to.value == PHONE && it.what is Push.LiveSoon } }
        see("اليوم ٦:٢٠ م ، يبدأ بعد قليل ، القارئ: ${isolated("أحمد")}")

        // A press on the kept reminder takes it back.
        tap(REMINDED)
        until { !card(EVENING).reminded }
        see(REMIND)
        assertEquals(
            listOf("live_remind{on=yes}", "live_remind{on=no}"),
            sent.events.filter { it.startsWith("live_remind") },
        )
        gone("الإشعارات متوقفة في إعدادات الهاتف.")
        gone("نذكّرك بهذا البث")
    }

    @Test
    fun a_visitor_sees_the_schedule_is_offered_no_reminder_and_is_told_one_needs_an_account() {
        notificationsAllowed(true)
        start()
        tap(DHIKR)
        see("البث القادم")
        see(EVENING)
        see(DAWN)
        // No «ذكّرني» on the card and no bell on a row: a reminder is sent to the phone of an account.
        gone(REMIND)
        assertEquals(0, compose.onAllNodes(switch).fetchSemanticsNodes().size)
        see("التذكير ببث يحتاج حسابًا")
        // The stand-in's build offers the way in: «دخول» opens حسابي under the sheet of the sign-in. Back closes the
        // sheet, and Back again returns to ذِكر.
        tap("دخول")
        see("تابع بحساب Google")
        back()
        gone("تابع بحساب Google")
        back()
        see("البث القادم")
        // The same on the page of every live.
        tap(ALL)
        see(SCHEDULE)
        assertEquals(0, compose.onAllNodes(switch).fetchSemanticsNodes().size)
        see("التذكير ببث يحتاج حسابًا")
        assertEquals(emptyList(), sent.events.filter { it.startsWith("live_remind") })
        assertTrue(house.pushed.isEmpty())
    }

    @Test
    fun a_reciter_sets_a_live_from_his_line_sees_it_on_dhikr_changes_it_and_takes_it_off() {
        notificationsAllowed(true)
        start(signedIn = Cast.otherReciter)
        val before = sent.events.toList()
        tap(DHIKR)
        // S0: his line, with the live he has every dawn, and «بث جديد».
        see("لك دور القارئ في البيت")
        see("بثك القادم: غدًا ٥:٠٠ ص")
        see("ما حدّدته من بث")
        gone("ابدأ")
        tap("بث جديد")
        // S1: what is recited, a title, an hour, a repeat; nothing begins a live yet, and the page says so.
        see("ماذا ستقرأ؟")
        see("الحزب ١")
        see("اليوم")
        see("٧:٠٠ م")
        see(
            NO_BEGIN,
        )
        compose.onNode(hasText("حدّد الموعد") and button).assertIsNotEnabled()
        tap("جزء")
        compose.onNodeWithContentDescription("الجزء التالي").performClick()
        see("الجزء ٢")
        compose.onNode(hasSetTextAction()).performTextInput("تلاوة الليل")
        compose.onNodeWithContentDescription("الساعة التالية").performScrollTo().performClick()
        see("٨:٠٠ م")
        compose.onNode(hasText("حدّد الموعد") and button).performScrollTo().performClick()
        // The page closes, and the live is on ذِكر: in his own, and in the schedule everyone has.
        until { known().lives.any { it.title == "تلاوة الليل" } }
        val set = known().lives.first { it.title == "تلاوة الليل" }
        assertEquals(Cast.otherReciter.id, set.reciter.id)
        assertEquals(Portion.Juz(2), set.portion)
        assertEquals(Instant.parse("2027-01-01T20:00:00Z").toEpochMilliseconds(), set.at?.ms)
        see("بثك القادم: اليوم ٨:٠٠ م")
        // Its own page: the plan as it was set. He moves it an hour on, and then takes it off, which asks first.
        compose.onNode(hasText("تلاوة الليل") and hasText("غيّره أو ألغِه")).performScrollTo().performClick()
        see("بثك")
        see("الجزء ٢")
        compose.onNodeWithContentDescription("الساعة التالية").performScrollTo().performClick()
        compose.onNode(hasText("احفظ التغيير") and button).performScrollTo().performClick()
        val nine = Instant.parse("2027-01-01T21:00:00Z").toEpochMilliseconds()
        until { known().lives.first { it.id == set.id }.at?.ms == nine }
        see("بثك القادم: اليوم ٩:٠٠ م")
        compose.onNode(hasText("تلاوة الليل") and hasText("غيّره أو ألغِه")).performScrollTo().performClick()
        compose.onNode(hasText("ألغِ هذا البث") and button).performScrollTo().performClick()
        see("تلغي هذا البث؟")
        tap("تراجع")
        assertTrue(known().lives.any { it.id == set.id })
        compose.onNode(hasText("ألغِ هذا البث") and button).performScrollTo().performClick()
        tap("ألغِ البث")
        until { known().lives.none { it.id == set.id } }
        see("بثك القادم: غدًا ٥:٠٠ ص")
        gone("تلاوة الليل")
        assertEquals(
            before,
            sent.events.toList(),
            "a person who holds a role is never counted, and the page has no name",
        )
    }

    @Test
    fun a_member_has_no_line_that_sets_a_live_and_an_owner_has_one() {
        notificationsAllowed(true)
        start(signedIn = Cast.sara)
        tap(DHIKR)
        see("البث القادم")
        listOf("بث جديد", "لك دور القارئ", "لك أن تتلو", "ما حدّدته").forEach(::gone)
        back()
        runBlocking {
            phone.session.signOut()
            phone.signInAs(Cast.owner)
        }
        tap(DHIKR)
        see("لك أن تتلو في البيت")
        see("بثك القادم: الجمعة ٨ يناير ٨:٠٠ م")
        see("بث جديد")
    }

    @Test
    fun the_page_of_every_live_lists_them_all_and_a_rows_bell_is_its_reminder() {
        notificationsAllowed(true)
        start(signedIn = Cast.sara)
        tap(DHIKR)
        see("البث القادم")
        tap(ALL)
        see(SCHEDULE)
        listOf(EVENING, DAWN, FRIDAY).forEach(::see)
        see("الحزب ١ ، يتكرر: كل يوم")
        see("الجمعة ٨ يناير ٨:٠٠ م ، القارئ: ${isolated("فاطمة")}")
        see("سورة الكهف ، يتكرر: الجمعة")
        assertTrue("screen_view{screen_name=live_schedule, from=dhikr}" in sent.events)

        // The phone lets the app notify: the row's press is the reminder, with no sheet before it.
        tapRow(FRIDAY)
        until { card(FRIDAY).reminded }
        gone(LEAVE)
        assertEquals(listOf("live_remind{on=yes}"), sent.events.filter { it.startsWith("live_remind") })
        // The page says what the reminder brings, under the list.
        see("نذكّرك بهذا البث")

        // Back on ذِكر the page is as it was left, and the other page's choice is the same schedule's.
        back()
        see("البث القادم")
        assertEquals(false, card(EVENING).reminded)
        back()
        see(QURAN)
    }

    @Test
    fun a_live_goes_on_air_with_its_card_and_the_main_pages_row_and_both_go_when_it_ends() {
        notificationsAllowed(true)
        start()
        gone(ON_AIR)

        // The reciter begins while the main page is in front: its row learns it by itself (H1b).
        runBlocking { house.script.stepTo(LiveScript.PEOPLE_ENTER) }
        see(ON_AIR)
        compose.onNode(hasText(DHIKR) and hasStateDescription(ON_AIR)).assertExists()

        // W2: the live's card, with who recites, how many listen and what was announced, and no way in yet.
        tap(DHIKR)
        see("البث المباشر")
        see("مباشر الآن")
        see(EVENING)
        see("القارئ: ${isolated("أحمد")}")
        see("الحزب ٣")
        val listening = card(EVENING).listeners
        assertTrue(listening >= FEW, "the scripted live has people in it")
        see("${digits(listening)} يستمعون")
        // The card's one way in is the live's own page (`LiveListenerJourneyTest` walks it). Listening from the card
        // waits for the live's sound, and the card says so.
        see(NO_WAY_IN)
        see("ادخل البث")
        listOf("استمع", "افتح البث").forEach(::gone)
        // «القادم»: the next live, as a row.
        see("القادم")
        see(DAWN)
        gone("البث القادم")

        // A break is on air still, and so is a live whose reciter dropped.
        runBlocking { house.script.stepTo(LiveScript.RECITER_DROPS) }
        assertEquals(Phase.ReciterAway, card(EVENING).phase)
        see("مباشر الآن")

        // It ends, and keeps its chat: the card goes while the page is in front, and the next live has its place.
        runBlocking { house.script.stepTo(LiveScript.ENDS) }
        gone("مباشر الآن")
        gone(NO_WAY_IN)
        see("البث القادم")
        see("غدًا ٥:٠٠ ص ، بعد ١٠ ساعات ، القارئ: ${isolated("أنس")}")
        back()
        see(QURAN)
        gone(ON_AIR)
        assertEquals(emptyList(), sent.events.filter { it.startsWith("live_") }, "nothing of a live is counted")
    }

    /**
     * The owner's own case, 27 December 2026: he began a live on one phone, and the other, open on ذِكر, did not show
     * it until he left the page and came back. What the word sets going on a phone is that its schedule is asked for
     * once more, by nothing on the page (`ScheduleWordTest`, in the module that hears it): so that is what is done
     * here for the word.
     */
    @Test
    fun an_open_page_follows_a_live_begun_and_ended_elsewhere_at_the_services_word_with_no_press() {
        val asked = AskedPhone(phone)
        notificationsAllowed(true)
        start(signedIn = Cast.sara, service = serviceModule { asked })
        tap(DHIKR)
        see("البث القادم")
        see(EVENING)
        // The page asked as it came on screen, and asks no more until its minute is over.
        until { asked.times > 0 }
        compose.waitForIdle()
        val before = asked.times

        // It begins on another phone. This one is not told what, and the page, by itself, goes on as it was.
        runBlocking { house.script.stepTo(LiveScript.PEOPLE_ENTER) }
        compose.waitForIdle()
        see("البث القادم")
        gone("مباشر الآن")
        assertEquals(before, asked.times, "neither the page nor its minute asked meanwhile")
        // The word: the card is there, on the page that was open all along.
        runBlocking { asked.schedule.refresh() }
        see("مباشر الآن")
        see(EVENING)
        gone("البث القادم")

        // The main page, which never asks for the schedule itself, follows the same word: it is over.
        back()
        see(ON_AIR)
        val onTheMainPage = asked.times
        runBlocking { house.script.stepTo(LiveScript.ENDS) }
        compose.waitForIdle()
        see(ON_AIR)
        assertEquals(onTheMainPage, asked.times)
        runBlocking { asked.schedule.refresh() }
        gone(ON_AIR)
    }

    /** [real] as a phone of the real service is: it knows of the schedule what it was last answered, and no more. */
    private class AskedPhone(real: Realtime) : Realtime by real {
        /** How often the schedule was asked for. */
        var times = 0
            private set

        override val schedule: Schedule = object : Schedule by real.schedule {
            override val state = MutableStateFlow(real.schedule.state.value)

            override suspend fun refresh(): Answer<Unit, Nothing> = real.schedule.refresh().also {
                times += 1
                state.value = real.schedule.state.value
            }
        }
    }

    @Test
    fun a_schedule_that_cannot_be_known_says_why_and_never_that_a_live_is_on_air() {
        notificationsAllowed(true)
        runBlocking { house.script.stepTo(LiveScript.BEGINS) }
        start()
        see(ON_AIR)

        // No connection: the row no longer says «مباشر», since the live may be over; ذِكر says E3's words.
        runBlocking { house.failWith(Cause.Offline) }
        gone(ON_AIR)
        tap(DHIKR)
        see("لا نعرف مواعيد البث دون اتصال")
        see("نعرضها حين يعود الاتصال.")
        gone("مباشر الآن")
        gone(EVENING)
        // The radio's card is whole and works as it did: the live's part is not the page.
        see("اضغط للاستماع")

        // A service that does not answer is another thing, and is said in its own line.
        runBlocking { house.failWith(Cause.Service) }
        see("تعذّرت معرفة مواعيد البث")
        see("الخدمة لا تستجيب الآن ، حاول بعد قليل.")
        gone("لا نعرف مواعيد البث دون اتصال")

        // Mended: «أعد المحاولة» asks again, and the live that is on air is there.
        runBlocking { house.failWith(null) }
        see("مباشر الآن")
        see(EVENING)
        assertEquals(
            listOf("screen_state{screen_name=dhikr, state=offline}", "screen_state{screen_name=dhikr, state=error}"),
            sent.events.filter { it.startsWith("screen_state") },
        )
    }

    /** The design's answers of 30 December 2026: a line with a button that mends does not wait on a page left. */
    @Test
    fun a_reminder_that_was_not_kept_says_so_until_the_page_is_left_for_another() {
        // A phone as the real service's is: the page goes on showing the schedule it was last answered.
        val asked = AskedPhone(phone)
        notificationsAllowed(true)
        start(signedIn = Cast.sara, service = serviceModule { asked })
        tap(DHIKR)
        see(EVENING)
        until { asked.times > 0 }
        runBlocking { house.failWith(Cause.Offline) }
        tap(REMIND)
        see(NOT_KEPT)
        see(RETRY)
        // The connection is back, and nothing was pressed: the line still offers to try again.
        runBlocking { house.failWith(null) }
        compose.waitForIdle()
        assertTrue(shows(NOT_KEPT) && !card(EVENING).reminded)

        // «الكل» opens the page of every live, and Back returns: the line did not wait on the page that was left.
        tap(ALL)
        see(SCHEDULE)
        gone(NOT_KEPT)
        back()
        see("البث القادم")
        assertFalse(shows(NOT_KEPT) || shows(RETRY))
        // The choice is as it was, and can be made again: the service keeps it, and the page says so once it asks.
        tap(REMIND)
        until { card(EVENING).reminded }
        runBlocking { asked.schedule.refresh() }
        see(REMINDED)
    }

    @Test
    fun a_person_who_holds_a_role_sees_the_same_and_nothing_of_it_is_counted() {
        notificationsAllowed(true)
        start(signedIn = Cast.moderator)
        compose.waitForIdle()
        val before = sent.events.toList()
        tap(DHIKR)
        see("البث القادم")
        tap(REMIND)
        until { card(EVENING).reminded }
        see(REMINDED)
        tap(ALL)
        see(SCHEDULE)
        assertEquals(before, sent.events.toList(), "a person who holds a role is never counted")
    }

    @Test
    fun a_build_with_no_service_shows_none_of_it_on_the_main_page_on_dhikr_or_on_the_radios_page() {
        start(service = null)
        // The main page: ذِكر's row has no mark and no state.
        gone(ON_AIR)
        compose.onNode(hasText(DHIKR)).assertExists()
        assertEquals(0, compose.onAllNodes(hasText(DHIKR) and anyState).fetchSemanticsNodes().size)
        nothingOfALive("the main page")

        // ذِكر: the two cards, and nothing under them.
        tap(DHIKR)
        see("تلاوة اليوم")
        see("اضغط للاستماع")
        nothingOfALive("ذِكر")

        // The radio's own page, which ذِكر's card opens.
        // Its middle is its dial, so it is pressed as a screen reader presses it, by its own action.
        compose.onNode(hasText("علي جابر") and button).performSemanticsAction(SemanticsActions.OnClick)
        see("إذاعة القرآن")
        nothingOfALive("the radio's page")
        assertEquals(emptyList(), sent.events.filter { it.startsWith("live_") || "live_schedule" in it })
    }

    // ---- The app's process

    /**
     * The app starts: over the stand-in, as a visitor or with [signedIn] kept from an earlier start; or with no
     * [service] at all, as every published build starts.
     */
    private fun start(signedIn: CastMember? = null, service: Module? = standInModule(house, PHONE)) {
        if (signedIn != null) runBlocking { phone.signInAs(signedIn) }
        startKoin {
            modules(
                appModules + listOfNotNull(service) + module {
                    single<Context> { app }
                    single<AnalyticsSink> { sent }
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
    }

    private fun notificationsAllowed(allowed: Boolean) {
        shadowOf(app.getSystemService(NotificationManager::class.java)).setNotificationsEnabled(allowed)
    }

    // ---- The steps

    /** The live titled [title], as the service's schedule has it for this phone now. */
    private fun known(): ScheduleState.Known = assertIs<ScheduleState.Known>(phone.schedule.state.value)

    private fun card(title: String): LiveCard =
        assertIs<ScheduleState.Known>(phone.schedule.state.value).lives.first { it.title == title }

    private fun digits(number: Int): String = number.toString().map { ARABIC_INDIC_ZERO + (it - '0') }.joinToString("")

    /** A name as a sentence holds it: set apart from the words around it. */
    private fun isolated(name: String): String = "⁨$name⁩"

    /** None of the words the live's part can put on a page is on this one. */
    private fun nothingOfALive(page: String) {
        compose.waitForIdle()
        LIVE_WORDS.forEach { words ->
            val said = hasText(words, substring = true) or hasContentDescription(words, substring = true)
            val found = compose.onAllNodes(said).fetchSemanticsNodes().size
            assertEquals(0, found, "«$words» is on $page, in a build with no service")
        }
    }

    /**
     * What says [words]. The reciter's «ابدأ» is a button of that word alone: the card «تلاوة اليوم» ends with the
     * same word before the reading is begun, among its own.
     */
    private fun saying(words: String): Int {
        val said = if (words == "ابدأ") hasTextExactly(words) else hasText(words) or hasContentDescription(words)
        return compose.onAllNodes(said).fetchSemanticsNodes().size
    }

    private fun shows(label: String): Boolean = saying(label) > 0

    private fun tap(text: String) {
        see(text)
        val pressed = compose.onAllNodes(hasText(text) and button).fetchSemanticsNodes().size
        // A button is read as one with its words; a word that is no button is pressed as it stands.
        if (pressed > 0) {
            compose.onAllNodes(hasText(text) and button).onLast().performClick()
        } else {
            compose.onNodeWithText(text).performClick()
        }
    }

    /** A row of a schedule is its bell's switch, whole. */
    private fun tapRow(title: String) {
        see(title)
        compose.onNode(hasText(title) and switch).performClick()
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
        const val PHONE = "this-phone"
        const val QURAN = "قُرآن"
        const val DHIKR = "ذِكر"
        const val ON_AIR = "مباشر"
        const val EVENING = "تلاوة المساء"
        const val DAWN = "تلاوة الفجر"
        const val FRIDAY = "تلاوة الجمعة"
        const val REMIND = "ذكّرني"
        const val REMINDED = "طُلب التذكير"
        const val NOT_KEPT = "تعذّر حفظ التذكير ، لا اتصال الآن."
        const val RETRY = "أعد المحاولة"
        const val LEAVE = "نذكّرك قبل البث"
        const val NO_BEGIN = "بدء البث من التطبيق يأتي مع الصوت ، في إصدار قادم. " +
            "الآن تحدّد الموعد ، فيظهر في المواعيد ويُذكَّر به من طلب."
        const val ALL = "الكل"
        const val SCHEDULE = "مواعيد البث"
        const val NO_WAY_IN = "الاستماع من هنا يأتي في إصدار قادم."
        const val ARABIC_INDIC_ZERO = '٠'
        const val WAIT = 30_000L

        /** From three on, the count is said with «يستمعون». */
        const val FEW = 3

        val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
        val switch = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)
        val anyState = SemanticsMatcher.keyIsDefined(SemanticsProperties.StateDescription)

        /** Every word the live's part can put on a page. */
        val LIVE_WORDS = listOf(
            "البث", "مباشر", "القادم", "هذا الأسبوع", "الكل", "ذكّرني", "التذكير", "مواعيد", "القارئ", "يستمع",
        )
    }
}

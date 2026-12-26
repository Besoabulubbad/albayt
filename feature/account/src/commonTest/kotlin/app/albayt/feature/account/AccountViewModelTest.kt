package app.albayt.feature.account

import app.albayt.core.analytics.Analytics
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.AccountRefusal
import app.albayt.core.live.PersonId
import app.albayt.core.live.Role
import app.albayt.core.navigation.AboutKey
import app.albayt.core.navigation.PictureKey
import app.albayt.core.navigation.RulesKey
import app.albayt.core.navigation.SettingsKey
import app.albayt.core.navigation.WhatWeKeepKey
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.OwnAccount
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionRefusal
import app.albayt.core.realtime.SessionState
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.runAppTest
import app.albayt.core.realtime.valueOrNull
import app.cash.turbine.test
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/**
 * حسابي (design v10 A1, A1b) with the sheets over it (A4, A4b, «عدّل», the question before خروج), over the stand-in
 * for the service, which answers by the rules the real one will answer by: every state of the page, every refusal
 * the stand-in can give, and a failure by each of the nine causes. The first tests hold the page of a build with no
 * service to what it has always been.
 */
class AccountViewModelTest {

    private val house = StandInHouse()
    private val phone = house.phone(PHONE)
    private val sent = RecordingSink()

    private fun viewModel(
        signIn: Boolean = false,
        session: Session = phone.session,
        account: OwnAccount = phone.account,
    ) = AccountViewModel(signIn, session, account, Analytics(sent))

    private fun TestScope.settle() = testScheduler.advanceUntilIdle()

    private fun AccountViewModel.who() = state.value.who

    private fun AccountViewModel.member() = assertIs<AccountWho.Member>(who())

    // ---- A build with no service, which is every published build

    @Test
    fun with_no_service_the_page_is_a_visitors_with_no_way_in_and_nothing_can_be_asked() = runAppTest {
        val page = viewModel(session = NoService.session, account = NoService.account)
        assertEquals(AccountUiState(AccountWho.Visitor(ways = emptyList())), page.state.value)
        settle()
        // Nothing the page could be sent opens anything of an account.
        listOf(
            AccountIntent.AskSignIn,
            AccountIntent.SignIn(SignInProvider.Google),
            AccountIntent.RetrySignIn,
            AccountIntent.Edit,
            AccountIntent.SaveName,
            AccountIntent.CopyNumber,
            AccountIntent.OpenPicture,
            AccountIntent.AskLeave,
            AccountIntent.AnswerLeave(leave = true),
            AccountIntent.AskDelete,
            AccountIntent.AnswerDelete(delete = true),
        ).forEach(page::onIntent)
        settle()
        assertEquals(AccountUiState(AccountWho.Visitor(ways = emptyList())), page.state.value)
        assertEquals(emptyList(), sent.events)
    }

    @Test
    fun with_no_service_the_key_that_opens_the_sign_in_opens_the_plain_page() = runAppTest {
        val page = viewModel(signIn = true, session = NoService.session, account = NoService.account)
        settle()
        assertNull(page.state.value.signIn, "a sheet with no way in is not shown")
        assertEquals(emptyList(), sent.events)
    }

    @Test
    fun the_rows_every_person_has_open_their_pages() = runAppTest {
        val page = viewModel(session = NoService.session, account = NoService.account)
        page.effects.test {
            page.onIntent(AccountIntent.OpenSettings)
            assertEquals(AccountEffect.Open(SettingsKey), awaitItem())
            page.onIntent(AccountIntent.OpenAbout)
            assertEquals(AccountEffect.Open(AboutKey), awaitItem())
            page.onIntent(AccountIntent.OpenRules)
            assertEquals(AccountEffect.Open(RulesKey), awaitItem())
            page.onIntent(AccountIntent.OpenWhatWeKeep)
            assertEquals(AccountEffect.Open(WhatWeKeepKey), awaitItem())
            page.onIntent(AccountIntent.Back)
            assertEquals(AccountEffect.Back, awaitItem())
        }
    }

    // ---- «الدخول» (A4)

    @Test
    fun a_visitor_in_a_build_with_a_way_in_is_offered_each_way_in_the_boards_order() = runAppTest {
        val page = viewModel()
        assertEquals(AccountWho.Visitor(listOf(SignInProvider.Google, SignInProvider.Apple)), page.who())
        assertNull(page.state.value.signIn, "حسابي opened by itself shows no sheet")

        page.onIntent(AccountIntent.AskSignIn)
        assertEquals(SignInSheet(listOf(SignInProvider.Google, SignInProvider.Apple)), page.state.value.signIn)
        assertEquals(listOf("sign_in_prompt{reason=account}"), sent.events)

        page.onIntent(AccountIntent.CloseSignIn)
        assertNull(page.state.value.signIn)
    }

    @Test
    fun a_build_with_one_way_in_draws_that_one_and_no_other() = runAppTest {
        val only = house.phone("apple-only", offered = setOf(SignInProvider.Apple))
        val page = viewModel(signIn = true, session = only.session, account = only.account)
        assertEquals(SignInSheet(listOf(SignInProvider.Apple)), page.state.value.signIn)
        // A way the sheet does not draw cannot be asked for.
        page.onIntent(AccountIntent.SignIn(SignInProvider.Google))
        settle()
        assertEquals(SignInSheet(listOf(SignInProvider.Apple)), page.state.value.signIn)
        assertEquals(listOf("sign_in_prompt{reason=account}"), sent.events)
    }

    @Test
    fun the_main_pages_way_in_opens_the_page_under_the_sheet_and_counts_the_asking_once() = runAppTest {
        val page = viewModel(signIn = true)
        assertNotNull(page.state.value.signIn, "from the page's first frame")
        settle()
        assertEquals(listOf("sign_in_prompt{reason=account}"), sent.events)
    }

    @Test
    fun a_press_signs_a_person_of_the_house_in_and_the_page_is_theirs() = runAppTest {
        phone.holds(Cast.sara.identity)
        val page = viewModel(signIn = true)
        page.onIntent(AccountIntent.SignIn(SignInProvider.Google))
        settle()

        val account = assertNotNull(house.accountOf(Cast.sara))
        assertNull(page.state.value.signIn, "the sheet has nothing left to ask")
        assertNull(page.state.value.naming, "a person who has a name is not asked for one")
        assertEquals(
            AccountWho.Member(
                name = "سارة",
                picture = Cast.sara.picture,
                role = Role.Member,
                number = account.number.digits,
                since = LocalDate.fromEpochDays(account.since.epochDay),
            ),
            page.who(),
        )
        assertEquals(
            listOf("sign_in_prompt{reason=account}", "sign_in_result{result=done, provider=google}"),
            sent.events,
        )
    }

    @Test
    fun while_a_sign_in_is_under_way_the_sheet_says_so_and_cannot_be_closed_or_pressed() = runAppTest {
        phone.holds(Cast.sara.identity).holds(Cast.nour.identity, SignInProvider.Apple)
        house.slow = 5.seconds
        val page = viewModel(signIn = true)
        page.onIntent(AccountIntent.SignIn(SignInProvider.Google))
        testScheduler.advanceTimeBy(1.seconds)
        assertEquals(SessionState.SigningIn(SignInProvider.Google), phone.session.state.value)
        assertEquals(SignInProvider.Google, page.state.value.signIn?.busy)

        // The provider's sheet is in front: ours neither closes nor starts a second sign-in.
        page.onIntent(AccountIntent.CloseSignIn)
        page.onIntent(AccountIntent.SignIn(SignInProvider.Apple))
        testScheduler.advanceTimeBy(1.seconds)
        assertEquals(SignInProvider.Google, page.state.value.signIn?.busy)

        settle()
        assertEquals("سارة", page.member().name, "the first press is the one that signed in")
    }

    @Test
    fun a_sheet_the_person_closed_at_the_provider_says_nothing_and_the_page_stays_as_it_was() = runAppTest {
        // Nothing was said of who signs in with this provider: its sheet is shown and closed.
        val page = viewModel(signIn = true)
        page.onIntent(AccountIntent.SignIn(SignInProvider.Apple))
        settle()
        assertEquals(SignInSheet(listOf(SignInProvider.Google, SignInProvider.Apple)), page.state.value.signIn)
        assertIs<AccountWho.Visitor>(page.who())
        assertEquals("sign_in_result{result=cancel, provider=apple}", sent.events.last())
        assertFalse(sent.events.any { it.startsWith("screen_state") }, "a closed sheet is no dead end")
    }

    @Test
    fun a_sign_in_fails_by_each_of_the_nine_causes_in_that_causes_own_form_and_trying_again_signs_in() =
        Cause.entries.forEach { cause ->
            runAppTest {
                val house = StandInHouse()
                val phone = house.phone(PHONE).holds(Cast.sara.identity)
                val sent = RecordingSink()
                val page = AccountViewModel(true, phone.session, phone.account, Analytics(sent))
                house.failWith(cause)
                page.onIntent(AccountIntent.SignIn(SignInProvider.Google))
                settle()

                val sheet = assertNotNull(page.state.value.signIn, "$cause: the sheet stays")
                assertNull(sheet.busy, "$cause: nothing is left turning")
                assertEquals(Problem.of(cause), sheet.failed, "$cause is said as itself, never as another")
                assertEquals(SignInProvider.Google, sheet.failedWith)
                assertIs<AccountWho.Visitor>(page.who(), "$cause: nobody is signed in")
                assertEquals("sign_in_result{result=error, provider=google}", sent.events[1])
                val dead = if (cause == Cause.Offline) "offline" else "error"
                assertEquals("screen_state{screen_name=sign_in, state=$dead}", sent.events[2])

                // Again, and it fails again: the second time says so, and the dead end is counted once in a visit.
                page.onIntent(AccountIntent.RetrySignIn)
                settle()
                assertEquals(Problem.of(cause, again = true), page.state.value.signIn?.failed)
                assertEquals(1, sent.events.count { it.startsWith("screen_state") })

                // The service is mended: «أعد المحاولة» tries the same way, and signs in.
                house.failWith(null)
                page.onIntent(AccountIntent.RetrySignIn)
                settle()
                assertEquals("سارة", page.member().name, "after $cause")
                assertNull(page.state.value.signIn)
                assertEquals("sign_in_result{result=done, provider=google}", sent.events.last())
            }
        }

    @Test
    fun a_phone_with_no_connection_cannot_sign_in_and_says_that_it_has_none() = runAppTest {
        phone.holds(Cast.sara.identity)
        phone.dropConnection()
        val page = viewModel(signIn = true)
        page.onIntent(AccountIntent.SignIn(SignInProvider.Google))
        settle()
        assertEquals(Problem.of(Cause.Offline), page.state.value.signIn?.failed)
        assertEquals("screen_state{screen_name=sign_in, state=offline}", sent.events.last())

        phone.comeBack()
        page.onIntent(AccountIntent.RetrySignIn)
        settle()
        assertEquals("سارة", page.member().name)
    }

    @Test
    fun a_failure_is_gone_once_another_way_is_tried() = runAppTest {
        phone.holds(Cast.sara.identity).holds(Cast.nour.identity, SignInProvider.Apple)
        house.failWith(Cause.Service)
        val page = viewModel(signIn = true)
        page.onIntent(AccountIntent.SignIn(SignInProvider.Google))
        settle()
        assertNotNull(page.state.value.signIn?.failed)
        house.failWith(null)
        page.onIntent(AccountIntent.SignIn(SignInProvider.Apple))
        settle()
        assertEquals("نور", page.member().name)
    }

    @Test
    fun a_way_in_the_service_does_not_offer_after_all_is_the_apps_fault_and_is_said_as_one() = runAppTest {
        val refusing = object : Session by phone.session {
            override suspend fun signIn(with: SignInProvider) = Answer.Refused(SessionRefusal.NotOffered)
        }
        val page = viewModel(signIn = true, session = refusing)
        page.onIntent(AccountIntent.SignIn(SignInProvider.Google))
        settle()
        assertEquals(Problem.of(Cause.Unexpected), page.state.value.signIn?.failed)
    }

    @Test
    fun a_person_who_signs_in_elsewhere_on_this_phone_closes_the_sheet() = runAppTest {
        val page = viewModel(signIn = true)
        settle()
        // The same phone, signed in while the sheet stands: the refusal «already signed in» can then not be met.
        phone.signInAs(Cast.omar)
        settle()
        assertNull(page.state.value.signIn)
        assertEquals("عمر", page.member().name)
    }

    @Test
    fun a_person_who_holds_a_role_is_signed_in_and_never_counted() = runAppTest {
        phone.holds(Cast.moderator.identity)
        val page = viewModel(signIn = true)
        page.onIntent(AccountIntent.SignIn(SignInProvider.Google))
        settle()
        assertEquals(Role.Moderator, page.member().role)
        assertEquals(listOf("sign_in_prompt{reason=account}"), sent.events, "asked as a visitor; nothing after")
    }

    // ---- The name people see (A4b)

    @Test
    fun a_first_sign_in_asks_for_the_name_people_see_starting_with_the_first_name_the_provider_gave() = runAppTest {
        phone.holds(Cast.newcomer)
        val page = viewModel(signIn = true)
        page.onIntent(AccountIntent.SignIn(SignInProvider.Google))
        settle()

        assertNull(page.member().name, "an account has no name until its person chooses one")
        assertEquals(NameSheet(first = true, text = "ريم"), page.state.value.naming)

        page.onIntent(AccountIntent.NameTyped("ريم السعيد"))
        page.onIntent(AccountIntent.SaveName)
        settle()
        assertNull(page.state.value.naming)
        assertEquals("ريم السعيد", page.member().name)
        assertEquals("ريم السعيد", phone.account.state.value.account?.name, "the service keeps it")
    }

    @Test
    fun a_provider_that_gives_no_name_leaves_the_field_empty_and_the_name_cannot_be_kept_until_it_may_be() =
        runAppTest {
            phone.holds(Cast.nameless)
            val page = viewModel(signIn = true)
            page.onIntent(AccountIntent.SignIn(SignInProvider.Google))
            settle()
            assertEquals(NameSheet(first = true, text = ""), page.state.value.naming)

            // Nothing, one letter, and spaces around one letter are no name: the service is not asked.
            listOf("", "ر", "  ر  ").forEach { short ->
                page.onIntent(AccountIntent.NameTyped(short))
                page.onIntent(AccountIntent.SaveName)
                settle()
                assertEquals(NameSheet(first = true, text = short), page.state.value.naming)
                assertNull(page.member().name)
            }

            // A key past thirty characters changes nothing.
            page.onIntent(AccountIntent.NameTyped("ا".repeat(40)))
            assertEquals("ا".repeat(30), page.state.value.naming?.text)
            page.onIntent(AccountIntent.SaveName)
            settle()
            assertEquals("ا".repeat(30), page.member().name)
        }

    @Test
    fun the_name_s_sheet_left_after_a_first_sign_in_leaves_the_page_and_asks_again_when_it_is_opened() =
        runAppTest {
            phone.holds(Cast.newcomer)
            phone.session.signIn(SignInProvider.Google)
            val page = viewModel()
            assertEquals(NameSheet(first = true, text = "ريم"), page.state.value.naming, "from the first frame")
            page.effects.test {
                page.onIntent(AccountIntent.CloseName)
                assertEquals(AccountEffect.Back, awaitItem())
            }
            assertNull(page.member().name)
            // The pictures are for a person who has a name: its letter is the first of them.
            page.onIntent(AccountIntent.OpenPicture)
            settle()
            // Opened again, it asks again.
            assertEquals(NameSheet(first = true, text = "ريم"), viewModel().state.value.naming)
        }

    @Test
    fun a_name_fails_to_be_kept_by_each_cause_and_the_sheet_keeps_what_was_typed() =
        Cause.entries.forEach { cause ->
            runAppTest {
                val house = StandInHouse()
                val phone = house.phone(PHONE).holds(Cast.newcomer)
                phone.session.signIn(SignInProvider.Google)
                val page = AccountViewModel(false, phone.session, phone.account, Analytics(RecordingSink()))
                page.onIntent(AccountIntent.NameTyped("ريم السعيد"))
                house.failWith(cause)
                page.onIntent(AccountIntent.SaveName)
                settle()
                assertEquals(
                    NameSheet(first = true, text = "ريم السعيد", failed = Problem.of(cause)),
                    page.state.value.naming,
                    "$cause",
                )
                assertNull(page.member().name, "$cause: nothing was kept")

                house.failWith(null)
                page.onIntent(AccountIntent.SaveName)
                settle()
                assertEquals("ريم السعيد", page.member().name, "after $cause")
                assertNull(page.state.value.naming)
            }
        }

    @Test
    fun while_a_name_is_on_its_way_the_sheet_says_so_and_takes_no_key() = runAppTest {
        phone.holds(Cast.newcomer)
        phone.session.signIn(SignInProvider.Google)
        val page = viewModel()
        house.slow = 5.seconds
        page.onIntent(AccountIntent.SaveName)
        testScheduler.advanceTimeBy(1.seconds)
        assertEquals(NameSheet(first = true, text = "ريم", saving = true), page.state.value.naming)
        page.onIntent(AccountIntent.NameTyped("غير ذلك"))
        page.onIntent(AccountIntent.CloseName)
        assertEquals(NameSheet(first = true, text = "ريم", saving = true), page.state.value.naming)
        settle()
        assertEquals("ريم", page.member().name)
    }

    @Test
    fun a_name_the_service_does_not_take_is_the_fields_fault_until_the_next_key() = runAppTest {
        phone.signInAs(Cast.sara)
        val strict = object : OwnAccount by phone.account {
            override suspend fun setName(name: String): Answer<Account, AccountRefusal> =
                Answer.Refused(AccountRefusal.NameTooLong)
        }
        val page = viewModel(account = strict)
        page.onIntent(AccountIntent.Edit)
        page.onIntent(AccountIntent.NameTyped("سارة الأمل"))
        page.onIntent(AccountIntent.SaveName)
        settle()
        assertEquals(NameSheet(first = false, text = "سارة الأمل", refused = true), page.state.value.naming)
        page.onIntent(AccountIntent.NameTyped("سارة"))
        assertEquals(NameSheet(first = false, text = "سارة"), page.state.value.naming)
    }

    // ---- «عدّل»

    @Test
    fun the_edit_sheet_starts_with_the_name_and_keeps_a_new_one() = runAppTest {
        phone.signInAs(Cast.sara)
        val page = viewModel()
        assertEquals("سارة", page.member().name, "signed in from the page's first frame")
        assertNull(page.state.value.naming)

        page.onIntent(AccountIntent.Edit)
        assertEquals(NameSheet(first = false, text = "سارة"), page.state.value.naming)
        page.onIntent(AccountIntent.NameTyped("  سارة   الأمل "))
        page.onIntent(AccountIntent.SaveName)
        settle()
        assertNull(page.state.value.naming)
        assertEquals("سارة الأمل", page.member().name, "kept without the spaces around it")
    }

    @Test
    fun the_same_name_asks_nothing_of_the_service_and_closing_the_sheet_changes_nothing() = runAppTest {
        phone.signInAs(Cast.sara)
        val page = viewModel()
        // The service would fail: it is not asked.
        house.failWith(Cause.Service)
        page.onIntent(AccountIntent.Edit)
        page.onIntent(AccountIntent.SaveName)
        settle()
        assertNull(page.state.value.naming)

        page.onIntent(AccountIntent.Edit)
        page.onIntent(AccountIntent.NameTyped("اسم آخر"))
        page.effects.test {
            page.onIntent(AccountIntent.CloseName)
            expectNoEvents()
        }
        assertNull(page.state.value.naming)
        assertEquals("سارة", page.member().name)
    }

    @Test
    fun the_circle_and_the_edit_sheets_row_open_the_pictures() = runAppTest {
        phone.signInAs(Cast.sara)
        val page = viewModel()
        page.effects.test {
            page.onIntent(AccountIntent.OpenPicture)
            assertEquals(AccountEffect.Open(PictureKey), awaitItem())
            page.onIntent(AccountIntent.Edit)
            page.onIntent(AccountIntent.OpenPicture)
            assertEquals(AccountEffect.Open(PictureKey), awaitItem())
        }
        assertNull(page.state.value.naming, "the sheet is closed under the pictures' page")
    }

    // ---- The head (A1, A1b)

    @Test
    fun the_number_is_copied_as_the_service_wrote_it_and_the_page_says_so_for_a_while() = runAppTest {
        phone.signInAs(Cast.sara)
        val page = viewModel()
        val number = page.member().number
        assertEquals(8, number.length)
        page.effects.test {
            page.onIntent(AccountIntent.CopyNumber)
            assertEquals(AccountEffect.Copy(number), awaitItem())
        }
        assertTrue(page.state.value.copied)
        page.onIntent(AccountIntent.CopiedShown)
        assertFalse(page.state.value.copied)
    }

    @Test
    fun every_role_reaches_the_head_and_a_role_given_elsewhere_arrives_by_itself() = runAppTest {
        Cast.everyone.forEach { one ->
            val other = house.phone("phone-of-${one.id.value}")
            other.signInAs(one)
            val page = viewModel(session = other.session, account = other.account)
            assertEquals(one.role, page.member().role, one.id.value)
        }

        phone.signInAs(Cast.sara)
        val page = viewModel()
        assertEquals(Role.Member, page.member().role)
        val owner = house.phone("the-owner").apply { signInAs(Cast.owner) }
        assertIs<Answer.Done<*>>(owner.house.setRole(PersonId("sara"), Role.Moderator))
        settle()
        assertEquals(Role.Moderator, page.member().role)
    }

    // ---- خروج

    @Test
    fun signing_out_asks_first_and_a_no_changes_nothing() = runAppTest {
        phone.signInAs(Cast.sara)
        val page = viewModel()
        page.onIntent(AccountIntent.AskLeave)
        assertEquals(LeaveSheet(), page.state.value.leaving)
        page.onIntent(AccountIntent.AnswerLeave(leave = false))
        settle()
        assertNull(page.state.value.leaving)
        assertIs<SessionState.SignedIn>(phone.session.state.value)
    }

    @Test
    fun a_yes_signs_out_and_the_page_is_a_visitors_with_its_way_in() = runAppTest {
        phone.signInAs(Cast.sara)
        val page = viewModel()
        page.onIntent(AccountIntent.CopyNumber)
        page.onIntent(AccountIntent.AskLeave)
        page.onIntent(AccountIntent.AnswerLeave(leave = true))
        settle()
        assertEquals(
            AccountUiState(AccountWho.Visitor(listOf(SignInProvider.Google, SignInProvider.Apple))),
            page.state.value,
        )
        assertIs<SessionState.SignedOut>(phone.session.state.value)
        assertNotNull(house.accountOf(Cast.sara), "signing out deletes nothing")
    }

    @Test
    fun signing_out_fails_by_each_cause_and_the_person_is_still_signed_in() =
        Cause.entries.forEach { cause ->
            runAppTest {
                val house = StandInHouse()
                val phone = house.phone(PHONE)
                phone.signInAs(Cast.sara)
                val page = AccountViewModel(false, phone.session, phone.account, Analytics(RecordingSink()))
                house.failWith(cause)
                page.onIntent(AccountIntent.AskLeave)
                page.onIntent(AccountIntent.AnswerLeave(leave = true))
                settle()
                assertEquals(LeaveSheet(failed = Problem.of(cause)), page.state.value.leaving, "$cause")
                assertEquals("سارة", page.member().name, "$cause")

                house.failWith(null)
                page.onIntent(AccountIntent.AnswerLeave(leave = true))
                settle()
                assertIs<AccountWho.Visitor>(page.who(), "after $cause")
                assertNull(page.state.value.leaving)
            }
        }

    @Test
    fun while_the_phone_signs_out_the_question_takes_no_second_answer() = runAppTest {
        phone.signInAs(Cast.sara)
        val page = viewModel()
        house.slow = 5.seconds
        page.onIntent(AccountIntent.AskLeave)
        page.onIntent(AccountIntent.AnswerLeave(leave = true))
        testScheduler.advanceTimeBy(1.seconds)
        assertEquals(LeaveSheet(busy = true), page.state.value.leaving)
        page.onIntent(AccountIntent.AnswerLeave(leave = false))
        assertEquals(LeaveSheet(busy = true), page.state.value.leaving)
        settle()
        assertIs<AccountWho.Visitor>(page.who())
    }

    @Test
    fun a_person_signed_out_elsewhere_finds_the_page_a_visitors_with_every_sheet_closed() = runAppTest {
        phone.signInAs(Cast.sara)
        val page = viewModel()
        page.onIntent(AccountIntent.Edit)
        settle()
        phone.session.signOut()
        settle()
        assertIs<AccountWho.Visitor>(page.who())
        assertNull(page.state.value.naming)
        // What the service now refuses, «not signed in», is not said: the page already shows it.
        page.onIntent(AccountIntent.AskLeave)
        assertNull(page.state.value.leaving)
    }

    // ---- Who is offered the way in

    @Test
    fun a_way_in_that_is_being_tried_says_so_and_one_that_is_not_does_not() = runAppTest {
        val trial = object : Session by NoService.session {
            override val state = MutableStateFlow<SessionState>(
                SessionState.SignedOut(setOf(SignInProvider.Google), onTrial = true),
            )
        }
        val page = viewModel(session = trial, account = NoService.account)
        assertEquals(AccountWho.Visitor(listOf(SignInProvider.Google), onTrial = true), page.who())
        // The switch «النسخ المبكرة» is turned off while the page is open: the way in goes, and its line with it.
        trial.state.value = SessionState.SignedOut(emptySet())
        settle()
        assertEquals(AccountUiState(AccountWho.Visitor()), page.state.value)
        trial.state.value = SessionState.SignedOut(setOf(SignInProvider.Google), onTrial = true)
        settle()
        assertEquals(AccountWho.Visitor(listOf(SignInProvider.Google), onTrial = true), page.who())
        // The stand-in's ways in are not a trial.
        assertEquals(false, assertIs<AccountWho.Visitor>(viewModel().who()).onTrial)
    }

    // ---- «احذف حسابي»

    @Test
    fun deleting_asks_first_and_a_no_deletes_nothing() = runAppTest {
        phone.signInAs(Cast.sara)
        val page = viewModel()
        page.onIntent(AccountIntent.AskDelete)
        assertEquals(DeleteSheet(), page.state.value.deleting)
        // One question at a time.
        page.onIntent(AccountIntent.AskLeave)
        assertNull(page.state.value.leaving)
        page.onIntent(AccountIntent.AnswerDelete(delete = false))
        settle()
        assertNull(page.state.value.deleting)
        assertIs<SessionState.SignedIn>(phone.session.state.value)
        assertNotNull(house.accountOf(Cast.sara))
        assertEquals(emptyList(), sent.events, "nothing of an account is counted")
    }

    @Test
    fun a_yes_deletes_the_account_and_signing_in_again_makes_a_new_one_with_a_new_number() = runAppTest {
        phone.holds(Cast.newcomer)
        val first = assertNotNull(phone.session.signIn(SignInProvider.Google).valueOrNull())
        phone.account.setName("ريم")
        val page = viewModel()
        page.onIntent(AccountIntent.AskDelete)
        page.onIntent(AccountIntent.AnswerDelete(delete = true))
        settle()
        assertEquals(
            AccountUiState(AccountWho.Visitor(listOf(SignInProvider.Google, SignInProvider.Apple))),
            page.state.value,
        )
        assertIs<SessionState.SignedOut>(phone.session.state.value)
        assertNull(phone.account.state.value.account)

        // The same person signs in again: an account with no name yet, and another number.
        page.onIntent(AccountIntent.AskSignIn)
        page.onIntent(AccountIntent.SignIn(SignInProvider.Google))
        settle()
        val second = assertNotNull(phone.account.state.value.account)
        assertTrue(first.number != second.number && first.id != second.id)
        assertNull(second.name)
        assertEquals(NameSheet(first = true, text = "ريم"), page.state.value.naming, "the name is asked for anew")
    }

    @Test
    fun deleting_fails_by_each_cause_and_the_account_is_still_there() =
        Cause.entries.forEach { cause ->
            runAppTest {
                val house = StandInHouse()
                val phone = house.phone(PHONE)
                phone.signInAs(Cast.sara)
                val page = AccountViewModel(false, phone.session, phone.account, Analytics(RecordingSink()))
                house.failWith(cause)
                page.onIntent(AccountIntent.AskDelete)
                page.onIntent(AccountIntent.AnswerDelete(delete = true))
                settle()
                assertEquals(DeleteSheet(failed = Problem.of(cause)), page.state.value.deleting, "$cause")
                assertEquals("سارة", page.member().name, "$cause")
                assertNotNull(house.accountOf(Cast.sara), "$cause")
                // A second failure in a row says so.
                page.onIntent(AccountIntent.AnswerDelete(delete = true))
                settle()
                assertEquals(DeleteSheet(failed = Problem.of(cause, again = true)), page.state.value.deleting, "$cause")

                house.failWith(null)
                page.onIntent(AccountIntent.AnswerDelete(delete = true))
                settle()
                assertIs<AccountWho.Visitor>(page.who(), "after $cause")
                assertNull(page.state.value.deleting)
                assertNull(house.accountOf(Cast.sara))
            }
        }

    @Test
    fun while_the_account_is_deleted_the_question_takes_no_second_answer() = runAppTest {
        phone.signInAs(Cast.sara)
        val page = viewModel()
        house.slow = 5.seconds
        page.onIntent(AccountIntent.AskDelete)
        page.onIntent(AccountIntent.AnswerDelete(delete = true))
        testScheduler.advanceTimeBy(1.seconds)
        assertEquals(DeleteSheet(busy = true), page.state.value.deleting)
        page.onIntent(AccountIntent.AnswerDelete(delete = false))
        assertEquals(DeleteSheet(busy = true), page.state.value.deleting)
        settle()
        assertIs<AccountWho.Visitor>(page.who())
    }

    @Test
    fun an_owner_is_not_offered_the_deletion_and_everyone_else_who_is_signed_in_is() = runAppTest {
        for (member in listOf(Cast.owner, Cast.topOwner)) {
            val phone = house.phone("phone-of-${member.id.value}")
            phone.signInAs(member)
            val page = viewModel(session = phone.session, account = phone.account)
            page.onIntent(AccountIntent.AskDelete)
            assertNull(page.state.value.deleting, member.id.value)
        }
        for (member in listOf(Cast.sara, Cast.reciter, Cast.moderator, Cast.seniorModerator)) {
            val phone = house.phone("phone-of-${member.id.value}")
            phone.signInAs(member)
            val page = viewModel(session = phone.session, account = phone.account)
            page.onIntent(AccountIntent.AskDelete)
            assertEquals(DeleteSheet(), page.state.value.deleting, member.id.value)
        }
    }

    @Test
    fun a_person_made_an_owner_while_the_question_is_open_is_told_that_an_owners_account_stays() = runAppTest {
        phone.signInAs(Cast.sara)
        val page = viewModel()
        page.onIntent(AccountIntent.AskDelete)
        // The service's word, whatever the page believed when it asked.
        val refusing = object : Session by phone.session {
            override suspend fun deleteAccount() = Answer.Refused(AccountRefusal.AnOwnerStays)
        }
        val asked = viewModel(session = refusing)
        asked.onIntent(AccountIntent.AskDelete)
        asked.onIntent(AccountIntent.AnswerDelete(delete = true))
        settle()
        assertEquals(DeleteSheet(refused = true), asked.state.value.deleting)
        assertIs<SessionState.SignedIn>(phone.session.state.value)
        // Yes again asks nothing: the sheet closes.
        asked.onIntent(AccountIntent.AnswerDelete(delete = true))
        settle()
        assertNull(asked.state.value.deleting)
        assertNotNull(house.accountOf(Cast.sara))
    }

    @Test
    fun an_account_already_deleted_elsewhere_closes_the_question_and_the_page_is_a_visitors() = runAppTest {
        phone.signInAs(Cast.sara)
        val page = viewModel()
        page.onIntent(AccountIntent.AskDelete)
        house.phone("another-phone").apply { signInAs(Cast.sara) }.session.deleteAccount()
        settle()
        assertIs<AccountWho.Visitor>(page.who())
        assertNull(page.state.value.deleting)
        page.onIntent(AccountIntent.AnswerDelete(delete = true))
        settle()
        assertNull(page.state.value.deleting)
    }

    // ---- The app closed and opened

    @Test
    fun a_page_made_anew_over_the_same_session_is_the_persons_from_its_first_frame() = runAppTest {
        phone.signInAs(Cast.moderator)
        val first = viewModel().state.value
        val again = viewModel().state.value
        assertEquals(first, again)
        assertEquals(Role.Moderator, assertIs<AccountWho.Member>(again.who).role)
        assertNull(again.signIn)
    }

    private companion object {
        const val PHONE = "this-phone"
    }
}

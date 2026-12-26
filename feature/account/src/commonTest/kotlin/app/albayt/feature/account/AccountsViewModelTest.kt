package app.albayt.feature.account

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.Role
import app.albayt.core.navigation.HousePersonKey
import app.albayt.core.realtime.House
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.CastMember
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.realtime.standin.StandInPhone
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlinx.coroutines.test.TestScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * The accounts (design v10 O3 for an owner, O3b for a «مشرف أول») over the stand-in for the service: whom the page is
 * for, the list and its chips, the search in each of its states, what each of the two may see of a person, a failure
 * by each of the nine causes, and a role changed by someone else while the page is open.
 */
class AccountsViewModelTest {

    private val house = StandInHouse()

    private fun page(session: Session, service: House) = AccountsViewModel(session, service)

    private fun page(phone: StandInPhone) = page(phone.session, phone.house)

    private fun TestScope.settle() = testScheduler.advanceUntilIdle()

    private fun AccountsViewModel.found() = assertIs<People.Found>(state.value.people).all

    private fun AccountsViewModel.names() = found().map { (it.name as? PersonName.Chosen)?.name }

    private fun AccountsViewModel.line(member: CastMember) =
        assertNotNull(found().firstOrNull { it.number == house.numberOf(member) }, "${member.id.value} is listed")

    private fun TestScope.type(page: AccountsViewModel, words: String) {
        page.onIntent(AccountsIntent.Typed(words))
        settle()
    }

    // ---- Whom the page is for

    @Test
    fun with_no_service_the_page_is_closed_and_asks_for_nothing() = runAppTest {
        val asked = Asked(NoService.house)
        val page = page(NoService.session, asked)
        assertEquals(HouseRefusal.NeedsAccount, page.state.value.closed, "from the page's first frame")
        listOf(
            AccountsIntent.Shown,
            AccountsIntent.Shown,
            AccountsIntent.Typed("سارة"),
            AccountsIntent.Search,
            AccountsIntent.Retry,
            AccountsIntent.Open("48217730"),
        ).forEach(page::onIntent)
        settle()
        assertEquals(emptyList(), asked.asks, "the service is never asked")
        assertEquals(AccountsUiState(closed = HouseRefusal.NeedsAccount), page.state.value)
    }

    @Test
    fun an_owner_has_the_list_a_senior_moderator_the_search_and_nobody_else_the_page() = runAppTest {
        for (owner in listOf(Cast.topOwner, Cast.owner)) {
            val state = page(house.phoneOf(owner)).state.value
            assertNull(state.closed, "${owner.role}")
            assertTrue(state.browses, "${owner.role} has the list of everyone")
        }
        for (senior in listOf(Cast.seniorModerator, Cast.otherSeniorModerator)) {
            val page = page(house.phoneOf(senior))
            assertNull(page.state.value.closed)
            assertFalse(page.state.value.browses, "a «مشرف أول» has no list")
            settle()
            assertEquals(People.Idle, page.state.value.people, "and nothing is listed before he types")
        }
        for (other in listOf(Cast.moderator, Cast.reciter, Cast.sara)) {
            val phone = house.phoneOf(other)
            val asked = Asked(phone.house)
            val page = page(phone.session, asked)
            assertEquals(HouseRefusal.NotForYourRole, page.state.value.closed, "${other.role}")
            page.onIntent(AccountsIntent.Typed("سارة"))
            settle()
            assertEquals(emptyList(), asked.asks, "${other.role}: nothing is asked")
            assertEquals(People.Idle, page.state.value.people, "${other.role}: and nobody is shown")
            assertEquals("", page.state.value.words)
        }
        val visitor = house.phone("nobody", offered = setOf(SignInProvider.Google))
        assertEquals(HouseRefusal.NeedsAccount, page(visitor).state.value.closed)
    }

    // ---- An owner's list (O3)

    @Test
    fun an_owner_is_shown_everyone_in_the_services_order_with_full_names_and_sign_in_emails() = runAppTest {
        val page = page(house.phoneOf(Cast.owner))
        assertEquals(People.Asking, page.state.value.people)
        settle()
        assertEquals(Cast.everyone.map { it.name }, page.names())
        Cast.everyone.forEach { member ->
            val line = page.line(member)
            assertEquals(member.role, line.role)
            assertEquals(member.picture, line.picture)
            assertEquals(member.identity.fullName, line.fullName)
            val email = member.identity.email?.let { PersonEmail.Address(it) } ?: PersonEmail.Hidden
            assertEquals(email, line.email, "${member.id.value}")
            assertTrue(line.opens, "an owner opens every person's page, their own and another owner's too")
        }
        // The one whose provider hid the email and gave no full name.
        assertEquals(PersonEmail.Hidden, page.line(Cast.layla).email)
        assertNull(page.line(Cast.layla).fullName)
    }

    @Test
    fun the_chips_leave_the_people_of_their_roles() = runAppTest {
        val page = page(house.phoneOf(Cast.owner))
        settle()
        val expected = mapOf(
            RoleFilter.All to Cast.everyone,
            RoleFilter.Owners to listOf(Cast.topOwner, Cast.owner),
            RoleFilter.Moderators to
                listOf(Cast.seniorModerator, Cast.otherSeniorModerator, Cast.moderator, Cast.otherModerator),
            RoleFilter.Reciters to listOf(Cast.reciter, Cast.otherReciter),
            RoleFilter.Members to listOf(Cast.sara, Cast.nour, Cast.omar, Cast.layla),
        )
        for ((filter, people) in expected) {
            page.onIntent(AccountsIntent.Filter(filter))
            assertEquals(filter, page.state.value.filter)
            assertEquals(people.map { house.numberOf(it) }, page.state.value.listed?.map { it.number }, "$filter")
        }
        assertEquals(Cast.everyone.size, page.found().size, "a chip narrows what is shown, not what was found")
    }

    @Test
    fun a_chip_with_nobody_under_it_is_an_empty_list_of_people_who_were_found() = runAppTest {
        val page = page(house.phoneOf(Cast.owner))
        type(page, "سارة")
        page.onIntent(AccountsIntent.Filter(RoleFilter.Reciters))
        assertEquals(1, page.found().size)
        assertEquals(emptyList(), page.state.value.listed)
    }

    @Test
    fun the_field_asks_the_service_to_find_by_name_full_name_number_and_the_whole_email() = runAppTest {
        val page = page(house.phoneOf(Cast.owner))
        settle()
        type(page, "أحمد")
        assertEquals(listOf("أحمد"), page.names(), "by the name people see")
        type(page, "الفاروق")
        assertEquals(listOf("عمر"), page.names(), "by the full name")
        type(page, house.numberOf(Cast.nour))
        assertEquals(listOf("نور"), page.names(), "by the account's number")
        type(page, "khalid@example.org")
        assertEquals(listOf("خالد"), page.names(), "by the whole email")

        // A part of an email finds nobody, also for an owner: the rule is the service's.
        type(page, "khalid@")
        assertEquals(emptyList(), page.found(), "a search that finds nobody is an empty list, not a failure")
        // The field emptied: everyone again.
        type(page, "")
        assertEquals(Cast.everyone.size, page.found().size)
    }

    @Test
    fun both_kinds_of_digits_find_an_account_by_its_number() = runAppTest {
        val page = page(house.phoneOf(Cast.owner))
        val number = house.numberOf(Cast.sara)
        val arabicIndic = number.map { '٠' + (it - '0') }.joinToString("")
        val eastern = number.map { '۰' + (it - '0') }.joinToString("")
        for (typed in listOf(number, arabicIndic, eastern, "  $arabicIndic ")) {
            type(page, typed)
            assertEquals(listOf("سارة"), page.names(), typed)
            assertEquals(typed, page.state.value.words, "the field keeps what was typed")
        }
        assertEquals("48217730", sought(" ٤٨٢١٧٧٣٠ "))
        assertEquals("48217730", sought("۴۸۲۱۷۷۳۰"))
        assertEquals("أبو يوسف 7", sought("أبو يوسف ٧"))
    }

    @Test
    fun the_service_is_asked_once_after_the_last_key_and_at_once_by_the_search_key() = runAppTest {
        val phone = house.phoneOf(Cast.owner)
        val asked = Asked(phone.house)
        val page = page(phone.session, asked)
        settle()
        asked.asks.clear()

        "سارة".indices.forEach { end ->
            page.onIntent(AccountsIntent.Typed("سارة".take(end + 1)))
            testScheduler.advanceTimeBy(100.milliseconds)
        }
        assertEquals(emptyList(), asked.asks, "nothing is asked while the word is being typed")
        assertEquals(Cast.everyone.size, page.found().size, "and what was found stays meanwhile")
        settle()
        assertEquals(listOf("find:سارة"), asked.asks)
        assertEquals(listOf("سارة"), page.names())

        // The keyboard's own key does not wait.
        page.onIntent(AccountsIntent.Typed("ليلى"))
        page.onIntent(AccountsIntent.Search)
        testScheduler.runCurrent()
        assertEquals(listOf("find:سارة", "find:ليلى"), asked.asks)
        settle()
        assertEquals(listOf("find:سارة", "find:ليلى"), asked.asks, "and the waiting ask was not asked a second time")
        assertEquals(listOf("ليلى"), page.names())
    }

    @Test
    fun an_owners_row_opens_its_persons_page_by_the_accounts_number() = runAppTest {
        val page = page(house.phoneOf(Cast.owner))
        settle()
        page.effects.test {
            page.onIntent(AccountsIntent.Open(house.numberOf(Cast.moderator)))
            assertEquals(AccountsEffect.Open(HousePersonKey(house.numberOf(Cast.moderator))), awaitItem())
            // A number that is no row's opens nothing.
            page.onIntent(AccountsIntent.Open("00000000"))
            page.onIntent(AccountsIntent.Back)
            assertEquals(AccountsEffect.Back, awaitItem())
        }
    }

    // ---- A «مشرف أول»'s search (O3b)

    @Test
    fun a_senior_moderator_sees_only_who_matches_with_full_names_and_no_email() = runAppTest {
        val page = page(house.phoneOf(Cast.seniorModerator))
        settle()
        assertEquals(People.Idle, page.state.value.people)

        type(page, "أ")
        val found = page.found()
        assertTrue(found.size in 2 until Cast.everyone.size, "some people, and not everyone: ${page.names()}")
        found.forEach { line ->
            val name = assertIs<PersonName.Chosen>(line.name).name
            assertTrue("أ" in name || "أ" in line.fullName.orEmpty(), "$name matches what was typed")
            assertEquals(PersonEmail.NotShown, line.email, "no email, hidden or not")
        }
        type(page, "أحمد")
        assertEquals("أحمد السالم", page.line(Cast.reciter).fullName, "he sees the full name beside the chosen one")

        // The field emptied: he has no list, so nothing is listed.
        type(page, "")
        assertEquals(People.Idle, page.state.value.people)
        type(page, "   ")
        assertEquals(People.Idle, page.state.value.people, "spaces are nothing typed")
    }

    @Test
    fun a_senior_moderator_is_shown_no_email_even_by_a_service_that_sends_one() = runAppTest {
        val phone = house.phoneOf(Cast.seniorModerator)
        val page = page(phone.session, Leaking(phone.house))
        type(page, "خالد")
        assertEquals(listOf("خالد"), page.names())
        assertEquals(PersonEmail.NotShown, page.found().single().email)
    }

    @Test
    fun a_senior_moderator_finds_a_person_by_the_whole_email_and_nobody_by_a_part_of_it() = runAppTest {
        val page = page(house.phoneOf(Cast.seniorModerator))
        type(page, "sara@example.org")
        assertEquals(listOf("سارة"), page.names())
        assertEquals(PersonEmail.NotShown, page.found().single().email, "found by it, and still not shown it")
        type(page, "sara@example")
        assertEquals(emptyList(), page.found())
    }

    @Test
    fun a_senior_moderators_row_opens_only_a_person_whose_role_is_his_to_change() = runAppTest {
        val page = page(house.phoneOf(Cast.seniorModerator))
        val opens = mapOf(
            Cast.topOwner to false,
            Cast.owner to false,
            Cast.otherSeniorModerator to false,
            Cast.seniorModerator to false, // himself: nobody changes their own role
            Cast.moderator to true,
            Cast.reciter to true,
            Cast.sara to true,
        )
        for ((person, open) in opens) {
            type(page, house.numberOf(person))
            assertEquals(open, page.line(person).opens, person.id.value)
            page.effects.test {
                page.onIntent(AccountsIntent.Open(house.numberOf(person)))
                if (open) assertEquals(AccountsEffect.Open(HousePersonKey(house.numberOf(person))), awaitItem())
                page.onIntent(AccountsIntent.Back)
                assertEquals(
                    AccountsEffect.Back,
                    awaitItem(),
                    "${person.id.value}: a row that leads nowhere opens nothing",
                )
            }
        }
    }

    // ---- Asking, and failing

    @Test
    fun while_the_service_is_asked_the_page_says_so_and_what_was_found_stays_under_a_new_search() = runAppTest {
        val phone = house.phoneOf(Cast.owner)
        house.slow = 5.seconds
        val page = page(phone)
        testScheduler.advanceTimeBy(1.seconds)
        assertEquals(People.Asking, page.state.value.people)
        settle()
        assertEquals(Cast.everyone.size, page.found().size)

        page.onIntent(AccountsIntent.Typed("سارة"))
        testScheduler.advanceTimeBy(2.seconds)
        assertEquals(Cast.everyone.size, page.found().size, "the list is not taken away while the new one is asked")
        settle()
        assertEquals(listOf("سارة"), page.names())
    }

    @Test
    fun a_list_that_could_not_be_asked_says_its_cause_for_each_of_the_nine_and_trying_again_shows_it() =
        Cause.entries.forEach { cause ->
            runAppTest {
                val house = StandInHouse()
                val phone = house.phoneOf(Cast.owner)
                house.failWith(cause)
                val page = AccountsViewModel(phone.session, phone.house)
                settle()
                assertEquals(People.Failed(Problem.of(cause)), page.state.value.people, "$cause")
                assertNull(page.state.value.closed, "$cause: a failure closes nothing")

                page.onIntent(AccountsIntent.Retry)
                settle()
                assertEquals(People.Failed(Problem.of(cause, again = true)), page.state.value.people, "$cause again")

                house.failWith(null)
                page.onIntent(AccountsIntent.Retry)
                settle()
                assertEquals(Cast.everyone.size, assertIs<People.Found>(page.state.value.people).all.size, "$cause")
            }
        }

    @Test
    fun a_search_that_could_not_be_asked_says_so_to_a_senior_moderator_and_tries_the_same_words_again() = runAppTest {
        val phone = house.phoneOf(Cast.seniorModerator)
        val page = page(phone)
        phone.dropConnection()
        type(page, "سارة")
        assertEquals(People.Failed(Problem.of(Cause.Offline)), page.state.value.people)
        assertEquals("سارة", page.state.value.words, "what was typed stays in the field")

        phone.comeBack()
        page.onIntent(AccountsIntent.Retry)
        settle()
        assertEquals(listOf("سارة"), page.names())
    }

    @Test
    fun a_list_on_the_page_is_kept_when_asking_for_it_again_fails() = runAppTest {
        val phone = house.phoneOf(Cast.owner)
        val page = page(phone)
        page.onIntent(AccountsIntent.Shown)
        settle()
        phone.dropConnection()
        page.onIntent(AccountsIntent.Shown)
        settle()
        assertEquals(Cast.everyone.size, page.found().size, "nothing the person asked for failed")
    }

    // ---- What others change while the page is open

    @Test
    fun a_role_given_by_someone_else_reaches_an_owners_list_by_itself() = runAppTest {
        val page = page(house.phoneOf(Cast.owner))
        val top = house.phoneOf(Cast.topOwner)
        settle()
        assertEquals(Role.Member, page.line(Cast.sara).role)

        top.house.setRole(Cast.sara.id, Role.Reciter)
        settle()
        assertEquals(Role.Reciter, page.line(Cast.sara).role, "the record gained a line, and the list was asked again")
    }

    @Test
    fun the_list_is_asked_again_when_the_page_returns_so_a_senior_moderator_sees_the_role_he_gave() = runAppTest {
        val phone = house.phoneOf(Cast.seniorModerator)
        val page = page(phone)
        page.onIntent(AccountsIntent.Shown)
        type(page, "سارة")
        assertEquals(Role.Member, page.line(Cast.sara).role)

        // On the person's page he gives a role; then he is back.
        phone.house.setRole(Cast.sara.id, Role.Moderator)
        settle()
        assertEquals(Role.Member, page.line(Cast.sara).role, "nothing tells his phone: he has no record")
        page.onIntent(AccountsIntent.Shown)
        settle()
        assertEquals(Role.Moderator, page.line(Cast.sara).role)
    }

    @Test
    fun a_person_whose_role_is_taken_while_the_page_is_open_finds_it_closed_and_holding_nobody() = runAppTest {
        val phone = house.phoneOf(Cast.seniorModerator)
        val owner = house.phoneOf(Cast.owner)
        val page = page(phone)
        type(page, "سارة")
        assertEquals(1, page.found().size)

        owner.house.setRole(Cast.seniorModerator.id, Role.Moderator)
        settle()
        assertEquals(
            AccountsUiState(closed = HouseRefusal.NotForYourRole),
            page.state.value,
            "the reason, and nothing of anyone",
        )
        page.effects.test {
            page.onIntent(AccountsIntent.Open(house.numberOf(Cast.sara)))
            page.onIntent(AccountsIntent.Back)
            assertEquals(AccountsEffect.Back, awaitItem())
        }
    }

    @Test
    fun a_senior_moderator_made_an_owner_finds_the_page_the_owners_with_everyone_listed() = runAppTest {
        // Owners are named on the server only; the stand-in's sign-in stands for it here.
        val phone = house.phoneOf(Cast.seniorModerator)
        val page = page(phone)
        settle()
        assertFalse(page.state.value.browses)
        phone.session.signOut()
        settle()
        assertEquals(HouseRefusal.NeedsAccount, page.state.value.closed)
        phone.signInAs(Cast.owner)
        settle()
        assertTrue(page.state.value.browses)
        assertEquals(Cast.everyone.size, page.found().size)
    }

    @Test
    fun the_services_own_no_closes_a_page_the_phone_still_believed_was_its_persons() = runAppTest {
        val believed = house.phoneOf(Cast.owner)
        val answered = house.phoneOf(Cast.sara)
        val page = page(believed.session, Believing(believed.house, answered.house))
        settle()
        assertEquals(HouseRefusal.NotForYourRole, page.state.value.closed, "the service decides")
        assertEquals(People.Idle, page.state.value.people)
    }
}

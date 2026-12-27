package app.albayt.feature.account

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.Role
import app.albayt.core.live.RoleRefusal
import app.albayt.core.realtime.Answer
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
 * «حساب» (design v10 O4, O4b, O4c) over the stand-in for the service, which runs the real rules: the person as each
 * of the three who may open the page sees them, a role given, taken away, lowered and undone, ownership taken, every
 * refusal, a failure by each of the nine causes, and a role changed by someone else while the page is open.
 */
class PersonViewModelTest {

    private val house = StandInHouse()

    private fun page(phone: StandInPhone, of: CastMember, service: House = phone.house) =
        PersonViewModel(house.numberOf(of), phone.session, service)

    private fun page(number: String, session: Session, service: House) = PersonViewModel(number, session, service)

    private fun TestScope.settle() = testScheduler.advanceUntilIdle()

    private fun PersonViewModel.shown() = assertIs<PersonBody.Shown>(state.value.body).person

    private fun role(of: CastMember): Role = assertNotNull(house.accountOf(of)).role

    private suspend fun record(): List<Pair<Role, Role>> =
        house.phoneOf(
            Cast.topOwner,
            "the-record",
        ).house.state.value.record.orEmpty().map { it.change.from to it.change.to }

    // ---- Whom the page is for, and who is on it

    @Test
    fun with_no_service_the_page_is_closed_and_asks_for_nothing() = runAppTest {
        val asked = Asked(NoService.house)
        val page = page("48217730", NoService.session, asked)
        assertEquals(HouseRefusal.NeedsAccount, page.state.value.closed, "from the page's first frame")
        listOf(
            PersonIntent.Retry,
            PersonIntent.Choose(Role.Moderator),
            PersonIntent.AskRemoveOwnership,
            PersonIntent.Answer(take = true),
            PersonIntent.RetryChange,
            PersonIntent.Undo,
        ).forEach(page::onIntent)
        settle()
        assertEquals(emptyList(), asked.asks, "the service is never asked")
        assertEquals(PersonUiState(closed = HouseRefusal.NeedsAccount), page.state.value)
    }

    @Test
    fun the_page_is_closed_to_everyone_but_an_owner_and_a_senior_moderator() = runAppTest {
        for (other in listOf(Cast.moderator, Cast.reciter, Cast.nour)) {
            val phone = house.phoneOf(other)
            val asked = Asked(phone.house)
            val page = page(house.numberOf(Cast.sara), phone.session, asked)
            settle()
            assertEquals(PersonUiState(closed = HouseRefusal.NotForYourRole), page.state.value, "${other.role}")
            assertEquals(emptyList(), asked.asks, "${other.role}: nothing of anyone is asked for")
        }
        val visitor = house.phone("nobody", offered = setOf(SignInProvider.Google))
        assertEquals(HouseRefusal.NeedsAccount, page(visitor, Cast.sara).state.value.closed)
    }

    @Test
    fun an_owner_sees_who_the_person_is_with_the_email_and_may_give_any_of_the_four_roles() = runAppTest {
        val page = page(house.phoneOf(Cast.owner), Cast.moderator)
        assertEquals(PersonBody.Asking, page.state.value.body)
        settle()
        val account = assertNotNull(house.accountOf(Cast.moderator))
        assertEquals(
            PersonShown(
                name = PersonName.Chosen("خالد"),
                picture = Cast.moderator.picture,
                role = Role.Moderator,
                fullName = "خالد العمر",
                email = PersonEmail.Address("khalid@example.org"),
                number = account.number.digits,
                since = LocalDate.fromEpochDays(account.since.epochDay),
                choices = listOf(Role.Member, Role.Reciter, Role.Moderator, Role.SeniorModerator),
                removesOwnership = false,
            ),
            page.shown(),
        )
    }

    @Test
    fun a_senior_moderator_sees_the_full_name_and_no_email_and_three_roles() = runAppTest {
        val phone = house.phoneOf(Cast.seniorModerator)
        val page = page(phone, Cast.moderator, Leaking(phone.house))
        settle()
        val shown = page.shown()
        assertEquals("خالد العمر", shown.fullName)
        assertEquals(PersonEmail.NotShown, shown.email, "also from a service that sent one")
        assertEquals(listOf(Role.Member, Role.Reciter, Role.Moderator), shown.choices, "no «مشرف أول» among them")
        assertFalse(shown.removesOwnership)
    }

    @Test
    fun a_person_who_hid_the_email_is_shown_as_such_to_an_owner() = runAppTest {
        val page = page(house.phoneOf(Cast.owner), Cast.layla)
        settle()
        assertEquals(PersonEmail.Hidden, page.shown().email)
        assertNull(page.shown().fullName, "the provider gave none")
        assertEquals(listOf(Role.Member, Role.Reciter, Role.Moderator, Role.SeniorModerator), page.shown().choices)
    }

    @Test
    fun there_is_nothing_to_choose_where_the_role_is_not_the_askers_to_change() = runAppTest {
        val senior = house.phoneOf(Cast.seniorModerator)
        val owner = house.phoneOf(Cast.owner)
        val top = house.phoneOf(Cast.topOwner)
        val nothing = listOf(
            senior to Cast.owner, // an owner's role is never a «مشرف أول»'s
            senior to Cast.topOwner,
            senior to Cast.otherSeniorModerator, // only an owner unmakes a «مشرف أول»
            senior to Cast.seniorModerator, // nobody changes their own role
            owner to Cast.owner,
            owner to Cast.topOwner, // nobody removes the top owner
            top to Cast.topOwner,
        )
        for ((phone, person) in nothing) {
            val page = page(phone, person)
            settle()
            val shown = page.shown()
            assertEquals(emptyList(), shown.choices, "${person.id.value}")
            assertFalse(shown.removesOwnership, "${person.id.value}")
            // Nothing the page could be sent changes anything.
            Role.entries.forEach { page.onIntent(PersonIntent.Choose(it)) }
            page.onIntent(PersonIntent.AskRemoveOwnership)
            settle()
            assertNull(page.state.value.question)
            assertEquals(person.role, role(person))
        }
        assertEquals(emptyList(), record(), "and nothing was written")
    }

    @Test
    fun only_the_top_owner_may_take_ownership_from_an_owner() = runAppTest {
        val top = page(house.phoneOf(Cast.topOwner), Cast.owner)
        settle()
        assertTrue(top.shown().removesOwnership)
        assertEquals(emptyList(), top.shown().choices, "an owner's page has no roles to choose: O4c")
    }

    @Test
    fun a_number_that_is_nobodys_and_an_account_deleted_since_say_that_there_is_no_such_account() = runAppTest {
        val owner = house.phoneOf(Cast.owner)
        val nobody = page("10000000", owner.session, owner.house)
        settle()
        assertEquals(PersonBody.Gone, nobody.state.value.body)

        // A person whose chosen name holds another's number is not taken for that other.
        val number = house.numberOf(Cast.sara)
        house.phoneOf(Cast.nour).account.setName("نور $number")
        val sara = page(number, owner.session, owner.house)
        settle()
        assertEquals(PersonName.Chosen("سارة"), sara.shown().name)

        house.phoneOf(Cast.sara).session.deleteAccount()
        val gone = page(number, owner.session, owner.house)
        settle()
        assertEquals(PersonBody.Gone, gone.state.value.body)
    }

    @Test
    fun a_person_who_could_not_be_asked_for_says_its_cause_for_each_of_the_nine_and_trying_again_shows_them() =
        Cause.entries.forEach { cause ->
            runAppTest {
                val house = StandInHouse()
                val phone = house.phoneOf(Cast.owner)
                house.failWith(cause)
                val page = PersonViewModel(house.numberOf(Cast.sara), phone.session, phone.house)
                settle()
                assertEquals(PersonBody.Failed(Problem.of(cause)), page.state.value.body, "$cause")
                page.onIntent(PersonIntent.Retry)
                settle()
                assertEquals(PersonBody.Failed(Problem.of(cause, again = true)), page.state.value.body, "$cause")

                house.failWith(null)
                page.onIntent(PersonIntent.Retry)
                settle()
                assertEquals(PersonName.Chosen("سارة"), page.shown().name, "after $cause")
            }
        }

    // ---- A role given

    @Test
    fun giving_a_role_asks_nothing_takes_effect_at_the_service_and_is_said_with_a_way_to_undo_it() = runAppTest {
        val phone = house.phoneOf(Cast.owner)
        val page = page(phone, Cast.sara)
        settle()
        house.slow = 5.seconds
        page.onIntent(PersonIntent.Choose(Role.Reciter))
        testScheduler.advanceTimeBy(1.seconds)
        assertTrue(page.state.value.saving, "the line says it is on its way")
        assertNull(page.state.value.question, "giving asks nothing")
        assertEquals(Role.Member, page.shown().role, "and the role shown is still the service's")
        // A second press while the first is on its way does nothing.
        page.onIntent(PersonIntent.Choose(Role.Moderator))
        settle()
        house.slow = 0.seconds

        assertFalse(page.state.value.saving)
        assertEquals(Role.Reciter, page.shown().role)
        assertEquals(Role.Reciter, role(Cast.sara), "the service gave it")
        assertEquals(RoleGiven(Role.Reciter, before = Role.Member), page.state.value.given)
        assertEquals(listOf(Role.Member to Role.Reciter), record(), "and wrote it, once")
        assertEquals(
            listOf(Role.Member, Role.Reciter, Role.Moderator, Role.SeniorModerator),
            page.shown().choices,
            "the choices are the service's own, asked for again",
        )

        // The line has been shown its five seconds.
        page.onIntent(PersonIntent.GivenShown)
        assertNull(page.state.value.given)
        page.onIntent(PersonIntent.Undo)
        settle()
        assertEquals(Role.Reciter, role(Cast.sara), "«تراجع» is gone with its line")
    }

    @Test
    fun undoing_a_role_just_given_takes_it_back_and_both_are_in_the_record() = runAppTest {
        val page = page(house.phoneOf(Cast.seniorModerator), Cast.sara)
        settle()
        page.onIntent(PersonIntent.Choose(Role.Moderator))
        settle()
        assertEquals(RoleGiven(Role.Moderator, before = Role.Member), page.state.value.given)

        page.onIntent(PersonIntent.Undo)
        settle()
        assertEquals(Role.Member, page.shown().role)
        assertEquals(Role.Member, role(Cast.sara))
        assertNull(page.state.value.given, "an undo has no line of its own")
        assertNull(page.state.value.question, "and is not asked about: the person asked for it")
        assertEquals(listOf(Role.Moderator to Role.Member, Role.Member to Role.Moderator), record())
    }

    @Test
    fun a_moderator_made_a_senior_moderator_loses_nothing_so_nothing_is_asked() = runAppTest {
        val page = page(house.phoneOf(Cast.owner), Cast.moderator)
        settle()
        page.onIntent(PersonIntent.Choose(Role.SeniorModerator))
        settle()
        assertNull(page.state.value.question)
        assertEquals(Role.SeniorModerator, role(Cast.moderator))
        assertEquals(RoleGiven(Role.SeniorModerator, before = Role.Moderator), page.state.value.given)
    }

    @Test
    fun a_press_on_the_role_the_person_holds_or_on_one_not_offered_does_nothing() = runAppTest {
        val phone = house.phoneOf(Cast.seniorModerator)
        val asked = Asked(phone.house)
        val page = page(phone, Cast.moderator, asked)
        settle()
        asked.asks.clear()
        page.onIntent(PersonIntent.Choose(Role.Moderator))
        page.onIntent(PersonIntent.Choose(Role.SeniorModerator)) // not a «مشرف أول»'s to give, and not drawn
        page.onIntent(PersonIntent.Choose(Role.Owner))
        page.onIntent(PersonIntent.Choose(Role.Visitor))
        settle()
        assertEquals(emptyList(), asked.asks)
        assertNull(page.state.value.question)
    }

    // ---- A role taken away or lowered (O4b)

    @Test
    fun taking_a_role_away_is_asked_about_first_and_changes_nothing_until_it_is_answered() = runAppTest {
        val page = page(house.phoneOf(Cast.owner), Cast.moderator)
        settle()
        page.onIntent(PersonIntent.Choose(Role.Member))
        settle()
        assertEquals(RoleQuestion(from = Role.Moderator, to = Role.Member), page.state.value.question)
        assertEquals(Role.Moderator, role(Cast.moderator), "nothing was asked of the service")

        // «تراجع»: the sheet goes and nothing changed.
        page.onIntent(PersonIntent.Answer(take = false))
        assertNull(page.state.value.question)
        settle()
        assertEquals(Role.Moderator, role(Cast.moderator))

        page.onIntent(PersonIntent.Choose(Role.Member))
        house.slow = 5.seconds
        page.onIntent(PersonIntent.Answer(take = true))
        testScheduler.advanceTimeBy(1.seconds)
        assertEquals(true, page.state.value.question?.busy, "the sheet stays while it is asked")
        // Neither answer can be given twice.
        page.onIntent(PersonIntent.Answer(take = false))
        page.onIntent(PersonIntent.Answer(take = true))
        settle()
        house.slow = 0.seconds

        assertNull(page.state.value.question)
        assertEquals(Role.Member, page.shown().role)
        assertEquals(Role.Member, role(Cast.moderator))
        assertNull(page.state.value.given, "a role taken was asked about, and has no line to undo it")
        assertEquals(listOf(Role.Moderator to Role.Member), record())
    }

    @Test
    fun every_change_that_takes_something_away_is_asked_about_and_no_other() {
        val asked = mapOf(
            (Role.Reciter to Role.Member) to true,
            (Role.Reciter to Role.Moderator) to true, // a reciter made a moderator recites no longer
            (Role.Reciter to Role.SeniorModerator) to true,
            (Role.Moderator to Role.Member) to true,
            (Role.Moderator to Role.Reciter) to true,
            (Role.Moderator to Role.SeniorModerator) to false, // everything a moderator does, and more
            (Role.SeniorModerator to Role.Member) to true,
            (Role.SeniorModerator to Role.Reciter) to true,
            (Role.SeniorModerator to Role.Moderator) to true,
            (Role.Owner to Role.Member) to true,
            (Role.Member to Role.Reciter) to false,
            (Role.Member to Role.Moderator) to false,
            (Role.Member to Role.SeniorModerator) to false,
        )
        for ((change, question) in asked) {
            assertEquals(question, takesAway(change.first, change.second), "$change")
        }
        Role.entries.forEach { assertFalse(takesAway(it, it), "$it to itself is no change") }
    }

    @Test
    fun a_role_lowered_is_asked_about_and_given_in_the_place_of_the_one_held() = runAppTest {
        val page = page(house.phoneOf(Cast.owner), Cast.seniorModerator)
        settle()
        page.onIntent(PersonIntent.Choose(Role.Moderator))
        assertEquals(RoleQuestion(from = Role.SeniorModerator, to = Role.Moderator), page.state.value.question)
        page.onIntent(PersonIntent.Answer(take = true))
        settle()
        assertEquals(Role.Moderator, role(Cast.seniorModerator))
        assertEquals(Role.Moderator, page.shown().role)
    }

    @Test
    fun the_top_owner_takes_ownership_after_one_question_and_the_person_is_then_a_member_like_any() = runAppTest {
        val page = page(house.phoneOf(Cast.topOwner), Cast.owner)
        settle()
        page.onIntent(PersonIntent.AskRemoveOwnership)
        assertEquals(RoleQuestion(from = Role.Owner, to = Role.Member), page.state.value.question)
        assertEquals(Role.Owner, role(Cast.owner))

        page.onIntent(PersonIntent.Answer(take = true))
        settle()
        assertNull(page.state.value.question)
        assertEquals(Role.Member, role(Cast.owner))
        val shown = page.shown()
        assertEquals(Role.Member, shown.role)
        assertFalse(shown.removesOwnership)
        assertEquals(listOf(Role.Member, Role.Reciter, Role.Moderator, Role.SeniorModerator), shown.choices)
        assertEquals(listOf(Role.Owner to Role.Member), record())
    }

    // ---- Failing

    @Test
    fun a_role_that_could_not_be_given_says_its_cause_for_each_of_the_nine_and_trying_again_gives_it() =
        Cause.entries.forEach { cause ->
            runAppTest {
                val house = StandInHouse()
                val phone = house.phoneOf(Cast.owner)
                val page = PersonViewModel(house.numberOf(Cast.sara), phone.session, phone.house)
                settle()
                house.failWith(cause)
                page.onIntent(PersonIntent.Choose(Role.Reciter))
                settle()
                assertEquals(Problem.of(cause), page.state.value.failed, "$cause is said as itself")
                assertFalse(page.state.value.saving, "$cause: nothing is left turning")
                assertEquals(Role.Member, page.shown().role, "$cause: nothing changed")

                page.onIntent(PersonIntent.RetryChange)
                settle()
                assertEquals(Problem.of(cause, again = true), page.state.value.failed, "$cause, a second time")

                house.failWith(null)
                page.onIntent(PersonIntent.RetryChange)
                settle()
                assertNull(page.state.value.failed)
                assertEquals(Role.Reciter, page.shown().role, "after $cause")
                assertEquals(Role.Reciter, house.accountOf(Cast.sara)?.role)
            }
        }

    @Test
    fun a_role_that_could_not_be_taken_says_its_cause_in_the_question_and_yes_again_takes_it() =
        Cause.entries.forEach { cause ->
            runAppTest {
                val house = StandInHouse()
                val phone = house.phoneOf(Cast.owner)
                val page = PersonViewModel(house.numberOf(Cast.reciter), phone.session, phone.house)
                settle()
                page.onIntent(PersonIntent.Choose(Role.Member))
                house.failWith(cause)
                page.onIntent(PersonIntent.Answer(take = true))
                settle()
                val failed = RoleQuestion(Role.Reciter, Role.Member, failed = Problem.of(cause))
                assertEquals(failed, page.state.value.question, "$cause: the sheet stays, and says why")
                assertNull(page.state.value.failed, "$cause: said once, where it was asked")
                assertEquals(Role.Reciter, house.accountOf(Cast.reciter)?.role, "$cause: nothing changed")

                house.failWith(null)
                page.onIntent(PersonIntent.Answer(take = true))
                settle()
                assertNull(page.state.value.question)
                assertEquals(Role.Member, house.accountOf(Cast.reciter)?.role, "after $cause")
            }
        }

    @Test
    fun with_no_connection_the_page_says_so_and_gives_the_role_once_it_is_back() = runAppTest {
        val phone = house.phoneOf(Cast.seniorModerator)
        val page = page(phone, Cast.sara)
        settle()
        phone.dropConnection()
        page.onIntent(PersonIntent.Choose(Role.Reciter))
        settle()
        assertEquals(Problem.of(Cause.Offline), page.state.value.failed)
        assertEquals(Role.Member, role(Cast.sara))

        phone.comeBack()
        page.onIntent(PersonIntent.RetryChange)
        settle()
        assertEquals(Role.Reciter, role(Cast.sara))
        assertNull(page.state.value.failed)
    }

    // ---- Refused: the service runs the real rules, and every reason is said as itself

    @Test
    fun a_role_someone_else_gave_first_is_refused_as_held_already_and_the_page_shows_it() = runAppTest {
        // A «مشرف أول» has no record: nothing tells his phone that an owner acted first.
        val page = page(house.phoneOf(Cast.seniorModerator), Cast.sara)
        settle()
        house.phoneOf(Cast.owner).house.setRole(Cast.sara.id, Role.Reciter)
        settle()
        assertEquals(Role.Member, page.shown().role, "his page still shows what it last knew")

        page.onIntent(PersonIntent.Choose(Role.Reciter))
        settle()
        assertEquals(RoleRefusal.AlreadySo, page.state.value.refused)
        assertEquals(Role.Reciter, page.shown().role, "and now shows the person as the service has them")
        assertNull(page.state.value.given)
        assertFalse(page.state.value.saving)
        assertEquals(listOf(Role.Member to Role.Reciter), record(), "one change was made, the owner's")
    }

    @Test
    fun a_person_made_a_senior_moderator_meanwhile_is_no_longer_a_senior_moderators_to_change() = runAppTest {
        val page = page(house.phoneOf(Cast.seniorModerator), Cast.moderator)
        settle()
        house.phoneOf(Cast.owner).house.setRole(Cast.moderator.id, Role.SeniorModerator)
        settle()

        // He means to take the role away, and is asked first; the service then refuses.
        page.onIntent(PersonIntent.Choose(Role.Member))
        assertNotNull(page.state.value.question)
        page.onIntent(PersonIntent.Answer(take = true))
        settle()
        assertEquals(RoleRefusal.OnlyAnOwner, page.state.value.refused)
        assertNull(page.state.value.question, "the question has nothing left to ask")
        assertEquals(Role.SeniorModerator, page.shown().role)
        assertEquals(emptyList(), page.shown().choices, "and there is nothing to choose any more")
        assertEquals(Role.SeniorModerator, role(Cast.moderator))
    }

    @Test
    fun a_person_who_deleted_their_account_meanwhile_is_refused_as_gone_and_the_page_says_so() = runAppTest {
        val page = page(house.phoneOf(Cast.owner), Cast.sara)
        settle()
        house.phoneOf(Cast.sara).session.deleteAccount()
        settle()
        page.onIntent(PersonIntent.Choose(Role.Reciter))
        settle()
        assertEquals(PersonBody.Gone, page.state.value.body, "the rules' «needs an account», and nobody to show")
    }

    @Test
    fun every_reason_the_rules_refuse_with_is_shown_as_that_reason_and_a_fault_of_the_app_as_a_failure() =
        RoleRefusal.entries.forEach { why ->
            runAppTest {
                val house = StandInHouse()
                val phone = house.phoneOf(Cast.owner)
                val page = PersonViewModel(house.numberOf(Cast.sara), phone.session, Refusing(phone.house, why))
                settle()
                page.onIntent(PersonIntent.Choose(Role.Reciter))
                settle()
                assertFalse(page.state.value.saving, "$why: nothing is left turning")
                assertNull(page.state.value.given, "$why")
                assertEquals(Role.Member, page.shown().role, "$why: the person as the service has them")
                if (why == RoleRefusal.NotARole) {
                    // The page drew a choice it should never have: said as the unexpected cause, not as the person's.
                    assertEquals(Problem.of(Cause.Unexpected), page.state.value.failed)
                    assertNull(page.state.value.refused)
                } else {
                    assertEquals(why, page.state.value.refused, "$why is said as itself, never as another")
                    assertNull(page.state.value.failed, "$why: a refusal is not a failure")
                }

                // The same in the question: the sheet closes, and the reason is on the page.
                val taking = PersonViewModel(house.numberOf(Cast.moderator), phone.session, Refusing(phone.house, why))
                settle()
                taking.onIntent(PersonIntent.Choose(Role.Member))
                taking.onIntent(PersonIntent.Answer(take = true))
                settle()
                if (why == RoleRefusal.NotARole) {
                    assertEquals(Problem.of(Cause.Unexpected), taking.state.value.question?.failed)
                } else {
                    assertNull(taking.state.value.question, "$why")
                    assertEquals(why, taking.state.value.refused, "$why")
                }
                assertEquals(Role.Moderator, house.accountOf(Cast.moderator)?.role)
            }
        }

    @Test
    fun what_was_said_of_one_change_goes_with_the_next() = runAppTest {
        val page = page(house.phoneOf(Cast.seniorModerator), Cast.sara)
        settle()
        house.phoneOf(Cast.owner).house.setRole(Cast.sara.id, Role.Reciter)
        page.onIntent(PersonIntent.Choose(Role.Reciter))
        settle()
        assertEquals(RoleRefusal.AlreadySo, page.state.value.refused)

        // The next press is about the role as it now is: its question opens on a page that says nothing older.
        page.onIntent(PersonIntent.Choose(Role.Moderator))
        assertEquals(RoleQuestion(from = Role.Reciter, to = Role.Moderator), page.state.value.question)
        assertNull(page.state.value.refused)
    }

    // ---- What others change while the page is open

    @Test
    fun a_role_changed_by_another_owner_while_the_page_is_open_is_shown_and_said() = runAppTest {
        val page = page(house.phoneOf(Cast.owner), Cast.moderator)
        val top = house.phoneOf(Cast.topOwner)
        settle()
        // A question is open about the role the person holds.
        page.onIntent(PersonIntent.Choose(Role.Member))
        assertNotNull(page.state.value.question)

        top.house.setRole(Cast.moderator.id, Role.Reciter)
        settle()
        assertEquals(Role.Reciter, page.shown().role, "the role as it is now")
        assertTrue(page.state.value.changedElsewhere, "and the page says that someone else changed it")
        assertNull(page.state.value.question, "a question about a role no longer held has nothing left to ask")

        // The next act of the person's own takes the line away.
        page.onIntent(PersonIntent.Choose(Role.SeniorModerator))
        page.onIntent(PersonIntent.Answer(take = true))
        settle()
        assertFalse(page.state.value.changedElsewhere)
        assertEquals(Role.SeniorModerator, role(Cast.moderator))
    }

    @Test
    fun the_persons_own_change_and_a_change_to_someone_else_are_not_said_as_changed_elsewhere() = runAppTest {
        val page = page(house.phoneOf(Cast.owner), Cast.sara)
        val top = house.phoneOf(Cast.topOwner)
        settle()
        page.onIntent(PersonIntent.Choose(Role.Reciter))
        settle()
        assertFalse(page.state.value.changedElsewhere, "her own change")
        top.house.setRole(Cast.nour.id, Role.Moderator)
        settle()
        assertFalse(page.state.value.changedElsewhere, "another person's role")
        assertEquals(Role.Reciter, page.shown().role)
    }

    @Test
    fun a_person_whose_own_role_is_taken_while_the_page_is_open_finds_it_closed_and_holding_nobody() = runAppTest {
        val phone = house.phoneOf(Cast.seniorModerator)
        val page = page(phone, Cast.sara)
        settle()
        page.onIntent(PersonIntent.Choose(Role.Moderator))
        settle()
        assertNotNull(page.state.value.given)

        house.phoneOf(Cast.owner).house.setRole(Cast.seniorModerator.id, Role.Member)
        settle()
        assertEquals(PersonUiState(closed = HouseRefusal.NotForYourRole), page.state.value)
        // Nothing can be asked from a closed page: not the undo that was on it either.
        page.onIntent(PersonIntent.Undo)
        page.onIntent(PersonIntent.Choose(Role.Member))
        settle()
        assertEquals(Role.Moderator, role(Cast.sara))

        // Signed out: closed, in the other reason.
        phone.session.signOut()
        settle()
        assertEquals(PersonUiState(closed = HouseRefusal.NeedsAccount), page.state.value)
    }

    @Test
    fun the_services_own_no_closes_a_page_the_phone_still_believed_was_its_persons() = runAppTest {
        val believed = house.phoneOf(Cast.owner)
        val answered = house.phoneOf(Cast.nour)
        val page = page(house.numberOf(Cast.sara), believed.session, Believing(believed.house, answered.house))
        settle()
        assertEquals(PersonUiState(closed = HouseRefusal.NotForYourRole), page.state.value, "the service decides")
    }

    @Test
    fun back_leaves_the_page() = runAppTest {
        val page = page(house.phoneOf(Cast.owner), Cast.sara)
        page.effects.test {
            page.onIntent(PersonIntent.Back)
            assertEquals(PersonEffect.Back, awaitItem())
        }
    }
}

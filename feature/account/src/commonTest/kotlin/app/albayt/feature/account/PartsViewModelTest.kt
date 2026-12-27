package app.albayt.feature.account

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.PartAccess
import app.albayt.core.live.PartId
import app.albayt.core.live.PartStep
import app.albayt.core.live.Role
import app.albayt.core.navigation.HouseAccountsKey
import app.albayt.core.navigation.HouseChosenKey
import app.albayt.core.navigation.HousePersonKey
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.House
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.PartRow
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.realtime.standin.StandInPhone
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

/**
 * «ما هو مفتوح» (design v10 O6) over the stand-in, which changes a part by the rules the service changes it by: whom
 * the page is for, each part's three states and what each change does for a member's phone, what is asked about
 * first, every failure and refusal, and a role taken while the page is open.
 */
class PartsViewModelTest {

    private val house = StandInHouse()
    private val study = AppPart.Study

    private fun page(phone: StandInPhone, service: House = phone.house) = PartsViewModel(phone.session, service)

    private fun TestScope.settle() = testScheduler.advanceUntilIdle()

    private fun PartsViewModel.study() = state.value.parts.single()

    private fun StandInPhone.has() = study.id in house.state.value.open

    @Test
    fun the_page_is_an_owners_alone_and_a_closed_one_opens_nothing_and_asks_for_nothing() = runAppTest {
        for (member in Cast.everyone) {
            val page = page(house.phoneOf(member))
            val expected = HouseRefusal.NotForYourRole.takeIf { !member.role.isOwner }
            assertEquals(expected, page.state.value.closed, "${member.role}, from the first frame")
            assertEquals(!member.role.isOwner, page.state.value.parts.isEmpty(), "${member.role}")
        }
        val none = PartsViewModel(NoService.session, NoService.house)
        assertEquals(PartsUiState(closed = HouseRefusal.NeedsAccount), none.state.value)
        none.effects.test {
            none.onIntent(PartsIntent.Shown)
            none.onIntent(PartsIntent.Shown)
            none.onIntent(PartsIntent.Open(study, OpenFor.Nobody))
            none.onIntent(PartsIntent.OpenPeople(study))
            none.onIntent(PartsIntent.Back)
            assertEquals(PartsEffect.Back, awaitItem())
        }
        settle()
        assertEquals(PartsUiState(closed = HouseRefusal.NeedsAccount), none.state.value)
    }

    @Test
    fun a_part_this_app_has_no_name_for_is_not_listed_and_one_that_is_not_built_says_so() = runAppTest {
        val phone = house.phoneOf(Cast.owner)
        val more = object : House by phone.house {
            override val state = MutableStateFlow(
                phone.house.state.value.copy(
                    parts = listOf(
                        PartRow(PartId("diyaa"), PartAccess.Closed),
                        PartRow(study.id, PartAccess.Chosen(setOf(Cast.sara.id, Cast.nour.id))),
                    ),
                ),
            )
        }
        assertEquals(listOf(PartShown(study, OpenFor.People, 2)), page(phone, more).state.value.parts)
        // The day «دراسة» is in the app this word changes, and with it what the pages say.
        assertEquals(false, study.here)
    }

    @Test
    fun a_part_is_closed_after_one_question_and_opened_with_none_and_a_members_phone_follows() = runAppTest {
        val page = page(house.phoneOf(Cast.owner))
        val member = house.phoneOf(Cast.sara)
        settle()
        assertEquals(PartShown(study, OpenFor.Everyone, 0), page.study())
        assertEquals(Fetching.Done, page.state.value.fetching)

        // Taking it from everyone is asked about first, and nothing changes until it is answered.
        page.onIntent(PartsIntent.Open(study, OpenFor.Nobody))
        settle()
        assertEquals(PartQuestion(PartShown(study, OpenFor.Everyone, 0), OpenFor.Nobody), page.state.value.question)
        assertEquals(true, member.has())
        page.onIntent(PartsIntent.Answer(change = false))
        assertNull(page.state.value.question)
        assertEquals(OpenFor.Everyone, page.study().to)

        page.onIntent(PartsIntent.Open(study, OpenFor.Nobody))
        page.onIntent(PartsIntent.Answer(change = true))
        settle()
        assertNull(page.state.value.question)
        assertEquals(OpenFor.Nobody, page.study().to)
        assertEquals(false, member.has())

        // Opening it takes nothing from anyone, and asks nothing: for people, with nobody named, then for everyone.
        page.onIntent(PartsIntent.Open(study, OpenFor.People))
        settle()
        assertNull(page.state.value.question)
        assertEquals(PartShown(study, OpenFor.People, 0), page.study())
        assertEquals(false, member.has())
        page.onIntent(PartsIntent.Open(study, OpenFor.Everyone))
        settle()
        assertNull(page.state.value.question, "nobody was named, so nothing is let go")
        assertEquals(OpenFor.Everyone, page.study().to)
        assertEquals(true, member.has())
        assertNull(page.state.value.said)
        // A press on the state it is in does nothing.
        page.onIntent(PartsIntent.Open(study, OpenFor.Everyone))
        settle()
        val steps = assertNotNull(house.phoneOf(Cast.topOwner).house.state.value.opened).map { it.change.step }
        assertEquals(listOf(PartStep.ForEveryone, PartStep.ForPeople, PartStep.Closed), steps)
    }

    @Test
    fun people_named_are_counted_and_letting_them_go_is_asked_about() = runAppTest {
        val owner = house.phoneOf(Cast.owner)
        val page = page(owner)
        owner.house.setPart(study.id, PartAccess.Closed)
        owner.house.setPartFor(study.id, Cast.sara.id, open = true)
        owner.house.setPartFor(study.id, Cast.nour.id, open = true)
        settle()
        assertEquals(PartShown(study, OpenFor.People, 2), page.study())
        page.effects.test {
            page.onIntent(PartsIntent.OpenPeople(study))
            assertEquals(PartsEffect.Open(HouseChosenKey("study")), awaitItem())
        }
        for (to in listOf(OpenFor.Nobody, OpenFor.Everyone)) {
            page.onIntent(PartsIntent.Open(study, to))
            assertEquals(to, page.state.value.question?.to)
            page.onIntent(PartsIntent.Answer(change = false))
        }
        page.onIntent(PartsIntent.Open(study, OpenFor.Everyone))
        page.onIntent(PartsIntent.Answer(change = true))
        settle()
        assertEquals(PartShown(study, OpenFor.Everyone, 0), page.study())
        // No list to open for a part that is not for people.
        page.effects.test {
            page.onIntent(PartsIntent.OpenPeople(study))
            page.onIntent(PartsIntent.Back)
            assertEquals(PartsEffect.Back, awaitItem())
        }
    }

    /** The page of an owner whose phone has not heard that another named someone meanwhile. */
    @Test
    fun a_press_on_for_people_never_lets_go_of_people_another_owner_named_meanwhile() = runAppTest {
        val owner = house.phoneOf(Cast.owner)
        val top = house.phoneOf(Cast.topOwner)
        owner.house.setPart(study.id, PartAccess.Closed)
        val stale = Stale(owner.house)
        val page = page(owner, stale)
        top.house.setPartFor(study.id, Cast.sara.id, open = true)
        settle()
        assertEquals(OpenFor.Nobody, page.study().to, "what this phone believes")
        page.onIntent(PartsIntent.Open(study, OpenFor.People))
        settle()
        stale.hears()
        settle()
        assertEquals(PartShown(study, OpenFor.People, 1), page.study())
        assertEquals(true, house.phoneOf(Cast.sara).has())
    }

    @Test
    fun while_a_change_is_on_its_way_it_says_so_and_takes_no_other_press_and_it_outlives_the_page() = runAppTest {
        val owner = house.phoneOf(Cast.owner)
        owner.house.setPart(study.id, PartAccess.Closed)
        val page = page(owner)
        settle()
        house.slow = 5.seconds
        page.onIntent(PartsIntent.Open(study, OpenFor.Everyone))
        assertEquals(PartSaid.Saving(study), page.state.value.said)
        assertEquals(OpenFor.Nobody, page.study().to, "the segment is the service's own state")
        page.onIntent(PartsIntent.Open(study, OpenFor.People))
        page.onIntent(PartsIntent.RetryChange)
        settle()
        assertNull(page.state.value.said)
        assertEquals(OpenFor.Everyone, page.study().to)
    }

    @Test
    fun a_change_that_could_not_be_asked_says_its_cause_and_is_asked_again() = runAppTest {
        val owner = house.phoneOf(Cast.owner)
        owner.house.setPart(study.id, PartAccess.Closed)
        val page = page(owner)
        settle()
        for (cause in Cause.entries) {
            house.failWith(cause)
            page.onIntent(PartsIntent.Open(study, OpenFor.People))
            settle()
            assertEquals(PartSaid.Failed(study, Problem.of(cause, again = false)), page.state.value.said, "$cause")
            page.onIntent(PartsIntent.RetryChange)
            settle()
            assertEquals(PartSaid.Failed(study, Problem.of(cause, again = true)), page.state.value.said, "$cause")
            house.failWith(null)
            page.onIntent(PartsIntent.RetryChange)
            settle()
            assertNull(page.state.value.said)
            assertEquals(OpenFor.People, page.study().to)
            // Back to where it was: closing a part nobody is named for asks nothing.
            page.onIntent(PartsIntent.Open(study, OpenFor.Nobody))
            settle()
            assertEquals(OpenFor.Nobody, page.study().to)
        }
    }

    @Test
    fun a_failure_in_the_question_is_said_there_and_yes_again_asks_again() = runAppTest {
        val page = page(house.phoneOf(Cast.owner))
        settle()
        house.failWith(Cause.Offline)
        page.onIntent(PartsIntent.Open(study, OpenFor.Nobody))
        page.onIntent(PartsIntent.Answer(change = true))
        settle()
        val question = assertNotNull(page.state.value.question)
        assertEquals(Problem.of(Cause.Offline, again = false) to false, question.failed to question.busy)
        assertNull(page.state.value.said)
        house.failWith(null)
        page.onIntent(PartsIntent.Answer(change = true))
        settle()
        assertNull(page.state.value.question)
        assertEquals(OpenFor.Nobody, page.study().to)
    }

    @Test
    fun a_refusal_is_said_under_its_part_and_one_about_the_role_closes_the_page() = runAppTest {
        val owner = house.phoneOf(Cast.owner)
        owner.house.setPart(study.id, PartAccess.Closed)
        for (why in listOf(HouseRefusal.NoSuchPart, HouseRefusal.NoSuchPerson, HouseRefusal.OpenForEveryone)) {
            val refusing = object : House by owner.house {
                override suspend fun setPart(part: PartId, access: PartAccess) = Answer.Refused(why)
            }
            val page = page(owner, refusing)
            page.onIntent(PartsIntent.Open(study, OpenFor.Everyone))
            settle()
            assertEquals(PartSaid.Refused(study, why), page.state.value.said)
        }
        // The role is gone and this phone has not heard: the service's own no closes the page.
        val answered = house.phoneOf(Cast.sara).house
        val believing = object : House by Believing(owner.house, answered) {
            override suspend fun refresh() = Answer.Done(Unit)
        }
        val page = page(owner, believing)
        settle()
        assertNull(page.state.value.closed)
        page.onIntent(PartsIntent.Open(study, OpenFor.Everyone))
        settle()
        assertEquals(HouseRefusal.NotForYourRole, page.state.value.closed)
        assertEquals(emptyList(), page.state.value.parts, "a closed page holds nothing")
    }

    @Test
    fun a_role_taken_while_the_page_is_open_closes_it_and_given_back_opens_it() = runAppTest {
        val page = page(house.phoneOf(Cast.owner))
        val top = house.phoneOf(Cast.topOwner)
        settle()
        page.onIntent(PartsIntent.Open(study, OpenFor.Nobody))
        top.house.setRole(Cast.owner.id, Role.Member)
        settle()
        assertEquals(
            PartsUiState(closed = HouseRefusal.NotForYourRole),
            page.state.value.copy(fetching = Fetching.Under),
        )
        assertNull(page.state.value.question, "with its question")
    }

    @Test
    fun a_question_about_a_state_the_part_left_meanwhile_has_nothing_left_to_ask() = runAppTest {
        val page = page(house.phoneOf(Cast.owner))
        settle()
        page.onIntent(PartsIntent.Open(study, OpenFor.People))
        assertNotNull(page.state.value.question)
        house.phoneOf(Cast.topOwner).house.setPart(study.id, PartAccess.Closed)
        settle()
        assertNull(page.state.value.question)
        assertEquals(OpenFor.Nobody, page.study().to)
    }

    @Test
    fun with_nothing_known_the_page_waits_then_says_why_and_with_something_known_it_shows_it() = runAppTest {
        val owner = house.phoneOf(Cast.owner)
        house.failWith(Cause.Offline)
        val page = page(owner, NotHeard(owner.house))
        assertEquals(PartsUiState(fetching = Fetching.Under), page.state.value)
        settle()
        assertEquals(Fetching.Failed(Problem.of(Cause.Offline, again = false)), page.state.value.fetching)
        page.onIntent(PartsIntent.Retry)
        settle()
        assertEquals(Fetching.Failed(Problem.of(Cause.Offline, again = true)), page.state.value.fetching)
        house.failWith(null)
        page.onIntent(PartsIntent.Retry)
        settle()
        assertEquals(Fetching.Done to 1, page.state.value.let { it.fetching to it.parts.size })

        // Known, and the service cannot be asked: what was last known stays, and the page says why it is that.
        house.failWith(Cause.Service)
        page.onIntent(PartsIntent.Shown)
        page.onIntent(PartsIntent.Shown)
        settle()
        assertEquals(Fetching.Failed(Problem.of(Cause.Service, again = false)), page.state.value.fetching)
        assertEquals(OpenFor.Everyone, page.study().to)
    }

    @Test
    fun an_answer_that_says_nothing_of_the_parts_is_a_failure_and_not_an_empty_page() = runAppTest {
        val owner = house.phoneOf(Cast.owner)
        val silent = object : House by owner.house {
            override val state = MutableStateFlow(owner.house.state.value.copy(parts = emptyList()))
        }
        val page = page(owner, silent)
        settle()
        assertEquals(Fetching.Failed(Problem.of(Cause.Unexpected, again = false)), page.state.value.fetching)
    }

    // ---- The people a part is open for

    private fun chosen(phone: StandInPhone, part: String = "study", service: House = phone.house) =
        ChosenViewModel(part, phone.session, service)

    @Test
    fun the_people_of_a_part_are_shown_as_an_owner_sees_a_person_and_open_their_own_page() = runAppTest {
        val owner = house.phoneOf(Cast.owner)
        owner.house.setPart(study.id, PartAccess.Closed)
        owner.house.setPart(study.id, PartAccess.Chosen(emptySet()))
        val page = chosen(owner)
        assertEquals(Fetching.Under to null, page.state.value.let { it.fetching to it.people })
        settle()
        assertEquals(emptyList(), page.state.value.people)
        // A person named elsewhere while the page stands open joins it, and one whose name is taken off leaves it.
        val top = house.phoneOf(Cast.topOwner)
        top.house.setPartFor(study.id, Cast.sara.id, open = true)
        top.house.setPartFor(study.id, Cast.layla.id, open = true)
        settle()
        val lines = assertNotNull(page.state.value.people)
        assertEquals(setOf("سارة", "ليلى"), lines.map { (it.name as PersonName.Chosen).name }.toSet())
        assertEquals(
            setOf(PersonEmail.Address("sara@example.org"), PersonEmail.Hidden),
            lines.map { it.email }.toSet(),
        )
        top.house.setPartFor(study.id, Cast.layla.id, open = false)
        settle()
        assertEquals(1, page.state.value.people?.size)
        page.effects.test {
            page.onIntent(ChosenIntent.Open("11111111"))
            page.onIntent(ChosenIntent.Open(house.numberOf(Cast.sara)))
            val key = HousePersonKey(house.numberOf(Cast.sara))
            assertEquals(ChosenEffect.Open(key), awaitItem(), "and a number that is nobody's here opens nothing")
            page.onIntent(ChosenIntent.OpenAccounts)
            assertEquals(ChosenEffect.Open(HouseAccountsKey), awaitItem())
            page.onIntent(ChosenIntent.Back)
            assertEquals(ChosenEffect.Back, awaitItem())
        }
        // The part opened for everyone meanwhile: there is no list to change, and the page says what it is now.
        top.house.setPart(study.id, PartAccess.Everyone)
        settle()
        assertEquals(OpenFor.Everyone, page.state.value.to)
    }

    @Test
    fun the_people_who_could_not_be_asked_for_say_each_cause_and_are_shown_once_asked_again() = runAppTest {
        val owner = house.phoneOf(Cast.owner)
        owner.house.setPart(study.id, PartAccess.Chosen(setOf(Cast.sara.id)))
        for (cause in Cause.entries) {
            house.failWith(cause)
            val page = chosen(owner)
            settle()
            assertEquals(Fetching.Failed(Problem.of(cause, again = false)), page.state.value.fetching, "$cause")
            assertNull(page.state.value.people)
            house.failWith(null)
            page.onIntent(ChosenIntent.Retry)
            settle()
            assertEquals(Fetching.Done to 1, page.state.value.let { it.fetching to it.people?.size })
        }
    }

    @Test
    fun the_peoples_page_is_an_owners_alone_and_a_part_that_is_none_has_nobody() = runAppTest {
        for (member in Cast.everyone.filter { !it.role.isOwner }) {
            val page = chosen(house.phoneOf(member))
            settle()
            assertEquals(
                ChosenUiState(closed = HouseRefusal.NotForYourRole, part = study),
                page.state.value,
                "${member.role}",
            )
        }
        val page = chosen(house.phoneOf(Cast.owner), part = "no-such-part")
        settle()
        assertEquals(
            Triple(null, null, emptyList<PersonLine>()),
            page.state.value.let { Triple(it.part, it.to, it.people) },
        )
        assertNull(page.state.value.closed)
    }
}

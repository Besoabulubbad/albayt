package app.albayt.feature.account

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.PartAccess
import app.albayt.core.live.PartId
import app.albayt.core.live.PartStep
import app.albayt.core.live.PersonId
import app.albayt.core.live.Role
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.House
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.CastMember
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.realtime.standin.StandInPhone
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.test.TestScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/**
 * «مفتوح له» on a person's page (design v10 O4) over the stand-in: whose it is, one person's switch and what it does
 * for them and for nobody else, each failure and refusal, and a phone that has not heard yet what is open.
 */
class PersonPartsViewModelTest {

    private val house = StandInHouse()

    private fun page(phone: StandInPhone, of: CastMember, service: House = phone.house) =
        PersonViewModel(house.numberOf(of), phone.session, service)

    private fun TestScope.settle() = testScheduler.advanceUntilIdle()

    private fun role(of: CastMember): Role = assertNotNull(house.accountOf(of)).role

    private val study = AppPart.Study

    @Test
    fun only_an_owner_is_shown_the_parts_and_one_open_for_everyone_has_nothing_to_choose() = runAppTest {
        val owner = page(house.phoneOf(Cast.owner), Cast.sara)
        val senior = page(house.phoneOf(Cast.seniorModerator), Cast.sara)
        assertEquals(emptyList(), owner.state.value.parts, "nothing of a person who is not shown yet")
        settle()
        assertEquals(listOf(PersonPart(study, OpenFor.Everyone, theirs = true)), owner.state.value.parts)
        assertEquals(emptyList(), senior.state.value.parts)
        owner.onIntent(PersonIntent.SwitchPart(study, open = false))
        settle()
        assertNull(owner.state.value.partSaid)
        assertEquals(OpenFor.Everyone, owner.state.value.parts.single().to)
    }

    @Test
    fun a_switch_opens_a_closed_part_for_the_person_alone_and_closes_it_again_and_is_in_the_record() = runAppTest {
        val phone = house.phoneOf(Cast.owner)
        phone.house.setPart(study.id, PartAccess.Closed)
        val page = page(phone, Cast.sara)
        val (sara, nour) = house.phoneOf(Cast.sara) to house.phoneOf(Cast.nour)
        settle()
        assertEquals(PersonPart(study, OpenFor.Nobody, theirs = false), page.state.value.parts.single())
        page.onIntent(PersonIntent.SwitchPart(study, open = true))
        settle()
        assertEquals(PersonPart(study, OpenFor.People, theirs = true), page.state.value.parts.single())
        assertEquals(
            true to false,
            (study.id in sara.house.state.value.open.orEmpty()) to (study.id in nour.house.state.value.open.orEmpty()),
        )
        page.onIntent(PersonIntent.SwitchPart(study, open = false))
        settle()
        assertEquals(PersonPart(study, OpenFor.People, theirs = false), page.state.value.parts.single())
        assertEquals(
            listOf(PartStep.ClosedForOne, PartStep.OpenedForOne, PartStep.Closed),
            phone.house.state.value.opened?.map { it.change.step },
        )
        // An owner has a part that is for people only by name, as anyone: the switch is on an owner's page too.
        val own = page(phone, Cast.owner)
        settle()
        own.onIntent(PersonIntent.SwitchPart(study, open = true))
        settle()
        assertTrue(study.id in phone.house.state.value.open.orEmpty())
    }

    @Test
    fun a_switch_that_could_not_be_asked_says_each_cause_and_is_asked_again_and_one_at_a_time() = runAppTest {
        val phone = house.phoneOf(Cast.owner)
        phone.house.setPart(study.id, PartAccess.Closed)
        val page = page(phone, Cast.sara)
        settle()
        var open = true
        for (cause in Cause.entries) {
            house.failWith(cause)
            page.onIntent(PersonIntent.SwitchPart(study, open))
            settle()
            assertEquals(PartSaid.Failed(study, Problem.of(cause, again = false)), page.state.value.partSaid, "$cause")
            page.onIntent(PersonIntent.RetryPart)
            settle()
            assertEquals(PartSaid.Failed(study, Problem.of(cause, again = true)), page.state.value.partSaid, "$cause")
            assertEquals(!open, page.state.value.parts.single().theirs, "$cause: the switch shows what the service has")
            house.failWith(null)
            page.onIntent(PersonIntent.RetryPart)
            settle()
            assertNull(page.state.value.partSaid)
            assertEquals(open, page.state.value.parts.single().theirs, "$cause")
            open = !open
        }
        house.slow = 5.seconds
        page.onIntent(PersonIntent.SwitchPart(study, open))
        assertEquals(PartSaid.Saving(study), page.state.value.partSaid)
        page.onIntent(PersonIntent.Choose(Role.Moderator))
        assertFalse(page.state.value.saving, "a role is not given while a switch is on its way")
        settle()
        assertEquals(Role.Member, role(Cast.sara))
    }

    @Test
    fun a_switch_the_service_refuses_says_why_and_one_about_the_role_closes_the_page() = runAppTest {
        val phone = house.phoneOf(Cast.owner)
        phone.house.setPart(study.id, PartAccess.Closed)
        for (why in listOf(HouseRefusal.OpenForEveryone, HouseRefusal.NoSuchPart, HouseRefusal.NoSuchPerson)) {
            val refusing = object : House by phone.house {
                override suspend fun setPartFor(part: PartId, person: PersonId, open: Boolean) = Answer.Refused(why)
            }
            val page = page(phone, Cast.sara, refusing)
            settle()
            page.onIntent(PersonIntent.SwitchPart(study, open = true))
            settle()
            assertEquals(PartSaid.Refused(study, why), page.state.value.partSaid)
        }
        val refusing = object : House by phone.house {
            override suspend fun setPartFor(part: PartId, person: PersonId, open: Boolean) =
                Answer.Refused(HouseRefusal.NotForYourRole)
        }
        val page = page(phone, Cast.sara, refusing)
        settle()
        page.onIntent(PersonIntent.SwitchPart(study, open = true))
        settle()
        assertEquals(PersonUiState(closed = HouseRefusal.NotForYourRole), page.state.value)
    }

    @Test
    fun an_owners_phone_that_has_not_heard_what_is_open_asks_and_the_switches_come_with_the_answer() = runAppTest {
        val phone = house.phoneOf(Cast.owner)
        val page = page(phone, Cast.sara, NotHeard(phone.house))
        settle()
        assertEquals(1, page.state.value.parts.size)
    }
}

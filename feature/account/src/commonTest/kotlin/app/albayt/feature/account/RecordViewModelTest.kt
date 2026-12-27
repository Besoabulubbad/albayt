package app.albayt.feature.account

import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.Moment
import app.albayt.core.live.PartAccess
import app.albayt.core.live.PartChange
import app.albayt.core.live.PartId
import app.albayt.core.live.PartStep
import app.albayt.core.live.PersonId
import app.albayt.core.live.Role
import app.albayt.core.live.RoleChange
import app.albayt.core.realtime.Face
import app.albayt.core.realtime.House
import app.albayt.core.realtime.HouseState
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.PartLine
import app.albayt.core.realtime.RecordLine
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.realtime.standin.StandInPhone
import app.albayt.core.realtime.valueOrNull
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes

/**
 * «سجل التغييرات» (design v10 O5) over the stand-in for the service: whom it is for, its lines as they are made by
 * anyone, the line of a person who deleted their account, and what each change is called.
 */
class RecordViewModelTest {

    private val house = StandInHouse()
    private val clock = HouseClock(house)
    private val firstDay = LocalDate(2027, 1, 1)

    private fun page(phone: StandInPhone) = RecordViewModel(phone.session, phone.house, clock)

    /** The record's lines about roles, which is all there is where no part was opened or closed. */
    private fun RecordViewModel.roles(): List<RecordEntry> = state.value.entries.map { it as RecordEntry }

    private fun TestScope.settle() = testScheduler.advanceUntilIdle()

    @Test
    fun with_no_service_the_page_is_closed() = runAppTest {
        val page = RecordViewModel(NoService.session, NoService.house, clock)
        assertEquals(RecordUiState(closed = HouseRefusal.NeedsAccount), page.state.value)
        settle()
        assertEquals(RecordUiState(closed = HouseRefusal.NeedsAccount), page.state.value)
        page.effects.test {
            page.onIntent(RecordIntent.Back)
            assertEquals(RecordEffect.Back, awaitItem())
        }
    }

    @Test
    fun owners_read_the_record_and_it_is_closed_to_every_other_role() = runAppTest {
        for (owner in listOf(Cast.topOwner, Cast.owner)) {
            assertNull(page(house.phoneOf(owner)).state.value.closed, "${owner.role}, from the first frame")
        }
        for (other in listOf(Cast.seniorModerator, Cast.moderator, Cast.reciter, Cast.sara)) {
            val state = page(house.phoneOf(other)).state.value
            assertEquals(RecordUiState(closed = HouseRefusal.NotForYourRole), state, "${other.role}")
        }
        val visitor = house.phone("nobody", offered = setOf(SignInProvider.Google))
        assertEquals(HouseRefusal.NeedsAccount, page(visitor).state.value.closed)
    }

    @Test
    fun the_record_is_empty_until_a_role_is_given_and_then_says_who_did_what_to_whom_and_when_newest_first() =
        runAppTest {
            val owner = house.phoneOf(Cast.owner)
            val senior = house.phoneOf(Cast.seniorModerator)
            val top = house.phoneOf(Cast.topOwner)
            val page = page(owner)
            settle()
            assertEquals(RecordUiState(), page.state.value, "open, with no line yet")

            house.pass(72.minutes)
            senior.house.setRole(Cast.sara.id, Role.Moderator)
            settle()
            val given = RecordEntry(
                by = PersonName.Chosen("يوسف"),
                of = PersonName.Chosen("سارة"),
                from = Role.Member,
                to = Role.Moderator,
                at = ChangeTime(firstDay, LocalTime(19, 12), today = firstDay),
            )
            assertEquals(listOf(given), page.state.value.entries, "a change by a «مشرف أول» is the owners' to read")

            // The next day, the owner herself lowers it, and the top owner takes a role and an ownership.
            house.pass(1.days)
            owner.house.setRole(Cast.sara.id, Role.Reciter)
            top.house.setRole(Cast.reciter.id, Role.Member)
            top.house.setRole(Cast.owner.id, Role.Member)
            settle()
            // She is an owner no longer: the page closed with the last line, and holds none of them.
            assertEquals(RecordUiState(closed = HouseRefusal.NotForYourRole), page.state.value)

            val entries = page(top).roles()
            val nextDay = LocalDate(2027, 1, 2)
            assertEquals(
                listOf(
                    Triple("عبد الله", "فاطمة", RecordKind.OwnershipTaken),
                    Triple("عبد الله", "أحمد", RecordKind.Taken),
                    Triple("فاطمة", "سارة", RecordKind.GivenInstead),
                    Triple("يوسف", "سارة", RecordKind.Given),
                ),
                entries.map {
                    Triple((it.by as PersonName.Chosen).name, (it.of as PersonName.Chosen).name, it.kind)
                },
                "newest first",
            )
            assertEquals(ChangeTime(nextDay, LocalTime(19, 12), today = nextDay), entries.first().at)
            assertEquals(ChangeTime(firstDay, LocalTime(19, 12), today = nextDay), entries.last().at, "yesterday's")
        }

    @Test
    fun the_line_of_a_person_who_deleted_their_account_stays_without_the_name() = runAppTest {
        val owner = house.phoneOf(Cast.owner)
        val sara = house.phoneOf(Cast.sara)
        val senior = house.phoneOf(Cast.seniorModerator)
        val page = page(owner)
        senior.house.setRole(Cast.sara.id, Role.Reciter)
        senior.house.setRole(Cast.nour.id, Role.Moderator)
        settle()

        // The one a role was given to deletes the account, and so does the one who gave it.
        sara.session.deleteAccount()
        senior.session.deleteAccount()
        settle()
        val entries = page.roles()
        assertEquals(2, entries.size, "the lines stay")
        assertEquals(PersonName.Deleted to PersonName.Chosen("نور"), entries[0].by to entries[0].of)
        assertEquals(PersonName.Deleted to PersonName.Deleted, entries[1].by to entries[1].of)
    }

    @Test
    fun a_person_who_has_not_chosen_a_name_yet_is_named_as_such() = runAppTest {
        val owner = house.phoneOf(Cast.owner)
        val page = page(owner)
        // A first sign-in: an account with no name yet, which an owner finds by its number.
        val account = house.phone("another").holds(Cast.newcomer).session.signIn(SignInProvider.Google).valueOrNull()
        owner.house.setRole(assertNotNull(account).id, Role.Reciter)
        settle()
        assertEquals(PersonName.NotChosen, page.roles().single().of)
    }

    @Test
    fun a_line_the_service_itself_wrote_says_so_where_the_giver_stands() = runAppTest {
        // The service names an owner from its own list, and nobody gave the role: the real service's record
        // begins with such a line, which the stand-in never writes.
        val top = house.phoneOf(Cast.topOwner)
        val me = Face(Cast.topOwner.id, Cast.topOwner.name, Cast.topOwner.picture)
        val named = RoleChange(PersonId("(server)"), me.id, Role.Member, Role.TopOwner, Moment(0))
        val given = object : House by top.house {
            override val state = MutableStateFlow(
                HouseState(record = listOf(RecordLine(named, by = null, of = me, byService = true))),
            )
        }
        val entry = RecordViewModel(top.session, given, clock).roles().single()
        assertEquals(PersonName.TheService to PersonName.Chosen("عبد الله"), entry.by to entry.of)
        assertEquals(RecordKind.TopOwnerNamed, entry.kind)
    }

    @Test
    fun parts_opened_and_closed_stand_among_the_roles_by_their_time_with_who_and_for_whom() = runAppTest {
        val owner = house.phoneOf(Cast.owner)
        val page = page(owner)
        val part = AppPart.Study.id
        house.pass(1.minutes)
        owner.house.setPart(part, PartAccess.Closed)
        house.pass(1.minutes)
        owner.house.setRole(Cast.sara.id, Role.Moderator)
        house.pass(1.minutes)
        owner.house.setPartFor(part, Cast.nour.id, open = true)
        settle()
        val entries = page.state.value.entries
        assertEquals(listOf(3, 2, 1), entries.map { it.at.time.minute }, "newest first")
        val fatima = PersonName.Chosen("فاطمة")
        val opened = assertIs<RecordPart>(entries.first())
        assertEquals(
            RecordPart(fatima, AppPart.Study, PartStep.OpenedForOne, PersonName.Chosen("نور"), opened.at),
            opened,
        )
        assertIs<RecordEntry>(entries[1])
        val closed = assertIs<RecordPart>(entries.last())
        assertEquals(PartStep.Closed to null, closed.step to closed.of, "the part's own state is about no one person")
        // The account it was opened for is deleted: the line stays, without the name.
        house.phoneOf(Cast.nour).session.deleteAccount()
        settle()
        assertEquals(PersonName.Deleted, assertIs<RecordPart>(page.state.value.entries.first()).of)
    }

    @Test
    fun a_part_only_another_version_of_the_app_has_is_a_line_with_no_name() = runAppTest {
        val top = house.phoneOf(Cast.topOwner)
        val change = PartChange(Cast.topOwner.id, PartId("later"), PartStep.ForEveryone, of = null, Moment(0))
        val given = object : House by top.house {
            override val state = MutableStateFlow(
                HouseState(record = emptyList(), opened = listOf(PartLine(change, by = null, of = null))),
            )
        }
        val line = assertIs<RecordPart>(RecordViewModel(top.session, given, clock).state.value.entries.single())
        assertEquals(null to PersonName.Deleted, line.part to line.by)
    }

    @Test
    fun every_change_of_role_has_its_kind() {
        val member = listOf(Role.Member, Role.Visitor)
        val roles = listOf(Role.Reciter, Role.Moderator, Role.SeniorModerator)
        for (from in Role.entries) {
            for (to in Role.entries) {
                val expected = when {
                    to == Role.TopOwner -> RecordKind.TopOwnerNamed
                    to == Role.Owner -> RecordKind.OwnershipGiven
                    from == Role.Owner || from == Role.TopOwner -> RecordKind.OwnershipTaken
                    to in member -> RecordKind.Taken
                    from in member -> RecordKind.Given
                    else -> RecordKind.GivenInstead.also { check(from in roles && to in roles) }
                }
                assertEquals(expected, RecordKind.of(from, to), "$from to $to")
            }
        }
    }
}

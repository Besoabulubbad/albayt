package app.albayt.feature.account

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.QuestionSubject
import app.albayt.core.live.Role
import app.albayt.core.live.SubjectDraft
import app.albayt.core.live.SubjectRules
import app.albayt.core.live.SubjectsRefusal
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.House
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.standin.Cast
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
import kotlin.time.Duration.Companion.seconds

/**
 * «مواضيع الأسئلة» (design v10 O7) over the stand-in, which judges a list by the rules the service judges it by: the
 * four acts, the two and the six, another owner's change under each sheet, every failure and refusal, and a role
 * taken while the page is open.
 */
class SubjectsViewModelTest {

    private val house = StandInHouse()

    private fun page(phone: StandInPhone, service: House = phone.house) = SubjectsViewModel(phone.session, service)

    private fun TestScope.settle() = testScheduler.advanceUntilIdle()

    private fun SubjectsViewModel.names() = state.value.subjects.map { it.name }

    private fun SubjectsViewModel.writing() = assertIs<SubjectSheet.Write>(state.value.sheet)

    private suspend fun SubjectsViewModel.adds(name: String, settle: () -> Unit) {
        onIntent(SubjectsIntent.Add)
        onIntent(SubjectsIntent.Name(name))
        onIntent(SubjectsIntent.Confirm)
        settle()
    }

    @Test
    fun the_page_is_an_owners_alone() = runAppTest {
        for (member in Cast.everyone) {
            val page = page(house.phoneOf(member))
            assertEquals(HouseRefusal.NotForYourRole.takeIf { !member.role.isOwner }, page.state.value.closed)
            assertEquals(if (member.role.isOwner) 2 else 0, page.state.value.subjects.size, "${member.role}")
        }
        val none = SubjectsViewModel(NoService.session, NoService.house)
        none.effects.test {
            none.onIntent(SubjectsIntent.Add)
            none.onIntent(SubjectsIntent.Back)
            assertEquals(SubjectsEffect.Back, awaitItem())
        }
        settle()
        assertEquals(SubjectsUiState(closed = HouseRefusal.NeedsAccount), none.state.value)
    }

    @Test
    fun a_subject_is_added_renamed_moved_and_removed_each_as_one_ask() = runAppTest {
        val owner = house.phoneOf(Cast.owner)
        val page = page(owner)
        val top = house.phoneOf(Cast.topOwner)
        settle()
        assertEquals(listOf("معنى كلمة", "في التلاوة"), page.names())

        page.onIntent(SubjectsIntent.Add)
        assertNull(page.writing().id)
        assertFalse(page.writing().maySave, "a subject has a name")
        page.onIntent(SubjectsIntent.Name("  "))
        assertFalse(page.writing().maySave)
        page.onIntent(SubjectsIntent.Name(" آيات\nمتصلة "))
        page.onIntent(SubjectsIntent.About("آيات أخرى في معناها"))
        assertTrue(page.writing().maySave)
        page.onIntent(SubjectsIntent.Confirm)
        settle()
        assertNull(page.state.value.sheet)
        assertEquals(listOf("معنى كلمة", "في التلاوة", "آيات متصلة"), page.names(), "kept as the rules keep it")
        assertEquals(page.state.value.subjects, top.house.state.value.subjects)

        // Renamed: the pen holds what is there, and «احفظ» waits for something else than it.
        val related = page.state.value.subjects.last()
        page.onIntent(SubjectsIntent.Edit(related.id))
        assertEquals(related.name to related.about, page.writing().let { it.name to it.about })
        assertFalse(page.writing().maySave, "nothing is changed yet")
        page.onIntent(SubjectsIntent.Name("آيات في معناها"))
        page.onIntent(SubjectsIntent.About(""))
        page.onIntent(SubjectsIntent.Confirm)
        settle()
        assertEquals(QuestionSubject(related.id, "آيات في معناها", ""), page.state.value.subjects.last())

        // Moved to the first place, by one press.
        page.onIntent(SubjectsIntent.Move(related.id))
        assertEquals(2, assertIs<SubjectSheet.Move>(page.state.value.sheet).place)
        page.onIntent(SubjectsIntent.To(0))
        settle()
        assertNull(page.state.value.sheet)
        assertEquals(listOf("آيات في معناها", "معنى كلمة", "في التلاوة"), page.names())
        // To where it stands: the sheet closes and nothing is asked.
        page.onIntent(SubjectsIntent.Move(related.id))
        page.onIntent(SubjectsIntent.To(0))
        assertNull(page.state.value.sheet)

        // Removed, after one question.
        page.onIntent(SubjectsIntent.Edit(related.id))
        assertTrue(page.writing().mayRemove)
        page.onIntent(SubjectsIntent.AskRemove)
        assertEquals(related.id, assertIs<SubjectSheet.Remove>(page.state.value.sheet).subject.id)
        assertEquals(3, page.state.value.subjects.size, "nothing changes until it is answered")
        page.onIntent(SubjectsIntent.Confirm)
        settle()
        assertEquals(listOf("معنى كلمة", "في التلاوة"), page.names())
    }

    /** Every place a subject of three may be moved to, from every place. */
    @Test
    fun a_subject_lands_where_it_was_sent_and_the_others_keep_their_order() = runAppTest {
        val page = page(house.phoneOf(Cast.owner))
        page.adds("ثالث") { settle() }
        for (from in 0..2) {
            for (to in 0..2) {
                val before = page.state.value.subjects
                val moved = before[from]
                page.onIntent(SubjectsIntent.Move(moved.id))
                page.onIntent(SubjectsIntent.To(to))
                settle()
                val after = page.state.value.subjects
                assertEquals(to, after.indexOf(moved), "$from to $to")
                assertEquals(before - moved, after - moved, "$from to $to")
            }
        }
    }

    @Test
    fun two_stay_and_six_are_the_most() = runAppTest {
        val page = page(house.phoneOf(Cast.owner))
        settle()
        page.onIntent(SubjectsIntent.Edit(page.state.value.subjects.first().id))
        assertFalse(page.writing().mayRemove, "there are two at least")
        page.onIntent(SubjectsIntent.AskRemove)
        assertIs<SubjectSheet.Write>(page.state.value.sheet)
        page.onIntent(SubjectsIntent.Close)
        for (number in 3..SubjectRules.MOST) page.adds("موضوع $number") { settle() }
        assertEquals(SubjectRules.MOST, page.state.value.subjects.size)
        assertFalse(page.state.value.mayAdd)
        page.onIntent(SubjectsIntent.Add)
        assertNull(page.state.value.sheet, "the plus is not there, and a press on it does nothing")
    }

    @Test
    fun the_fields_take_what_a_subject_may_hold_and_no_more_and_a_name_twice_is_said() = runAppTest {
        val page = page(house.phoneOf(Cast.owner))
        settle()
        page.onIntent(SubjectsIntent.Add)
        page.onIntent(SubjectsIntent.Name("س".repeat(40)))
        page.onIntent(SubjectsIntent.About("س\n".repeat(60)))
        assertEquals(SubjectRules.LONGEST_NAME, page.writing().name.length)
        assertEquals(SubjectRules.LONGEST_ABOUT, page.writing().about.length)
        assertFalse('\n' in page.writing().about)
        page.onIntent(SubjectsIntent.About(""))
        page.onIntent(SubjectsIntent.Name("معنى  كلمة"))
        page.onIntent(SubjectsIntent.Confirm)
        settle()
        assertEquals(SubjectsRefusal.SameNameTwice, page.writing().refused)
        assertFalse(page.writing().saving)
        // The next key takes away what was said of the one before.
        page.onIntent(SubjectsIntent.Name("معنى الكلمة"))
        assertNull(page.writing().refused)
    }

    // ---- Another owner's change

    private suspend fun StandInPhone.renamesTheFirst(name: String) {
        val read = assertNotNull(house.state.value.subjects)
        val drafts = read.map { SubjectDraft(it.id, it.name, it.about) }
        assertIs<Answer.Done<*>>(house.setSubjects(read, listOf(drafts.first().copy(name = name)) + drafts.drop(1)))
    }

    @Test
    fun words_typed_over_a_list_that_changed_are_kept_said_and_saved_by_a_second_press() = runAppTest {
        val owner = house.phoneOf(Cast.owner)
        val page = page(owner, Stale(owner.house))
        settle()
        page.onIntent(SubjectsIntent.Add)
        page.onIntent(SubjectsIntent.Name("تدبّر"))
        house.phoneOf(Cast.topOwner).renamesTheFirst("شرح كلمات")
        page.onIntent(SubjectsIntent.Confirm)
        settle()
        assertEquals(SubjectsRefusal.ChangedElsewhere, page.writing().refused)
        assertEquals("تدبّر", page.writing().name, "what was typed stays")
        assertEquals(listOf("شرح كلمات", "في التلاوة"), page.names(), "over the list as it is now")
        page.onIntent(SubjectsIntent.Confirm)
        settle()
        assertEquals(listOf("شرح كلمات", "في التلاوة", "تدبّر"), page.names(), "and nothing of the other's is lost")
    }

    /** Also where the change reached this page while the sheet stood open: it holds the list it was opened over. */
    @Test
    fun a_rename_over_another_owners_rename_of_the_same_subject_is_said_before_it_is_made() = runAppTest {
        val page = page(house.phoneOf(Cast.owner))
        settle()
        page.onIntent(SubjectsIntent.Edit(page.state.value.subjects.first().id))
        page.onIntent(SubjectsIntent.Name("المعنى"))
        house.phoneOf(Cast.topOwner).renamesTheFirst("شرح كلمات")
        settle()
        assertEquals("شرح كلمات", page.names().first(), "the page follows")
        page.onIntent(SubjectsIntent.Confirm)
        settle()
        assertEquals(SubjectsRefusal.ChangedElsewhere, page.writing().refused)
        assertEquals("شرح كلمات", page.names().first(), "nothing was written over it")
        page.onIntent(SubjectsIntent.Confirm)
        settle()
        assertEquals("المعنى", page.names().first(), "the second press was made knowing it")
    }

    @Test
    fun a_place_chosen_in_a_list_that_is_no_more_is_let_go_and_so_is_a_subject_that_is_gone() = runAppTest {
        val top = house.phoneOf(Cast.topOwner)
        val page = page(house.phoneOf(Cast.owner))
        page.adds("ثالث") { settle() }
        page.onIntent(SubjectsIntent.Move(page.state.value.subjects.last().id))
        top.renamesTheFirst("شرح كلمات")
        page.onIntent(SubjectsIntent.To(0))
        settle()
        assertNull(page.state.value.sheet)
        assertEquals(SubjectsNote.ChangedElsewhere, page.state.value.note)
        assertEquals(listOf("شرح كلمات", "في التلاوة", "ثالث"), page.names())

        // The subject under the pen, removed from another phone.
        page.onIntent(SubjectsIntent.Edit(page.state.value.subjects.last().id))
        assertNull(page.state.value.note, "what was said goes with the next act")
        page.onIntent(SubjectsIntent.Name("رابع"))
        val read = assertNotNull(top.house.state.value.subjects)
        top.house.setSubjects(read, read.take(2).map { SubjectDraft(it.id, it.name, it.about) })
        page.onIntent(SubjectsIntent.Confirm)
        settle()
        assertNull(page.state.value.sheet)
        assertEquals(SubjectsNote.RemovedElsewhere, page.state.value.note)
        assertEquals(2, page.state.value.subjects.size)
    }

    // ---- Failures

    @Test
    fun each_sheet_says_each_cause_keeps_what_it_holds_and_asks_again() = runAppTest {
        val page = page(house.phoneOf(Cast.owner))
        page.adds("ثالث") { settle() }
        var written = 0
        val sheets = mapOf(
            "write" to {
                page.onIntent(SubjectsIntent.Edit(page.state.value.subjects.last().id))
                page.onIntent(SubjectsIntent.About("سطر ${++written}"))
                page.onIntent(SubjectsIntent.Confirm)
            },
            "move" to {
                page.onIntent(SubjectsIntent.Move(page.state.value.subjects.last().id))
                page.onIntent(SubjectsIntent.To(0))
            },
        )
        for ((name, asks) in sheets) {
            for (cause in Cause.entries) {
                house.failWith(cause)
                asks()
                settle()
                assertEquals(Problem.of(cause, again = false), page.state.value.sheet?.failed, "$name, $cause")
                assertEquals(false, page.state.value.sheet?.saving)
                page.onIntent(SubjectsIntent.Confirm)
                settle()
                assertEquals(Problem.of(cause, again = true), page.state.value.sheet?.failed, "$name, $cause, again")
                house.failWith(null)
                page.onIntent(SubjectsIntent.Confirm)
                settle()
                assertNull(page.state.value.sheet, "$name, $cause")
            }
        }
        // The question before a subject goes.
        page.onIntent(SubjectsIntent.Edit(page.state.value.subjects.last().id))
        page.onIntent(SubjectsIntent.AskRemove)
        house.failWith(Cause.Offline)
        page.onIntent(SubjectsIntent.Confirm)
        settle()
        assertEquals(3, page.state.value.subjects.size)
        assertEquals(Problem.of(Cause.Offline, again = false), page.state.value.sheet?.failed)
        house.failWith(null)
        page.onIntent(SubjectsIntent.Confirm)
        settle()
        assertEquals(2, page.state.value.subjects.size)
    }

    @Test
    fun while_an_ask_is_on_its_way_nothing_else_is_taken_and_the_sheet_stays() = runAppTest {
        val page = page(house.phoneOf(Cast.owner))
        settle()
        house.slow = 5.seconds
        page.onIntent(SubjectsIntent.Add)
        page.onIntent(SubjectsIntent.Name("تدبّر"))
        page.onIntent(SubjectsIntent.Confirm)
        assertTrue(page.writing().saving)
        page.onIntent(SubjectsIntent.Name("غيره"))
        page.onIntent(SubjectsIntent.Close)
        page.onIntent(SubjectsIntent.Confirm)
        assertEquals("تدبّر", page.writing().name)
        settle()
        assertEquals(3, page.state.value.subjects.size, "asked once")
    }

    @Test
    fun with_nothing_known_the_page_waits_then_says_why() = runAppTest {
        val owner = house.phoneOf(Cast.owner)
        house.failWith(Cause.Offline)
        val page = page(owner, NotHeard(owner.house))
        assertEquals(SubjectsUiState(), page.state.value)
        assertFalse(page.state.value.mayAdd)
        settle()
        assertEquals(Fetching.Failed(Problem.of(Cause.Offline, again = false)), page.state.value.fetching)
        house.failWith(null)
        page.onIntent(SubjectsIntent.Retry)
        settle()
        assertEquals(2, page.state.value.subjects.size)
    }

    @Test
    fun a_role_that_is_gone_closes_the_page_with_its_sheet() = runAppTest {
        val top = house.phoneOf(Cast.topOwner)
        val page = page(house.phoneOf(Cast.owner))
        settle()
        page.onIntent(SubjectsIntent.Add)
        top.house.setRole(Cast.owner.id, Role.Member)
        settle()
        assertEquals(HouseRefusal.NotForYourRole, page.state.value.closed)
        assertNull(page.state.value.sheet)
        assertEquals(emptyList(), page.state.value.subjects)

        // The same by the service's own no, on a phone that has not heard.
        for ((why, closed) in mapOf(
            SubjectsRefusal.NotForYourRole to HouseRefusal.NotForYourRole,
            SubjectsRefusal.NeedsAccount to HouseRefusal.NeedsAccount,
        )) {
            val refusing = object : House by top.house {
                override suspend fun setSubjects(
                    read: List<QuestionSubject>,
                    to: List<SubjectDraft>,
                ) = Answer.Refused(why)
            }
            val other = page(top, refusing)
            other.adds("تدبّر") { settle() }
            assertEquals(closed, other.state.value.closed)
        }
    }
}

package app.albayt.feature.account

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.Announcement
import app.albayt.core.live.AnnouncementRefusal
import app.albayt.core.live.AnnouncementRules
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.Role
import app.albayt.core.live.TellingRefusal
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.House
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.realtime.standin.StandInPhone
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlinx.coroutines.test.TestScope
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/**
 * «الإذاعة والإعلان» (design v10 O8) over the stand-in: the announcement line written, shown and hidden, and what a
 * member's phone is told meanwhile; every refusal and failure; and a role taken while the page is open.
 */
class AirViewModelTest {

    private val house = StandInHouse()

    private fun page(phone: StandInPhone, service: House = phone.house) =
        AirViewModel(phone.session, service, HouseClock(house))

    private fun TestScope.settle() = testScheduler.advanceUntilIdle()

    @Test
    fun the_page_is_an_owners_alone() = runAppTest {
        for (member in Cast.everyone) {
            val page = page(house.phoneOf(member))
            assertEquals(HouseRefusal.NotForYourRole.takeIf { !member.role.isOwner }, page.state.value.closed)
        }
        val none = AirViewModel(NoService.session, NoService.house, HouseClock(house))
        none.effects.test {
            none.onIntent(AirIntent.Show(shown = true))
            none.onIntent(AirIntent.Save)
            none.onIntent(AirIntent.Back)
            assertEquals(AirEffect.Back, awaitItem())
        }
        settle()
        assertEquals(AirUiState(closed = HouseRefusal.NeedsAccount), none.state.value)
    }

    @Test
    fun a_line_is_written_shown_changed_and_hidden_and_a_member_is_told_it_only_while_it_is_on() = runAppTest {
        val page = page(house.phoneOf(Cast.owner))
        val member = house.phoneOf(Cast.sara)
        settle()
        assertEquals(Announcement("", shown = false), page.state.value.kept)
        assertFalse(page.state.value.changed)

        page.onIntent(AirIntent.Typed("  بث جديد\nغدًا "))
        assertTrue(page.state.value.maySave)
        page.onIntent(AirIntent.Save)
        settle()
        assertEquals("بث جديد غدًا", page.state.value.text, "the field shows the line as it is kept")
        assertFalse(page.state.value.changed)
        assertNull(member.house.state.value.line, "written, and not shown")

        page.onIntent(AirIntent.Show(shown = true))
        settle()
        assertTrue(page.state.value.shown)
        assertEquals("بث جديد غدًا", member.house.state.value.line)

        // The switch takes the words in the field with it, on and off.
        page.onIntent(AirIntent.Typed("بث جديد بعد غد"))
        page.onIntent(AirIntent.Show(shown = false))
        settle()
        assertEquals(Announcement("بث جديد بعد غد", shown = false), page.state.value.kept)
        assertNull(member.house.state.value.line)
        page.onIntent(AirIntent.Show(shown = false))
        settle()
        page.onIntent(AirIntent.Show(shown = true))
        settle()
        assertEquals("بث جديد بعد غد", member.house.state.value.line)

        // Changed while it is shown: «احفظ» leaves the switch as it is.
        page.onIntent(AirIntent.Typed("بث جديد الليلة"))
        page.onIntent(AirIntent.Save)
        settle()
        assertEquals("بث جديد الليلة", member.house.state.value.line)
    }

    @Test
    fun what_may_not_be_a_line_is_said_before_it_is_asked() = runAppTest {
        val page = page(house.phoneOf(Cast.owner))
        settle()
        page.onIntent(AirIntent.Show(shown = true))
        assertEquals(AnnouncementRefusal.NothingToShow, page.state.value.refused)
        assertFalse(page.state.value.shown || page.state.value.saving)
        page.onIntent(AirIntent.Typed("انظر albayt.app"))
        assertNull(page.state.value.refused, "what was said goes with the next key")
        assertEquals(AnnouncementRefusal.HasALink, page.state.value.wouldRefuse)
        assertFalse(page.state.value.maySave)
        page.onIntent(AirIntent.Show(shown = true))
        settle()
        assertEquals(AnnouncementRefusal.HasALink, page.state.value.refused, "the service says it too")
        assertFalse(page.state.value.shown)
        page.onIntent(AirIntent.Typed("س".repeat(200)))
        assertEquals(AnnouncementRules.LONGEST, page.state.value.text.length, "the field takes no more")
        assertNull(page.state.value.wouldRefuse)

        // A line that is shown is not saved empty, and turning it off never waits for the words to be right.
        page.onIntent(AirIntent.Typed("سطر"))
        page.onIntent(AirIntent.Show(shown = true))
        settle()
        page.onIntent(AirIntent.Typed(""))
        assertEquals(AnnouncementRefusal.NothingToShow, page.state.value.wouldRefuse)
        page.onIntent(AirIntent.Save)
        assertFalse(page.state.value.saving)
        page.onIntent(AirIntent.Show(shown = false))
        settle()
        assertEquals(Announcement("سطر", shown = false), page.state.value.kept, "the words kept before are kept")
    }

    @Test
    fun the_line_is_sent_by_its_own_press_after_one_question_and_once() = runAppTest {
        val page = page(house.phoneOf(Cast.owner))
        settle()
        page.onIntent(AirIntent.Tell)
        assertFalse(page.state.value.asking, "there is no line to send")
        page.onIntent(AirIntent.Typed("بث جديد غدًا"))
        page.onIntent(AirIntent.Show(shown = true))
        settle()
        assertTrue(page.state.value.mayTell)
        page.onIntent(AirIntent.Typed("بث جديد"))
        assertFalse(page.state.value.mayTell, "what everyone sees is not what the field says")
        page.onIntent(AirIntent.Typed("بث جديد غدًا"))
        page.onIntent(AirIntent.Tell)
        assertTrue(page.state.value.asking)
        page.onIntent(AirIntent.CloseTelling)
        settle()
        assertFalse(page.state.value.asking || page.state.value.told, "«تراجع» sends nothing")
        house.slow = 5.seconds
        page.onIntent(AirIntent.Tell)
        page.onIntent(AirIntent.TellNow)
        assertTrue(page.state.value.telling)
        page.onIntent(AirIntent.Show(shown = false))
        settle()
        assertTrue(page.state.value.told && page.state.value.shown, "nothing else is asked meanwhile")
        assertFalse(page.state.value.mayTell || page.state.value.telling)

        val sent = assertNotNull(page.state.value.lastSent, "when it was sent is said")
        assertEquals(sent.today, sent.day)

        // Another line the same day cannot be sent, and the page says from when it can.
        page.onIntent(AirIntent.Typed("بث جديد الليلة"))
        page.onIntent(AirIntent.Save)
        settle()
        assertTrue(page.state.value.tellable)
        assertFalse(page.state.value.mayTell)
        val next = assertNotNull(page.state.value.nextFrom)
        assertEquals(sent.day.plus(1, DateTimeUnit.DAY) to sent.time, next.day to next.time)
        page.onIntent(AirIntent.Tell)
        page.onIntent(AirIntent.TellNow)
        settle()
        assertFalse(page.state.value.asking || page.state.value.told, "a press that is off sends nothing")
    }

    @Test
    fun a_service_that_does_not_say_when_answers_a_line_sent_too_soon_by_its_reason() = runAppTest {
        val owner = house.phoneOf(Cast.owner)
        owner.house.setAnnouncement("سطر", shown = true)
        val early = object : House by owner.house {
            override suspend fun tellLine(read: String) = Answer.Refused(TellingRefusal.TooSoon)
        }
        val page = page(owner, early)
        settle()
        assertTrue(page.state.value.mayTell)
        page.onIntent(AirIntent.Tell)
        page.onIntent(AirIntent.TellNow)
        settle()
        assertEquals(TellingRefusal.TooSoon, page.state.value.tellRefused)
        page.onIntent(AirIntent.Typed("بث"))
        assertNull(page.state.value.tellRefused)
    }

    @Test
    fun a_sending_that_failed_says_why_and_is_tried_again_and_a_role_gone_closes_the_page() = runAppTest {
        val owner = house.phoneOf(Cast.owner)
        val page = page(owner)
        settle()
        page.onIntent(AirIntent.Typed("سطر"))
        page.onIntent(AirIntent.Show(shown = true))
        settle()
        for (cause in Cause.entries) {
            house.failWith(cause)
            page.onIntent(AirIntent.Tell)
            page.onIntent(AirIntent.TellNow)
            settle()
            assertEquals(cause, assertNotNull(page.state.value.tellFailed).cause, "$cause")
            assertNull(page.state.value.failed, "the line itself is kept")
            assertFalse(page.state.value.told)
        }
        house.failWith(null)
        page.onIntent(AirIntent.TellNow)
        settle()
        assertTrue(page.state.value.told)
        assertNull(page.state.value.tellFailed)
        for ((why, closed) in mapOf(
            TellingRefusal.NotForYourRole to HouseRefusal.NotForYourRole,
            TellingRefusal.NeedsAccount to HouseRefusal.NeedsAccount,
            TellingRefusal.ChangedElsewhere to null,
        )) {
            val fresh = StandInHouse().phoneOf(Cast.owner)
            fresh.house.setAnnouncement("سطر", shown = true)
            val refusing = object : House by fresh.house {
                override suspend fun tellLine(read: String) = Answer.Refused(why)
            }
            val other = page(fresh, refusing)
            settle()
            other.onIntent(AirIntent.Tell)
            other.onIntent(AirIntent.TellNow)
            settle()
            assertEquals(closed, other.state.value.closed, "$why")
            if (closed == null) assertEquals(why, other.state.value.tellRefused)
        }
    }

    @Test
    fun each_cause_is_said_the_words_stay_and_the_same_is_asked_again() = runAppTest {
        val page = page(house.phoneOf(Cast.owner))
        settle()
        for ((number, cause) in Cause.entries.withIndex()) {
            house.failWith(cause)
            page.onIntent(AirIntent.Typed("سطر $number"))
            page.onIntent(AirIntent.Show(shown = !page.state.value.shown))
            settle()
            val asked = !page.state.value.shown
            assertEquals(Problem.of(cause, again = false), page.state.value.failed, "$cause")
            page.onIntent(AirIntent.RetryChange)
            settle()
            assertEquals(Problem.of(cause, again = true), page.state.value.failed, "$cause")
            assertEquals("سطر $number", page.state.value.text)
            house.failWith(null)
            page.onIntent(AirIntent.RetryChange)
            settle()
            assertNull(page.state.value.failed)
            assertEquals(Announcement("سطر $number", asked), page.state.value.kept, "$cause")
        }
    }

    @Test
    fun while_it_is_on_its_way_it_is_asked_once_and_what_is_typed_meanwhile_stays() = runAppTest {
        val page = page(house.phoneOf(Cast.owner))
        settle()
        house.slow = 5.seconds
        page.onIntent(AirIntent.Typed("سطر"))
        page.onIntent(AirIntent.Show(shown = true))
        assertTrue(page.state.value.saving)
        assertFalse(page.state.value.shown, "the switch shows what the service has")
        page.onIntent(AirIntent.Show(shown = true))
        page.onIntent(AirIntent.Typed("سطر آخر"))
        assertFalse(page.state.value.maySave)
        settle()
        assertEquals(Announcement("سطر", shown = true), page.state.value.kept)
        assertEquals("سطر آخر", page.state.value.text)
        assertTrue(page.state.value.maySave)
    }

    @Test
    fun another_owners_line_reaches_the_page_and_does_not_take_away_what_is_being_typed() = runAppTest {
        val page = page(house.phoneOf(Cast.owner))
        val top = house.phoneOf(Cast.topOwner)
        settle()
        top.house.setAnnouncement("من مشرف عام آخر", shown = true)
        settle()
        assertEquals("من مشرف عام آخر" to true, page.state.value.let { it.text to it.shown })
        page.onIntent(AirIntent.Typed("أكتب الآن"))
        top.house.setAnnouncement("غيره", shown = false)
        settle()
        assertEquals("أكتب الآن" to Announcement("غيره", shown = false), page.state.value.let { it.text to it.kept })
    }

    @Test
    fun with_nothing_known_the_line_waits_then_says_why() = runAppTest {
        val owner = house.phoneOf(Cast.owner)
        house.failWith(Cause.Service)
        val page = page(owner, NotHeard(owner.house))
        assertEquals(AirUiState(), page.state.value)
        page.onIntent(AirIntent.Show(shown = true))
        settle()
        assertEquals(Fetching.Failed(Problem.of(Cause.Service, again = false)), page.state.value.fetching)
        house.failWith(null)
        page.onIntent(AirIntent.Retry)
        settle()
        assertEquals(Announcement("", shown = false) to Fetching.Done, page.state.value.let { it.kept to it.fetching })
    }

    @Test
    fun a_role_that_is_gone_closes_the_page() = runAppTest {
        val top = house.phoneOf(Cast.topOwner)
        val page = page(house.phoneOf(Cast.owner))
        page.onIntent(AirIntent.Typed("سطر"))
        top.house.setRole(Cast.owner.id, Role.Member)
        settle()
        assertEquals(HouseRefusal.NotForYourRole to "", page.state.value.let { it.closed to it.text })
        for ((why, closed) in mapOf(
            AnnouncementRefusal.NotForYourRole to HouseRefusal.NotForYourRole,
            AnnouncementRefusal.NeedsAccount to HouseRefusal.NeedsAccount,
        )) {
            val refusing = object : House by top.house {
                override suspend fun setAnnouncement(text: String, shown: Boolean) = Answer.Refused(why)
            }
            val other = page(top, refusing)
            other.onIntent(AirIntent.Typed("سطر"))
            other.onIntent(AirIntent.Save)
            settle()
            assertEquals(closed, other.state.value.closed)
        }
    }
}

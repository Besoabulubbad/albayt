package app.albayt.feature.account

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.AccountRefusal
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.OwnAccount
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlinx.coroutines.test.TestScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

/**
 * «صورتك» (design v10 A1c) over the stand-in for the service: a press chooses and saves at once, the ring follows
 * what the account keeps, a failure by each cause is said and mended, and a page with nobody to choose for leaves.
 */
class PictureViewModelTest {

    private val house = StandInHouse()
    private val phone = house.phone("this-phone")

    private fun TestScope.settle() = testScheduler.advanceUntilIdle()

    @Test
    fun the_page_opens_with_the_name_and_the_picture_the_account_keeps() = runAppTest {
        phone.signInAs(Cast.sara)
        val page = PictureViewModel(phone.account)
        assertEquals(PictureUiState(name = "سارة", chosen = Cast.sara.picture), page.state.value, "the first frame")
        settle()
        assertEquals(PictureUiState(name = "سارة", chosen = Cast.sara.picture), page.state.value)
    }

    @Test
    fun a_press_chooses_and_saves_at_once_and_the_letter_gives_the_choice_back() = runAppTest {
        phone.signInAs(Cast.omar)
        val page = PictureViewModel(phone.account)
        assertNull(page.state.value.chosen, "a person who chose none has their letter")

        page.onIntent(PictureIntent.Choose(PALM))
        settle()
        assertEquals(PictureUiState(name = "عمر", chosen = PALM), page.state.value)
        assertEquals(PALM, house.accountOf(Cast.omar)?.picture, "the service keeps the number")

        page.onIntent(PictureIntent.Choose(null))
        settle()
        assertNull(page.state.value.chosen)
        assertNull(house.accountOf(Cast.omar)?.picture)
    }

    @Test
    fun every_one_of_the_thirty_six_can_be_chosen() = runAppTest {
        phone.signInAs(Cast.omar)
        val page = PictureViewModel(phone.account)
        (1..PICTURES).forEach { number ->
            page.onIntent(PictureIntent.Choose(number))
            settle()
            assertEquals(number, house.accountOf(Cast.omar)?.picture)
            assertEquals(PictureUiState(name = "عمر", chosen = number), page.state.value)
        }
    }

    @Test
    fun the_ring_moves_at_once_while_a_slow_service_is_asked_and_one_choice_is_asked_at_a_time() = runAppTest {
        phone.signInAs(Cast.omar)
        val page = PictureViewModel(phone.account)
        house.slow = 5.seconds
        page.onIntent(PictureIntent.Choose(PALM))
        testScheduler.advanceTimeBy(1.seconds)
        assertEquals(PictureUiState(name = "عمر", chosen = PALM, saving = true), page.state.value)
        assertNull(house.accountOf(Cast.omar)?.picture, "not kept yet")

        page.onIntent(PictureIntent.Choose(STAR))
        settle()
        assertEquals(PictureUiState(name = "عمر", chosen = PALM), page.state.value)
        assertEquals(PALM, house.accountOf(Cast.omar)?.picture)
    }

    @Test
    fun the_picture_the_account_already_keeps_asks_nothing() = runAppTest {
        phone.signInAs(Cast.sara)
        val page = PictureViewModel(phone.account)
        // The service would fail: it is not asked.
        house.failWith(Cause.Service)
        page.onIntent(PictureIntent.Choose(Cast.sara.picture))
        settle()
        assertEquals(PictureUiState(name = "سارة", chosen = Cast.sara.picture), page.state.value)
    }

    @Test
    fun a_choice_fails_by_each_cause_the_ring_returns_and_trying_again_keeps_it() =
        Cause.entries.forEach { cause ->
            runAppTest {
                val house = StandInHouse()
                val phone = house.phone("this-phone")
                phone.signInAs(Cast.sara)
                val page = PictureViewModel(phone.account)
                house.failWith(cause)
                page.onIntent(PictureIntent.Choose(PALM))
                settle()
                assertEquals(
                    PictureUiState(name = "سارة", chosen = Cast.sara.picture, failed = Problem.of(cause)),
                    page.state.value,
                    "$cause: the ring is back on what the account keeps",
                )

                page.onIntent(PictureIntent.Retry)
                settle()
                assertEquals(Problem.of(cause, again = true), page.state.value.failed, "$cause, a second time")

                house.failWith(null)
                page.onIntent(PictureIntent.Retry)
                settle()
                assertEquals(PictureUiState(name = "سارة", chosen = PALM), page.state.value, "after $cause")
                assertEquals(PALM, house.accountOf(Cast.sara)?.picture)
            }
        }

    @Test
    fun a_failure_is_gone_once_another_picture_is_chosen() = runAppTest {
        phone.signInAs(Cast.sara)
        val page = PictureViewModel(phone.account)
        house.failWith(Cause.Offline)
        page.onIntent(PictureIntent.Choose(PALM))
        settle()
        house.failWith(null)
        page.onIntent(PictureIntent.Choose(STAR))
        settle()
        assertEquals(PictureUiState(name = "سارة", chosen = STAR), page.state.value)
    }

    @Test
    fun a_picture_the_service_does_not_have_is_the_apps_fault_and_is_said_as_one() = runAppTest {
        phone.signInAs(Cast.sara)
        // The picker draws its thirty-six and no other, so this refusal is met only by a newer service.
        val older = object : OwnAccount by phone.account {
            override suspend fun setPicture(picture: Int?): Answer<Account, AccountRefusal> =
                Answer.Refused(AccountRefusal.NoSuchPicture)
        }
        val page = PictureViewModel(older)
        page.onIntent(PictureIntent.Choose(PALM))
        settle()
        assertEquals(Problem.of(Cause.Unexpected), page.state.value.failed)
        assertEquals(Cast.sara.picture, page.state.value.chosen)
    }

    @Test
    fun a_picture_changed_elsewhere_arrives_by_itself() = runAppTest {
        phone.signInAs(Cast.sara)
        val page = PictureViewModel(phone.account)
        val other = house.phone("her-other-phone").apply { signInAs(Cast.sara) }
        other.account.setPicture(STAR)
        settle()
        assertEquals(STAR, page.state.value.chosen)
    }

    @Test
    fun a_page_with_nobody_to_choose_for_leaves_once() = runAppTest {
        // A build with no service has no such page; opened all the same, it leaves.
        val nobody = PictureViewModel(NoService.account)
        nobody.effects.test {
            assertEquals(PictureEffect.Back, awaitItem())
            nobody.onIntent(PictureIntent.Choose(PALM))
            nobody.onIntent(PictureIntent.Back)
            expectNoEvents()
        }
        assertEquals(PictureUiState(), nobody.state.value)

        // Signed out while the page is open.
        phone.signInAs(Cast.sara)
        val page = PictureViewModel(phone.account)
        page.effects.test {
            phone.session.signOut()
            assertEquals(PictureEffect.Back, awaitItem())
        }

        // A person who has not chosen a name yet has no letter to choose between.
        val fresh = house.phone("a-new-phone").holds(Cast.newcomer)
        fresh.session.signIn(SignInProvider.Google)
        val early = PictureViewModel(fresh.account)
        early.effects.test { assertEquals(PictureEffect.Back, awaitItem()) }
    }

    @Test
    fun back_goes_back() = runAppTest {
        phone.signInAs(Cast.sara)
        val page = PictureViewModel(phone.account)
        page.effects.test {
            page.onIntent(PictureIntent.Back)
            assertEquals(PictureEffect.Back, awaitItem())
        }
    }

    private companion object {
        const val PICTURES = 36
        const val PALM = 28
        const val STAR = 36
    }
}

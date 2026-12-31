package app.albayt.core.accounts

import app.albayt.core.common.Cause
import app.albayt.core.live.Announcement
import app.albayt.core.live.Moment
import app.albayt.core.live.ToldLine
import app.albayt.core.realtime.SignInProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The word that an owner sent the announcement line to the phones (ADR 0054, amended a fourth time), on the phone's
 * side, over a service kept in memory: the word says nothing, so the line is asked for, and it is shown once, to
 * whoever is signed in and left the notices on, and only while it is still the line that was sent.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LineWordTest {

    private class Phone(private val scope: CoroutineScope) {
        val service = FakeService()
        val kept = FakeKept()
        val board = FakeBoard()

        fun start() = AccountsOnFirebase(
            FakeSheet(),
            service,
            service,
            kept,
            { true },
            MutableStateFlow(true),
            scope,
            Telling(FakeAddress(), board) { 0 },
        )
    }

    private fun TestScope.phone() =
        Phone(CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)))

    private fun FakeService.sends(text: String, at: Long) {
        announcement = Announcement(text, shown = true, told = true)
        toldLine = ToldLine(text, Moment(at))
    }

    private val word = mapOf("kind" to "line-told")

    @Test
    fun the_line_is_asked_for_and_shown_once_however_often_its_word_comes() = runTest {
        val phone = phone()
        val accounts = phone.start()
        accounts.session.signIn(SignInProvider.Google)
        phone.service.sends("بث جديد غدًا", 1_000)
        assertTrue(accounts.told(word))
        assertEquals(listOf<Notice>(Notice.Line("بث جديد غدًا")), phone.board.shown)
        assertEquals("بث جديد غدًا", accounts.house.state.value.line, "and ذِكر has it from then on")
        assertTrue(accounts.told(word))
        assertTrue(phone.start().told(word), "nor after a new start")
        assertEquals(1, phone.board.shown.size)
        phone.service.sends("بث جديد الليلة", 2_000)
        accounts.told(word)
        assertEquals(Notice.Line("بث جديد الليلة"), phone.board.showing[NoticePlace.Line])
        assertEquals(2, phone.board.shown.size)
    }

    @Test
    fun a_line_hidden_or_changed_since_or_that_cannot_be_asked_is_not_shown() = runTest {
        val phone = phone()
        val accounts = phone.start()
        accounts.session.signIn(SignInProvider.Google)
        phone.service.sends("سطر", 1_000)
        phone.service.announcement = Announcement("سطر", shown = false, told = true)
        accounts.told(word)
        phone.service.announcement = Announcement("غيره", shown = true)
        accounts.told(word)
        phone.service.sends("سطر", 1_000)
        phone.service.failing = Asked.Failed(Cause.Offline)
        accounts.told(word)
        assertTrue(phone.board.shown.isEmpty())
        // What could not be asked was not shown either: the word's next coming shows it.
        phone.service.failing = null
        accounts.told(word)
        assertEquals(1, phone.board.shown.size)
    }

    @Test
    fun nothing_is_asked_or_shown_with_nobody_signed_in_or_with_the_notices_off() = runTest {
        val phone = phone()
        val accounts = phone.start()
        phone.service.sends("سطر", 1_000)
        assertTrue(accounts.told(word), "the word is this app's, whoever it is for")
        accounts.session.signIn(SignInProvider.Google)
        phone.kept.noticesOff = true
        val before = phone.service.houseAsks.size
        assertTrue(accounts.told(word))
        assertEquals(before, phone.service.houseAsks.size)
        assertTrue(phone.board.shown.isEmpty())
        assertFalse(accounts.told(mapOf("kind" to "something-later")), "a word this version does not know")
    }

    @Test
    fun a_sign_out_takes_the_notice_away() = runTest {
        val phone = phone()
        val accounts = phone.start()
        accounts.session.signIn(SignInProvider.Google)
        phone.service.sends("سطر", 1_000)
        accounts.told(word)
        accounts.session.signOut()
        assertFalse(NoticePlace.Line in phone.board.showing)
    }
}

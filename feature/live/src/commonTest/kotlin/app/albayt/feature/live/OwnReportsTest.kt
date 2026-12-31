package app.albayt.feature.live

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.ChatAsk
import app.albayt.core.live.MessageId
import app.albayt.core.live.Refusal
import app.albayt.core.live.Reported
import app.albayt.core.live.Role
import app.albayt.core.live.StateAsk
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInPhone
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import app.albayt.feature.live.LiveSaid.Pressed
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.testTimeSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * What was reported, with whoever runs the live (design v10 M7; docs/specs/screens/live.md, "The reports"), over the
 * stand-in for the service, which runs the real rules: what a press does is read on the phones of those it is done to
 * and of those who see it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("TooManyFunctions") // one test for each thing a report or its judge does
class OwnReportsTest : ModeratorCheck() {

    private suspend fun TestScope.withTheChat(dispatchers: TestDispatcherProvider): LiveViewModel =
        page(dispatchers).also { does(reciter, ChatAsk.OpenChat) }

    /** How many messages were written: an id says nothing of the words, as on a phone. */
    private var written = 0

    private suspend fun TestScope.writes(from: StandInPhone, text: String): Reported {
        val id = MessageId("message-${++written}")
        does(from, ChatAsk.Write(id, text))
        return Reported.AMessage(id)
    }

    private suspend fun TestScope.reports(about: Reported, vararg by: StandInPhone) =
        by.forEach { does(it, ChatAsk.Report(about)) }

    private fun TestScope.judges(page: LiveViewModel, about: Reported, act: ReportAct) =
        does(page, ReportsIntent.Judge(about, act))

    private val LiveViewModel.waits get() = tools.reports
    private val LiveViewModel.order get() = waits.map { it.about }

    /** The words in the chat, as this phone is sent them. */
    private val StandInPhone.reads get() = sees().messages.map { it.text }

    @Test
    fun a_report_has_its_words_its_writer_and_how_many_and_never_who() = runAppTest { dispatchers ->
        val page = withTheChat(dispatchers)
        val sara = comes(Cast.sara)
        val about = writes(sara, "one")
        assertEquals(emptyList(), page.waits)
        reports(about, comes(Cast.omar))
        val report = page.waits.single()
        assertEquals(about to "one", report.about to report.words)
        assertEquals(Writer(Cast.sara.id, "سارة", Cast.sara.picture, part = null), report.by)
        assertEquals(1 to false, report.reports to report.hidden)
        assertEquals<List<ReportAct>>(ReportAct.entries, report.acts)
        reports(about, comes(Cast.nour), comes(Cast.layla))
        assertEquals(3 to true, page.waits.single().let { it.reports to it.hidden }, "the third hides it")
        assertFalse("one" in page.waits.toString(), "what people write is printed nowhere")
    }

    @Test
    fun what_was_reported_most_is_first_and_people_after_the_messages() = runAppTest { dispatchers ->
        val page = withTheChat(dispatchers)
        val (sara, omar) = comes(Cast.sara) to comes(Cast.omar)
        val (nour, layla) = comes(Cast.nour) to comes(Cast.layla)
        val older = writes(sara, "older")
        pass(1.seconds)
        val newer = writes(sara, "newer")
        pass(1.seconds)
        val most = writes(omar, "most")
        val person = Reported.APerson(Cast.omar.id)
        reports(person, sara, nour, layla)
        reports(newer, omar)
        reports(older, omar)
        reports(most, nour, layla)
        assertEquals(listOf(most, older, newer, person), page.order)
        assertNull(page.waits.last().words)
    }

    /** A row that moved would put another person under the finger. */
    @Test
    fun while_the_list_is_open_its_rows_keep_their_places_and_new_ones_join_at_the_end() = runAppTest { dispatchers ->
        val page = withTheChat(dispatchers)
        val (sara, omar) = comes(Cast.sara) to comes(Cast.omar)
        val (nour, layla) = comes(Cast.nour) to comes(Cast.layla)
        val first = writes(sara, "first")
        val second = writes(sara, "second")
        val third = writes(sara, "third")
        reports(first, omar)
        pass(1.seconds)
        does(page, ReportsIntent.Open)
        assertTrue(page.state.value.isCovered)
        reports(second, omar, nour, layla)
        reports(third, omar, nour)
        assertEquals(listOf(first, second, third), page.order)
        assertEquals(listOf(1, 3, 2), page.waits.map { it.reports }, "their numbers are of now")
        does(page, ReportsIntent.Close)
        assertEquals(listOf(second, third, first), page.order)
    }

    @Test
    fun kept_it_is_shown_to_everyone_again_and_its_reports_are_gone() = runAppTest { dispatchers ->
        val page = withTheChat(dispatchers)
        val (sara, omar) = comes(Cast.sara) to comes(Cast.omar)
        val about = writes(sara, "one")
        reports(about, omar, comes(Cast.nour), comes(Cast.layla))
        assertEquals(emptyList(), omar.reads)
        does(page, ReportsIntent.Open)
        judges(page, about, ReportAct.Keep)
        assertEquals(listOf("one"), omar.reads)
        assertEquals(emptyList(), page.waits)
        assertEquals(ReportsSheet(), page.tools.reportsSheet, "the list stays, and says that nothing waits")
        assertNull(page.said, "the row went: nothing more to say")
    }

    @Test
    fun deleted_it_is_gone_from_everyone() = runAppTest { dispatchers ->
        val page = withTheChat(dispatchers)
        val (sara, omar) = comes(Cast.sara) to comes(Cast.omar)
        val about = writes(sara, "one")
        reports(about, omar)
        judges(page, about, ReportAct.Delete)
        assertEquals(emptyList(), omar.reads + sara.reads)
        assertEquals(emptyList(), page.waits)
        assertFalse(sara.sees().me.stoppedWriting, "she writes on")
    }

    @Test
    fun a_writer_who_is_stopped_writes_no_more_and_the_message_goes_with_it() = runAppTest { dispatchers ->
        val page = withTheChat(dispatchers)
        val (sara, omar) = comes(Cast.sara) to comes(Cast.omar)
        val about = writes(sara, "one")
        val other = writes(sara, "two")
        reports(about, omar)
        reports(other, omar)
        judges(page, about, ReportAct.StopWriting)
        assertTrue(sara.sees().me.stoppedWriting)
        assertEquals(listOf("two"), omar.reads)
        val done = assertIs<ChatSaid.Done>(assertIs<LiveSaid.InChat>(page.said).what)
        assertEquals(ChatAct.StopWriting to Cast.sara.id, done.act to done.writer.id)
        // Of her other message the same button has nothing left to do.
        val rest = page.waits.single()
        assertEquals(other, rest.about)
        assertEquals(listOf(ReportAct.Keep, ReportAct.Delete, ReportAct.Remove), rest.acts)
    }

    @Test
    fun removing_is_asked_once_more_and_takes_the_writer_and_the_message() = runAppTest { dispatchers ->
        val page = withTheChat(dispatchers)
        val (sara, omar) = comes(Cast.sara) to comes(Cast.omar)
        val about = writes(sara, "one")
        reports(about, omar)
        does(page, ReportsIntent.Open)
        judges(page, about, ReportAct.Remove)
        assertEquals(about, page.tools.reportsSheet?.removing?.about)
        does(page, ReportsIntent.DoNotRemove)
        assertEquals(ReportsSheet(), page.tools.reportsSheet)
        assertFalse(sara.sees().me.removed)

        aMoment()
        judges(page, about, ReportAct.Remove)
        // The second tap of a double one is no answer to the question it opened.
        judges(page, about, ReportAct.Remove)
        assertFalse(sara.sees().me.removed)
        assertEquals(about, page.tools.reportsSheet?.removing?.about)
        aMoment()
        judges(page, about, ReportAct.Remove)
        assertTrue(sara.sees().me.removed)
        assertEquals(emptyList(), omar.reads)
        assertEquals(emptyList(), page.waits)
        assertEquals(ReportsSheet(), page.tools.reportsSheet)
        assertEquals(ChatAct.Remove, assertIs<ChatSaid.Done>(assertIs<LiveSaid.InChat>(page.said).what).act)
    }

    /** L3c's report of somebody on the stage: no message, so nothing to delete, and nothing was hidden. */
    @Test
    fun a_person_who_was_reported_is_let_be_or_stopped_or_removed() = runAppTest { dispatchers ->
        val page = withTheChat(dispatchers)
        val (sara, omar) = comes(Cast.sara) to comes(Cast.omar)
        val person = Reported.APerson(Cast.sara.id)
        reports(person, omar)
        assertEquals(listOf(ReportAct.Keep, ReportAct.StopWriting, ReportAct.Remove), page.waits.single().acts)
        judges(page, person, ReportAct.Keep)
        assertEquals(emptyList(), page.waits)
        assertFalse(sara.sees().me.stoppedWriting || sara.sees().me.removed)

        reports(person, omar)
        aMoment()
        judges(page, person, ReportAct.StopWriting)
        assertTrue(sara.sees().me.stoppedWriting)
        assertEquals(emptyList(), page.waits, "its report was answered with it")

        reports(person, omar)
        aMoment()
        judges(page, person, ReportAct.Remove)
        aMoment()
        judges(page, person, ReportAct.Remove)
        assertTrue(sara.sees().me.removed)
        assertEquals(emptyList(), page.waits)
    }

    @Test
    fun the_reciter_is_neither_stopped_nor_removed() = runAppTest { dispatchers ->
        val page = withTheChat(dispatchers)
        val omar = comes(Cast.omar)
        reports(writes(reciter, "his"), omar)
        reports(Reported.APerson(Cast.reciter.id), omar)
        val (message, person) = page.waits
        assertEquals(LivePart.Reciter, message.by.part)
        assertEquals(listOf(ReportAct.Keep, ReportAct.Delete), message.acts)
        assertEquals(listOf(ReportAct.Keep), person.acts)
    }

    @Test
    fun what_was_reported_of_oneself_is_with_another_who_runs_the_live() = runAppTest { dispatchers ->
        val page = withTheChat(dispatchers)
        val omar = comes(Cast.omar)
        val huda = comes(Cast.otherModerator)
        val mine = writes(phone, "mine")
        reports(mine, omar)
        reports(Reported.APerson(Cast.moderator.id), omar)
        assertEquals(emptyList(), page.waits)
        val hers = assertNotNull(huda.sees().running)
        assertEquals(1 to 1, hers.reportedMessages.size to hers.reportedPeople.size)
        val about = writes(huda, "hers")
        reports(about, omar)
        assertEquals(LivePart.Moderator, page.waits.single().by.part)
    }

    @Test
    fun what_another_did_first_is_so_already_and_nothing_is_said() = runAppTest { dispatchers ->
        val page = withTheChat(dispatchers)
        val (sara, omar) = comes(Cast.sara) to comes(Cast.omar)
        val huda = comes(Cast.otherModerator)
        for (act in ReportAct.entries) {
            aMoment()
            val about = writes(if (act == ReportAct.Remove) omar else sara, "$act")
            reports(about, if (act == ReportAct.Remove) huda else omar)
            if (act == ReportAct.Remove) {
                judges(page, about, act)
                aMoment()
            }
            house.slow = 1.seconds
            judges(page, about, act)
            house.slow = Duration.ZERO
            does(huda, ChatAsk.DeleteMessage((about as Reported.AMessage).id))
            assertEquals(emptyList(), page.waits, "$act")
            pass(3.seconds)
            if (act == ReportAct.Keep || act == ReportAct.Delete) assertNull(page.said, "$act")
        }
        assertTrue(sara.sees().me.stoppedWriting, "what was asked about her was still to be done")
        assertTrue(omar.sees().me.removed)
    }

    @Test
    fun what_did_not_come_through_is_said_and_the_row_stays_to_be_pressed_again() = runAppTest { dispatchers ->
        val page = withTheChat(dispatchers)
        val about = writes(comes(Cast.sara), "one")
        reports(about, comes(Cast.omar))
        for (cause in Cause.entries) {
            aMoment()
            house.failWith(cause)
            judges(page, about, ReportAct.Delete)
            val problem = Problem.of(cause)
            assertEquals<LiveSaid?>(LiveSaid.NotDone(Pressed.AboutAReport, problem), page.said, "$cause")
            assertFalse(page.waits.single().busy)
        }
        house.failWith(null)
        aMoment()
        judges(page, about, ReportAct.Delete)
        assertEquals(emptyList(), page.waits)
    }

    /** The connection went between the two: the writer is stopped, and the message waits to be judged. */
    @Test
    fun half_of_what_was_asked_leaves_the_row_with_the_other_half() = runAppTest { dispatchers ->
        val page = withTheChat(dispatchers)
        val sara = comes(Cast.sara)
        val about = writes(sara, "one")
        reports(about, comes(Cast.omar))
        house.slow = 1.seconds
        judges(page, about, ReportAct.StopWriting)
        pass(1.seconds)
        assertTrue(sara.sees().me.stoppedWriting)
        house.failWith(Cause.Service)
        pass(1.seconds)
        val problem = Problem.of(Cause.Service)
        assertEquals<LiveSaid?>(LiveSaid.NotDone(Pressed.AboutAReport, problem), page.said)
        val report = page.waits.single()
        assertFalse(report.busy)
        assertEquals(listOf(ReportAct.Keep, ReportAct.Delete, ReportAct.Remove), report.acts)
    }

    @Test
    fun a_row_on_its_way_takes_no_other_press_and_the_rows_beside_it_do() = runAppTest { dispatchers ->
        val page = withTheChat(dispatchers)
        val (sara, omar) = comes(Cast.sara) to comes(Cast.omar)
        val one = writes(sara, "one")
        pass(1.seconds)
        val two = writes(sara, "two")
        reports(one, omar)
        reports(two, omar)
        house.slow = 1.seconds
        judges(page, one, ReportAct.Keep)
        assertEquals(listOf(true, false), page.waits.map { it.busy })
        pass(500.milliseconds)
        judges(page, one, ReportAct.Delete)
        judges(page, two, ReportAct.Delete)
        house.slow = Duration.ZERO
        pass(1.seconds)
        assertEquals(emptyList(), page.waits)
        assertEquals(listOf("one"), omar.reads)
    }

    @Test
    fun a_double_tap_judges_one_message_and_never_the_next() = runAppTest { dispatchers ->
        val page = withTheChat(dispatchers)
        val (sara, omar) = comes(Cast.sara) to comes(Cast.omar)
        val one = writes(sara, "one")
        val two = writes(sara, "two")
        reports(one, omar)
        reports(two, omar)
        does(page, ReportsIntent.Open)
        judges(page, one, ReportAct.Delete)
        judges(page, two, ReportAct.Delete)
        assertEquals(listOf(two), page.order)
        aMoment()
        judges(page, two, ReportAct.Delete)
        assertEquals(emptyList(), page.waits)
    }

    /** M7 is where the hand and the chat are in a break: what was reported waits there too. */
    @Test
    fun they_wait_through_a_break_and_go_with_the_role_and_the_live() = runAppTest { dispatchers ->
        val page = withTheChat(dispatchers)
        val about = writes(comes(Cast.sara), "one")
        reports(about, comes(Cast.omar))
        does(page, ReportsIntent.Open)
        does(reciter, StateAsk.StartBreak)
        assertEquals(ReportsSheet(), page.tools.reportsSheet, "the sheet stays as the recitation pauses")
        assertEquals(1, page.waits.size)

        val owner = house.phone("owners-phone").also { it.signInAs(Cast.topOwner) }
        owner.house.setRole(Cast.moderator.id, Role.Member)
        runCurrent()
        assertNull(page.state.value.tools)
        owner.house.setRole(Cast.moderator.id, Role.Moderator)
        runCurrent()
        assertNull(page.tools.reportsSheet, "given again, nothing opens by itself")
        assertEquals(1, page.waits.size)
        does(reciter, StateAsk.End())
        assertNull(page.state.value.tools)
    }

    /** Every refusal the service has for these, in a request that was on its way as it became so. */
    @Test
    fun what_the_live_says_by_itself_is_not_said_again_and_the_rest_is() = runAppTest { dispatchers ->
        withTheChat(dispatchers)
        val about = writes(comes(Cast.sara), "one")
        reports(about, comes(Cast.omar))
        val seen = assertIs<LiveLink.In>(phone.lives.state.value).seen
        fun saidOf(why: Refusal): LiveSaid? {
            var heard: LiveSaid? = null
            val page = object : OwnReports.Page {
                override fun launch(work: suspend () -> Unit) = backgroundScope.launch { work() }
                override fun changed() = Unit
                override fun say(said: LiveSaid) {
                    heard = said
                }
            }
            val reports = OwnReports(live, refusing(why), page, testTimeSource)
            reports.seen(seen)
            reports.does(ReportsIntent.Judge(about, ReportAct.Delete))
            runCurrent()
            return heard
        }
        val silent = listOf(
            Refusal.LiveEnded,
            Refusal.NotAModerator,
            Refusal.Removed,
            Refusal.NotInTheLive,
            Refusal.AlreadySo,
            Refusal.NoSuchMessage,
            Refusal.NoSuchPerson,
            Refusal.NothingThere,
        )
        for (why in Refusal.entries) {
            val said = LiveSaid.NotDone(Pressed.AboutAReport, Problem.of(Cause.Unexpected)).takeIf { why !in silent }
            assertEquals<LiveSaid?>(said, saidOf(why), "$why")
        }
    }
}

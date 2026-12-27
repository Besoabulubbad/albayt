package app.albayt.feature.live

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.live.MessageId
import app.albayt.core.live.Moment
import app.albayt.core.live.PersonId
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.AppLanguage
import kotlinx.datetime.TimeZone
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The chat as a page places it, by each state its person can be in: what it says, and what it asks. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class ChatOfTheLiveTest {

    @get:Rule
    val compose = createComposeRule()

    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private val asked = mutableListOf<ChatIntent>()
    private var chat by mutableStateOf(ChatIs())
    private var there by mutableStateOf(true)

    private val sara = Writer(PersonId("sara"), "سارة", 25)
    private fun said(id: String, by: Writer = sara) =
        ChatLine.Message(MessageId(id), by, "رسالة $id", Moment(EIGHT_24))

    private fun show(first: ChatIs) {
        chat = first
        compose.setContent {
            AppTheme(reducedMotion = true) {
                Box(Modifier.size(390.dp, 600.dp)) {
                    val format = AppFormatter(AppLanguage.Arabic)
                    if (there) ChatOfTheLive(chat, format, { asked += it }, zone = TimeZone.UTC)
                }
            }
        }
        compose.waitForIdle()
    }

    private fun becomes(next: ChatIs) {
        chat = next
        compose.waitForIdle()
    }

    private fun shows(words: String) =
        compose.onAllNodes(hasText(words) or hasContentDescription(words)).fetchSemanticsNodes().isNotEmpty()

    private fun see(vararg words: String) = words.forEach { assertTrue(shows(it), "«$it» is not there") }
    private fun gone(vararg words: String) = words.forEach { assertTrue(!shows(it), "«$it» is there") }

    @Test
    fun it_says_why_there_is_nothing_to_read_and_has_a_field_only_for_who_may_write() {
        show(ChatIs())
        see("المحادثة مغلقة الآن", "يفتحها القارئ حين يشاء.")
        gone("اكتب للجميع")
        becomes(ChatIs(isOpen = true, writing = Writing.Open))
        see("لا رسائل بعد", "ما يُكتب هنا يراه كل من في البث ، ويُحذف حين ينتهي.", "اكتب للجميع")
        compose.onNode(hasContentDescription("أرسل الرسالة") and button).assertIsNotEnabled()
        becomes(ChatIs(isOpen = true, writing = Writing.Stopped))
        see("أوقف المشرف الكتابة لك حتى نهاية البث")
        gone("اكتب للجميع", "أرسل الرسالة")
        becomes(ChatIs(writing = Writing.ClosedOnWords, draft = "ما معنى"))
        see("المحادثة مغلقة الآن", "أغلق القارئ المحادثة", "ما معنى")
        compose.onNode(hasContentDescription("أرسل الرسالة") and button).assertIsNotEnabled()
        asked.clear()
        becomes(ChatIs(isOpen = true, writing = Writing.NeedsAccount))
        compose.onNode(hasText("اكتب للجميع") and button).performClick()
        assertEquals(listOf<ChatIntent>(ChatIntent.SignIn), asked)
    }

    @Test
    fun a_message_is_said_whole_and_its_presses_say_which_it_is() {
        val reciter = Writer(PersonId("ahmad"), null, null, LivePart.Reciter)
        val lines = listOf(
            ChatLine.Opened(1, byTheReciter = true),
            said("1"),
            said("2", reciter),
            ChatLine.Opened(2, byTheReciter = false),
            said("3").copy(mine = true, sending = Sending.OnItsWay),
            said("4").copy(mine = true, sending = Sending.NotSent(Problem.of(Cause.Offline), mayAgain = true)),
            said("5").copy(mine = true, sending = Sending.NotSent(null, mayAgain = false)),
        )
        show(ChatIs(isOpen = true, lines = lines, writing = Writing.Open))
        see("فتح القارئ المحادثة", "فُتحت المحادثة")
        see("سارة ، ٨:٢٤ ، رسالة 1", "بلا اسم ، قارئ ، ٨:٢٤ ، رسالة 2", "سارة ، ٨:٢٤ ، رسالة 3 ، تُرسل الآن")
        see("لم تُرسل. لا اتصال الآن.", "لم تُرسل.")
        assertEquals(1, compose.onAllNodes(hasText("أعد المحاولة") and button).fetchSemanticsNodes().size)
        asked.clear()
        compose.onNode(hasText("أعد المحاولة") and button).performClick()
        compose.onNode(hasContentDescription("بلا اسم ، خيارات الرسالة") and button).performClick()
        assertEquals(listOf(ChatIntent.Again(MessageId("4")), ChatIntent.OpenMenu(MessageId("2"))), asked)
    }

    @Test
    fun what_is_typed_is_told_the_count_comes_from_250_and_what_is_in_sight_is_read() {
        show(ChatIs(isOpen = true, writing = Writing.Open))
        assertEquals(listOf<ChatIntent>(ChatIntent.InSight(true)), asked)
        compose.onNode(hasSetTextAction()).performTextInput("نعم")
        assertEquals(ChatIntent.Typed("نعم"), asked.last())
        becomes(chat.copy(draft = "نعم", typed = 249))
        gone("٢٤٩ / ٣٠٠")
        becomes(chat.copy(typed = 250))
        see("٢٥٠ / ٣٠٠")
        compose.onNode(hasContentDescription("أرسل الرسالة") and button).performClick()
        assertEquals(ChatIntent.Send, asked.last())
        there = false
        compose.waitForIdle()
        assertEquals(ChatIntent.InSight(false), asked.last())
    }

    private companion object {
        /** 20:24 of the first day there is. */
        const val EIGHT_24 = 73_440_000L
    }
}

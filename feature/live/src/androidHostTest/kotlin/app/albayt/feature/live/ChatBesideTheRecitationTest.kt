package app.albayt.feature.live

import androidx.compose.runtime.Composer
import androidx.compose.runtime.CompositionTracer
import androidx.compose.runtime.InternalComposeTracingApi
import app.albayt.core.live.MessageId
import app.albayt.core.live.Moment
import app.albayt.core.live.PersonId
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The recitation comes first: what a message that comes in his chat makes his page do while he recites, with as many
 * messages in it as the service sends (400). The compiler puts a mark in every composable, and the runtime hands the
 * marks over, so it is known by name what was composed and what was let be.
 */
@OptIn(InternalComposeTracingApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class ChatBesideTheRecitationTest : ReciteScreenCheck() {

    private val composed = mutableListOf<String>()

    @Before
    fun listen() = Composer.setTracer(
        object : CompositionTracer {
            override fun isTraceInProgress() = true
            override fun traceEventEnd() = Unit
            override fun traceEventStart(key: Int, dirty1: Int, dirty2: Int, info: String) {
                composed += info
            }
        },
    )

    @After
    fun listenNoMore() = Composer.setTracer(null)

    private val sara = Writer(PersonId("sara"), "سارة", 25)
    private fun chatOf(messages: Int) = ChatIs(
        isOpen = true,
        lines = List(messages) { ChatLine.Message(MessageId("$it"), sara, "رسالة رقم $it", Moment(it * 1000L)) },
        unread = messages,
    )

    private fun whatComposes(change: () -> Unit): List<String> {
        compose.waitForIdle()
        composed.clear()
        change()
        compose.waitForIdle()
        return composed.toList()
    }

    /** Whatever draws the Mushaf's page, by its own name or its file's. */
    private fun List<String>.ofThePage() = filter { "Mushaf" in it }

    @Test
    fun a_message_that_comes_composes_nothing_of_the_page_he_recites_from() {
        val reciting = live(reciting(Heard.Yes).copy(place = place(143))).copy(chat = chatOf(messages = 400))
        show(reciting)
        for (sheet in listOf(false, true)) {
            state = reciting.copy(chatSheet = sheet)
            val by = whatComposes { state = state.copy(chat = chatOf(messages = 401)) }
            assertEquals(emptyList(), by.ofThePage(), "with the sheet open: $sheet")
            assertEquals(if (sheet) 1 else 0, by.count { ".ChatMessage (" in it }, "the new one alone: $by")
        }
        // What is read here would have said it: another ayah is lit, and the page is composed for it.
        val by = whatComposes { state = live(reciting(Heard.Yes).copy(place = place(144))).copy(chat = state.chat) }
        assertTrue(by.ofThePage().size > 1, "$by")
    }
}

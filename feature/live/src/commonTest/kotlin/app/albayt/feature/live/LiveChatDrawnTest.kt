package app.albayt.feature.live

import app.albayt.core.data.PreferencesRepository
import app.albayt.core.domain.AppSettings
import app.albayt.core.live.PresenceAsk
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/**
 * The chat as the board draws it since round 5 (design v10 L4a, L4e, K6), over the same stand-in as [LiveChatTest]:
 * the line that says once how a message is answered, one who floods, a visitor's menu, and what a message's menu
 * holds as the message's own actions.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LiveChatDrawnTest : LiveChatKit() {

    /** What a phone keeps of its small values, as the app's settings read and write them. */
    private class Kept : PreferencesRepository {
        val values = MutableStateFlow(emptyMap<String, String>())
        override fun observe(key: String): Flow<String?> = values.map { it[key] }
        override suspend fun put(key: String, value: String) {
            values.value += key to value
        }
        override suspend fun remove(key: String) {
            values.value -= key
        }
    }

    @Test
    fun how_a_message_is_answered_is_said_once_on_a_phone_and_never_again() = runAppTest {
        onAir()
        val kept = Kept()
        val omar = comes(Cast.omar)
        val sara = comes(Cast.sara, ChatMemory(AppSettings(kept)))
        does(sara, ChatIntent.InSight(true))
        assertEquals(emptyList(), sara.now.lines, "an empty chat says nothing of answering")
        writes(omar, "الأولى")
        assertEquals(listOf("الأولى", "hint"), sara.now.lines.map(::told))
        assertEquals(mapOf("app.replyHintShown" to "on"), kept.values.value)
        // It stays where it was said, and what comes stands after it.
        writes(omar, "الثانية")
        assertEquals(listOf("الأولى", "hint", "الثانية"), sara.now.lines.map(::told))
        assertEquals(0, sara.now.unread, "it is no message, and is not counted as one")

        // Another page on the same phone, and the app opened again: never again.
        val again = Shown(sara.phone, this, ChatMemory(AppSettings(kept))).also { runCurrent() }
        does(again, ChatIntent.InSight(true))
        assertEquals(listOf("الأولى", "الثانية"), again.now.lines.map(::told))
        // A phone with nothing to keep it in never says it.
        does(omar, ChatIntent.InSight(true))
        assertEquals(listOf("الأولى", "الثانية"), omar.now.lines.map(::told))
    }

    private fun told(line: ChatLine): String = when (line) {
        is ChatLine.Message -> line.text
        is ChatLine.Opened -> "opened"
        ChatLine.Hint -> "hint"
    }

    @Test
    fun one_who_floods_has_their_words_back_in_the_field_and_sends_nothing_until_the_guards_time_has_passed() =
        runAppTest {
            onAir()
            val sara = comes(Cast.sara)
            repeat(10) { writes(sara, "سلام $it") }
            assertFalse(sara.now.tooSoon)
            writes(sara, "الحادية عشرة")
            assertTrue(sara.now.tooSoon, "the live would not take it")
            assertEquals("الحادية عشرة", sara.now.draft, "the words are in the field again")
            assertEquals(10, sara.read.size, "and not in the list as one that was not sent")
            assertEquals(emptyList(), sara.said)
            // The field sends nothing while it is so, whatever is pressed.
            does(sara, ChatIntent.Send)
            assertEquals("الحادية عشرة", sara.now.draft)
            assertEquals(10, sara.read.size)
            // The guard's time has passed, in the house and on the phone: it goes.
            house.pass(15.seconds)
            pass(15.seconds)
            assertFalse(sara.now.tooSoon)
            does(sara, ChatIntent.Send)
            assertEquals(11, sara.read.size)
            assertEquals("", sara.now.draft)
        }

    @Test
    fun a_visitor_is_offered_no_answer_and_a_message_knows_what_its_menu_holds() = runAppTest {
        onAir()
        val sara = comes(Cast.sara)
        val omar = comes(Cast.omar)
        writes(sara, "كلام")
        val visitor = house.phone("a-visitor")
        visitor.lives.ask(live, PresenceAsk.Enter())
        val reads = Shown(visitor, this, ChatMemory()).also { runCurrent() }
        assertFalse(reads.messages.single().mayReply)
        assertEquals(listOf(ChatAct.Dislike, ChatAct.Report, ChatAct.Block), reads.messages.single().acts)
        // Each message carries what its menu holds, in the menu's order: a screen reader is given them as its own.
        assertEquals(listOf(ChatAct.Reply, ChatAct.Delete), sara.messages.single().acts)
        val ofAnother = listOf(ChatAct.Reply, ChatAct.Dislike, ChatAct.Report, ChatAct.Block)
        assertEquals(ofAnother, omar.messages.single().acts)
        assertEquals(omar.messages.single().acts, omar.menuOf("كلام").acts)
        does(omar, ChatIntent.CloseMenu)

        // One of them done by itself, with no menu opened first.
        val id = omar.messages.single().id
        does(omar, ChatIntent.DoWith(id, ChatAct.Reply))
        assertEquals(id, omar.now.replyingTo?.id)
        assertNull(omar.now.menu)
        does(omar, ChatIntent.DoWith(id, ChatAct.Dislike))
        assertEquals(listOf<ChatSaid>(ChatSaid.Disliked), omar.said)
        assertTrue(ChatAct.UndoDislike in omar.messages.single().acts, "the row then takes it back")
        // What a message does not offer is not done.
        does(omar, ChatIntent.DoWith(id, ChatAct.Delete))
        assertEquals(listOf("كلام"), omar.read)
        assertNull(omar.now.menu)
    }

    @Test
    fun removing_a_person_by_the_messages_own_action_is_asked_once_more_as_from_its_menu() = runAppTest {
        onAir()
        val sara = comes(Cast.sara)
        val his = Shown(reciter, this, ChatMemory()).also { runCurrent() }
        writes(sara, "من سارة")
        val id = his.messages.single().id
        does(his, ChatIntent.DoWith(id, ChatAct.Remove))
        assertTrue(assertNotNull(his.now.menu).removing, "it cannot be undone: the menu opens to ask")
        assertFalse(sara.phone.view().me.removed)
        does(his, ChatIntent.Do(ChatAct.Remove))
        assertTrue(sara.phone.view().me.removed)
    }
}

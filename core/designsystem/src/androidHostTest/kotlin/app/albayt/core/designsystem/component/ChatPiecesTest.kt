package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasImeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A live's chat as whoever reads it and writes in it finds it: the list does not move under a reader and follows at its
 * end, a message is one thing to a screen reader, and the field sends once, grows, and says why it does not send.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class ChatPiecesTest {

    @get:Rule
    val compose = createComposeRule()

    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private var entries by mutableStateOf(said(1..30))
    private var room by mutableStateOf(400.dp)
    private val menus = mutableListOf<String>()
    private val again = mutableListOf<String>()
    private val liked = mutableListOf<String>()
    private val acted = mutableListOf<String>()
    private var menuOpen by mutableStateOf(false)

    private fun said(numbers: IntRange): List<ChatEntry> = numbers.map { message("$it") }

    private fun name(key: String) = if (key == "1") "سارة" else "عمر"

    /** What a screen reader is told of a message, all of it as one. */
    private fun said(key: String) =
        listOfNotNull(name(key), "مشرف".takeIf { key == "1" }, "٨:٢٥", "رسالة $key").joinToString(" ، ")

    private fun message(key: String, mine: Boolean = false, notSent: String? = null) = ChatEntry.Message(
        key = key,
        name = name(key),
        time = "٨:٢٥",
        words = "رسالة $key",
        menu = "خيارات الرسالة",
        role = PersonRole.Moderator.takeIf { key == "1" },
        mine = mine,
        notSent = notSent,
        again = notSent?.let { "أعد المحاولة" },
    )

    private fun show() {
        compose.setContent {
            AppTheme(reducedMotion = true) {
                Box(Modifier.size(390.dp, room)) {
                    ChatList(
                        entries,
                        { menus += it },
                        { again += it },
                        { came -> "end $came" },
                        onLike = { liked += it },
                        held = menuOpen,
                        onAct = { message, act -> acted += "$message $act" },
                    )
                }
            }
        }
        compose.waitForIdle()
    }

    private fun top(key: String): Float =
        compose.onNode(hasContentDescription(said(key))).fetchSemanticsNode().positionInRoot.y

    /** In sight whole, over the list's end. */
    private fun sees(key: String): Boolean {
        val nodes = compose.onAllNodes(hasContentDescription(said(key))).fetchSemanticsNodes()
        val end = with(compose.density) { room.toPx() }
        return nodes.any { it.positionInRoot.y >= 0f && it.positionInRoot.y + it.size.height <= end + 1f }
    }

    private fun comes(vararg more: ChatEntry) {
        entries = entries + more
        compose.waitForIdle()
    }

    private fun pill(words: String) = compose.onAllNodes(hasText(words)).fetchSemanticsNodes().isNotEmpty()

    private fun readsUp() {
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollToIndex))
            .performTouchInput { swipeDown(startY = height * 0.2f, endY = height * 0.8f) }
        compose.waitForIdle()
    }

    @Test
    fun at_its_end_the_list_follows_what_comes() {
        show()
        assertTrue(sees("30") && !sees("1"), "it opens at the newest")
        comes(message("31"))
        assertTrue(sees("31"))
        comes(message("32"), message("33"))
        assertTrue(sees("33"))
        assertTrue(!pill("end 0"), "nothing is said to be new to one who sees it")
    }

    @Test
    fun a_reader_further_up_is_left_where_they_are_and_told_how_much_came() {
        show()
        readsUp()
        val read = (1..30).map(Int::toString).first(::sees)
        val there = top(read)
        assertTrue(pill("end 0"), "the way to the end")
        comes(message("31"), message("32"))
        assertEquals(there, top(read), "what comes moves nothing")
        assertTrue(pill("end 2"))
        // Neither does a message that is taken away, over or under what they read, nor one of those that came.
        entries = entries.filter { it.key != "1" && it.key != "30" && it.key != "31" }
        compose.waitForIdle()
        assertEquals(there, top(read))
        assertTrue(pill("end 1"))
        compose.onNode(hasText("end 1")).performClick()
        compose.waitForIdle()
        assertTrue(sees("32"))
        assertTrue(!pill("end 0") && !pill("end 1"))
        comes(message("33"))
        assertTrue(sees("33"), "at the end it follows again")
    }

    @Test
    fun a_screen_reader_that_scrolls_up_is_left_there_too() {
        show()
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollBy))
            // The list is laid out from its end up, and so is its scroll.
            .performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 500f) }
        compose.waitForIdle()
        assertTrue(!sees("30") && pill("end 0"))
        val read = (1..30).map(Int::toString).first(::sees)
        val there = top(read)
        comes(message("31"))
        assertEquals(there, top(read))
        assertTrue(pill("end 1"))
    }

    @Test
    fun what_a_person_sends_takes_them_to_it() {
        show()
        readsUp()
        comes(message("31", mine = true))
        assertTrue(sees("31"))
        assertTrue(!pill("end 0"))
        // It arrives, and is the same message: nothing moves.
        val there = top("31")
        entries = entries.dropLast(1) + message("31", mine = true)
        compose.waitForIdle()
        assertEquals(there, top("31"))
    }

    @Test
    fun the_keyboard_takes_from_the_top_and_little_begins_there() {
        show()
        room = 180.dp
        compose.waitForIdle()
        assertTrue(sees("30"), "the newest stays over the field")
        room = 400.dp
        compose.waitForIdle()
        assertTrue(sees("30"))
        entries = said(1..2)
        compose.waitForIdle()
        assertTrue(top("1") < top("2") && top("1") < with(compose.density) { 40.dp.toPx() }, "at the top: ${top("1")}")
    }

    @Test
    fun a_message_is_one_thing_to_a_screen_reader_and_its_menu_another() {
        val opened = ChatEntry.Line("open", "فتح القارئ المحادثة")
        entries = listOf(opened, message("1"), message("2", notSent = "لم تُرسل."))
        show()
        assertTrue(pill("فتح القارئ المحادثة"))
        assertTrue(sees("1"))
        val menu = compose.onNode(hasContentDescription("سارة ، خيارات الرسالة") and button)
        menu.performClick()
        compose.onNode(hasText("أعد المحاولة") and button).performClick()
        assertEquals(listOf("1"), menus)
        assertEquals(listOf("2"), again)
        val target = menu.getBoundsInRoot()
        assertTrue(target.right - target.left >= 48.dp && target.bottom - target.top >= 48.dp, "$target")
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun the_hand_of_a_message_is_pressed_by_its_key_says_whose_and_how_many_and_only_shows_where_it_may_not_be() {
        val like = ChatLike("أعجبني")
        entries = listOf(
            message("1").copy(like = like),
            message("2").copy(like = like.copy(count = "٣", mine = true, state = "أعجبك")),
            message("3").copy(like = like.copy(count = "٧", pressable = false)),
            message("4"),
        )
        show()
        val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
        val first = compose.onNode(hasContentDescription("سارة ، أعجبني") and button)
        first.performClick()
        assertEquals(listOf("1"), liked)
        val target = first.fetchSemanticsNode().size
        val least = with(compose.density) { 48.dp.roundToPx() }
        assertTrue(target.width >= least && target.height >= least, "48 to touch: $target")

        // One's own says so in words, with how many; a press takes it back.
        val mine = compose.onNode(hasContentDescription("عمر ، أعجبني") and hasStateDescription("أعجبك") and button)
        mine.assert(hasText("٣"))
        mine.performClick()
        assertEquals(listOf("1", "2"), liked)

        // Where it may not be pressed it shows how many, and is no button; with nobody's and no leave, nothing.
        compose.onNode(hasContentDescription("عمر ، أعجبني") and hasText("٧") and !button).assertExists()
        assertEquals(
            3,
            compose.onAllNodes(hasContentDescription("أعجبني", substring = true)).fetchSemanticsNodes().size,
        )
        assertEquals(emptyList(), menus)
    }

    @Test
    fun what_a_message_answers_stands_inside_it_and_a_press_brings_its_reader_to_it() {
        val answer = ChatQuote(words = "رسالة 2", said = "ردّ على عمر: رسالة 2", name = "عمر", key = "2")
        val gone = ChatQuote(words = "رسالة لم تعد هنا", said = "رسالة لم تعد هنا")
        entries = said(1..28) + message("29").copy(quote = gone) +
            message("30").copy(quote = answer, call = "ردّ عليك", names = listOf(0..4))
        show()
        assertTrue(!sees("2"))
        // It is a thing of its own to a screen reader, inside the message, and 48 to touch.
        val quote = compose.onNode(hasContentDescription("ردّ على عمر: رسالة 2") and button)
        val least = with(compose.density) { 48.dp.roundToPx() }
        assertTrue(quote.fetchSemanticsNode().size.height >= least, "48 to touch")
        // That it is said to this person is heard with the message.
        compose.onNode(hasContentDescription("عمر ، ٨:٢٥ ، ردّ عليك ، رسالة 30")).assertExists()
        // One that is here no more says so, and is not pressed.
        compose.onNode(hasContentDescription("رسالة لم تعد هنا") and !button).assertExists()
        quote.performClick()
        compose.waitForIdle()
        assertTrue(sees("2"), "its reader is brought to what was answered")
        assertEquals(emptyList(), menus)
    }

    @Test
    fun a_long_press_on_a_message_is_its_menu_and_a_short_one_is_nothing() {
        entries = said(1..3) + message("4").copy(menu = null)
        show()
        val third = compose.onNode(hasContentDescription(said("3")))
        third.performClick()
        compose.waitForIdle()
        assertEquals(emptyList(), menus, "a press alone does nothing")
        third.performTouchInput { longClick() }
        compose.waitForIdle()
        assertEquals(listOf("3"), menus)
        // A screen reader is offered the same, by the menu's own name.
        val offered = third.fetchSemanticsNode().config[SemanticsActions.OnLongClick]
        assertEquals("خيارات الرسالة", offered.label)
        // A message nothing may be done with answers no long press.
        val fourth = compose.onNode(hasContentDescription(said("4")))
        fourth.performTouchInput { longClick() }
        compose.waitForIdle()
        assertEquals(listOf("3"), menus)
        assertTrue(SemanticsActions.OnLongClick !in fourth.fetchSemanticsNode().config)
    }

    @Test
    fun while_a_messages_menu_is_open_the_list_does_not_move_and_what_comes_waits_under_the_pill() {
        show()
        menuOpen = true
        compose.waitForIdle()
        comes(message("31"), message("32"))
        assertTrue(sees("30") && !sees("32"), "the list stays under the finger")
        assertTrue(pill("end 2"), "what came waits under the pill, counted")
        // The menu closes: the reader is where they were, and the pill is the way down.
        menuOpen = false
        compose.waitForIdle()
        assertTrue(sees("30") && !sees("32"))
        compose.onNodeWithText("end 2").performClick()
        compose.waitForIdle()
        assertTrue(sees("32"))
        // What this person sends takes them to it, whatever is open.
        menuOpen = true
        compose.waitForIdle()
        comes(message("33", mine = true))
        assertTrue(sees("33"))
    }

    @Test
    fun a_screen_reader_is_given_what_the_menu_holds_as_the_messages_own_actions() {
        val acts = listOf(ChatActSaid("reply", "ردّ"), ChatActSaid("report", "بلّغ"))
        entries = said(1..2) + message("3").copy(acts = acts)
        show()
        val offered = compose.onNode(hasContentDescription(said("3"))).fetchSemanticsNode()
            .config[SemanticsActions.CustomActions]
        assertEquals(listOf("ردّ", "بلّغ"), offered.map { it.label })
        offered.last().action()
        assertEquals(listOf("3 report"), acted)
        // A message with nothing to do has none.
        val second = compose.onNode(hasContentDescription(said("2"))).fetchSemanticsNode()
        assertTrue(SemanticsActions.CustomActions !in second.config)
    }

    @Test
    fun the_people_a_name_may_be_are_a_list_of_rows_each_with_the_whole_name_and_the_tag_of_who_runs_the_live() {
        val picked = mutableListOf<String>()
        val long = "عبد الرحمن عبد العزيز السالم"
        compose.setContent {
            AppTheme {
                ChatNames(
                    listOf(
                        ChatName("1", "ليلى", "اذكر ليلى", 33, PersonRole.Moderator),
                        ChatName("2", long, "اذكر $long"),
                    ) + (3..8).map { ChatName("$it", "اسم $it", "اذكر اسم $it") },
                    { picked += it },
                )
            }
        }
        val least = with(compose.density) { 48.dp.roundToPx() }
        val first = compose.onNode(hasContentDescription("اذكر ليلى") and button)
        val second = compose.onNode(hasContentDescription("اذكر $long") and button)
        assertTrue(first.fetchSemanticsNode().size.height >= least, "rows of 48")
        // One under the other, each the list's whole width.
        assertTrue(second.fetchSemanticsNode().positionInRoot.y >= first.fetchSemanticsNode().positionInRoot.y + least)
        assertEquals(first.fetchSemanticsNode().size.width, second.fetchSemanticsNode().size.width)
        // Four are seen at once, and the rest scroll.
        val list = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
        assertEquals(least * 4, list.fetchSemanticsNode().size.height)
        compose.onNode(hasContentDescription("اذكر اسم 8")).performScrollTo().performClick()
        second.performScrollTo().performClick()
        assertEquals(listOf("8", "2"), picked)
    }

    @Test
    fun over_the_field_an_answer_is_let_go_and_a_name_is_chosen_and_the_field_is_written_in_at_once() {
        var words by mutableStateOf("شكرًا @ع")
        var answered by mutableStateOf<String?>(null)
        val picked = mutableListOf<String>()
        compose.setContent {
            AppTheme {
                Column {
                    ChatField(
                        value = words,
                        onValueChange = { words = it },
                        placeholder = "اكتب للجميع",
                        send = "أرسل",
                        onSend = {},
                        focus = answered,
                        above = {
                            val letGo = { answered = null }
                            answered?.let { ChatReplying("سارة", "ردّ على سارة", it, "إلغاء الردّ", letGo) }
                            ChatNames(
                                listOf(ChatName("omar", "عمر", "اذكر عمر"), ChatName("ali", "علي", "اذكر علي", 12)),
                                { picked += it },
                            )
                        },
                    )
                }
            }
        }
        val field = compose.onNode(hasSetTextAction())
        field.assertIsNotFocused()
        val least = with(compose.density) { 48.dp.roundToPx() }
        val name = compose.onNode(hasContentDescription("اذكر عمر") and button)
        assertTrue(name.fetchSemanticsNode().size.let { it.width >= least && it.height >= least }, "48 to touch")
        name.performClick()
        assertEquals(listOf("omar"), picked)

        // A message is chosen to be answered: the field is written in without a press on it.
        answered = "كيف الصوت؟"
        compose.waitForIdle()
        field.assertIsFocused()
        compose.onNode(hasContentDescription("ردّ على سارة ، كيف الصوت؟")).assertExists()
        // The name that was chosen comes into the words from outside: the caret is after it, and typing goes on.
        words = "شكرًا @عمر "
        compose.waitForIdle()
        field.performTextInput("نعم")
        assertEquals("شكرًا @عمر نعم", words)
        val cancel = compose.onNode(hasContentDescription("إلغاء الردّ") and button)
        assertTrue(cancel.fetchSemanticsNode().size.let { it.width >= least && it.height >= least }, "48 to touch")
        cancel.performClick()
        compose.waitForIdle()
        assertNull(answered)
        assertTrue(!pill("ردّ على سارة"))
        assertEquals("شكرًا @عمر نعم", words, "the words stay")
    }

    @Test
    fun the_field_sends_by_its_button_by_the_phones_key_and_by_a_keyboards_and_never_what_it_may_not() {
        var words by mutableStateOf("")
        var may by mutableStateOf(true)
        var sent = 0
        val sends: () -> Unit = { sent += 1 }
        compose.setContent {
            AppTheme {
                Column {
                    ChatField(
                        value = words,
                        onValueChange = { words = it },
                        placeholder = "اكتب للجميع",
                        send = "أرسل",
                        onSend = sends.takeIf { may && words.isNotBlank() },
                        note = "أغلق القارئ المحادثة".takeIf { !may },
                        count = "٢٨٠ / ٣٠٠".takeIf { words.length > 3 },
                    )
                }
            }
        }
        val field = compose.onNode(hasSetTextAction())
        val send = compose.onNode(hasContentDescription("أرسل") and button)
        send.assertIsNotEnabled()
        field.performTextInput("نعم")
        send.performClick()
        assertEquals(1, sent)
        compose.onNode(hasImeAction(ImeAction.Send)).performImeAction()
        assertEquals(2, sent)
        field.requestFocus()
        field.performKeyInput { pressKey(Key.Enter) }
        assertEquals(3, sent)
        assertEquals("نعم", words, "the key adds no line")
        val low = field.getBoundsInRoot().let { it.bottom - it.top }
        field.performTextInput(" " + "كلمات كثيرة ".repeat(40))
        compose.waitForIdle()
        val tall = field.getBoundsInRoot().let { it.bottom - it.top }
        assertTrue(tall > low * 2f && tall < 160.dp, "it grows, to five lines: $low, then $tall")
        assertTrue(pill("٢٨٠ / ٣٠٠"))
        may = false
        compose.waitForIdle()
        send.assertIsNotEnabled()
        assertTrue(pill("أغلق القارئ المحادثة"))
        field.performKeyInput { pressKey(Key.Enter) }
        assertEquals(3, sent)
        assertTrue(field.fetchSemanticsNode().config.getOrNull(SemanticsProperties.EditableText)?.text == words)
    }

    @Test
    fun words_run_the_way_of_their_first_letter() {
        assertEquals(LayoutDirection.Rtl, "السلام عليكم Hello".direction())
        assertEquals(LayoutDirection.Ltr, "Hello السلام".direction())
        assertEquals(LayoutDirection.Rtl, "١٥٣ ، نعم".direction())
        assertNull("١٥٣ !".direction())
    }
}

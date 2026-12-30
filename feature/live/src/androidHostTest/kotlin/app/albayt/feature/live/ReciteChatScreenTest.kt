package app.albayt.feature.live

import android.graphics.Insets
import android.view.View
import android.view.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.KeyboardRoom
import app.albayt.core.live.MessageId
import app.albayt.core.live.Moment
import app.albayt.core.live.PersonId
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.roundToInt
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The chat on the reciter's page, laid out for real and read from what a screen reader is told: its button in the bar,
 * the sheet over the page while he recites (design v10 S3d), its place in the room with his own field (S5), and a
 * message's menu (M6). What comes of each press is [ReciteChatTest]'s.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class ReciteChatScreenTest : ReciteScreenCheck() {

    private fun reciting(chat: ChatIs, sheet: Boolean = false) =
        live(reciting(Heard.Yes).copy(place = place(143))).copy(chat = chat, chatSheet = sheet)

    private fun room(chat: ChatIs, live: RecitedLive = inTheRoom()) =
        live(live).copy(place = BreakPlace.Room, chat = chat)

    private val sara = Writer(PersonId("sara"), "سارة", 25)
    private fun bar() = compose.onNode(hasContentDescription("المحادثة") and button)
    private fun barSays() = bar().fetchSemanticsNode().config[SemanticsProperties.StateDescription]
    private fun becomes(next: ReciteUiState) {
        state = next
        compose.waitForIdle()
    }

    private fun chat(does: ChatIntent): ReciteIntent = ReciteIntent.InChat(does)
    private val switch = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)
    private fun switchSays() = compose.onNode(switch).fetchSemanticsNode().config[SemanticsProperties.StateDescription]
    private fun newest() = compose.onNode(hasContentDescription("مريم عبد الرحمن ، ٨:٢٤ ، جزاكم الله خيرًا"))

    @Test
    fun the_bar_says_whether_the_chat_is_on_and_what_is_new_and_leads_to_it() {
        show(reciting(ChatIs()))
        assertEquals("مغلقة", barSays())
        becomes(reciting(aChat().copy(unread = 3)))
        assertEquals("مفتوحة للجميع ، ٣ رسائل جديدة", barSays())
        bar().performClick()
        becomes(room(aChat()).copy(place = BreakPlace.Page))
        bar().performClick()
        assertEquals(listOf<ReciteIntent>(ReciteIntent.OpenChat, ReciteIntent.OpenChat), asked)
    }

    @Test
    fun while_he_recites_the_sheet_has_the_switch_and_what_is_written_and_no_field() {
        show(reciting(ChatIs(), sheet = true))
        see("المحادثة مغلقة", "حين تفتحها يكتب فيها كل من في البث ، وتُغلق وحدها حين تكمل التلاوة.")
        assertEquals("مغلقة", switchSays())
        compose.onNode(switch).performClick()
        assertEquals(listOf<ReciteIntent>(chat(ChatIntent.Turn(open = true))), asked)
        // The switch follows his finger, and the chat the live.
        becomes(reciting(ChatIs(isTurnedOn = true), sheet = true))
        assertEquals("مفتوحة للجميع", switchSays())
        becomes(reciting(aChat(), sheet = true))
        see("مفتوحة للجميع", "سارة ، ٨:٢٤ ، هل الصبر في الآية ١٥٣ عام في كل أمر؟")
        gone("اكتب للجميع", "أرسل الرسالة")
        // The page he recites from is over it: the ayah he is at is not covered.
        val top = compose.onNode(switch).getBoundsInRoot().top
        val screen = compose.onNode(isRoot()).getBoundsInRoot()
        assertTrue(top > screen.bottom * 0.4f, "the sheet begins at $top")
        asked.clear()
        compose.onNode(hasContentDescription("سارة ، خيارات الرسالة") and button).performClick()
        assertEquals(listOf<ReciteIntent>(chat(ChatIntent.OpenMenu(MessageId("2")))), asked)
    }

    @Test
    fun in_the_room_the_newest_message_stands_over_his_field_also_with_a_full_stage() {
        for (live in listOf(inTheRoom(), aFullRoom())) {
            if (live == inTheRoom()) show(room(aChat(), live)) else becomes(room(aChat(), live))
            val message = newest().getBoundsInRoot()
            val field = compose.onNode(hasSetTextAction()).getBoundsInRoot()
            assertTrue(message.bottom <= field.top && message.top > field.top / 2, "$message, over $field")
        }
        see("المحادثة مفتوحة للجميع")
        compose.onNode(hasSetTextAction()).performTextInput(" نعود")
        compose.onNode(hasContentDescription("أرسل الرسالة") and button).performClick()
        assertEquals(listOf(chat(ChatIntent.Typed("نقرأ الآية ثم نعود")), chat(ChatIntent.Send)), asked)
    }

    /** The keyboard takes a third of the screen: the stage and the requests wait, and the chat and his play stay. */
    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun while_he_writes_the_chat_has_the_room_and_the_play_is_still_under_his_finger() {
        showOverAKeyboard(room(aChat()))
        see("على المنصة", "المصحف")
        keyboard(height = 260f)
        gone("على المنصة", "المصحف", "المحادثة مفتوحة للجميع")
        val field = compose.onNode(hasSetTextAction()).getBoundsInRoot()
        val play = compose.onNode(hasContentDescription("أكمل التلاوة") and button).getBoundsInRoot()
        val message = newest().getBoundsInRoot()
        assertTrue(message.top > 40.dp && message.bottom <= field.top, "$message, over $field")
        assertTrue(play.top >= field.bottom && play.bottom <= 380.dp, "over the keyboard: $play")
        keyboard(height = 0f)
        see("على المنصة", "المصحف", "المحادثة مفتوحة للجميع")
    }

    @Test
    fun the_keyboard_moves_neither_the_message_he_reads_nor_the_requests_he_opened() {
        val many = List(30) { ChatLine.Message(MessageId("$it"), sara, "رسالة رقم $it", Moment(0)) }
        showOverAKeyboard(room(aChat().copy(lines = many)))
        val list = compose.onNode(hasScrollToIndexAction())
        list.performScrollToIndex(12)
        compose.waitForIdle()
        val read = compose.onNode(hasContentDescription("رسالة رقم 17", substring = true))
        val under = { list.getBoundsInRoot().bottom - read.getBoundsInRoot().bottom }
        val before = under()
        read.assertIsDisplayed()
        keyboard(height = 260f)
        read.assertIsDisplayed()
        assertEquals(before.value, under().value, absoluteTolerance = 1f, "with the keyboard up")
        keyboard(height = 0f)
        read.assertIsDisplayed()
        assertEquals(before.value, under().value, absoluteTolerance = 1f, "and with it gone")
        compose.onNode(hasText("منذ ٤ دقائق ، وطلبان آخران") and button).performClick()
        compose.waitForIdle()
        see("الأول وحده")
        keyboard(height = 260f)
        gone("الأول وحده")
        keyboard(height = 0f)
        see("الأول وحده")
    }

    /** Where the stage and the chat have not room for both, he scrolls to the chat: writing there leaves him there. */
    @Test
    @Config(qualifiers = "w320dp-h640dp-xhdpi")
    fun writing_leaves_the_page_where_he_had_scrolled_it() {
        showOverAKeyboard(room(aChat()), textScale = 1.5f)
        newest().assertIsNotDisplayed()
        compose.onRoot().performTouchInput { swipe(Offset(centerX, height * 0.4f), Offset(centerX, 0f)) }
        compose.waitForIdle()
        newest().assertIsDisplayed()
        val before = newest().getBoundsInRoot().top
        keyboard(height = 260f)
        newest().assertIsDisplayed()
        keyboard(height = 0f)
        newest().assertIsDisplayed()
        assertEquals(before.value, newest().getBoundsInRoot().top.value, absoluteTolerance = 1f)
    }

    /**
     * On its side a phone leaves the page about 150 dp over its keyboard. The board counts on the phone's own
     * full-screen box for writing there, which the toolkit never shows, so the page makes the room.
     */
    @Test
    @Config(qualifiers = "w800dp-h360dp-xhdpi")
    fun on_a_phone_on_its_side_he_sees_what_he_writes() = seesWhatHeWrites(keyboard = 210f)

    @Test
    @Config(qualifiers = "w800dp-h360dp-xhdpi")
    fun and_at_the_largest_text() = seesWhatHeWrites(keyboard = 210f, textScale = 2f)

    @Test
    @Config(qualifiers = "w320dp-h640dp-xhdpi")
    fun at_the_largest_text_on_the_narrowest_phone_he_sees_what_he_writes() =
        seesWhatHeWrites(keyboard = 260f, textScale = 2f)

    private fun seesWhatHeWrites(keyboard: Float, textScale: Float = 1f) {
        showOverAKeyboard(room(aChat()), textScale)
        val screen = compose.onRoot().getBoundsInRoot()
        val field = compose.onNode(hasSetTextAction())
        // There is not room for it under the stage and the chat: it is the end of what is scrolled, and focus finds it.
        field.assertIsNotDisplayed()
        field.requestFocus()
        compose.waitForIdle()
        field.assertIsDisplayed()

        keyboard(keyboard)
        field.assertIsFocused()
        assertEquals(field.getUnclippedBoundsInRoot(), field.getBoundsInRoot(), "the whole of it")
        assertTrue(field.getBoundsInRoot().bottom <= screen.bottom - keyboard.dp, "over the keyboard")
        newest().assertIsDisplayed()
        // The bar and the foot have given it their room.
        gone("مباشر ، استراحة", "أكمل التلاوة")
        field.performTextInput(" نعود")
        assertEquals(chat(ChatIntent.Typed("نقرأ الآية ثم نعود")), asked.last())

        keyboard(height = 0f)
        field.assertIsFocused()
        see("مباشر ، استراحة", "أكمل التلاوة", "على المنصة")
    }

    private lateinit var view: View

    /** The page as the app's shell has it, which ends above the keyboard while he writes. */
    private fun showOverAKeyboard(first: ReciteUiState, textScale: Float = 1f) {
        state = first
        compose.setContent {
            view = LocalView.current
            AppTheme(reducedMotion = true) {
                Scaled(textScale) {
                    KeyboardRoom(Modifier.fillMaxSize()) {
                        ReciteScreen(state, leaves, PhoneAsks({}, {}), { asked += it }, still = true)
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun keyboard(height: Float) {
        compose.runOnUiThread {
            val pixels = (height * view.resources.displayMetrics.density).roundToInt()
            val insets = WindowInsets.Builder()
                .setInsets(WindowInsets.Type.ime(), Insets.of(0, 0, 0, pixels))
                .setVisible(WindowInsets.Type.ime(), height > 0f)
                .build()
            view.rootView.findViewById<View>(android.R.id.content).dispatchApplyWindowInsets(insets)
        }
        compose.waitForIdle()
    }

    @Test
    fun a_chat_that_is_off_has_no_field_but_for_what_he_had_typed() {
        show(room(ChatIs()))
        see("المحادثة مغلقة")
        gone("اكتب للجميع")
        becomes(room(ChatIs(draft = "نبدأ من", writing = Writing.ClosedOnWords)))
        see("نبدأ من")
        compose.onNode(hasContentDescription("أرسل الرسالة") and button).assertIsNotEnabled()
        gone("أغلق القارئ المحادثة")
    }

    @Test
    fun the_line_under_the_play_says_what_it_closes() {
        val quiet = inTheRoom().copy(heard = Heard.InBreak)
        show(room(aChat(), quiet))
        see("التشغيل يكمل التلاوة ، ويغلق المحادثة والميكروفونات")
        val alone = quiet.copy(stage = quiet.stage.filter { it.isReciter })
        becomes(room(aChat(), alone))
        see("التشغيل يكمل التلاوة ، ويفتح ميكروفونك ، ويغلق المحادثة")
        becomes(room(ChatIs(), alone))
        see("التشغيل يكمل التلاوة ، ويفتح ميكروفونك من جديد")
    }

    @Test
    fun a_messages_menu_has_what_he_may_do_and_removing_is_asked_once_more() {
        val message = ChatLine.Message(MessageId("2"), sara, "كلام", Moment(0))
        val menu = ChatMenu(message, listOf(ChatAct.Delete, ChatAct.StopWriting, ChatAct.Remove))
        show(room(aChat().copy(menu = menu)))
        see("سارة", "تُحذف كل الرسائل عند نهاية البث.", "سطر في مكان الكتابة يقول ذلك.")
        listOf("احذف الرسالة", "أوقف الكتابة حتى نهاية البث", "أخرِج من البث").forEach {
            compose.onNode(hasText(it) and button).performClick()
        }
        val pressed = listOf(ChatAct.Delete, ChatAct.StopWriting, ChatAct.Remove).map { chat(ChatIntent.Do(it)) }
        assertEquals(pressed, asked)
        asked.clear()
        becomes(room(aChat().copy(menu = menu.copy(removing = true))))
        see("إخراج من البث؟", "سارة ، لا عودة إلى هذا البث حتى ينتهي.")
        gone("احذف الرسالة")
        compose.onNode(hasText("أخرِج") and button).performClick()
        assertEquals(listOf<ReciteIntent>(chat(ChatIntent.Do(ChatAct.Remove))), asked)
        // «ردّ» is his where he has a field, and not in the sheet over the page he recites from.
        val answered = menu.copy(acts = listOf(ChatAct.Reply, ChatAct.Delete))
        asked.clear()
        becomes(room(aChat().copy(menu = answered)))
        compose.onNode(hasText("ردّ") and button).performClick()
        assertEquals(listOf<ReciteIntent>(chat(ChatIntent.Do(ChatAct.Reply))), asked)
        becomes(reciting(aChat().copy(menu = answered), sheet = true))
        see("احذف الرسالة")
        gone("ردّ")
        // His own message has one act, and is his to take away.
        becomes(room(aChat().copy(menu = ChatMenu(message.copy(mine = true), listOf(ChatAct.Delete)))))
        see("احذف")
        gone("أوقف الكتابة حتى نهاية البث")
    }

    /** A sheet that is of a message, or of a person, is of nobody once it is closed: it goes down as it was. */
    @Test
    fun a_sheet_leaves_with_what_it_held() {
        val message = ChatLine.Message(MessageId("2"), sara, "كلام", Moment(0))
        val menu = ChatMenu(message, listOf(ChatAct.Delete, ChatAct.Remove))
        val still = room(aChat())
        show(still, still = false)
        listOf(
            still.copy(chat = aChat().copy(menu = menu)) to "احذف الرسالة",
            still.copy(chat = aChat().copy(menu = menu.copy(removing = true))) to "إخراج من البث؟",
            still.copy(about = AboutPerson(PersonId("sara"))) to "أنزِل عن المنصة",
            still.copy(about = AboutPerson(PersonId("sara"), removing = true)) to "إخراج من البث؟",
        ).forEach { (open, words) ->
            becomes(open)
            see(words)
            compose.mainClock.autoAdvance = false
            state = still
            repeat(4) { compose.mainClock.advanceTimeByFrame() }
            see(words)
            gone("بلا اسم")
            compose.mainClock.autoAdvance = true
            compose.waitForIdle()
            gone(words)
        }
    }

    @Test
    fun what_was_done_to_a_writer_is_said_with_no_name_in_a_case() {
        show(room(aChat()).copy(said = ReciteSaid.DoneInChat(ChatAct.StopWriting, "سارة")))
        see("أُوقفت الكتابة حتى نهاية البث: ⁨سارة⁩")
        becomes(room(aChat()).copy(said = ReciteSaid.DoneInChat(ChatAct.Remove, null)))
        see("خارج البث الآن: ⁨بلا اسم⁩")
    }
}

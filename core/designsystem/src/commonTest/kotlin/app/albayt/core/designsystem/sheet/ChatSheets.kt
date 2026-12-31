package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.component.ChatEntry
import app.albayt.core.designsystem.component.ChatField
import app.albayt.core.designsystem.component.ChatFieldGone
import app.albayt.core.designsystem.component.ChatLike
import app.albayt.core.designsystem.component.ChatList
import app.albayt.core.designsystem.component.ChatMenuList
import app.albayt.core.designsystem.component.ChatMessage
import app.albayt.core.designsystem.component.ChatName
import app.albayt.core.designsystem.component.ChatNames
import app.albayt.core.designsystem.component.ChatNone
import app.albayt.core.designsystem.component.ChatQuote
import app.albayt.core.designsystem.component.ChatReplying
import app.albayt.core.designsystem.component.MenuItem
import app.albayt.core.designsystem.component.MessagePresses
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.PersonRole
import app.albayt.core.designsystem.component.RoundAct
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.testing.SnapshotCase

/**
 * The chat's own pieces (design v10 L4a, L4d, L4e, L6c, S5, M6): messages with and without a role, a picture and a
 * name that fits; one whose menu is open, one in Latin letters, one on its way and one that was not sent; «أعجبني»
 * with nobody's, with many, as one's own, and where it only shows; what whoever runs the live is told besides; the
 * field empty, grown, full and closed on what was typed; what stands in its place; and a message's menu. A message
 * that answers another, one that names people, one that is said to this person, one whose answered message is here no
 * more; and over the field, the message that is answered and the people a name may be. A message that a press on its
 * answer brought the reader to, and one under a finger. The three menus, each with the message at its head and «ردّ»
 * alone (L4e, L4f, M6). The names and the words are made up. Light and dark at 100, 130 and 200 %, also at 320 dp.
 */
internal val chatSnapshots = listOf(
    SnapshotCase("chatMessages", fullMatrix = true) { ChatMessagesSheet() },
    SnapshotCase("chatAnswers", fullMatrix = true) { ChatAnswersSheet() },
    SnapshotCase("chatAnswering", fullMatrix = true) { ChatAnsweringSheet() },
    SnapshotCase("chatFields", fullMatrix = true) { ChatFieldsSheet() },
    SnapshotCase("chatMenu", fullMatrix = true) { ChatMenuSheet(MENU_OF_ANOTHER) },
    SnapshotCase("chatMenuOwn", fullMatrix = true) { ChatMenuSheet(MENU_OF_ONES_OWN) },
    SnapshotCase("chatMenuRuns", fullMatrix = true) { ChatMenuSheet(MENU_OF_WHO_RUNS) },
    SnapshotCase("chatShown") { ChatShownSheet() },
)

private val noop: () -> Unit = {}
private const val LIKE = "أعجبني"

private fun message(key: String, name: String, words: String, picture: Int? = null) =
    ChatEntry.Message(key, name, "٨:٢٤", words, menu = "خيارات الرسالة", picture = picture)

@Composable
private fun ChatMessagesSheet() = ChatList(
    entries = listOf(
        ChatEntry.Line("opened", "فتح القارئ المحادثة"),
        message("1", "ليلى", "بدأت الاستراحة. اكتبوا أسئلتكم عن آيات اليوم.", 33)
            .copy(role = PersonRole.Moderator, like = ChatLike(LIKE, count = "١٢")),
        message("2", "سارة", "هل الصبر في الآية ١٥٣ عام في كل أمر؟", 25)
            .copy(marked = true, like = ChatLike(LIKE, count = "٣", mine = true, state = "أعجبك")),
        message("3", "عبد الرحمن عبد العزيز السالم", "أسمعكم بوضوح من ماليزيا.")
            .copy(role = PersonRole.Reciter, like = ChatLike(LIKE)),
        message("4", "Omar", "Hello, the sound is clear here (Kuala Lumpur).")
            .copy(like = ChatLike(LIKE, count = "+٩٩٩"), note = "لم يعجب ٢"),
        message("7", "نور", "وصلت رسالتي الأولى", 30).copy(mine = true, like = ChatLike(LIKE, "٥", pressable = false)),
        message("5", "نور", "جزاكم الله خيرًا", 30).copy(mine = true, onItsWay = true, menu = null),
        message("6", "نور", "كيف أتابع الآيات من هاتفي؟", 30)
            .copy(mine = true, notSent = "لم تُرسل. لا اتصال الآن.", again = "أعد المحاولة"),
    ),
    onMenu = {},
    onAgain = {},
    toTheEnd = { "آخر الرسائل" },
    modifier = Modifier.height(560.dp),
)

private const val ASKED = "هل الصبر في الآية ١٥٣ عام في كل أمر ، أم في ما ذُكر قبلها وحده؟"

@Composable
private fun ChatAnswersSheet() {
    val asked = ASKED
    ChatList(
        entries = listOf(
            message("1", "سارة", asked, 25).copy(like = ChatLike(LIKE, count = "٣")),
            message("2", "ليلى", "عام ، وسياق الآيات يدل عليه.", 33).copy(
                role = PersonRole.Moderator,
                quote = ChatQuote(asked, "ردّ على سارة: $asked", "سارة", "1", picture = 25),
                like = ChatLike(LIKE),
            ),
            message("3", "Omar", "@نور @عبد الرحمن السالم thank you both", null)
                .copy(names = listOf(0..3, 5..22), call = "إشارة إليك", like = ChatLike(LIKE)),
            message("4", "عبد الرحمن عبد العزيز السالم", "نعم ، أسمعكم.")
                .copy(quote = ChatQuote("وصلت رسالتي الأولى", "ردّ على نور: وصلت", "نور", "7"), call = "ردّ عليك"),
            message("5", "نور", "شكرًا @ليلى على الجواب", 30).copy(
                mine = true,
                names = listOf(6..10),
                quote = ChatQuote("رسالة لم تعد هنا", "رسالة لم تعد هنا"),
            ),
        ),
        onMenu = {},
        onAgain = {},
        toTheEnd = { "آخر الرسائل" },
        modifier = Modifier.height(560.dp),
    )
}

@Composable
private fun ChatAnsweringSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s16)) {
    val asked = ASKED
    ChatField(
        value = "",
        onValueChange = {},
        placeholder = "اكتب للجميع",
        send = "أرسل",
        onSend = null,
        above = { ChatReplying("سارة", "ردّ على سارة", asked, "إلغاء الردّ", noop, picture = 25) },
    )
    ChatField(
        value = "شكرًا @",
        onValueChange = {},
        placeholder = "اكتب للجميع",
        send = "أرسل",
        onSend = noop,
        above = {
            val long = "عبد الرحمن عبد العزيز السالم"
            ChatReplying(long, "ردّ على $long", "Hello, the sound is clear here.", "إلغاء الردّ", noop)
            ChatNames(
                listOf(
                    ChatName("1", "ليلى", "اذكر ليلى", 33, PersonRole.Moderator),
                    ChatName("2", "عبد الرحمن عبد العزيز السالم", "اذكر", null),
                    ChatName("3", "Omar", "اذكر Omar", null),
                    ChatName("4", "سارة", "اذكر سارة", 25),
                    ChatName("5", "يوسف", "اذكر يوسف", null),
                ),
                {},
            )
        },
    )
}

@Composable
private fun ChatFieldsSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s16)) {
    val hand = @Composable { RoundAct(AppIcon.Hand, "ارفع يدك", noop) }
    ChatField("", {}, "اكتب للجميع", "أرسل", onSend = null, start = hand)
    ChatField("جزاكم الله خيرًا", {}, "اكتب للجميع", "أرسل", onSend = noop)
    val long = "سؤال طويل عن الآية الأخيرة ، ثم عن التي قبلها ، ثم عن الوقف بينهما ، وعن قراءة الكلمة الأولى منها. "
    ChatField(long.repeat(3).trim(), {}, "اكتب للجميع", "أرسل", onSend = noop, count = "٢٩٤ / ٣٠٠", start = hand)
    ChatField("ما معنى", {}, "اكتب للجميع", "أرسل", onSend = null, note = "أغلق القارئ المحادثة")
    ChatField("شكرًا", {}, "اكتب للجميع", "أرسل", onSend = null, note = "تمهّل قليلًا")
    ChatFieldGone("أوقف المشرف الكتابة لك حتى نهاية البث")
    ChatNone("المحادثة مغلقة الآن", "يفتحها القارئ حين يشاء.")
}

private const val AT_ITS_END = "تُحذف كل الرسائل عند نهاية البث."
private const val MENU_OF_ANOTHER = 0
private const val MENU_OF_ONES_OWN = 1
private const val MENU_OF_WHO_RUNS = 2

@Composable
private fun ChatMenuSheet(whose: Int) = ModalSheet(visible = true, onDismiss = noop, reducedMotion = true) {
    val reply = MenuItem(AppIcon.Reply, "ردّ", onClick = noop)
    when (whose) {
        MENU_OF_ANOTHER -> ChatMenuList(
            name = "يوسف",
            words = "أسمعكم بوضوح من ماليزيا.",
            first = reply,
            items = listOf(
                MenuItem(AppIcon.Dislike, "لم يعجبني", "يصل للمشرفين وحدهم ، ولا يراه غيرهم.", noop),
                MenuItem(AppIcon.Report, "بلّغ", "يصل بلاغك للمشرفين.", noop),
                MenuItem(AppIcon.Block, "احجب", "لا تظهر لك هذه الرسائل بعد الآن ، في هذا البث وما بعده.", noop),
            ),
        )
        MENU_OF_ONES_OWN -> ChatMenuList(
            name = "نور",
            words = "كيف أتابع الآيات من هاتفي حين يقرأ القارئ ، وهل تبقى الصفحة معي إن خرجت من البث ثم عدت إليه؟",
            picture = 30,
            first = reply,
            items = listOf(MenuItem(AppIcon.Delete, "احذف", onClick = noop)),
            note = AT_ITS_END,
        )
        else -> ChatMenuList(
            name = "Omar",
            words = "Hello, the sound is clear here (Kuala Lumpur).",
            first = reply,
            items = listOf(
                MenuItem(AppIcon.Delete, "احذف الرسالة", onClick = noop),
                MenuItem(AppIcon.ChatOff, "أوقف الكتابة حتى نهاية البث", "سطر في مكان الكتابة يقول ذلك.", noop),
                MenuItem(AppIcon.SignOut, "أخرِج من البث", "لا عودة إلى هذا البث حتى ينتهي.", noop),
            ),
            note = AT_ITS_END,
        )
    }
}

/** A message a press on its answer brought the reader to (L4i), and one under a finger, or whose menu is open. */
@Composable
private fun ChatShownSheet() = Column {
    val none = MessagePresses({}, {}, {}, {}, {}, {})
    ChatMessage(message("1", "ليلى", "عام ، وسياق الآيات يدل عليه.", 33).copy(like = ChatLike(LIKE)), { 0f }, none)
    val asked = message("2", "سارة", ASKED, 25).copy(like = ChatLike(LIKE, count = "٣"))
    ChatMessage(asked, shown = { 1f }, none)
    ChatMessage(
        message("3", "يوسف", "أسمعكم بوضوح من ماليزيا.").copy(marked = true, like = ChatLike(LIKE)),
        { 0f },
        none,
    )
}

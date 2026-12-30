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
import app.albayt.core.designsystem.component.ChatNone
import app.albayt.core.designsystem.component.MenuItem
import app.albayt.core.designsystem.component.MenuSheet
import app.albayt.core.designsystem.component.PersonRole
import app.albayt.core.designsystem.component.RoundAct
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.testing.SnapshotCase

/**
 * The chat's own pieces (design v10 L4a, L4d, L4e, L6c, S5, M6): messages with and without a role, a picture and a
 * name that fits; one whose menu is open, one in Latin letters, one on its way and one that was not sent; «أعجبني»
 * with nobody's, with many, as one's own, and where it only shows; what whoever runs the live is told besides; the
 * field empty, grown, full and closed on what was typed; what stands in its place; and a message's menu. The names
 * and the words are made up. Light and dark at 100, 130 and 200 %, also at 320 dp.
 */
internal val chatSnapshots = listOf(
    SnapshotCase("chatMessages", fullMatrix = true) { ChatMessagesSheet() },
    SnapshotCase("chatFields", fullMatrix = true) { ChatFieldsSheet() },
    SnapshotCase("chatMenu", fullMatrix = true) { ChatMenuSheet() },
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

@Composable
private fun ChatFieldsSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s16)) {
    val hand = @Composable { RoundAct(AppIcon.Hand, "ارفع يدك", noop) }
    ChatField("", {}, "اكتب للجميع", "أرسل", onSend = null, start = hand)
    ChatField("جزاكم الله خيرًا", {}, "اكتب للجميع", "أرسل", onSend = noop)
    val long = "سؤال طويل عن الآية الأخيرة ، ثم عن التي قبلها ، ثم عن الوقف بينهما ، وعن قراءة الكلمة الأولى منها. "
    ChatField(long.repeat(3).trim(), {}, "اكتب للجميع", "أرسل", onSend = noop, count = "٢٩٤ / ٣٠٠", start = hand)
    ChatField("ما معنى", {}, "اكتب للجميع", "أرسل", onSend = null, note = "أغلق القارئ المحادثة")
    ChatFieldGone("أوقف المشرف الكتابة لك حتى نهاية البث")
    ChatNone("المحادثة مغلقة الآن", "يفتحها القارئ حين يشاء.")
}

@Composable
private fun ChatMenuSheet() = MenuSheet(
    visible = true,
    items = listOf(
        MenuItem(AppIcon.Delete, "احذف الرسالة", onClick = noop),
        MenuItem(AppIcon.MicClosed, "أوقف الكتابة حتى نهاية البث", "سطر في مكان الكتابة يقول ذلك", noop),
        MenuItem(AppIcon.Block, "احجب", "لا ترى رسائل هذا الاسم بعد الآن", noop),
    ),
    onDismiss = noop,
    reducedMotion = true,
    title = "سارة",
    note = "تُحذف كل الرسائل عند نهاية البث.",
)

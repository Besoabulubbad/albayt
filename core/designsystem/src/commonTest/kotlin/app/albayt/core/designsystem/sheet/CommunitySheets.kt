package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.AnswerCard
import app.albayt.core.designsystem.component.AnswerState
import app.albayt.core.designsystem.component.Author
import app.albayt.core.designsystem.component.Card
import app.albayt.core.designsystem.component.Composer
import app.albayt.core.designsystem.component.ComposerLabels
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.Fab
import app.albayt.core.designsystem.component.Grade
import app.albayt.core.designsystem.component.LiveComment
import app.albayt.core.designsystem.component.LiveCommentState
import app.albayt.core.designsystem.component.LiveNowCard
import app.albayt.core.designsystem.component.LiveNowState
import app.albayt.core.designsystem.component.LiveRow
import app.albayt.core.designsystem.component.LiveRowState
import app.albayt.core.designsystem.component.MetaAction
import app.albayt.core.designsystem.component.ModeratorMessage
import app.albayt.core.designsystem.component.ModeratorMessageRow
import app.albayt.core.designsystem.component.MoreMenu
import app.albayt.core.designsystem.component.PostCard
import app.albayt.core.designsystem.component.QuestionCard
import app.albayt.core.designsystem.component.QuestionCardState
import app.albayt.core.designsystem.component.SignInPrompt
import app.albayt.core.designsystem.component.SignInText
import app.albayt.core.designsystem.component.SubQuestion
import app.albayt.core.designsystem.component.ThreadQuestion
import app.albayt.core.designsystem.component.VerseCard
import app.albayt.core.designsystem.component.VerseLink
import app.albayt.core.designsystem.component.VerseRef
import app.albayt.core.designsystem.component.VerseSize
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Layout
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.testing.SnapshotCase

/**
 * The community pieces of design v8 §6 (B1, B2, B5, B6, B10, B11). Sample copy only: screens pass their strings
 * from resources. Light and dark at 100, 130 and 200 %, the main ones also at 320 dp.
 */
internal val communitySnapshots = listOf(
    SnapshotCase("lives", fullMatrix = true) { LivesSheet() },
    SnapshotCase("liveRoom", fullMatrix = true) { LiveRoomSheet() },
    SnapshotCase("feedQuestion", fullMatrix = true) { FeedQuestionSheet() },
    SnapshotCase("feedPost", fullMatrix = true) { FeedPostSheet() },
    SnapshotCase("threadQuestion", fullMatrix = true) { ThreadQuestionSheet() },
    SnapshotCase("threadAnswer", fullMatrix = true) { ThreadAnswerSheet() },
    SnapshotCase("membersBits") { MembersBitsSheet() },
)

private val noop: () -> Unit = {}
private val more = MoreMenu("المزيد", noop)
private val sara = Author("سارة", "س", Grade(2, "مشارك"))
private val yusuf = Author("يوسف", "ي", Grade(3, "مشارك فاعل"))
private val host = Author("الأستاذ محمد", "م", moderator = "مشرف")
private val chip = VerseRef("الفاتحة ٢", noop)

@Composable
private fun Screen(content: @Composable () -> Unit) = Column(
    Modifier.padding(Layout.screenPadding),
    verticalArrangement = Arrangement.spacedBy(Space.s16),
) { content() }

@Composable
private fun LivesSheet() = Screen {
    LiveNowCard(
        LiveNowState(
            status = "مباشر الآن ، ١٢٣ يتابعون",
            title = "تدبّر سورة الكهف",
            details = "مع الأستاذ محمد ، للجميع ، بدأ قبل ١٥ دقيقة",
            action = "ادخل البث والتعليقات",
        ),
        onEnter = noop,
    )
    Card {
        LiveRow(
            reminderRow("أسئلة حول آيات الصيام", "مع الشيخ أحمد", "للمبتدئين", "السبت ٩:٣٠ م", reminderSet = true),
            onReminder = noop,
        )
        Divider()
        LiveRow(
            reminderRow("تلاوة: سورة يس", "مع القارئ يوسف", "للجميع", "الاثنين ٧:٠٠ م", reminderSet = false),
            onReminder = noop,
        )
    }
}

private fun reminderRow(title: String, host: String, audience: String, time: String, reminderSet: Boolean) =
    LiveRowState(title, host, audience, time, reminderSet, "ذكّرني", "مفعّل", "متوقف")

@Composable
private fun LiveRoomSheet() = Screen {
    VerseCard(ref = "الفاتحة ٢", words = fatiha2, size = VerseSize.Attached, overline = "مثبّتة من المقدّم")
    Column {
        LiveComment(LiveCommentState(sara, "الآن", "لماذا قُدّم الحمد هنا؟", listOf(chip)))
        Divider()
        LiveComment(LiveCommentState(host, "قبل دقيقتين", "سنجيب عن الأسئلة في آخر البث."), more = more)
    }
    Composer("", {}, ComposerLabels("علّق أو اسأل…", "أرفق آية", "أرسل"), noop, noop)
}

@Composable
private fun FeedQuestionSheet() = Screen {
    QuestionCard(
        QuestionCardState(
            author = sara,
            meta = "قبل ساعتين ، سؤال",
            title = "الحمد في الفاتحة: لماذا جاء أولًا؟",
            verses = listOf(chip, VerseRef("الفاتحة ١–٣", noop)),
            summary = "سؤالان ، ٤ أجوبة ، أفضل رد مختار",
        ),
        onClick = noop,
        more = more,
    )
}

@Composable
private fun FeedPostSheet() = Screen {
    PostCard(
        author = yusuf,
        meta = "قبل ٥ ساعات ، تأمّل",
        text = "جاء الحمد في أول الكتاب.",
        footer = "فهم شخصي، ليس نصًا ، ٢ ردود",
        more = more,
    ) { VerseCard(ref = "الفاتحة ٢", words = fatiha2, size = VerseSize.Attached) }
    Fab("اسأل أو شارك", noop)
}

@Composable
private fun ThreadQuestionSheet() = Screen {
    ThreadQuestion(
        author = sara,
        meta = "قبل ساعتين",
        title = "الحمد في الفاتحة: لماذا جاء أولًا؟",
        subQuestions = listOf(SubQuestion("١", "هل للترتيب معنى؟"), SubQuestion("٢", "لماذا جاء الحمد قبل الصفات؟")),
        actions = listOf(MetaAction("مفيد ١٢", noop, AppIcon.Done), MetaAction("أتابعه", noop, AppIcon.Reminders)),
        more = more,
    ) {
        VerseCard(
            ref = "الفاتحة ٢–٤",
            words = fatiha2,
            size = VerseSize.Attached,
            link = VerseLink("اعرض ٣ آيات", noop),
        )
    }
}

@Composable
private fun ThreadAnswerSheet() = Screen {
    AnswerCard(
        answer = AnswerState(
            author = yusuf,
            meta = "قبل ساعة",
            text = "الحمد هنا قبل كل شيء:",
            verses = listOf(chip),
            best = "أفضل رد ، اختارته السائلة",
            about = "عن السؤال ٢",
        ),
        actions = listOf(MetaAction("مفيد ٨", noop, active = true), MetaAction("ردّ", noop)),
        more = more,
        replies = listOf(AnswerState(sara, "قبل ٤٠ دقيقة", "شكرًا. وماذا عن السؤال ١؟") to more),
    )
    Composer("", {}, ComposerLabels("اكتب جوابك ، وأرفق آية", "أرفق آية", "أرسل"), noop, noop, target = "السؤال ١")
}

@Composable
private fun MembersBitsSheet() = Screen {
    Card {
        ModeratorMessageRow(ModeratorMessage("سؤال عن ترتيب الآيات في المجموعة", "قبل يومين ، سؤال", "تم الرد", true))
        Divider()
        ModeratorMessageRow(ModeratorMessage("بلاغ عن تعليق", "أمس ، بلاغ", "قيد المراجعة", false))
    }
    SignInPrompt(
        SignInText("سجّل دخولك لتشارك", "لنعرف من كتب، ولتصلك الردود.", "المتابعة بحساب Google", "ليس الآن"),
        onSignIn = noop,
        onNotNow = noop,
    )
}

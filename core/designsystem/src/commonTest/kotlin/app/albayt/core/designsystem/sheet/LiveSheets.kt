package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ChoiceButton
import app.albayt.core.designsystem.component.ComingLiveCard
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.LiveAct
import app.albayt.core.designsystem.component.LiveBlocks
import app.albayt.core.designsystem.component.LiveBottomRow
import app.albayt.core.designsystem.component.LiveCard
import app.albayt.core.designsystem.component.MicrophoneLook
import app.albayt.core.designsystem.component.NoticeCard
import app.albayt.core.designsystem.component.OnAirPill
import app.albayt.core.designsystem.component.OptionTile
import app.albayt.core.designsystem.component.OptionTiles
import app.albayt.core.designsystem.component.OwnMicrophone
import app.albayt.core.designsystem.component.PersonMic
import app.albayt.core.designsystem.component.PersonRole
import app.albayt.core.designsystem.component.PersonVoice
import app.albayt.core.designsystem.component.ReciterStrip
import app.albayt.core.designsystem.component.RoundAct
import app.albayt.core.designsystem.component.RoundActLook
import app.albayt.core.designsystem.component.RoundMark
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SeatRow
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.component.SheetAnswers
import app.albayt.core.designsystem.component.SheetSend
import app.albayt.core.designsystem.component.SheetSurface
import app.albayt.core.designsystem.component.SheetText
import app.albayt.core.designsystem.component.StageGrid
import app.albayt.core.designsystem.component.StagePerson
import app.albayt.core.designsystem.component.StageSeat
import app.albayt.core.designsystem.component.StageStrip
import app.albayt.core.designsystem.component.Stepper
import app.albayt.core.designsystem.component.WarningLine
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.testing.SnapshotCase

/**
 * The live's pieces (design v10 W2, W2b, W2c, W2d, S0, X1, L3a, L3c, L3g, L4b, L6a, L6b): the live's card in each of
 * its states, the card of the live to come with its choice, the rows of a schedule, the pill that says what is on
 * air, the stage as a strip and as a grid, the round button of the bottom row, the warning line and the reciter's
 * line. Sample data only: the names and titles are made up, a reciter is named after the role's word and a colon
 * («القارئ: أنس»), and no line follows a person's gender (the owner, 26 December 2026). Light and dark at 100, 130
 * and 200 %, also at 320 dp.
 */
internal val liveSnapshots = listOf(
    // W2: a live on air, with its two ways in; and the same card with no way in yet, its line in their place.
    SnapshotCase("liveCard", fullMatrix = true) { LiveCardsSheet() },
    // W2d: what is heard of it from the card; and a card whose reciter has no name, with no line and no way in.
    SnapshotCase("liveCardListening", fullMatrix = true) { LiveCardListeningSheet() },
    // W2b: the live to come, with «ذكّرني» off, on and busy, with a long title, and with no choice to make.
    SnapshotCase("liveComing", fullMatrix = true) { ComingSheet() },
    // W2 and W2b: a section's head with the pill at its end, and the rows of a schedule with their bells.
    SnapshotCase("liveSchedule", fullMatrix = true) { ScheduleSheet() },
    SnapshotCase("livePills") { PillsSheet() },
    SnapshotCase("liveBlocks") { LiveBlocks() },
    // E3 and its like: what stands in the live's place when the schedule is not known, and when it is empty.
    SnapshotCase("liveNotices", fullMatrix = true) { NoticesSheet() },
    // X1: the sheet before the phone's own question, with its two answers.
    SnapshotCase("liveLeaveSheet", fullMatrix = true) { LeaveSheet() },
    // L3a, L6b, L4b: the stage as a strip, while the reciter recites, in a break, alone, and in one line.
    SnapshotCase("stageStrip", fullMatrix = true) { StageStripSheet() },
    // L3c: everyone on the stage, nine and then four.
    SnapshotCase("stageGrid", fullMatrix = true) { StageGridSheet() },
    // L3a, L3g, L4c: the round button in its three looks, with its marks, and the bottom row.
    SnapshotCase("liveBottomRow", fullMatrix = true) { BottomRowSheet() },
    // L3g and L4c with nothing beside them yet: the hand alone, sent, on its way and off; and the row of a person on
    // the stage, their microphone open, closed, held closed, and on their way down.
    SnapshotCase("liveSeatRow", fullMatrix = true) { SeatRowSheet() },
    SnapshotCase("optionTiles", fullMatrix = true) { OptionTilesSheet() },
    // L6b and S0: the warning line, and the line only a reciter has.
    SnapshotCase("liveLines", fullMatrix = true) { LinesSheet() },
    // The stepper of S1: with its line, alone, at its first value and at its last.
    SnapshotCase("liveStepper", fullMatrix = true) { StepperSheet() },
)

private val noop: () -> Unit = {}
private const val TITLE = "تلاوة المساء"
private const val RECITER = "القارئ: أنس"
private const val LISTENERS = "١٬٤٢٠"
private const val LISTENERS_SAID = "١٬٤٢٠ يستمعون"
private const val REMIND = "ذكّرني"
private const val REMINDED = "طُلب التذكير"
private const val UNDO = "ألغِ التذكير"
private const val LONG_TITLE = "تلاوة الصباح والمساء من سورة البقرة إلى آخر سورة آل عمران"
private val sides = Modifier.padding(horizontal = Space.screenGutter)

@Composable
private fun LiveCardsSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s12)) {
    LiveCard(
        reciter = RECITER,
        title = TITLE,
        modifier = sides,
        line = "الحزب ٣",
        listeners = LISTENERS,
        listenersSaid = LISTENERS_SAID,
        listen = LiveAct("استمع", noop, AppIcon.Play),
        join = LiveAct("ادخل البث", noop),
    )
    LiveCard(
        reciter = RECITER,
        title = TITLE,
        modifier = sides,
        line = "الحزب ٣",
        listeners = "٣",
        listenersSaid = "٣ يستمعون",
        note = "الاستماع والدخول قريبًا",
    )
    LiveCard(
        reciter = "القارئ: عبد الرحمن بن عبد العزيز الأول",
        title = LONG_TITLE,
        modifier = sides,
        line = "من البقرة ١٤٢ إلى آل عمران ٩٢",
        listeners = "١٢٬٤٢٠",
        join = LiveAct("ادخل البث", noop),
    )
}

@Composable
private fun LiveCardListeningSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s12)) {
    LiveCard(
        reciter = RECITER,
        title = TITLE,
        modifier = sides,
        line = "تستمع الآن",
        lineOnAir = true,
        listeners = LISTENERS,
        listenersSaid = LISTENERS_SAID,
        listen = LiveAct("أوقف", noop, AppIcon.Stop),
        join = LiveAct("افتح البث", noop),
    )
    LiveCard(reciter = null, title = TITLE, modifier = sides, listeners = "٠", listenersSaid = "لا أحد يستمع الآن")
}

@Composable
private fun ComingSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s12)) {
    val line = "غدًا ٦:٠٠ ص ، بعد ٩ ساعات ، القارئ: أنس"
    ComingLiveCard(TITLE, line, sides) { ChoiceButton(REMIND, on = false, onClick = noop, icon = AppIcon.Reminders) }
    ComingLiveCard(TITLE, line, sides) { ChoiceButton(REMINDED, on = true, onClick = noop, undoes = UNDO) }
    ComingLiveCard(TITLE, line, sides) {
        ChoiceButton(REMIND, on = false, onClick = noop, icon = AppIcon.Reminders, enabled = false)
    }
    ComingLiveCard(LONG_TITLE, "اليوم ٨:٢٠ م ، يبدأ بعد قليل ، القارئ: عبد الرحمن بن عبد العزيز الأول", sides) {
        ChoiceButton(REMINDED, on = true, onClick = noop, undoes = UNDO)
    }
    ComingLiveCard(TITLE, "لم يبدأ بعد", sides)
}

@Composable
private fun ScheduleSheet() = Column {
    SectionHeader("البث المباشر", onAir = "مباشر الآن", still = true)
    SectionHeader("القادم", link = "الكل", onLink = noop)
    RowList {
        ListRow(
            "تلاوة الفجر",
            subtitle = "غدًا ٥:٠٠ ص ، القارئ: أنس",
            trailing = bell(on = true),
            strongTitle = true,
        )
    }
    SectionHeader("هذا الأسبوع", link = "الكل", onLink = noop)
    RowList {
        ListRow(
            "تلاوة: سورة يس",
            subtitle = "الاثنين ٧:٠٠ م ، القارئ: يوسف",
            trailing = bell(on = false),
            strongTitle = true,
        )
        Divider()
        ListRow(
            LONG_TITLE,
            subtitle = "الجمعة ٨:٠٠ م ، القارئ: فاطمة",
            note = "يتكرر: الجمعة",
            trailing = bell(on = false),
            strongTitle = true,
        )
        Divider()
        ListRow("تلاوة الجمعة", subtitle = "مباشر الآن ، القارئ: فاطمة", strongTitle = true)
    }
}

private fun bell(on: Boolean) =
    RowTrailing.Bell(on, {}, onLabel = "طُلب التذكير", offLabel = "لم يُطلب التذكير", inAccent = true)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PillsSheet() = FlowRow(
    Modifier.padding(Space.s16),
    horizontalArrangement = Arrangement.spacedBy(Space.s8),
    verticalArrangement = Arrangement.spacedBy(Space.s8),
    itemVerticalAlignment = Alignment.CenterVertically,
) {
    OnAirPill("مباشر الآن", still = true)
    OnAirPill("مباشر ، تلاوة", still = true)
    OnAirPill("مباشر ، استراحة", still = true)
    OnAirPill("انقطع الاتصال", off = true)
    OnAirPill("انتهى البث", off = true)
}

@Composable
private fun NoticesSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
    SectionHeader("البث المباشر")
    NoticeCard("لا نعرف مواعيد البث دون اتصال", "نعرضها حين يعود الاتصال.", sides, "أعد المحاولة", noop)
    NoticeCard("تعذّرت معرفة مواعيد البث", "الخدمة لا تستجيب الآن ، حاول بعد قليل.", sides, "أعد المحاولة", noop)
    NoticeCard("لا بث الآن", "لم يُعلن عن بث قادم بعد.", sides)
    NoticeCard(
        "طلب التذكير محفوظ",
        "التنبيه قبل البث لا يُرسل بعد ، ويأتي في إصدار قادم. والموعد هنا حتى ذلك الحين.",
        sides,
    )
    NoticeCard(
        "الإشعارات متوقفة في إعدادات الهاتف.",
        "طلب التذكير محفوظ ، والتنبيه قبل البث لا يُرسل بعد. حين يبدأ إرساله يحتاج هذا الإذن.",
        sides,
        "افتح الإعدادات",
        noop,
    )
}

@Composable
private fun LeaveSheet() = SheetSurface(
    actions = { SheetAnswers("اسمح", noop, "ليس الآن", noop) },
) {
    SheetText(
        title = "التذكير قبل البث",
        text = "نحفظ طلبك من الآن. التنبيه نفسه لا يُرسل بعد ، ويأتي في إصدار قادم ، وحينها يحتاج إذن الإشعارات.",
    )
}

private const val NINE = "أنس يقرأ الآن ، ٩ على المنصة"
private val reciter = StagePerson("أنس", picture = 14)
private val four =
    listOf(StagePerson("أحمد"), StagePerson("ليلى", picture = 6), StagePerson("عمر"), StagePerson("سارة"))

@Composable
private fun StageStripSheet() = Column {
    StageStrip(reciter, "يقرأ الآن", four, said = NINE, more = "+٤", quiet = true, onOpen = noop)
    StageStrip(StagePerson("أحمد"), "يتحدث الآن", four, said = "أحمد يتحدث الآن ، ٥ على المنصة", onOpen = noop)
    StageStrip(reciter, "يقرأ الآن", emptyList(), said = "أنس يقرأ الآن")
    StageStrip(
        StagePerson("عبد الرحمن بن عبد العزيز الأول"),
        "ننتظر عودة القارئ",
        four.take(2),
        said = "ننتظر عودة القارئ",
        voice = PersonVoice.Lost,
    )
    StageStrip(reciter, "", four, said = NINE, more = "+٤", quiet = true, compact = true)
}

@Composable
private fun StageGridSheet() = Column(
    Modifier.padding(Space.sheetPadding),
    verticalArrangement = Arrangement.spacedBy(Space.s20),
) {
    val closed = "الميكروفون مغلق"
    val nine = listOf(
        StageSeat(
            reciter,
            PersonMic.Open,
            "الميكروفون مفتوح",
            PersonRole.Reciter,
            voice = PersonVoice.Heard(),
            now = "يقرأ الآن",
        ),
        StageSeat(StagePerson("أحمد"), PersonMic.Closed, closed, PersonRole.Moderator),
        StageSeat(StagePerson("ليلى", 6), PersonMic.Closed, closed, PersonRole.SeniorModerator),
        StageSeat(StagePerson("عمر"), PersonMic.Closed, closed),
        StageSeat(StagePerson("سارة", 25), PersonMic.Closed, closed),
        StageSeat(StagePerson("يوسف"), PersonMic.Closed, closed, onClick = noop),
        StageSeat(StagePerson("مريم", 22), PersonMic.Closed, closed),
        StageSeat(StagePerson("عبد الرحمن بن عبد العزيز"), PersonMic.Closed, closed),
        StageSeat(StagePerson("نور", 30), PersonMic.Closed, closed),
    )
    StageGrid(nine)
    Divider()
    StageGrid(nine.take(4))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BottomRowSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s12)) {
    FlowRow(
        Modifier.padding(Space.s16),
        horizontalArrangement = Arrangement.spacedBy(Space.s16),
        verticalArrangement = Arrangement.spacedBy(Space.s16),
    ) {
        RoundAct(AppIcon.Hand, "اطلب الانضمام", noop)
        RoundAct(AppIcon.Hand, "اطلب الانضمام", noop, look = RoundActLook.On, mark = RoundMark.Check, state = "أُرسل")
        RoundAct(AppIcon.MicOpen, "الميكروفون", noop, look = RoundActLook.Mic, state = "مفتوح")
        RoundAct(AppIcon.Chat, "المحادثة", noop, mark = RoundMark.Count("٣"), state = "٣ رسائل جديدة")
        RoundAct(AppIcon.Chat, "المحادثة", noop, mark = RoundMark.Count("٩٩+"))
    }
    LiveBottomRow(
        round = { RoundAct(AppIcon.Hand, "اطلب الانضمام", noop) },
        wide = { Button("اسأل عن الآية ١٥٢", noop, icon = AppIcon.Ask) },
    )
    LiveBottomRow(
        round = { RoundAct(AppIcon.Hand, "اطلب الانضمام", noop, look = RoundActLook.On, mark = RoundMark.Check) },
        wide = { Button("اسأل عن الآية ١٥٢", noop, icon = AppIcon.Ask, enabled = false) },
    )
}

@Composable
private fun SeatRowSheet() = Column {
    val hand = "اطلب الانضمام"
    LiveBottomRow({ RoundAct(AppIcon.Hand, hand, noop) })
    LiveBottomRow({ RoundAct(AppIcon.Hand, hand, noop, look = RoundActLook.On, mark = RoundMark.Check) })
    LiveBottomRow({ RoundAct(AppIcon.Hand, hand, noop, look = RoundActLook.On) })
    LiveBottomRow({ RoundAct(AppIcon.Hand, hand, noop, enabled = false) })
    val words = listOf("ميكروفونك مفتوح", "ميكروفونك مغلق", "مغلق أثناء التلاوة")
    val leave = LiveAct("غادر المنصة", noop)
    SeatRow(OwnMicrophone(MicrophoneLook.Open, "أغلق الميكروفون", words[0], noop, words) { SEAT_VOICE }, leave)
    SeatRow(OwnMicrophone(MicrophoneLook.Closed, "افتح الميكروفون", words[1], noop, words), leave)
    SeatRow(OwnMicrophone(MicrophoneLook.Waiting, "الميكروفون", words[2], null, words), leave)
    SeatRow(OwnMicrophone(MicrophoneLook.Waiting, "الميكروفون", words[1], null, words), leave, enabled = false)
}

private const val SEAT_VOICE = 0.6f

@Composable
private fun StepperSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s10)) {
    Stepper("الحزب ٣", noop, noop, "الحزب السابق", "الحزب التالي", sides, line = "البقرة ١٤٢ إلى ٢٠٢ ، ١٠ صفحات")
    Stepper("سورة الكهف", noop, noop, "السورة السابقة", "السورة التالية", sides)
    Stepper("الحزب ١", null, noop, "الحزب السابق", "الحزب التالي", sides)
    Stepper("الجمعة ٨ يناير", noop, null, "اليوم السابق", "اليوم التالي", sides)
}

@Composable
private fun LinesSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s10)) {
    WarningLine("انقطع اتصال القارئ ، ننتظر عودته", sides)
    WarningLine("انقطع اتصال القارئ منذ دقيقتين. يمكنك أن تنهي البث ، أو أن تنتظر عودته.", sides)
    ReciterStrip("لك دور القارئ في البيت", sides, "بثك القادم غدًا ٦:٠٠ ص", action = LiveAct("بث جديد", noop))
    ReciterStrip("تلاوة المساء", sides, "حان موعد بثك", action = LiveAct("ابدأ", noop))
    ReciterStrip("لك دور القارئ في البيت", sides, strong = false)
}

/** L3e: four with one chosen and one that cannot be; three with no line; and the end of the sheet, on and off. */
@Composable
private fun OptionTilesSheet() = Column {
    val four = listOf(
        OptionTile("شرح كلمات", "معنى كلمة في الآية"),
        OptionTile("تأويل", "المراد بالآية"),
        OptionTile("آيات متصلة", "أُرسل من قبل", enabled = false),
        OptionTile("التلاوة", "نطق أو وقف"),
    )
    OptionTiles(four, chosen = 0, onChoose = {})
    SheetSend("إلغاء", {}, "أرسل السؤال", {}, ready = true)
    OptionTiles(four.take(3).map { OptionTile(it.name) }, chosen = null, onChoose = {})
    SheetSend("إلغاء", {}, "أرسل السؤال", {}, ready = false)
}

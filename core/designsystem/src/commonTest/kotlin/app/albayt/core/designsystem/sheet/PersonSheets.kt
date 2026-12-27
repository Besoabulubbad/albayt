package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.AccountHead
import app.albayt.core.designsystem.component.AccountHeadBlocks
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.HeadAct
import app.albayt.core.designsystem.component.MicrophoneMark
import app.albayt.core.designsystem.component.OnAirBars
import app.albayt.core.designsystem.component.PersonCircle
import app.albayt.core.designsystem.component.PersonCircleSize
import app.albayt.core.designsystem.component.PersonMic
import app.albayt.core.designsystem.component.PersonRole
import app.albayt.core.designsystem.component.PersonRow
import app.albayt.core.designsystem.component.PersonRowBlocks
import app.albayt.core.designsystem.component.PersonVoice
import app.albayt.core.designsystem.component.PicturePicker
import app.albayt.core.designsystem.component.RoleTag
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.Tag
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.person.PersonPictures
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen

/**
 * A person, as drawn (design v10 A1, A1b, A1c, A1d, O3, O4, and the people of L3c and M5): the circle in each of its
 * states, the 36 pictures, the role's tag, the picker, the account's head and a person's row. Sample data only: the
 * names, numbers and addresses are the board's own examples, and no line follows a person's gender (the owner,
 * 26 December 2026): «في البيت منذ …» where the board writes «عضوة منذ …». Light and dark at 100, 130 and 200 %,
 * also at 320 dp; the picker also as a whole page on a phone on its side and on a tablet.
 *
 * A picture here is never taller than the phone it is drawn on, so nothing is cut out of sight: the pieces are
 * spread over cases that each fit, and the picker, which is taller than a phone, is drawn as its page opens and
 * again scrolled to its end.
 */
internal val personSnapshots = listOf(
    SnapshotCase("personCircles", fullMatrix = true) { CirclesSheet() },
    // Every picture at each size a circle has: 32 is the smallest a person is shown at.
    SnapshotCase("personPictures") { PicturesSheet(PersonCircleSize.Small, PersonCircleSize.Medium) },
    SnapshotCase("personPicturesLarge") { PicturesSheet(PersonCircleSize.Large) },
    SnapshotCase("roleTags", fullMatrix = true) { TagsSheet() },
    SnapshotCase(
        "picturePicker",
        fullMatrix = true,
        screen = SnapshotScreen.Page,
    ) { PickerPageSheet(atItsEnd = false) },
    SnapshotCase("picturePickerEnd", fullMatrix = true) { PickerPageSheet(atItsEnd = true) },
    // The board's own state: nobody has chosen, and nothing is marked.
    SnapshotCase("picturePickerLetter") { PickerPageSheet(atItsEnd = false, chosen = null) },
    SnapshotCase("accountHead", fullMatrix = true) { OwnHeadsSheet() },
    SnapshotCase("personHead", fullMatrix = true) { OthersHeadsSheet() },
    SnapshotCase("accountRows", fullMatrix = true) { AccountsSheet() },
    SnapshotCase("personRows", fullMatrix = true) { RowsOfPeopleSheet() },
    // A person's page and a list of people while they are on their way: grey blocks in their shape.
    SnapshotCase("personBlocks") {
        Column(verticalArrangement = Arrangement.spacedBy(Space.s12)) {
            AccountHeadBlocks()
            PersonRowBlocks()
        }
    },
)

private val noop: () -> Unit = {}
private const val CHOSEN = 14
private const val SALMA = "سلمى"
private const val MODERATOR_PICTURE = 6
private const val SPEAKER_PICTURE = 2

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Line(content: @Composable () -> Unit) = FlowRow(
    horizontalArrangement = Arrangement.spacedBy(Space.s16),
    verticalArrangement = Arrangement.spacedBy(Space.s16),
    itemVerticalAlignment = Alignment.CenterVertically,
) { content() }

/**
 * The circle. By line: a letter at 32, 40 and 52, then a picture at each; who is heard, with a letter and with a
 * picture, at each size; the others while only the reciter is heard (quiet), a letter and a picture; the microphone
 * open and closed on the circles of 52 and of 40; then a name in Latin letters, a name that begins with a mark, a
 * name with no letter, and a number no picture has.
 */
@Composable
private fun CirclesSheet() = Column(
    Modifier.padding(Space.s20),
    verticalArrangement = Arrangement.spacedBy(Space.s20),
) {
    Line {
        PersonCircleSize.entries.forEach { PersonCircle(SALMA, size = it) }
        PersonCircleSize.entries.forEachIndexed { index, size ->
            PersonCircle(
                SALMA,
                picture = CHOSEN + index,
                size = size,
            )
        }
    }
    Line {
        PersonCircleSize.entries.forEach { PersonCircle("عمر", size = it, voice = PersonVoice.Heard()) }
        PersonCircleSize.entries.forEach {
            PersonCircle("عمر", picture = SPEAKER_PICTURE, size = it, voice = PersonVoice.Heard())
        }
    }
    // How loud they are: silent, at the middle of a voice, and at its loudest.
    listOf(0f, 0.5f, 1f).forEach { loud ->
        Line {
            PersonCircleSize.entries.forEach { PersonCircle("عمر", size = it, voice = PersonVoice.Heard { loud }) }
            OnAirBars(loudness = { loud })
            MicrophoneMark({ loud })
        }
    }
    // Their connection is lost; then a microphone of one's own that is closed.
    Line {
        PersonCircleSize.entries.forEach { PersonCircle("عمر", size = it, voice = PersonVoice.Lost) }
        PersonCircleSize.entries.forEach {
            PersonCircle("عمر", picture = SPEAKER_PICTURE, size = it, voice = PersonVoice.Lost, mic = PersonMic.Closed)
        }
        MicrophoneMark(null)
    }
    Line {
        PersonCircle("أحمد", size = PersonCircleSize.Small, quiet = true)
        PersonCircle("ليلى", size = PersonCircleSize.Small, quiet = true)
        PersonCircle("سارة", picture = CHOSEN, size = PersonCircleSize.Small, quiet = true)
    }
    Line {
        listOf(PersonCircleSize.Large, PersonCircleSize.Medium).forEach { size ->
            PersonCircle("عنان", size = size, voice = PersonVoice.Heard(), mic = PersonMic.Open)
            PersonCircle("أحمد", size = size, mic = PersonMic.Closed)
            PersonCircle("سارة", picture = CHOSEN, size = size, mic = PersonMic.Open)
            PersonCircle("ليلى", picture = MODERATOR_PICTURE, size = size, mic = PersonMic.Closed)
        }
    }
    Line {
        PersonCircle("salma")
        PersonCircle("  يوسف")
        PersonCircle("…")
        PersonCircle(SALMA, picture = PersonPictures.COUNT + 1)
    }
}

/** All 36, by number, at each of [sizes]. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PicturesSheet(vararg sizes: PersonCircleSize) = Column(
    Modifier.padding(Space.s16),
    verticalArrangement = Arrangement.spacedBy(Space.s20),
) {
    sizes.forEach { size ->
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Space.s8),
            verticalArrangement = Arrangement.spacedBy(Space.s8),
        ) {
            PersonPictures.numbers.forEach { PersonCircle(SALMA, picture = it, size = size) }
        }
    }
}

/** The four roles' tags; a tag that is not a role's (M7's count); and a tag beside a name, as a row writes it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagsSheet() = Column(Modifier.padding(Space.s16), verticalArrangement = Arrangement.spacedBy(Space.s12)) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
        verticalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        PersonRole.entries.forEach { RoleTag(it) }
    }
    Tag("٣ بلاغات ، مخفية")
    RowList(inSheet = true) {
        PersonRow("ليلى", role = PersonRole.SeniorModerator, lines = listOf("ليلى منصور"))
    }
}

/**
 * A1c whole: the page's bar and its opening lines, then the picker. It is taller than a phone, so the page scrolls:
 * it is drawn as it opens, or [atItsEnd].
 */
@Composable
private fun PickerPageSheet(atItsEnd: Boolean, chosen: Int? = CHOSEN) = Column {
    TopBar(title = "صورتك", back = TopBarBack("رجوع", noop))
    Column(Modifier.verticalScroll(rememberScrollState(if (atItsEnd) Int.MAX_VALUE else 0))) {
        BasicText(
            "يراها الناس مع اسمك في المحادثة وعلى المنصة. اختر ما يشبهك ، أو شيئًا تحبه.",
            style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
            modifier = Modifier.padding(start = Space.s20, end = Space.s20, bottom = Space.s10),
        )
        PicturePicker(
            name = SALMA,
            chosen = chosen,
            onChoose = {},
            letterTitle = "حرف اسمك",
            letterLine = "يظهر ما لم تختر صورة",
        )
    }
}

/**
 * The person's own head. A1: with a letter, the number to copy and «عدّل». A1b: with a picture and a role. Then the
 * longest name a person may choose, with a role and a long address, to see every line wrap.
 */
@Composable
private fun OwnHeadsSheet() = Column {
    val copy = HeadAct("انسخ", noop)
    val picture = HeadAct("صورتك", noop)
    val edit = HeadAct("عدّل", noop)
    AccountHead(
        name = SALMA,
        line = "في البيت منذ مارس ٢٠٢٦",
        number = "رقم الحساب ٤٨٢١٧٧٣٠",
        copy = copy,
        picture = picture,
        edit = edit,
    )
    Divider()
    AccountHead(
        name = SALMA,
        pictureNumber = CHOSEN,
        role = PersonRole.Moderator,
        line = "في البيت منذ مارس ٢٠٢٦",
        number = "رقم الحساب ٤٨٢١٧٧٣٠",
        copy = copy,
        picture = picture,
        edit = edit,
    )
    Divider()
    AccountHead(
        name = "عبد الرحمن بن عبد العزيز الأول",
        role = PersonRole.SeniorModerator,
        line = "في البيت منذ مارس ٢٠٢٦",
        latin = "abdulrahman.abdulaziz.the.first@mail.example.com",
        number = "رقم الحساب ٤٨٢١٧٧٣٠",
        copy = copy,
        picture = picture,
        edit = edit,
    )
}

/**
 * Another person's head. O4 as an owner sees it: the full name and the sign-in email. O4 as a «مشرف أول» sees it:
 * no email. O4c: an owner's.
 */
@Composable
private fun OthersHeadsSheet() = Column {
    AccountHead(
        name = "أبو يوسف",
        pictureNumber = MODERATOR_PICTURE,
        role = PersonRole.Moderator,
        line = "أحمد سليم",
        latin = "ahmad@example.com",
        number = "رقم الحساب ٣٣٠٩١٢٤٨ ، منذ مارس ٢٠٢٦",
    )
    Divider()
    AccountHead(
        name = "أبو يوسف",
        pictureNumber = MODERATOR_PICTURE,
        role = PersonRole.Moderator,
        line = "أحمد سليم",
        number = "رقم الحساب ٣٣٠٩١٢٤٨ ، منذ مارس ٢٠٢٦",
    )
    Divider()
    AccountHead(
        name = "عبد الله",
        role = PersonRole.Owner,
        line = "عبد الله الحسن",
        latin = "abdullah@example.com",
        number = "رقم الحساب ٣٣٠٩١٢٤٨ ، منذ مارس ٢٠٢٦",
    )
}

/** O3, the accounts as an owner sees them: each role, a person with a picture, and a hidden email. */
@Composable
private fun AccountsSheet() = RowList {
    Account("عبد الله", PersonRole.Owner, "عبد الله الحسن", "abdullah@example.com")
    Divider()
    Account("ليلى", PersonRole.SeniorModerator, "ليلى منصور", "layla@example.com", picture = CHOSEN)
    Divider()
    Account("أبو يوسف", PersonRole.Moderator, "أحمد سليم", "ahmad@example.com", picture = MODERATOR_PICTURE)
    Divider()
    Account("عنان المصري", PersonRole.Reciter, "عنان المصري", "anan@example.com")
    Divider()
    PersonRow(
        name = SALMA,
        lines = listOf("سلمى خالد", "بريد مخفي ، ٤٨٢١٧٧٣٠"),
        account = true,
        trailing = RowTrailing.Chevron,
        onClick = noop,
    )
}

/**
 * O3b, the people a «مشرف أول» finds: no email. Then the rows of a live's list (M5), in a sheet: a person who asks,
 * with the row's one button; who is speaking, with the ring; and a person on the stage.
 */
@Composable
private fun RowsOfPeopleSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s12)) {
    RowList {
        Account("أبو يوسف", PersonRole.Moderator, "أحمد سليم", email = null)
        Divider()
        Account("أحمد", role = null, "أحمد النجار", email = null)
    }
    RowList(Modifier.padding(horizontal = Space.sheetPadding), inSheet = true) {
        PersonRow(
            name = "هدى",
            lines = listOf("منذ دقيقة ، في البيت منذ ٨ أشهر"),
            trailing = RowTrailing.Button("اقبل", noop, filled = true),
        )
        Divider()
        PersonRow("عمر", picture = SPEAKER_PICTURE, lines = listOf("يتحدث الآن"), voice = PersonVoice.Heard())
        Divider()
        PersonRow("سارة", lines = listOf("الميكروفون مفتوح"))
    }
}

@Composable
private fun Account(name: String, role: PersonRole?, full: String, email: String?, picture: Int? = null) = PersonRow(
    name = name,
    picture = picture,
    role = role,
    lines = listOf(full),
    latin = email,
    account = true,
    trailing = RowTrailing.Chevron,
    onClick = noop,
)

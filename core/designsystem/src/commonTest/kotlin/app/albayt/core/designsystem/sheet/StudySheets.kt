package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.AroundChoice
import app.albayt.core.designsystem.component.AroundLine
import app.albayt.core.designsystem.component.ChipChoice
import app.albayt.core.designsystem.component.CompareRow
import app.albayt.core.designsystem.component.CompareTable
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.FadedAyah
import app.albayt.core.designsystem.component.FootButton
import app.albayt.core.designsystem.component.FootButtons
import app.albayt.core.designsystem.component.GoOnCard
import app.albayt.core.designsystem.component.GroupHead
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.PlacesLine
import app.albayt.core.designsystem.component.ResultVerse
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SearchField
import app.albayt.core.designsystem.component.SearchFieldLabels
import app.albayt.core.designsystem.component.SegmentedControl
import app.albayt.core.designsystem.component.ShapeCard
import app.albayt.core.designsystem.component.StudyAyah
import app.albayt.core.designsystem.component.StudyCard
import app.albayt.core.designsystem.component.StudyWordLine
import app.albayt.core.designsystem.component.StudyWordRow
import app.albayt.core.designsystem.component.TextLink
import app.albayt.core.designsystem.component.WordCard
import app.albayt.core.designsystem.component.rememberPageFontFamilies
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.model.AyahKey
import app.albayt.core.model.PageFont
import app.albayt.core.model.QuranWord
import app.albayt.core.testing.SnapshotCase

/**
 * The pieces of «دراسة» (the board's Q8, C1, C1b, C5, Q9): the card an ayah is studied in, with the ayahs around it and
 * the chip «السياق» at its end, and with its place under it; a word's row, a place's line and a form's row with its
 * count; the slim row over the results of a search; the card that goes on with a walk; and the buttons at a page's
 * foot, which stand one over the other where their words are large. Light and dark at 100, 130 and 200 %, also at
 * 320 dp.
 */
internal val studySnapshots = listOf(
    SnapshotCase("studyCard", fullMatrix = true) { StudyCards() },
    SnapshotCase("studyRows", fullMatrix = true) { StudyRows() },
    SnapshotCase("studyFoot", fullMatrix = true) { StudyFoot() },
    SnapshotCase("studySearch", fullMatrix = true) { StudySearchParts() },
    SnapshotCase("studyCompare", fullMatrix = true) { TwoWordsCompared() },
)

private val noop: () -> Unit = {}

private val printed = fatiha2.mapIndexed { i, word -> QuranWord(i, AyahKey(1, 2), i + 1, "", word, isAyahEnd = false) }

private fun ayah(vararg lit: Int) = StudyAyah(
    verse = ResultVerse.Printed(printed, lit.toSet(), 1, PageFont.Fallback),
    name = "الفاتحة ٢",
    spoken = fatiha2.joinToString(" "),
)

@Composable
private fun StudyCards() {
    val fonts = rememberPageFontFamilies(listOf(PageFont.Fallback))
    Column(verticalArrangement = Arrangement.spacedBy(Space.s12)) {
        StudyCard(ayah(), fonts, around = AroundChoice("السياق", shown = false, line = null, onClick = noop))
        val one = AroundChoice("السياق", shown = true, line = "آية قبلها وآية بعدها", onClick = noop)
        StudyCard(ayah(), fonts, before = listOf(ayah()), after = listOf(ayah()), around = one)
        AroundLine(one)
        FadedAyah(ayah(), fonts)
        StudyCard(ayah(2), fonts, place = "السورة ١ ، الفاتحة ٢ ، الصفحة ١")
    }
}

@Composable
private fun StudyRows() {
    val fonts = rememberPageFontFamilies(listOf(PageFont.Fallback))
    Column {
        PlacesLine("٨٣ موضعًا في ٧٨ آية", surahs = ChipChoice("٣١ سورة", selected = false, onClick = noop))
        PlacesLine("موضع واحد في آية واحدة")
        StudyWordRow(printed[2], 1, PageFont.Fallback, fonts, "الجذر ر ب ب ، ٩٨٠ موضعًا", noop)
        StudyWordRow(printed[1], 1, PageFont.Fallback, fonts, "بلا جذر ، من اللغة", noop)
        ListRow("صَلَوٰة", trailing = RowTrailing.Counted("٨٣"), onClick = noop)
        StudyWordLine("ادرس هذه الكلمة", "صَلَوٰة ، الجذر ص ل و", noop)
    }
}

@Composable
private fun StudyFoot() = Column(verticalArrangement = Arrangement.spacedBy(Space.s12)) {
    GoOnCard("تابع من حيث توقفت", "صَلَوٰة ، الموضع ١٢ من ٨٣", "تابع", noop)
    FootButtons(
        listOf(
            FootButton("ملاحظة", noop, icon = AppIcon.Note),
            FootButton("علامة", noop, icon = AppIcon.Save),
            FootButton("إلى دراسة", noop, icon = AppIcon.Collection),
        ),
    )
    FootButtons(
        listOf(FootButton("السابق", noop, enabled = false), FootButton("التالي", noop, primary = true)),
    )
}

/** Q7's word with what is chosen for it, Q7c's headings, and a shape of C2. */
@Composable
private fun StudySearchParts() = Column(verticalArrangement = Arrangement.spacedBy(Space.s12)) {
    WordCard(
        label = "ومعها",
        remove = TextLink("أزلها", noop),
        field = { SearchField("الزكاة", {}, "اكتب كلمة", SearchFieldLabels(clear = "امسح")) },
    ) {
        ListRow("بأي صورة", trailing = RowTrailing.Choice("كل صيغها"), onClick = noop)
        Divider()
        ListRow("صلتها بالأولى", trailing = RowTrailing.Choice("في الآية نفسها"), onClick = noop)
    }
    Column {
        GroupHead("سورة البقرة", "٧ آيات", open = true, onTurn = noop)
        GroupHead("سورة النساء", "آيتان", open = false, onTurn = noop)
    }
    ShapeCard(
        letters = "صلوة",
        count = "٦٧ موضعًا",
        wholes = listOf("ٱلصلوة ٥٨", "وٱلصلوة ٣", "بٱلصلوة ٣", "صلوة ٢", "للصلوة ١").map { TextLink(it, noop) },
    )
}

/** Q7e: two words in one card, side by side by their numbers, and the three lists they part the ayahs into. */
@Composable
private fun TwoWordsCompared() = Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
    val labels = SearchFieldLabels(clear = "امسح")
    WordCard(
        label = null,
        field = {
            Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
                SearchField("الصلاة", {}, "اكتب كلمة", labels)
                SearchField("الزكاة", {}, "اكتب كلمة", labels)
            }
        },
    ) { ListRow("بأي صورة", trailing = RowTrailing.Choice("كل صيغها"), onClick = noop) }
    CompareTable(
        names = listOf("صَلَوٰة", "زَكَوٰة").map { TextLink(it, noop) },
        rows = listOf(
            Triple("المواضع", "٨٣", "٣٢"),
            Triple("الآيات", "٧٨", "٣٢"),
            Triple("السور", "٣١", "١٩"),
        ).map { (label, one, other) -> CompareRow(label, listOf(one, other), "$label ، $one ، $other") },
    )
    SegmentedControl(
        listOf("معًا ٢٦", "الأولى وحدها ٥٢", "الثانية وحدها ٦"),
        selected = 2,
        onSelect = {},
        modifier = Modifier.padding(horizontal = Space.screenGutter),
        stacks = true,
    )
}

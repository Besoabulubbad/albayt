package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.Card
import app.albayt.core.designsystem.component.Chip
import app.albayt.core.designsystem.component.ChipChoice
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.IndexRow
import app.albayt.core.designsystem.component.IndexRowBlocks
import app.albayt.core.designsystem.component.IndexTabs
import app.albayt.core.designsystem.component.JuzBand
import app.albayt.core.designsystem.component.JuzBandBlocks
import app.albayt.core.designsystem.component.MenuItem
import app.albayt.core.designsystem.component.MenuSheet
import app.albayt.core.designsystem.component.QuarterRow
import app.albayt.core.designsystem.component.ResultsHeader
import app.albayt.core.designsystem.component.SearchField
import app.albayt.core.designsystem.component.SearchFieldLabels
import app.albayt.core.designsystem.component.SmartLine
import app.albayt.core.designsystem.component.StepChips
import app.albayt.core.designsystem.component.SuggestionRow
import app.albayt.core.designsystem.component.TextLink
import app.albayt.core.designsystem.component.VerseCard
import app.albayt.core.designsystem.component.VersePlay
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.testing.SnapshotCase

/**
 * The search and index pieces. Sample copy only. Light and dark at 100, 130 and 200 %, also at 320 dp.
 */
internal val searchSnapshots = listOf(
    SnapshotCase("searchResults", fullMatrix = true) { SearchResultsSheet() },
    SnapshotCase("smartLine", fullMatrix = true) { SmartLineSheet() },
    SnapshotCase("quranIndex", fullMatrix = true) { QuranIndexSheet() },
    SnapshotCase("quranIndexJuz", fullMatrix = true) { QuranIndexJuzSheet() },
    SnapshotCase("quranIndexBlocks") { QuranIndexBlocksSheet() },
    SnapshotCase("menuSheet") { MenuSheetSheet() },
)

private val noop: () -> Unit = {}
private val play = VersePlay("استمع", noop)
private val searchLabels = SearchFieldLabels(clear = "امسح", options = "خيارات البحث")

@Composable
private fun Screen(content: @Composable () -> Unit) = Column(
    Modifier.padding(Space.screenGutter),
    verticalArrangement = Arrangement.spacedBy(Space.s12),
) { content() }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchResultsSheet() = Screen {
    SearchField("الحمد", {}, placeholder = "ابحث ، أو اكتب سورة وآية", labels = searchLabels, onOptions = noop)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s8)) {
        Chip("كما كتبتها", selected = true, onClick = noop)
        Chip("كل القرآن", selected = false, onClick = noop, trailing = AppIcon.Expand, action = true)
        Chip("كلمة", selected = false, onClick = noop, icon = AppIcon.Add, action = true)
        Chip("متقدم", selected = false, onClick = noop, icon = AppIcon.SearchOptions, action = true)
    }
    ResultsHeader("آية واحدة", note = "تتحدّث وأنت تكتب")
    StepChips(listOf(ChipChoice("كما كتبتها ١", true, noop), ChipChoice("كل الصيغ ٢٣", false, noop)))
    VerseCard(ref = "الفاتحة ٢", words = fatiha2, highlighted = setOf(0), play = play)
}

@Composable
private fun SmartLineSheet() = Screen {
    SmartLine(
        text = "لم نجد العبارة كما كتبتها، فعرضنا الآيات التي فيها الكلمتان معًا، بكل صيغهما.",
        steps = listOf(ChipChoice("كل الصيغ ٤٢", true, noop), ChipChoice("كما كتبتها ٦", false, noop)),
        wider = TextLink("ابحث بالجذر", noop),
    )
    VerseCard(ref = "الفاتحة ٢", words = fatiha2, highlighted = setOf(0, 3), play = play)
}

/** Q1's pieces: the tabs, a band where a juz starts, the flat rows; and the search's rows, which keep their card. */
@Composable
private fun QuranIndexSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s12)) {
    Column {
        IndexTabs(listOf("سورة", "الجزء"), selected = 0, onSelect = {})
        JuzBand("الجزء ١", page = "١", pageSpoken = "الصفحة ١")
        IndexRow("١", "الفاتحة", "٧ آيات", page = "١", pageSpoken = "الصفحة ١", onClick = noop)
        IndexRow("٢", "البقرة", "٢٨٦ آية", page = "٢", pageSpoken = "الصفحة ٢", onClick = noop)
        JuzBand("الجزء ٢", page = "٢٢", pageSpoken = "الصفحة ٢٢")
        IndexRow("١١٤", "الناس", "٦ آيات", page = "٦٠٤", pageSpoken = "الصفحة ٦٠٤", onClick = noop)
    }
    Screen {
        Card {
            SuggestionRow("الصبر والصلاة", noop, count = "آيتان", recent = true)
            Divider()
            SuggestionRow("الحمد", noop, count = "٤٣ آية")
        }
    }
}

/** Q1b's pieces: a juz's own band, then a hizb in its four quarters, and the start of the next hizb. */
@Composable
private fun QuranIndexJuzSheet() = Column {
    IndexTabs(listOf("سورة", "الجزء"), selected = 1, onSelect = {})
    JuzBand("الجزء ١٠", page = "١٨٢", pageSpoken = "الصفحة ١٨٢", head = true)
    listOf(
        Triple(0, "الأنفال ، الآية ٤١", "١٨٢"),
        Triple(1, "الأنفال ، الآية ٦١", "١٨٤"),
        Triple(2, "التوبة ، الآية ١", "١٨٧"),
        Triple(3, "التوبة ، الآية ١٩", "١٨٩"),
    ).forEach { (part, start, page) ->
        QuarterRow(part, hizb = "١٩", partSpoken = "", title = start, page = page, pageSpoken = "", onClick = noop)
    }
    QuarterRow(
        0,
        hizb = "٢٠",
        partSpoken = "",
        title = "التوبة ، الآية ٣٤",
        page = "١٩٢",
        pageSpoken = "",
        onClick = noop,
    )
    JuzBand("الجزء ١١", page = "٢٠١", pageSpoken = "الصفحة ٢٠١", head = true)
}

/** The index while it loads: grey blocks in the shape of a band and of its rows. */
@Composable
private fun QuranIndexBlocksSheet() = Column {
    JuzBandBlocks()
    repeat(BLOCK_ROWS) { IndexRowBlocks() }
}

private const val BLOCK_ROWS = 3

/** A ⋮ menu, open over its page. */
@Composable
private fun MenuSheetSheet() = Box(Modifier.fillMaxSize()) {
    MenuSheet(
        visible = true,
        items = listOf(
            MenuItem(AppIcon.Settings, "إعدادات القراءة", noop),
            MenuItem(AppIcon.Download, "التنزيلات", noop),
        ),
        onDismiss = noop,
        reducedMotion = true,
    )
}

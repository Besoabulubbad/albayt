package app.albayt.core.designsystem.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.Card
import app.albayt.core.designsystem.component.Chip
import app.albayt.core.designsystem.component.ChipChoice
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.IndexRow
import app.albayt.core.designsystem.component.ResultsHeader
import app.albayt.core.designsystem.component.ScreenTitle
import app.albayt.core.designsystem.component.SearchField
import app.albayt.core.designsystem.component.SearchFieldLabels
import app.albayt.core.designsystem.component.SegmentedControl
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
    SearchField("الحمد", {}, placeholder = "آية، كلمات، سورة، ٢:٢١٩", labels = searchLabels, onOptions = noop)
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

@Composable
private fun QuranIndexSheet() = Column(verticalArrangement = Arrangement.spacedBy(Space.s12)) {
    ScreenTitle("القرآن")
    Screen {
        SegmentedControl(listOf("السور", "الأجزاء", "الأحزاب"), selected = 0, onSelect = {})
        Card {
            IndexRow("١", "الفاتحة", "مكية ، ٧ آيات ، الصفحة ١", noop, play = play)
            Divider()
            IndexRow("٢", "البقرة", "مدنية ، ٢٨٦ آية ، الصفحة ٢", noop, play = play)
            Divider()
            IndexRow("١١٤", "الناس", "مكية ، ٦ آيات ، الصفحة ٦٠٤", noop, play = play)
        }
        Card {
            SuggestionRow("الصبر والصلاة", noop, count = "آيتان", recent = true)
            Divider()
            SuggestionRow("الحمد", noop, count = "٤٣ آية")
        }
    }
}

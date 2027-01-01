package app.albayt.feature.shelf

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.component.TextLink
import app.albayt.core.designsystem.component.TopBar
import app.albayt.core.designsystem.component.TopBarAction
import app.albayt.core.designsystem.component.TopBarBack
import app.albayt.core.designsystem.component.VerseRowBlocks
import app.albayt.core.designsystem.component.WrittenLine
import app.albayt.core.designsystem.component.rememberLoadingBlocksShown
import app.albayt.core.designsystem.component.rememberPageFontFamilies
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.FindingWords
import app.albayt.core.domain.OpenFinding
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.localization.written
import app.albayt.core.model.TextForm
import app.albayt.core.ui.Plural
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.ayahsCounted
import app.albayt.core.ui.dataOrNull
import app.albayt.core.ui.keptDay
import app.albayt.core.ui.pluralString
import app.albayt.feature.shelf.resources.Res
import app.albayt.feature.shelf.resources.shelf_back
import app.albayt.feature.shelf.resources.shelf_finding
import app.albayt.feature.shelf.resources.shelf_finding_add_ayah
import app.albayt.feature.shelf.resources.shelf_finding_ayahs_not_kept
import app.albayt.feature.shelf.resources.shelf_finding_changed
import app.albayt.feature.shelf.resources.shelf_finding_error
import app.albayt.feature.shelf.resources.shelf_finding_menu
import app.albayt.feature.shelf.resources.shelf_finding_not_deleted
import app.albayt.feature.shelf.resources.shelf_finding_not_kept
import app.albayt.feature.shelf.resources.shelf_finding_write
import app.albayt.feature.shelf.resources.shelf_finding_written
import app.albayt.feature.shelf.resources.shelf_rests_on
import app.albayt.feature.shelf.resources.shelf_study_named
import app.albayt.feature.shelf.resources.shelf_verse_menu
import app.albayt.feature.shelf.resources.shelf_wordings_few
import app.albayt.feature.shelf.resources.shelf_wordings_many
import app.albayt.feature.shelf.resources.shelf_wordings_one
import app.albayt.feature.shelf.resources.shelf_wordings_other
import app.albayt.feature.shelf.resources.shelf_wordings_two
import app.albayt.feature.shelf.resources.shelf_wordings_zero
import org.jetbrains.compose.resources.stringResource

/**
 * The page of one finding, stateless (design v10 Q9d). The head says «خلاصة» over its study's name, with ⋮ once
 * something of it is kept. Then the field with the person's own words; when it was written and last changed, and the
 * wordings it had; and «تستند إلى», the ayahs it rests on, each whole and printed, with the word that is meant lit. A
 * press on a word means it; a press on it again means it no more. The ⋮ of an ayah does the same from a list, and takes
 * the ayah out. Last, «أضف آية من الدراسة».
 */
@Composable
fun FindingScreen(
    state: FindingUiState,
    onIntent: (FindingIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
) {
    val blocks = rememberLoadingBlocksShown(state.finding is ScreenState.Loading)
    FindingContent(state, blocks, onIntent, modifier, reducedMotion)
}

/** The page with its loading [blocks] shown or not: the wait before them is [FindingScreen]'s. */
@Composable
internal fun FindingContent(
    state: FindingUiState,
    blocks: Boolean,
    onIntent: (FindingIntent) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
) {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    val open = state.finding.dataOrNull
    Box(modifier.fillMaxSize()) {
        Column {
            val menu = TopBarAction(
                icon = AppIcon.Menu,
                label = stringResource(Res.string.shelf_finding_menu),
                onClick = { onIntent(FindingIntent.Open(FindingSheet.Menu)) },
            )
            TopBar(
                title = stringResource(Res.string.shelf_finding),
                back = TopBarBack(stringResource(Res.string.shelf_back)) { onIntent(FindingIntent.Back) },
                actions = listOfNotNull(menu.takeIf { open?.writtenAt != null }),
                subtitle = open?.let { stringResource(Res.string.shelf_study_named, format.written(it.study)) },
            )
            when (state.finding) {
                is ScreenState.Content -> Concluded(state.finding.data, state, format, onIntent)
                ScreenState.Loading -> if (blocks) VerseRowBlocks()
                // A finding is on the phone: its page never speaks of a connection, and is never empty.
                is ScreenState.Error, is ScreenState.Offline, ScreenState.Empty -> Unread(
                    stringResource(Res.string.shelf_finding_error),
                    state.problem,
                    onRetry = { onIntent(FindingIntent.Retry) },
                    onBack = { onIntent(FindingIntent.Back) },
                )
            }
        }
        if (open != null) FindingSheets(state, open, format, onIntent, reducedMotion)
    }
}

/** The field, its days, and the ayahs, as one scrolled page. */
@Composable
private fun Concluded(
    finding: OpenFinding,
    state: FindingUiState,
    format: AppFormatter,
    onIntent: (FindingIntent) -> Unit,
) {
    val families = rememberPageFontFamilies(state.fonts.values)
    val look = remember(state.fonts, families) { VerseLook(TextForm.Printed, state.fonts, families) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = Space.s16)) {
        ConcludedField(finding, state, format, onIntent)
        state.failed?.let { failed ->
            NotDone(failed.said(), state.failedBy) { onIntent(FindingIntent.TryAgain) }
        }
        val said = written(state, format)
        if (said != null) {
            WrittenLine(
                said,
                earlier = finding.earlier.size.takeIf { it > 0 }?.let { count ->
                    TextLink(pluralString(EarlierWordings, count, format.digits(count))) {
                        onIntent(FindingIntent.OpenWordings)
                    }
                },
            )
        }
        SectionHeader(
            stringResource(Res.string.shelf_rests_on),
            Modifier.padding(top = Space.s8),
            value = ayahsCounted(finding.ayahs.size, format).takeIf { finding.ayahs.isNotEmpty() },
        )
        finding.ayahs.forEach { resting ->
            val verse = resting.verse
            val key = verse.ayah.key
            ListVerse(
                verse,
                look,
                format,
                onClick = { onIntent(FindingIntent.OpenAyah(key)) },
                menu = TextLink(
                    stringResource(Res.string.shelf_verse_menu, format.reference(verse.surahName, key.ayah)),
                ) { onIntent(FindingIntent.Open(FindingSheet.Ayah(key))) },
                onWord = { onIntent(FindingIntent.Mean(key, it)) },
            )
        }
        Button(
            stringResource(Res.string.shelf_finding_add_ayah),
            { onIntent(FindingIntent.AddAyah) },
            Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter, vertical = Space.s12),
            kind = ButtonKind.Secondary,
            icon = AppIcon.Add,
        )
    }
}

/** The field. On a finding nothing of which is kept yet it is in use, with the keyboard up, as the page shows. */
@Composable
private fun ConcludedField(
    finding: OpenFinding,
    state: FindingUiState,
    format: AppFormatter,
    onIntent: (FindingIntent) -> Unit,
) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    // Asked for once: not again when the phone is turned or the page comes back from under another.
    var asked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!asked && finding.writtenAt == null) {
            focus.requestFocus()
            keyboard?.show()
        }
        asked = true
    }
    WordsField(
        text = state.text,
        limit = FindingWords.LIMIT,
        placeholder = stringResource(Res.string.shelf_finding_write),
        format = format,
        onTyped = { onIntent(FindingIntent.Typed(it)) },
        modifier = Modifier.padding(horizontal = Space.screenGutter).padding(top = Space.s8),
        focusRequester = focus,
        finding = true,
    )
}

/** «كُتبت ٢٨ ديسمبر ، عُدّلت أمس», and the first alone while it was not changed since, or was on the same day. */
@Composable
private fun written(state: FindingUiState, format: AppFormatter): String? {
    val written = state.written ?: return null
    val first = stringResource(Res.string.shelf_finding_written, keptDay(written, format))
    val changed = state.changed?.takeIf { it != written } ?: return first
    return format.parts(first, stringResource(Res.string.shelf_finding_changed, keptDay(changed, format)))
}

@Composable
private fun FindingFailure.said(): String = stringResource(
    when (this) {
        FindingFailure.Keep -> Res.string.shelf_finding_not_kept
        FindingFailure.Ayahs -> Res.string.shelf_finding_ayahs_not_kept
        FindingFailure.Delete -> Res.string.shelf_finding_not_deleted
    },
)

private val EarlierWordings = Plural(
    Res.string.shelf_wordings_zero,
    Res.string.shelf_wordings_one,
    Res.string.shelf_wordings_two,
    Res.string.shelf_wordings_few,
    Res.string.shelf_wordings_many,
    Res.string.shelf_wordings_other,
)

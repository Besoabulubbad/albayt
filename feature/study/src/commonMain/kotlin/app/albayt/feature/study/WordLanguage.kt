package app.albayt.feature.study

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.KnownRow
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.component.Tag
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.StudiedWord
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.written
import app.albayt.core.model.RootForms
import app.albayt.core.ui.Plural
import app.albayt.core.ui.pluralString
import app.albayt.core.ui.title
import app.albayt.feature.study.resources.Res
import app.albayt.feature.study.resources.study_forms_alone_four
import app.albayt.feature.study.resources.study_forms_alone_one
import app.albayt.feature.study.resources.study_forms_alone_three
import app.albayt.feature.study.resources.study_forms_alone_two
import app.albayt.feature.study.resources.study_from_language
import app.albayt.feature.study.resources.study_in_places_few
import app.albayt.feature.study.resources.study_in_places_many
import app.albayt.feature.study.resources.study_in_places_one
import app.albayt.feature.study.resources.study_in_places_other
import app.albayt.feature.study.resources.study_in_places_two
import app.albayt.feature.study.resources.study_in_places_zero
import app.albayt.feature.study.resources.study_language_form
import app.albayt.feature.study.resources.study_language_forms
import app.albayt.feature.study.resources.study_language_root
import app.albayt.feature.study.resources.study_no_root
import app.albayt.feature.study.resources.study_root_note
import app.albayt.feature.study.resources.study_root_note_kept
import app.albayt.feature.study.resources.study_root_note_write
import app.albayt.feature.study.resources.study_root_written
import org.jetbrains.compose.resources.stringResource

/**
 * «اللغة» (design v10 C4): what the app knows of the word from the language, under its level's name: its root, its
 * form, and how many forms the root has in the Quran. Nothing here is the text, and nothing is a meaning. Then what
 * the person wrote on the root ([note] is its first line), which every word of the root shows. A word with no root
 * says so, and has nothing to write on.
 */
@Composable
internal fun Language(
    studied: StudiedWord,
    note: String?,
    format: AppFormatter,
    onIntent: (WordStudyIntent) -> Unit,
    modifier: Modifier = Modifier,
) = Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Space.s16)) {
    val root = studied.root
    Box(Modifier.padding(start = Space.screenGutter, end = Space.screenGutter, bottom = Space.s6)) {
        Tag(stringResource(Res.string.study_from_language))
    }
    RowList {
        KnownRow(
            stringResource(Res.string.study_language_root),
            root?.root?.toList()?.joinToString(" ") ?: stringResource(Res.string.study_no_root),
        )
        Divider()
        KnownRow(stringResource(Res.string.study_language_form), studied.word.title())
        if (root != null) {
            Divider()
            KnownRow(stringResource(Res.string.study_language_forms), formsOf(root, format))
        }
    }
    if (root == null) return@Column
    SectionHeader(
        stringResource(Res.string.study_root_written),
        Modifier.padding(top = Space.s8, bottom = Space.s6),
    )
    RowList {
        ListRow(
            title = stringResource(Res.string.study_root_note),
            subtitle = note?.let(format::written) ?: stringResource(Res.string.study_root_note_write),
            icon = AppIcon.Note,
            trailing = RowTrailing.Chevron,
            subtitleOnOneLine = note != null,
            onClick = { onIntent(WordStudyIntent.OpenRootNote) },
        )
    }
    BasicText(
        stringResource(Res.string.study_root_note_kept),
        style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted),
        modifier = Modifier.padding(horizontal = Space.s20, vertical = Space.s8),
    )
}

/** «أربع ، في ٩٩ موضعًا»: how many forms, in the words the board writes them in, and the places of them all. */
@Composable
private fun formsOf(root: RootForms, format: AppFormatter): String {
    val count = root.forms.size
    val said = Counted.getOrNull(count - 1)?.let { stringResource(it) } ?: format.digits(count)
    return format.parts(said, pluralString(InPlaces, root.places, format.digits(root.places)))
}

private val Counted = listOf(
    Res.string.study_forms_alone_one,
    Res.string.study_forms_alone_two,
    Res.string.study_forms_alone_three,
    Res.string.study_forms_alone_four,
)

private val InPlaces = Plural(
    Res.string.study_in_places_zero,
    Res.string.study_in_places_one,
    Res.string.study_in_places_two,
    Res.string.study_in_places_few,
    Res.string.study_in_places_many,
    Res.string.study_in_places_other,
)

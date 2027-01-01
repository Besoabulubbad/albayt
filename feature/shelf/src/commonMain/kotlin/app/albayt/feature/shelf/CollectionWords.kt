package app.albayt.feature.shelf

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.Chip
import app.albayt.core.designsystem.component.ListRow
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.RowListPart
import app.albayt.core.designsystem.component.RowTrailing
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.OpenCollection
import app.albayt.core.domain.StudyWordRow
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.written
import app.albayt.core.model.StudyWord
import app.albayt.core.ui.LockedRow
import app.albayt.core.ui.placesCounted
import app.albayt.core.ui.title
import app.albayt.feature.shelf.resources.Res
import app.albayt.feature.shelf.resources.shelf_no_words
import app.albayt.feature.shelf.resources.shelf_tie
import app.albayt.feature.shelf.resources.shelf_tied
import app.albayt.feature.shelf.resources.shelf_verse_menu
import app.albayt.feature.shelf.resources.shelf_word_add
import app.albayt.feature.shelf.resources.shelf_word_finished
import app.albayt.feature.shelf.resources.shelf_word_locked
import app.albayt.feature.shelf.resources.shelf_word_stopped
import org.jetbrains.compose.resources.stringResource

/**
 * «الكلمات» (design v10 Q9): the words and the searches the study gathers from, in the person's own order, each with a
 * ⋮ that moves it or takes it out; the way to add one; and the studies this one is tied to. While «دراسة» is [locked]
 * for this person (Q8L) a word has the lock and opens nothing.
 */
internal fun LazyListScope.words(
    open: OpenCollection,
    locked: Boolean,
    format: AppFormatter,
    onIntent: (CollectionIntent) -> Unit,
) {
    val last = open.words.lastIndex
    if (open.words.isEmpty()) {
        item(key = "no-words") {
            BasicText(
                stringResource(Res.string.shelf_no_words),
                style = AppTheme.text.body.copy(color = AppTheme.colors.textMuted),
                modifier = Modifier.padding(horizontal = Space.s20, vertical = Space.s12),
            )
        }
    }
    itemsIndexed(open.words, { _, row -> "word:${row.word.code}" }, { _, _ -> "word" }) { index, row ->
        RowListPart(first = index == 0, last = index == last) {
            val title = row.word.title()
            val search = row.word is StudyWord.Search
            val shut = locked && !search
            ListRow(
                title = title,
                subtitle = if (shut) stringResource(Res.string.shelf_word_locked) else walked(row, format),
                icon = when {
                    search -> AppIcon.SearchOptions
                    shut -> AppIcon.Locked
                    else -> AppIcon.Word
                },
                trailing = RowTrailing.Action(AppIcon.Menu, stringResource(Res.string.shelf_verse_menu, title)) {
                    onIntent(CollectionIntent.Arrange(StudyArranging.OpenWordMenu(row.word)))
                },
                strongTitle = true,
                onClick = { onIntent(CollectionIntent.OpenWord(row)) }.takeUnless { shut },
            )
        }
    }
    item(key = "add") { AddWord(locked, onIntent) }
    // With no other study there is nothing to tie this one to.
    if (open.otherNames.isNotEmpty()) item(key = "tied") { Tied(open, format, onIntent) }
}

/** «أضف كلمة أو بحثًا», which leads through the study's own search, and so is locked with it. */
@Composable
private fun AddWord(locked: Boolean, onIntent: (CollectionIntent) -> Unit) {
    val title = stringResource(Res.string.shelf_word_add)
    val room = Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter, vertical = Space.s8)
    if (locked) {
        Box(room) { RowList(inSheet = true) { LockedRow(title, AppIcon.Add) } }
    } else {
        Button(title, { onIntent(CollectionIntent.AddWord) }, room, kind = ButtonKind.Secondary, icon = AppIcon.Add)
    }
}

/** «دراسات متصلة»: the studies tied to this one as chips, each opening its page, and the chip that ties another. */
@Composable
private fun Tied(open: OpenCollection, format: AppFormatter, onIntent: (CollectionIntent) -> Unit) {
    SectionHeader(
        stringResource(Res.string.shelf_tied),
        Modifier.padding(top = Space.s8, bottom = Space.s6),
    )
    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = Space.screenGutter),
        horizontalArrangement = Arrangement.spacedBy(Space.s6),
    ) {
        open.tied.forEach { study ->
            Chip(
                format.written(study.name),
                selected = false,
                onClick = { onIntent(CollectionIntent.OpenTied(study.id)) },
                action = true,
            )
        }
        Chip(
            stringResource(Res.string.shelf_tie),
            selected = false,
            onClick = { onIntent(CollectionIntent.Arrange(StudyArranging.AskTie)) },
            icon = AppIcon.Add,
            action = true,
        )
    }
}

/** «٨٣ موضعًا ، توقفت عند ١٢», «١٢ موضعًا ، بلغت آخرها», and the places alone of a word nobody has walked. */
@Composable
private fun walked(row: StudyWordRow, format: AppFormatter): String {
    val stopped = row.stoppedAt
    return format.parts(
        listOfNotNull(
            placesCounted(row.places, format),
            when {
                stopped == null -> null
                row.finished -> stringResource(Res.string.shelf_word_finished)
                else -> stringResource(Res.string.shelf_word_stopped, format.digits(stopped))
            },
        ),
    )
}

package app.albayt.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.component.Chip
import app.albayt.core.designsystem.component.ModalSheet
import app.albayt.core.designsystem.component.lastOf
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.localization.AppFormatter
import app.albayt.core.model.AyahKey
import app.albayt.core.model.StudySection
import app.albayt.core.ui.resources.Res
import app.albayt.core.ui.resources.study_in_section
import app.albayt.core.ui.resources.study_no_section
import app.albayt.core.ui.resources.study_section
import app.albayt.core.ui.resources.study_section_add
import app.albayt.core.ui.resources.study_section_name
import app.albayt.core.ui.resources.study_section_named
import app.albayt.core.ui.resources.study_section_new
import app.albayt.core.ui.resources.study_section_save
import app.albayt.core.ui.resources.study_section_taken
import org.jetbrains.compose.resources.stringResource

/** What is done with the chips of a study's sections ([SectionChips]). */
sealed interface SectionPressed {
    /** A section: the ayah goes into it, or comes out of it. */
    data class In(val sectionId: String, val filed: Boolean) : SectionPressed

    /** «بلا قسم»: the ayah comes out of every section of the study, and stays in the study. */
    data object None : SectionPressed

    /** «قسم», with a plus: a new one, with the ayah in it. */
    data object New : SectionPressed
}

/**
 * The [sections] of one study as chips (design v10 C5, Q3d), for the ayah [key]: those it stands in are filled, and it
 * may stand in several. With [none], «بلا قسم» follows them, filled while it stands in none; with [adds], the chip
 * that makes a new one.
 */
@Composable
fun SectionChips(
    sections: List<StudySection>,
    key: AyahKey,
    onPressed: (SectionPressed) -> Unit,
    modifier: Modifier = Modifier,
    none: Boolean = false,
    adds: Boolean = false,
) = FlowRow(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.s6)) {
    sections.forEach { section ->
        val filed = key in section.ayahs
        Chip(section.name, selected = filed, onClick = { onPressed(SectionPressed.In(section.id, !filed)) })
    }
    if (none) {
        Chip(
            stringResource(Res.string.study_no_section),
            selected = sections.none { key in it.ayahs },
            onClick = { onPressed(SectionPressed.None) },
        )
    }
    if (adds) {
        Chip(
            stringResource(Res.string.study_section),
            selected = false,
            onClick = { onPressed(SectionPressed.New) },
            icon = AppIcon.Add,
            action = true,
        )
    }
}

/** «في قسم «أقام الصلاة»», or the names of the several it stands in; null for an ayah in none. */
@Composable
fun inSections(names: List<String>, format: AppFormatter): String? {
    if (names.isEmpty()) return null
    val named = names.map { stringResource(Res.string.study_section_named, it) }
    return stringResource(Res.string.study_in_section, format.parts(named))
}

/** What is done in the sheet that asks for a section's name. */
sealed interface SectionNaming {
    data class Typed(val text: String) : SectionNaming
    data object Done : SectionNaming
    data object Closed : SectionNaming
}

/**
 * The sheet that asks for a section's name, for a new one («قسم جديد») and, with [renames], for one renamed («أعد
 * التسمية»). Its rules are a study's: [name] is null while nothing is asked, and no two sections of one study share
 * a name.
 */
@Composable
fun SectionNameSheet(
    name: StudyName?,
    format: AppFormatter,
    onNaming: (SectionNaming) -> Unit,
    reducedMotion: Boolean,
    renames: String? = null,
) {
    val shown = lastOf(name)
    val head = lastOf(name?.let { renames ?: stringResource(Res.string.study_section_new) }).orEmpty()
    val save = if (renames == null) Res.string.study_section_add else Res.string.study_section_save
    val button = lastOf(name?.let { stringResource(save) }).orEmpty()
    ModalSheet(
        visible = name != null,
        onDismiss = { onNaming(SectionNaming.Closed) },
        reducedMotion = reducedMotion,
        actions = { NameButton(button, shown) { onNaming(SectionNaming.Done) } },
    ) {
        if (shown != null) {
            NameAsking(
                shown,
                asking = name != null,
                NameWords(
                    head,
                    stringResource(Res.string.study_section_name),
                    stringResource(Res.string.study_section_taken),
                ),
                format,
                onTyped = { onNaming(SectionNaming.Typed(it)) },
                onDone = { onNaming(SectionNaming.Done) },
            )
        }
    }
}

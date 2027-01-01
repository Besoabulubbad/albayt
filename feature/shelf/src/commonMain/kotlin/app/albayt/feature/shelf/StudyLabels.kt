package app.albayt.feature.shelf

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.albayt.core.domain.FoundAyah
import app.albayt.core.domain.OpenCollection
import app.albayt.core.domain.OpenFinding
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.LocalAppLanguage
import app.albayt.core.ui.verseQuote
import app.albayt.feature.shelf.resources.Res
import app.albayt.feature.shelf.resources.shelf_no_section
import app.albayt.feature.shelf.resources.shelf_part_ayahs
import app.albayt.feature.shelf.resources.shelf_part_findings
import app.albayt.feature.shelf.resources.shelf_share_ref
import org.jetbrains.compose.resources.stringResource

/**
 * The words the app puts around a study as it leaves the phone as text, in the language of the app: everything else in
 * it is the person's own, or the Quran's.
 */
internal class StudyLabels(
    val ayahs: String,
    val findings: String,
    val noSection: String,
    val reference: (FoundAyah) -> String,
)

@Composable
internal fun studyLabels(): StudyLabels {
    val language = LocalAppLanguage.current
    val format = remember(language) { AppFormatter(language) }
    val reference = stringResource(Res.string.shelf_share_ref)
    return StudyLabels(
        ayahs = stringResource(Res.string.shelf_part_ayahs),
        findings = stringResource(Res.string.shelf_part_findings),
        noSection = stringResource(Res.string.shelf_no_section),
        reference = {
            reference.replace("%1\$s", format.surah(it.surahName)).replace("%2\$s", format.digits(it.ayah.key.ayah))
        },
    )
}

/**
 * «انسخ» of a finding: its [words], then each ayah it rests on, whole, with where it is. Each part stands apart from
 * the next by an empty line.
 */
internal fun findingText(words: String, ayahs: List<FoundAyah>, labels: StudyLabels): String =
    (listOf(words).filter(String::isNotBlank) + ayahs.map { it.quoted(labels) }).joinToString(APART)

/**
 * «صدّر نصًّا»: the study as plain text, for the phone's own sheet. Its name, and the question it asks; what the person
 * concluded, each with the ayahs it rests on; then the study's ayahs under their sections, in the page's own order.
 * Every ayah is whole, with where it is.
 */
internal fun studyText(study: OpenCollection, findings: List<OpenFinding>, labels: StudyLabels): String {
    val concluded = findings.map { one -> findingText(one.words, one.ayahs.map { it.verse }, labels) }
    val gathered = study.groups.filter { it.verses.isNotEmpty() }.flatMap { group ->
        val head = group.section?.name ?: if (study.sections.isEmpty()) labels.ayahs else labels.noSection
        listOf(head) + group.verses.map { it.quoted(labels) }
    }
    return buildList {
        add(listOfNotNull(study.name, study.question).joinToString("\n"))
        if (concluded.isNotEmpty()) add(labels.findings)
        addAll(concluded)
        addAll(gathered)
    }.joinToString(APART)
}

private fun FoundAyah.quoted(labels: StudyLabels) = verseQuote(listOf(ayah), labels.reference(this))

private const val APART = "\n\n"

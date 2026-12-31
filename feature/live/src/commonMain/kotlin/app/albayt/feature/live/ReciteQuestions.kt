package app.albayt.feature.live

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.AskedRow
import app.albayt.core.designsystem.component.Chip
import app.albayt.core.designsystem.component.Divider
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.LiveAct
import app.albayt.core.designsystem.component.RowList
import app.albayt.core.designsystem.component.SectionHeader
import app.albayt.core.designsystem.component.ShownCard
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.live.SubjectId
import app.albayt.core.localization.AppFormatter
import app.albayt.feature.live.resources.Res
import app.albayt.feature.live.resources.recite_asked_list
import app.albayt.feature.live.resources.recite_asked_next
import app.albayt.feature.live.resources.recite_asked_shown
import app.albayt.feature.live.resources.recite_asked_was_shown
import app.albayt.feature.live.resources.recite_questions
import app.albayt.feature.live.resources.recite_questions_all
import app.albayt.feature.live.resources.recite_questions_help
import app.albayt.feature.live.resources.recite_questions_none
import app.albayt.feature.live.resources.recite_questions_none_text
import app.albayt.feature.live.resources.recite_questions_order
import app.albayt.feature.live.resources.recite_subject_count
import org.jetbrains.compose.resources.stringResource

/**
 * «الأسئلة» (S6), in a break: every ayah the listeners asked about, the most asked first, each with how many asked and
 * under what, and a check once it was shown. The chips look at one subject alone. A press on an ayah shows it to the
 * listeners and opens its page (S6b, [AnsweringCard]). Nobody who asked is named: the page is not told.
 */
@Composable
internal fun QuestionsPage(
    questions: Questions,
    subject: SubjectId?,
    enabled: Boolean,
    format: AppFormatter,
    onIntent: (ReciteIntent) -> Unit,
    modifier: Modifier = Modifier,
) = Column(
    modifier.fillMaxSize().background(AppTheme.colors.bg).verticalScroll(rememberScrollState())
        .padding(top = Space.s8, bottom = Space.s14),
    verticalArrangement = Arrangement.spacedBy(Space.s8),
) {
    if (questions.ayahs.isEmpty()) {
        SectionHeader(stringResource(Res.string.recite_questions))
        EmptyState(
            title = stringResource(Res.string.recite_questions_none),
            body = stringResource(Res.string.recite_questions_none_text),
            action = null,
            onAction = { },
        )
        return@Column
    }
    SectionHeader(
        stringResource(Res.string.recite_questions),
        value = stringResource(Res.string.recite_questions_order),
    )
    // A subject nobody asks under any more has no chip to leave it by: the list is then all of them.
    val under = subject?.takeIf { chosen -> questions.subjects.any { it.subject.id == chosen } }
    Subjects(questions, under, format, onIntent)
    RowList {
        questions.under(under).forEachIndexed { index, asked ->
            if (index > 0) Divider()
            val place = placeWords(asked.place, format)
            val count = under?.let(asked::under) ?: asked.count
            AskedRow(
                number = format.digits(asked.ayah.ayah),
                place = place,
                asked = subjectsLine(asked.subjects, format),
                count = format.number(count),
                said = listOfNotNull(
                    place,
                    questionsSaid(asked.count, format),
                    subjectsLine(asked.subjects, format),
                    if (asked.wasShown) stringResource(Res.string.recite_asked_was_shown) else null,
                ).let(format::parts),
                done = asked.wasShown,
                onClick = { onIntent(ReciteIntent.Answer(asked.ayah)) }.takeIf { enabled },
            )
        }
    }
    BasicText(
        stringResource(Res.string.recite_questions_help),
        style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted),
        modifier = Modifier.padding(horizontal = Space.s20),
    )
}

/** The chips over the list, one chosen: all of them, and each subject somebody asked under, with how many. */
@Composable
private fun Subjects(
    questions: Questions,
    chosen: SubjectId?,
    format: AppFormatter,
    onIntent: (ReciteIntent) -> Unit,
) = Row(
    Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = Space.screenGutter).selectableGroup(),
    horizontalArrangement = Arrangement.spacedBy(Space.s6),
) {
    Chip(
        stringResource(Res.string.recite_questions_all, format.number(questions.count)),
        selected = chosen == null,
        onClick = { onIntent(ReciteIntent.Under(null)) },
    )
    questions.subjects.forEach { asked ->
        Chip(
            subjectWords(asked, format),
            selected = chosen == asked.subject.id,
            onClick = { onIntent(ReciteIntent.Under(asked.subject.id)) },
        )
    }
}

/**
 * Over the foot while an ayah of the questions is shown (S6b): which, what was asked of it, the way back to the list,
 * and the next ayah of it that has not been shown.
 */
@Composable
internal fun AnsweringCard(
    asked: AskedAyah,
    questions: Questions,
    subject: SubjectId?,
    enabled: Boolean,
    short: Boolean,
    format: AppFormatter,
    onIntent: (ReciteIntent) -> Unit,
) {
    val title = stringResource(Res.string.recite_asked_shown, placeWords(asked.place, format))
    val subjects = subjectsLine(asked.subjects, format)
    val next = questions.next(subject)?.takeIf { it.ayah != asked.ayah }
    ShownCard(
        title = title,
        asked = subjects,
        count = format.number(asked.count),
        said = format.parts(title, questionsSaid(asked.count, format), subjects),
        back = LiveAct(
            stringResource(Res.string.recite_asked_list),
            { onIntent(ReciteIntent.GoTo(BreakPlace.Questions)) },
            AppIcon.Index,
        ),
        next = next?.let {
            // In the same surah the ayah's number is enough.
            val here = it.ayah.surah == asked.ayah.surah
            val at = if (here) format.digits(it.ayah.ayah) else placeWords(it.place, format)
            LiveAct(stringResource(Res.string.recite_asked_next, at), { onIntent(ReciteIntent.Answer(it.ayah)) })
        },
        enabled = enabled,
        short = short,
    )
}

/** «شرح كلمات ٩ ، تأويل ٨». */
@Composable
private fun subjectsLine(subjects: List<SubjectCount>, format: AppFormatter): String =
    subjects.map { subjectWords(it, format) }.let(format::parts)

@Composable
private fun subjectWords(asked: SubjectCount, format: AppFormatter): String =
    stringResource(Res.string.recite_subject_count, format.subject(asked.subject.name), format.number(asked.count))

package app.albayt.feature.study

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.component.AroundChoice
import app.albayt.core.designsystem.component.EmptyState
import app.albayt.core.designsystem.component.PageFontFamilies
import app.albayt.core.designsystem.component.ResultRow
import app.albayt.core.designsystem.component.ResultVerse
import app.albayt.core.designsystem.component.StudyAyah
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.domain.FoundAyah
import app.albayt.core.localization.AppFormatter
import app.albayt.core.model.PageFont
import app.albayt.core.model.TextForm
import app.albayt.core.ui.ProblemButton
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.problem
import app.albayt.core.ui.words
import app.albayt.feature.study.resources.Res
import app.albayt.feature.study.resources.study_around
import app.albayt.feature.study.resources.study_around_none
import app.albayt.feature.study.resources.study_around_one
import app.albayt.feature.study.resources.study_around_two
import app.albayt.feature.study.resources.study_page
import app.albayt.feature.study.resources.study_surah_number
import org.jetbrains.compose.resources.stringResource

/** The most ayahs that stand on each side of a place. */
internal const val MOST_AROUND = 2

/** What the next press on «السياق» shows: one ayah on each side, two, none, and one again. */
internal fun nextAround(now: Int): Int = if (now == MOST_AROUND) 0 else now + 1

/** «السياق» with [each] ayahs on each side; [saysNone], it also says when there are none (C5). */
@Composable
internal fun aroundChoice(each: Int, saysNone: Boolean, onClick: () -> Unit) = AroundChoice(
    label = stringResource(Res.string.study_around),
    shown = each > 0,
    line = when {
        each == 1 -> stringResource(Res.string.study_around_one)
        each > 1 -> stringResource(Res.string.study_around_two)
        saysNone -> stringResource(Res.string.study_around_none)
        else -> null
    },
    onClick = onClick,
)

/** An ayah in its printed shape, in the font of its page, with its light; heard with where it is before its words. */
@Composable
internal fun studyAyah(found: FoundAyah, fonts: Map<Int, PageFont>, format: AppFormatter): StudyAyah {
    val ayah = found.ayah
    val font = fonts[ayah.page] ?: PageFont.Fallback
    val name = format.reference(found.surahName, ayah.key.ayah)
    return remember(found, font, name) {
        StudyAyah(
            verse = ResultVerse.Printed(ayah.words, found.highlighted, ayah.page, font),
            name = name,
            spoken = found.marked.words.joinToString(" "),
        )
    }
}

/** «السورة ٢ ، البقرة ٤٣ ، الصفحة ٧»: where an ayah is, as a result of the search says it. */
@Composable
internal fun placeLine(found: FoundAyah, format: AppFormatter): String = format.parts(
    stringResource(Res.string.study_surah_number, format.digits(found.ayah.key.surah)),
    format.reference(found.surahName, found.ayah.key.ayah),
    stringResource(Res.string.study_page, format.digits(found.ayah.page)),
)

/** What could not be opened ([title]), then why and what the person can do, then the one button (the board's U5). */
@Composable
internal fun Trouble(title: String, state: ScreenState<*>, problem: Problem?, onRetry: () -> Unit, onBack: () -> Unit) {
    // A state that names no cause is something the app did not expect.
    val words = (problem ?: state.problem() ?: Problem.of(Cause.Unexpected)).words()
    EmptyState(
        modifier = Modifier.padding(horizontal = Space.screenGutter),
        title = title,
        body = words?.body,
        action = words?.action(ProblemButton.Retry, ProblemButton.Back),
        onAction = { if (words?.button == ProblemButton.Back) onBack() else onRetry() },
    )
}

/**
 * An ayah in a list of «دراسة», drawn as a result of the search is, in the [form] the person chose (ADR 0050), with
 * its matches lit; [place] says where it is. A press opens the Mushaf at it.
 */
@Composable
internal fun VerseLine(
    found: FoundAyah,
    form: TextForm,
    pageFonts: Map<Int, PageFont>,
    fonts: PageFontFamilies,
    place: String,
    onClick: () -> Unit,
) {
    val ayah = found.ayah
    ResultRow(
        verse = when (form) {
            TextForm.Bare -> ResultVerse.Text(found.bare.words, found.bare.lit)
            TextForm.Marked -> ResultVerse.Text(found.marked.words, found.marked.lit)
            TextForm.Printed -> {
                val font = pageFonts[ayah.page] ?: PageFont.Fallback
                ResultVerse.Printed(ayah.words, found.highlighted, ayah.page, font)
            }
        },
        place = place,
        spoken = remember(found) { found.marked.words.joinToString(" ") },
        onClick = onClick,
        fonts = fonts,
    )
}

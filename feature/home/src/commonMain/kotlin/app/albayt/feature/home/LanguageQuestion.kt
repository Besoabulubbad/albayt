package app.albayt.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.Button
import app.albayt.core.designsystem.component.ButtonKind
import app.albayt.core.designsystem.component.MarkHead
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.localization.AppLanguage
import app.albayt.feature.home.resources.Res
import app.albayt.feature.home.resources.language_app
import app.albayt.feature.home.resources.language_app_in_english
import app.albayt.feature.home.resources.language_arabic
import app.albayt.feature.home.resources.language_english
import app.albayt.feature.home.resources.language_note
import app.albayt.feature.home.resources.language_note_in_english
import app.albayt.feature.home.resources.language_title
import app.albayt.feature.home.resources.language_title_in_english
import org.jetbrains.compose.resources.stringResource

/**
 * The first thing the app asks, at its first use on a phone (the owner, 31 December 2026: "main language of the app is
 * Arabic, and we should ask users first use which language they prefer"): the mark, the question, and a button for each
 * language. One press answers and opens the app.
 *
 * - **It is in both languages,** since nobody knows yet which of them is read: each line has its English under it, and
 *   each button is in its own language. The page itself is laid out in Arabic, the main one.
 * - **«العربية» is first and is the page's one main action.**
 * - **On a phone on its side the two stand beside each other,** so that both are seen without scrolling.
 * - **The Quran is Arabic in both,** and the note says so.
 */
@Composable
fun LanguageQuestion(onChoose: (AppLanguage) -> Unit, modifier: Modifier = Modifier) {
    val text = AppTheme.text
    val colors = AppTheme.colors
    BoxWithConstraints(modifier.fillMaxSize().background(colors.bg), contentAlignment = Alignment.Center) {
        val sideBySide = maxWidth > maxHeight
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.screenGutter, vertical = Space.s24),
            verticalArrangement = Arrangement.spacedBy(Space.s24),
        ) {
            MarkHead(stringResource(Res.string.language_app), stringResource(Res.string.language_app_in_english))
            Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { heading() }) {
                val question = text.title.copy(
                    color = colors.text,
                    textAlign = TextAlign.Center,
                    textDirection = TextDirection.Content,
                )
                BasicText(stringResource(Res.string.language_title), Modifier.fillMaxWidth(), question)
                BasicText(stringResource(Res.string.language_title_in_english), Modifier.fillMaxWidth(), question)
            }
            Answers(sideBySide, onChoose)
            Column(verticalArrangement = Arrangement.spacedBy(Space.s4)) {
                val note = text.meta.copy(
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                    textDirection = TextDirection.Content,
                )
                BasicText(stringResource(Res.string.language_note), Modifier.fillMaxWidth(), note)
                BasicText(stringResource(Res.string.language_note_in_english), Modifier.fillMaxWidth(), note)
            }
        }
    }
}

@Composable
private fun Answers(sideBySide: Boolean, onChoose: (AppLanguage) -> Unit) {
    val arabic: @Composable (Modifier) -> Unit = {
        Button(stringResource(Res.string.language_arabic), { onChoose(AppLanguage.Arabic) }, it)
    }
    val english: @Composable (Modifier) -> Unit = {
        val name = stringResource(Res.string.language_english)
        Button(name, { onChoose(AppLanguage.English) }, it, kind = ButtonKind.Secondary)
    }
    if (sideBySide) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s8)) {
            arabic(Modifier.weight(1f))
            english(Modifier.weight(1f))
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(Space.s8)) {
            arabic(Modifier.fillMaxWidth())
            english(Modifier.fillMaxWidth())
        }
    }
}

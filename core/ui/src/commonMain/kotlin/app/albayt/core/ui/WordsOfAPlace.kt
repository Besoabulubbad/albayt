package app.albayt.core.ui

import androidx.compose.runtime.Composable
import app.albayt.core.ui.resources.Res
import app.albayt.core.ui.resources.place_words_hizb
import app.albayt.core.ui.resources.place_words_juz
import app.albayt.core.ui.resources.place_words_page
import app.albayt.core.ui.resources.place_words_surah
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The words that name a page, a juz, a hizb and a surah in what a person types (docs/specs/search-rules.md, section 8),
 * each in every form that is taken, handed to [of] in that order. A place is read by the same words wherever one is
 * typed: in the search, and where a live is taken to an ayah. No feature knows another, so what they share is here.
 */
@Composable
fun <T> wordsOfAPlace(of: (page: Set<String>, juz: Set<String>, hizb: Set<String>, surah: Set<String>) -> T): T = of(
    formsOf(Res.string.place_words_page),
    formsOf(Res.string.place_words_juz),
    formsOf(Res.string.place_words_hizb),
    formsOf(Res.string.place_words_surah),
)

@Composable
private fun formsOf(words: StringResource): Set<String> =
    stringResource(words).split(' ').filter { it.isNotBlank() }.toSet()

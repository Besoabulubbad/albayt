package app.albayt.feature.study

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.albayt.core.domain.AyahByName
import app.albayt.core.domain.PlaceWords
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.PageMeta
import app.albayt.core.navigation.StudyAlikeKey
import app.albayt.core.navigation.StudyAyahKey
import app.albayt.core.navigation.StudyBesideKey
import app.albayt.core.navigation.StudyCompareKey
import app.albayt.core.navigation.StudyFoundKey
import app.albayt.core.navigation.StudySearchKey
import app.albayt.core.navigation.StudySearchStartKey
import app.albayt.core.navigation.StudyWalkKey
import app.albayt.core.navigation.StudyWordKey
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module

/**
 * The pages of «دراسة» (ADR 0069, ADR 0070, ADR 0072): one ayah, one word with what stands beside it, a word's places
 * one at a time, two words compared, the ayahs alike, and the advanced search. The page of an ayah fills the
 * width of the screen, since on a wide one it stands in two halves.
 */
fun EntryProviderScope<NavKey>.studyEntries(navigator: Navigator) {
    entry<StudyAyahKey>(metadata = PageMeta.fillsWidth) { key -> AyahStudyRoute(key, navigator) }
    entry<StudyWordKey> { key -> WordStudyRoute(key.word, navigator) }
    entry<StudyWalkKey> { key -> WalkRoute(key, navigator) }
    entry<StudyBesideKey> { key -> BesideRoute(key, navigator) }
    entry<StudyAlikeKey> { AlikeRoute(navigator) }
    entry<StudyCompareKey> { key -> CompareRoute(key.search, navigator) }
    entry<StudySearchStartKey> { SearchStartRoute(navigator) }
    entry<StudySearchKey> { key -> ConditionsRoute(key.search, navigator) }
    entry<StudyFoundKey> { key -> FoundRoute(key.search, navigator) }
}

/** Koin module: the pages' ViewModels, each keyed by what it opens. */
val studyModule: Module = module {
    viewModel { (key: StudyAyahKey) -> AyahStudyViewModel(key, get(), get(), get(), get(), get(), get(), get()) }
    viewModel { (word: String) -> WordStudyViewModel(word, get(), get(), get(), get(), get()) }
    viewModel { (key: StudyWalkKey) -> WalkViewModel(key, get(), get(), get(), get(), get(), get()) }
    viewModel { (key: StudyBesideKey) -> BesideViewModel(key, get(), get()) }
    viewModel { AlikeViewModel(get(), get(), get()) }
    viewModel { (search: String?) -> CompareViewModel(search, get(), get(), get(), get(), get()) }
    viewModel { SearchStartViewModel(get(), get()) }
    viewModel { (search: String?, words: PlaceWords) ->
        // The app's own words for a page, a juz, a hizb and a surah come with the page, for «من آية إلى آية».
        ConditionsViewModel(search, get(), get<AyahByName> { parametersOf(words) }, get())
    }
    viewModel { (key: StudyFoundKey) -> FoundViewModel(key.search, get(), get(), get(), get(), get(), get()) }
}

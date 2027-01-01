package app.albayt.feature.study

import androidx.compose.runtime.Composable
import app.albayt.core.domain.LooserBy
import app.albayt.core.localization.AppFormatter
import app.albayt.core.model.AyahKey
import app.albayt.core.model.SearchArea
import app.albayt.core.model.SoughtWord
import app.albayt.core.model.StudySearch
import app.albayt.core.model.WordStanding
import app.albayt.core.model.WordTie
import app.albayt.core.model.WordWay
import app.albayt.core.ui.Ayahs
import app.albayt.core.ui.pluralString
import app.albayt.feature.study.resources.Res
import app.albayt.feature.study.resources.search_area_ayahs
import app.albayt.feature.study.resources.search_area_hizb
import app.albayt.feature.study.resources.search_area_juz
import app.albayt.feature.study.resources.search_area_surah
import app.albayt.feature.study.resources.search_area_whole
import app.albayt.feature.study.resources.search_in
import app.albayt.feature.study.resources.search_in_whole
import app.albayt.feature.study.resources.search_looser_standing
import app.albayt.feature.study.resources.search_looser_tie
import app.albayt.feature.study.resources.search_looser_whole
import app.albayt.feature.study.resources.search_looser_without
import app.albayt.feature.study.resources.search_looser_word
import app.albayt.feature.study.resources.search_said_after
import app.albayt.feature.study.resources.search_said_drawn
import app.albayt.feature.study.resources.search_said_either
import app.albayt.feature.study.resources.search_said_first
import app.albayt.feature.study.resources.search_said_forms
import app.albayt.feature.study.resources.search_said_last
import app.albayt.feature.study.resources.search_said_marked
import app.albayt.feature.study.resources.search_said_near
import app.albayt.feature.study.resources.search_said_next
import app.albayt.feature.study.resources.search_said_root
import app.albayt.feature.study.resources.search_said_same
import app.albayt.feature.study.resources.search_said_typed
import app.albayt.feature.study.resources.search_said_without
import app.albayt.feature.study.resources.search_standing_any
import app.albayt.feature.study.resources.search_standing_first
import app.albayt.feature.study.resources.search_standing_last
import app.albayt.feature.study.resources.search_tie_after
import app.albayt.feature.study.resources.search_tie_either
import app.albayt.feature.study.resources.search_tie_near
import app.albayt.feature.study.resources.search_tie_next
import app.albayt.feature.study.resources.search_tie_same
import app.albayt.feature.study.resources.search_way_drawn
import app.albayt.feature.study.resources.search_way_forms
import app.albayt.feature.study.resources.search_way_marked
import app.albayt.feature.study.resources.search_way_root
import app.albayt.feature.study.resources.search_way_typed
import org.jetbrains.compose.resources.stringResource

/** «بأي صورة» as its row and its sheet write it. */
@Composable
internal fun WordWay.label(): String = stringResource(
    when (this) {
        WordWay.AsTyped -> Res.string.search_way_typed
        WordWay.Marked -> Res.string.search_way_marked
        WordWay.AsDrawn -> Res.string.search_way_drawn
        WordWay.AllForms -> Res.string.search_way_forms
        WordWay.Root -> Res.string.search_way_root
    },
)

/** «صلتها بالأولى». */
@Composable
internal fun WordTie.label(): String = stringResource(
    when (this) {
        WordTie.SameAyah -> Res.string.search_tie_same
        WordTie.RightAfter -> Res.string.search_tie_after
        WordTie.Near -> Res.string.search_tie_near
        WordTie.NextAyah -> Res.string.search_tie_next
        WordTie.Either -> Res.string.search_tie_either
    },
)

/** «موضعها في الآية». */
@Composable
internal fun WordStanding.label(): String = stringResource(
    when (this) {
        WordStanding.Anywhere -> Res.string.search_standing_any
        WordStanding.First -> Res.string.search_standing_first
        WordStanding.Last -> Res.string.search_standing_last
    },
)

/** «أين»: «كل القرآن»، «سورة البقرة»، «٣ سور»، «الجزء ٣»، «من البقرة ٢٥٥ إلى آل عمران ٧». [names] are the surahs'. */
@Composable
internal fun SearchArea.label(names: Map<Int, String>, format: AppFormatter): String = when (this) {
    SearchArea.WholeQuran -> stringResource(Res.string.search_area_whole)
    is SearchArea.Surahs -> numbers.singleOrNull()
        ?.let { stringResource(Res.string.search_area_surah, format.surah(names[it].orEmpty())) }
        ?: pluralString(Surahs, numbers.size, format.digits(numbers.size))
    is SearchArea.Juz -> stringResource(Res.string.search_area_juz, format.digits(number))
    is SearchArea.Hizb -> stringResource(Res.string.search_area_hizb, format.digits(number))
    is SearchArea.Ayahs ->
        stringResource(Res.string.search_area_ayahs, named(from, names, format), named(to, names, format))
}

internal fun named(key: AyahKey, names: Map<Int, String>, format: AppFormatter): String =
    format.reference(names[key.surah].orEmpty(), key.ayah)

/** A word as a search says it: «الصلاة بكل صيغها». */
@Composable
internal fun SoughtWord.said(): String = stringResource(
    when (way) {
        WordWay.AsTyped -> Res.string.search_said_typed
        WordWay.Marked -> Res.string.search_said_marked
        WordWay.AsDrawn -> Res.string.search_said_drawn
        WordWay.AllForms -> Res.string.search_said_forms
        WordWay.Root -> Res.string.search_said_root
    },
    text.trim(),
)

/**
 * The whole search in one line of words (design v10 Q7): «الصلاة بكل صيغها ، ومعها الزكاة بكل صيغها في الآية نفسها ،
 * في كل القرآن». Empty while its first word is.
 */
@Composable
internal fun StudySearch.inWords(names: Map<Int, String>, format: AppFormatter): String {
    val said = tidy
    if (said.first.isBlank) return ""
    val first = when (said.standing) {
        WordStanding.Anywhere -> said.first.said()
        WordStanding.First -> stringResource(Res.string.search_said_first, said.first.said())
        WordStanding.Last -> stringResource(Res.string.search_said_last, said.first.said())
    }
    val added = said.added.map { (word, tie) ->
        stringResource(
            when (tie) {
                WordTie.SameAyah -> Res.string.search_said_same
                WordTie.RightAfter -> Res.string.search_said_after
                WordTie.Near -> Res.string.search_said_near
                WordTie.NextAyah -> Res.string.search_said_next
                WordTie.Either -> Res.string.search_said_either
            },
            word.said(),
        )
    }
    val without = said.without?.let { stringResource(Res.string.search_said_without, it.said()) }
    return format.parts(listOf(first) + added + listOfNotNull(without) + said.area.saidIn(names, format))
}

/** «في كل القرآن»، «في سورة البقرة»، «في سورتين»; from an ayah to an ayah says its own «من». */
@Composable
private fun SearchArea.saidIn(names: Map<Int, String>, format: AppFormatter): String = when {
    this is SearchArea.Ayahs -> label(names, format)
    this is SearchArea.Surahs && numbers.size > 1 ->
        stringResource(Res.string.search_in, pluralString(InSurahs, numbers.size, format.digits(numbers.size)))
    this == SearchArea.WholeQuran -> stringResource(Res.string.search_in_whole)
    else -> stringResource(Res.string.search_in, label(names, format))
}

/** What was let go of, for a search that does find something: «في كل القرآن»، «الصلاة بجذرها كله». */
@Composable
internal fun LooserBy.label(): String = when (this) {
    is LooserBy.Way -> SoughtWord(text, way).said()
    is LooserBy.Tie -> stringResource(Res.string.search_looser_tie, text)
    is LooserBy.Word -> stringResource(Res.string.search_looser_word, text)
    LooserBy.Area -> stringResource(Res.string.search_looser_whole)
    LooserBy.Standing -> stringResource(Res.string.search_looser_standing)
    is LooserBy.Without -> stringResource(Res.string.search_looser_without, text)
}

/** «آية واحدة»، «آيتان»، «٢٦ آية». */
@Composable
internal fun ayahsCounted(count: Int, format: AppFormatter): String = pluralString(Ayahs, count, format.digits(count))

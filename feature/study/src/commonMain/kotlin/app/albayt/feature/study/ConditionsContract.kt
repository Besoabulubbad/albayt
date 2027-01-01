package app.albayt.feature.study

import app.albayt.core.common.Problem
import app.albayt.core.domain.WaysOfAWord
import app.albayt.core.model.AyahKey
import app.albayt.core.model.SearchArea
import app.albayt.core.model.SoughtWord
import app.albayt.core.model.StudySearch
import app.albayt.core.model.Surah
import app.albayt.core.model.WordStanding
import app.albayt.core.model.WordTie
import app.albayt.core.model.WordWay
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/** Which word of the search is meant: the first, one that was added, or the one whose ayahs are left out. */
sealed interface WordAt {
    data object First : WordAt
    data class Added(val index: Int) : WordAt
    data object Without : WordAt
}

/** The sheet of choices a row of Q7 opens. */
sealed interface ConditionSheet {
    /** «بأي صورة» of one word (Q7b). */
    data class Ways(val at: WordAt) : ConditionSheet

    /** «صلتها بالأولى» of an added word. */
    data class Tie(val index: Int) : ConditionSheet

    /** «أين», and the lists and the two fields it leads to. */
    data object Area : ConditionSheet
    data object Surahs : ConditionSheet
    data object Juz : ConditionSheet
    data object Hizb : ConditionSheet
    data object Ayahs : ConditionSheet
    data object Standing : ConditionSheet

    /** «دون كلمة»: its field with its own «بأي صورة». */
    data object Without : ConditionSheet
}

/** «من آية إلى آية» as it is typed, and the ayah each of the two names; null where it names none. */
data class TypedAyahs(
    val from: String = "",
    val to: String = "",
    val fromKey: AyahKey? = null,
    val toKey: AyahKey? = null,
)

/**
 * The conditions of an advanced search (design v10 Q7): the [search] as it stands, with the rows that are still empty;
 * how many ayahs it finds ([found]; null before a word is typed and until the first count); the open [sheet], with
 * the counts of each way of taking its word ([ways]; null until they are read) and the two [ayahs] being typed.
 */
data class ConditionsUiState(
    val search: StudySearch = StudySearch(SoughtWord("")),
    val found: Int? = null,
    val surahs: List<Surah> = emptyList(),
    val sheet: ConditionSheet? = null,
    val ways: WaysOfAWord? = null,
    val ayahs: TypedAyahs = TypedAyahs(),
    val problem: Problem? = null,
) : UiState {
    val surahNames: Map<Int, String> by lazy { surahs.associate { it.number to it.name } }

    /** The word at [at]; an empty one where the search leaves none out. */
    fun word(at: WordAt): SoughtWord = when (at) {
        WordAt.First -> search.first
        is WordAt.Added -> search.added.getOrNull(at.index)?.word ?: SoughtWord("")
        WordAt.Without -> search.without ?: SoughtWord("")
    }
}

sealed interface ConditionsIntent : UiIntent {
    data object Back : ConditionsIntent
    data object Retry : ConditionsIntent
    data class Type(val at: WordAt, val text: String) : ConditionsIntent
    data class Take(val at: WordAt, val way: WordWay) : ConditionsIntent

    /** The Mushaf's own writing of a word, pressed in place of what was typed: it is taken as it is drawn. */
    data class TakeDrawn(val at: WordAt, val letters: String) : ConditionsIntent
    data object AddWord : ConditionsIntent
    data class RemoveWord(val index: Int) : ConditionsIntent
    data class Tie(val index: Int, val tie: WordTie) : ConditionsIntent
    data class In(val area: SearchArea) : ConditionsIntent

    /** A surah of the list: it is added to those searched, or taken out of them. */
    data class TurnSurah(val number: Int) : ConditionsIntent
    data class TypeAyahs(val from: String, val to: String) : ConditionsIntent
    data object KeepAyahs : ConditionsIntent
    data class Stand(val standing: WordStanding) : ConditionsIntent

    /** A row's sheet opens, or the open one closes. */
    data class Sheet(val sheet: ConditionSheet?) : ConditionsIntent
    data object Show : ConditionsIntent

    /** «البحث البسيط», with the first word. */
    data object Simple : ConditionsIntent
}

sealed interface ConditionsEffect : UiEffect {
    data object Back : ConditionsEffect
    data class Navigate(val key: AppNavKey) : ConditionsEffect

    /** The simple search takes this page's place. */
    data class Simple(val word: String?) : ConditionsEffect
}

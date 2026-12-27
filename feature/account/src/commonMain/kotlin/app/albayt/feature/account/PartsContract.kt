package app.albayt.feature.account

import app.albayt.core.common.Problem
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.PartAccess
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.realtime.PartRow
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/** Whom a part of the app is open for, in the order its control draws them (O6): «مغلق», «لأشخاص», «للجميع». */
enum class OpenFor {
    Nobody,
    People,
    Everyone,
    ;

    /** What is asked of the service. «لأشخاص» names nobody: whoever is named already stays (`changePart`). */
    fun access(): PartAccess = when (this) {
        Nobody -> PartAccess.Closed
        People -> PartAccess.Chosen(emptySet())
        Everyone -> PartAccess.Everyone
    }

    companion object {
        fun of(access: PartAccess): OpenFor = when (access) {
            PartAccess.Closed -> Nobody
            is PartAccess.Chosen -> People
            PartAccess.Everyone -> Everyone
        }
    }
}

/** A part as «ما هو مفتوح» shows it, with how many [people] it is open for by name. */
data class PartShown(val part: AppPart, val to: OpenFor, val people: Int)

/**
 * The one question before a part is taken from those who have it, or those named for it are let go: [part] is as it
 * is shown, and would be open for [to]. [busy] once it was answered with yes; [failed] is why it could not be asked.
 */
data class PartQuestion(
    val part: PartShown,
    val to: OpenFor,
    val busy: Boolean = false,
    val failed: Problem? = null,
)

/**
 * «ما هو مفتوح» (design v10 O6).
 *
 * - [closed]: the page is not this person's to see, in the rules' own reason. Nothing else of it is drawn.
 * - [parts]: the parts this app has a name for, as the phone last knew them; empty while the service has not said.
 * - [question] is the sheet over the page; [said] is what became of the last change made without one.
 */
data class PartsUiState(
    val closed: HouseRefusal? = null,
    val fetching: Fetching = Fetching.Under,
    val parts: List<PartShown> = emptyList(),
    val question: PartQuestion? = null,
    val said: PartSaid? = null,
) : UiState

sealed interface PartsIntent : UiIntent {
    data object Back : PartsIntent

    /** The page came to the front, at first or on the way back from the people of a part. */
    data object Shown : PartsIntent

    /** «أعد المحاولة» where nothing was known and the service could not be asked. */
    data object Retry : PartsIntent

    /** A press on a segment of a part. */
    data class Open(val part: AppPart, val to: OpenFor) : PartsIntent

    /** The question's answer; yes again after a failure is «أعد المحاولة». */
    data class Answer(val change: Boolean) : PartsIntent

    /** «أعد المحاولة» under a part: the change that could not be asked, again. */
    data object RetryChange : PartsIntent

    /** «غيّرهم». */
    data class OpenPeople(val part: AppPart) : PartsIntent
}

sealed interface PartsEffect : UiEffect {
    data object Back : PartsEffect
    data class Open(val key: AppNavKey) : PartsEffect
}

/** The parts of [rows] this app has a name for, in the app's own order. */
internal fun partsShown(rows: List<PartRow>?): List<PartShown> = AppPart.entries.mapNotNull { part ->
    rows?.firstOrNull { it.id == part.id }?.let { row ->
        PartShown(part, OpenFor.of(row.access), (row.access as? PartAccess.Chosen)?.people.orEmpty().size)
    }
}

/**
 * The people a part is open for by name, which «غيّرهم» opens (O6; no frame draws it).
 *
 * - [part] is null for a part this app has no name for; [to] is whom the part is open for now, null while the
 *   service has not said. The list is of a part that is «لأشخاص», and for any other the page says what it is now.
 * - [people] as in the accounts: an owner's eyes see each person's full name and email.
 */
data class ChosenUiState(
    val closed: HouseRefusal? = null,
    val fetching: Fetching = Fetching.Under,
    val part: AppPart? = null,
    val to: OpenFor? = null,
    val people: List<PersonLine>? = null,
) : UiState

sealed interface ChosenIntent : UiIntent {
    data object Back : ChosenIntent

    /** The page came to the front, at first or on the way back from a person's page. */
    data object Shown : ChosenIntent
    data object Retry : ChosenIntent

    /** A press on a person's row, by the account's number: their page holds the switch (O4). */
    data class Open(val number: String) : ChosenIntent

    /** «اختر من الحسابات». */
    data object OpenAccounts : ChosenIntent
}

sealed interface ChosenEffect : UiEffect {
    data object Back : ChosenEffect
    data class Open(val key: AppNavKey) : ChosenEffect
}

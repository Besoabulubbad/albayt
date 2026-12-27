package app.albayt.feature.account

import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.PartStep
import app.albayt.core.live.Role
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/** What a line of the record says was done (O5), from the roles before and after. */
enum class RecordKind {
    /** A role given to a person who held none. */
    Given,

    /** A role given in the place of another. */
    GivenInstead,

    /** A role taken away: the person holds none now. */
    Taken,

    /** Ownership given, which only the server does. */
    OwnershipGiven,

    /** Ownership taken away, which only the top owner does. */
    OwnershipTaken,

    /** The first owner named, which only the server does. */
    TopOwnerNamed,
    ;

    companion object {
        /** A person who went from [from] to [to]. A visitor holds nothing, as a member does. */
        fun of(from: Role, to: Role): RecordKind = when {
            to == Role.TopOwner -> TopOwnerNamed
            to == Role.Owner -> OwnershipGiven
            from.isOwner -> OwnershipTaken
            !to.holdsARole -> Taken
            !from.holdsARole -> Given
            else -> GivenInstead
        }
    }
}

/** One line of the record of changes (O5): who made it, and when. */
sealed interface RecordItem {
    val by: PersonName
    val at: ChangeTime
}

/**
 * A role given or taken: who did what to whom, and when. [by] and [of] are the names the two chose, as they wrote
 * them; the roles are [from] and [to].
 */
data class RecordEntry(
    override val by: PersonName,
    val of: PersonName,
    val from: Role,
    val to: Role,
    override val at: ChangeTime,
) : RecordItem {
    val kind: RecordKind get() = RecordKind.of(from, to)
}

/**
 * A part of the app opened or closed (O6): [step] of [part], for [of] where it was one person's switch. [part] is
 * null for one this app has no name for, which an owner with another version of the app changed.
 */
data class RecordPart(
    override val by: PersonName,
    val part: AppPart?,
    val step: PartStep,
    val of: PersonName?,
    override val at: ChangeTime,
) : RecordItem

/**
 * «سجل التغييرات» (design v10 O5): every role given or taken and every part opened or closed, newest first.
 * [closed]: the page is not this person's to see, in the rules' own reason, and nothing else of it is drawn. An
 * empty list is a record with no line yet.
 */
data class RecordUiState(
    val closed: HouseRefusal? = null,
    val entries: List<RecordItem> = emptyList(),
) : UiState

sealed interface RecordIntent : UiIntent {
    data object Back : RecordIntent
}

sealed interface RecordEffect : UiEffect {
    data object Back : RecordEffect
}

package app.albayt.feature.live

import app.albayt.core.live.Ayah
import app.albayt.core.live.PersonId

/**
 * What a moderator's page has besides a listener's (design v10 M1, M2, M2b, M5; docs/specs/screens/live.md, "The
 * moderator's tools"). A page of anybody who does not run the live has none.
 *
 * - [requests]: who asks to join the stage, the longest waiting first. [seats]: how many the stage has.
 * - [goesBack], [goesOn]: there is an ayah before and after the one the live is at, to move the place to.
 * - [nudges]: there is an ayah to nudge at. [marked]: the word of it they pressed, where the next nudge will be.
 * - [stage]: the requests and the stage are open over the page (M5). [about]: the person whose acts are open.
 * - [busy]: something asked about a person is on its way, and the same buttons take no second press.
 */
data class ToolsAre(
    val requests: List<JoinRequest> = emptyList(),
    val seats: Int = 0,
    val goesBack: Boolean = false,
    val goesOn: Boolean = false,
    val nudges: Boolean = false,
    val marked: MarkedWord? = null,
    val stage: Boolean = false,
    val about: AboutPerson? = null,
    val busy: Boolean = false,
) {
    /** One of their own sheets is open over the page: what comes of a press in it is said over it, and not under it. */
    val hasSheet: Boolean get() = stage || about != null
}

/** A word of an ayah, by its place in it from the first: where a nudge is given and where it is shown. */
data class MarkedWord(val ayah: Ayah, val word: Int)

/** What a moderator asks of the live. */
sealed interface ToolIntent {
    /** «السابقة» and «التالية»: the place goes back or on by one ayah, for everyone. */
    data object Back : ToolIntent
    data object On : ToolIntent

    /** A word of the ayah that is recited was pressed: it is marked, and pressed again it is not. */
    data class Mark(val word: MarkedWord) : ToolIntent

    /** Something else of the page was pressed: no word is marked. */
    data object LetGo : ToolIntent

    /** «نكز القارئ», at the marked word where there is one. */
    data object Nudge : ToolIntent
    data object TakeBackNudge : ToolIntent

    /** The hand with its number: the requests and the stage (M5). */
    data object OpenStage : ToolIntent
    data object CloseStage : ToolIntent
    data class Accept(val person: PersonId) : ToolIntent
    data class Decline(val person: PersonId) : ToolIntent

    /** A person on the stage was pressed: what may be done about them. */
    data class OpenPerson(val person: PersonId) : ToolIntent
    data object ClosePerson : ToolIntent
    data class Mute(val person: PersonId) : ToolIntent
    data class TakeDown(val person: PersonId) : ToolIntent

    /** Removing cannot be undone: it is asked once more, and then done. */
    data object AskRemove : ToolIntent
    data class Remove(val person: PersonId) : ToolIntent
}

/**
 * How the foot of the tools stands: [reciting], or in a break; on a [short] screen, a phone on its side; and whether
 * anything of it can be pressed ([enabled]), which nothing can while the phone finds its way back into the live. In a
 * break whose chat is on the hand stands beside its field and not here ([hasTheHand]).
 */
internal class ToolsRoom(
    val reciting: Boolean,
    val short: Boolean,
    val enabled: Boolean,
    val hasTheHand: Boolean = true,
)

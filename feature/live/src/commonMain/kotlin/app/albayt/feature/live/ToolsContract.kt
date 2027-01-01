package app.albayt.feature.live

import app.albayt.core.common.Problem
import app.albayt.core.domain.LiveVerse
import app.albayt.core.live.Ayah
import app.albayt.core.live.PersonId
import app.albayt.core.live.Reported
import app.albayt.core.model.PageFont

/**
 * What a moderator's page has besides a listener's (design v10 M1, M2, M2b, M3 by hand, M5, M7, M8;
 * docs/specs/screens/live.md, "The moderator's tools"). A page of anybody who does not run the live has none.
 *
 * - [requests]: who asks to join the stage, the longest waiting first. [seats]: how many the stage has.
 * - [place]: the ayah the live is at, or the one their steps are taking it to, where it is on hand.
 * - [goesBack], [goesOn]: there is an ayah before and after it, to move the place to.
 * - [nudges]: there is an ayah to nudge at. [marked]: the word of it they pressed, where the next nudge will be.
 * - [goTo]: the sheet in which an ayah is named to go to (M3); null while it is closed.
 * - [stage]: the requests and the stage are open over the page (M5). [about]: the person whose acts are open.
 * - [busy]: something asked about a person is on its way, and the same buttons take no second press.
 * - [reports]: what was reported and waits, with whoever runs the live (M7), and [reportsSheet] the list of it, open.
 * - [away]: what they hold while the reciter is away (M8); null while he is here.
 */
data class ToolsAre(
    val requests: List<JoinRequest> = emptyList(),
    val seats: Int = 0,
    val place: LiveVerse? = null,
    val goesBack: Boolean = false,
    val goesOn: Boolean = false,
    val nudges: Boolean = false,
    val marked: MarkedWord? = null,
    val goTo: GoToSheet? = null,
    val stage: Boolean = false,
    val about: AboutPerson? = null,
    val busy: Boolean = false,
    val reports: List<ReportIs> = emptyList(),
    val reportsSheet: ReportsSheet? = null,
    val away: AwayIs? = null,
) {
    /** One of their own sheets is open over the page: what comes of a press in it is said over it, and not under it. */
    val hasSheet: Boolean
        get() = stage || about != null || goTo != null || reportsSheet != null || away?.ending == true
}

/** A word of an ayah, by its place in it from the first: where a nudge is given and where it is shown. */
data class MarkedWord(val ayah: Ayah, val word: Int)

/**
 * «اذهب إلى آية» (M3, by hand): what they [typed], and what it [names]. [going]: the live's place is on its way there.
 * [problem]: why it did not get there.
 */
data class GoToSheet(
    val typed: String = "",
    val names: Named = Named.NotYet,
    val going: Boolean = false,
    val problem: Problem? = null,
)

/** What the words of a [GoToSheet] name. */
sealed interface Named {
    /** Nothing was typed, or it is not read yet. */
    data object NotYet : Named

    /** No place in the Quran: nothing near it is offered in its stead. */
    data object Nothing : Named

    /** This ayah, whole, in the font it is first drawn in. [isThere]: the live is at it now. */
    data class An(val verse: LiveVerse, val font: PageFont, val isThere: Boolean = false) : Named

    /** It could not be read from the phone. */
    data class Unreadable(val problem: Problem) : Named
}

/**
 * What was reported of [by] (M7): a message of theirs, with its [words], or without one the person. [reports]: by how
 * many, and never by whom. [hidden]: the third report hid it from everyone. [acts]: what may be done about it, and
 * [busy]: one of them is on its way.
 *
 * It prints nothing of what was written: people's words are in no log and in no report of a fault.
 */
data class ReportIs(
    val about: Reported,
    val by: Writer,
    val reports: Int,
    val words: String? = null,
    val hidden: Boolean = false,
    val acts: List<ReportAct> = emptyList(),
    val busy: Boolean = false,
) {
    override fun toString() = "ReportIs($about, $reports reports, hidden $hidden, $acts)"
}

/** What one press does about a report. */
enum class ReportAct {
    /** «أبقِها»: its reports are cleared, and a message that was hidden shows again. Of a person, «أغلق البلاغ». */
    Keep,

    /** «احذف»: the message goes from everyone. */
    Delete,

    /** «أوقف الكتابة»: nothing more of its writer's until the live ends, and the message goes. */
    StopWriting,

    /** «أخرِج»: its writer is out of the live, and the message goes. It is asked once more. */
    Remove,
}

/** «البلاغات», open. [removing]: «أخرِج» was pressed about this one, and is asked once more. */
data class ReportsSheet(val removing: ReportIs? = null)

/** While the reciter is away (M8). [ending]: «أنهِ البث» was pressed, and is asked once more. */
data class AwayIs(val ending: Boolean = false, val busy: Boolean = false)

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

/** «اذهب إلى آية» (M3, by hand). */
sealed interface GoToIntent : ToolIntent {
    data object Open : GoToIntent
    data object Close : GoToIntent
    data class Type(val text: String) : GoToIntent

    /** The live's place is taken to this [ayah], which stood on the sheet as they pressed. */
    data class Go(val ayah: Ayah) : GoToIntent
}

/** The flag, and what was reported (M7). */
sealed interface ReportsIntent : ToolIntent {
    data object Open : ReportsIntent
    data object Close : ReportsIntent

    /** One press of a row. [ReportAct.Remove] is asked once more, and is done when it comes again. */
    data class Judge(val about: Reported, val act: ReportAct) : ReportsIntent

    /** «تراجع»: nobody is removed, and the list is there again. */
    data object DoNotRemove : ReportsIntent
}

/** «أنهِ البث» while the reciter is away (M8): it is asked once more. */
sealed interface EndIntent : ToolIntent {
    data object Ask : EndIntent
    data object DoNot : EndIntent
    data object End : EndIntent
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

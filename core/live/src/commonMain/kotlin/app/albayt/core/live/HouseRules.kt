package app.albayt.core.live

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

// What an owner sets of the house beyond roles («إدارة البيت», O6 to O8): what is open for whom, the subjects a
// listener picks from when asking about an ayah, and the announcement line. Who may ask is [houseRefusal]'s; what
// each may be is here, so that the stand-in, the service and a page that writes one refuse with one reason.

// A part of the app, opened and closed (O4, O6).

/** What an owner asks of a part of the app. */
sealed interface PartAsk {
    /** The part's state as a whole (O6): closed, open for the people named, or open for everyone. */
    data class To(val access: PartAccess) : PartAsk

    /** One person's switch (O4, «مفتوح له»): the part opened for them by name, or closed for them. */
    data class ForOne(val person: PersonId, val open: Boolean) : PartAsk
}

/** What a change of a part did, as the record says it (O5). */
enum class PartStep {
    /** Closed for everyone: "nobody". */
    Closed,

    /** Made a part for the people named. */
    ForPeople,

    /** Opened for everyone, "signed in or not". */
    ForEveryone,

    /** Opened for one person by name. */
    OpenedForOne,

    /** Closed for one person who had it by name. */
    ClosedForOne,
}

/**
 * One line of the record about a part of the app (O5: "every change of a role or of what is open: who did it, to
 * whom, what, and when"). [of] is the one person a switch was turned for, and null when the part's own state
 * changed.
 */
data class PartChange(val by: PersonId, val part: PartId, val step: PartStep, val of: PersonId?, val at: Moment)

sealed interface PartOutcome {
    data class Refused(val why: HouseRefusal) : PartOutcome

    /** It is so already. Nothing changes, and nothing is written in the record. */
    data object AsItWas : PartOutcome

    /** The part is now [access], and [change] is the record's line for it. */
    data class Changed(val access: PartAccess, val change: PartChange) : PartOutcome
}

/**
 * [by] asks [ask] of [part], which is [was] now (null when there is no such part). [isAccount] says whether a
 * person named has an account: "the people named ... must be signed in" (ADR 0040).
 *
 * - **The part's own state** is set as asked. The people named are whoever the ask names: closing a part, or
 *   opening it for everyone, names nobody, so the names it held are let go.
 * - **"For people", with nobody named,** asks for the state and not for an empty list: a part that is for people
 *   already keeps those it is open for. So a page that has not heard of the people another owner named does not
 *   take the part from them; each name is taken off by its own switch.
 * - **One person's switch** adds them to the people named or takes them off. On a closed part it opens the part
 *   for them alone, which is the part "open for chosen people" with one person chosen. PROPOSED (the board's O4
 *   draws the switch on a closed part and does not say what it does). On a part open for everyone there is nothing
 *   to choose, and it is refused.
 * - **What is so already** is answered as such, and writes no line.
 */
fun changePart(
    by: Holder,
    part: PartId,
    was: PartAccess?,
    ask: PartAsk,
    at: Moment,
    isAccount: (PersonId) -> Boolean,
): PartOutcome {
    val refusal = houseRefusal(by.role, HouseAsk.SetPart)
        ?: HouseRefusal.NoSuchPart.takeIf { was == null }
        ?: HouseRefusal.NoSuchPerson.takeIf { !ask.named().all(isAccount) }
    if (refusal != null || was == null) return PartOutcome.Refused(refusal ?: HouseRefusal.NoSuchPart)
    return when (ask) {
        is PartAsk.To -> stated(by, part, was, ask.access, at)
        is PartAsk.ForOne -> switched(by, part, was, ask, at)
    }
}

private fun PartAsk.named(): Set<PersonId> = when (this) {
    is PartAsk.To -> (access as? PartAccess.Chosen)?.people.orEmpty()
    is PartAsk.ForOne -> if (open) setOf(person) else emptySet()
}

private fun stated(by: Holder, part: PartId, was: PartAccess, to: PartAccess, at: Moment): PartOutcome {
    if (was is PartAccess.Chosen && to.namesNobody()) return PartOutcome.AsItWas
    val step = when (to) {
        PartAccess.Closed -> PartStep.Closed
        is PartAccess.Chosen -> PartStep.ForPeople
        PartAccess.Everyone -> PartStep.ForEveryone
    }
    return if (to == was) PartOutcome.AsItWas else PartOutcome.Changed(to, PartChange(by.id, part, step, null, at))
}

/** "For people", without saying whom: the part's state, and no list of names. */
private fun PartAccess.namesNobody(): Boolean = this is PartAccess.Chosen && people.isEmpty()

private fun switched(by: Holder, part: PartId, was: PartAccess, ask: PartAsk.ForOne, at: Moment): PartOutcome {
    val named = when (was) {
        PartAccess.Everyone -> return PartOutcome.Refused(HouseRefusal.OpenForEveryone)
        PartAccess.Closed -> emptySet()
        is PartAccess.Chosen -> was.people
    }
    return when {
        ask.open == (ask.person in named) -> PartOutcome.AsItWas
        ask.open -> PartOutcome.Changed(
            PartAccess.Chosen(named + ask.person),
            PartChange(by.id, part, PartStep.OpenedForOne, ask.person, at),
        )
        else -> PartOutcome.Changed(
            PartAccess.Chosen(named - ask.person),
            PartChange(by.id, part, PartStep.ClosedForOne, ask.person, at),
        )
    }
}

/**
 * Whether a change of a part's state from [was] to [to] lets go of something, so that a page asks before it
 * (O4b's rule, "one question", read for a part): it takes the part from people who have it, or forgets the people
 * it was opened for by name. Leaving a part that nobody has asks nothing.
 */
fun takesFromPeople(was: PartAccess, to: PartAccess): Boolean = to != was && when (was) {
    PartAccess.Closed -> false
    is PartAccess.Chosen -> was.people.isNotEmpty() && !to.namesNobody()
    PartAccess.Everyone -> true
}

// The question subjects (O7).

/**
 * A subject a listener picks from when asking about an ayah (L3e): "each subject has a name and one line" (the
 * answers, round 2). [id] is the service's, and stays through a change of name, so that what was asked under a
 * subject stays under it.
 */
data class QuestionSubject(val id: SubjectId, val name: String, val about: String)

/** A subject as an owner writes it: [id] is null for one that is new, and the service gives it one. */
data class SubjectDraft(val id: SubjectId?, val name: String, val about: String)

object SubjectRules {
    /** "Two at least, six at most" (ADR 0041). The same numbers a live is opened with ([LiveNumbers]). */
    const val FEWEST = 2
    const val MOST = 6

    /** PROPOSED: the board's longest name is ten characters and its longest line nineteen; these leave room. */
    const val LONGEST_NAME = 24
    const val LONGEST_ABOUT = 48
}

enum class SubjectsRefusal {
    NeedsAccount,

    /** Only an owner sets the subjects. */
    NotForYourRole,

    /** Fewer than two. */
    TooFew,

    /** More than six. */
    TooMany,

    /** A subject with no name once the spaces around it are gone. */
    NameMissing,

    NameTooLong,

    /** The one line under the name is longer than it may be. It may be empty. */
    AboutTooLong,

    /** Two subjects with one name: a listener could not tell them apart. */
    SameNameTwice,

    /** One subject's id twice, or an id that is no subject's: the list was not made from the one that is kept. */
    NotTheSubjects,

    /**
     * The subjects were changed by someone else since the page that asks read them. Nothing is written over
     * another owner's change: the page shows the subjects as they are now.
     */
    ChangedElsewhere,
}

/** A subject as it is kept: its name and its line without the spaces around them, and one space for several. */
fun SubjectDraft.asKept(): SubjectDraft = copy(name = nameAsKept(name), about = nameAsKept(about))

/** Whether one subject may be written as [draft] is, by itself: the sheet that writes it says so before asking. */
fun subjectRefusal(draft: SubjectDraft): SubjectsRefusal? {
    val kept = draft.asKept()
    return when {
        kept.name.isEmpty() -> SubjectsRefusal.NameMissing
        kept.name.length > SubjectRules.LONGEST_NAME -> SubjectsRefusal.NameTooLong
        kept.about.length > SubjectRules.LONGEST_ABOUT -> SubjectsRefusal.AboutTooLong
        else -> null
    }
}

/**
 * Whether [by] may make the subjects [to], which the service keeps as [kept] and the page that asks read as
 * [read]. The list is asked for whole: adding, renaming, reordering and removing are each a list that differs
 * from the one before in one thing, and all four are judged the same way.
 */
fun subjectsRefusal(
    by: Role,
    kept: List<QuestionSubject>,
    read: List<QuestionSubject>,
    to: List<SubjectDraft>,
): SubjectsRefusal? {
    val drafts = to.map { it.asKept() }
    val ids = drafts.mapNotNull { it.id }
    return when (houseRefusal(by, HouseAsk.SetSubjects)) {
        HouseRefusal.NeedsAccount -> SubjectsRefusal.NeedsAccount
        null -> when {
            read != kept -> SubjectsRefusal.ChangedElsewhere
            ids.toSet().size != ids.size || !kept.map { it.id }.containsAll(ids) -> SubjectsRefusal.NotTheSubjects
            drafts.size < SubjectRules.FEWEST -> SubjectsRefusal.TooFew
            drafts.size > SubjectRules.MOST -> SubjectsRefusal.TooMany
            else -> drafts.firstNotNullOfOrNull(::subjectRefusal)
                ?: SubjectsRefusal.SameNameTwice.takeIf { drafts.map { it.name }.toSet().size != drafts.size }
        }
        else -> SubjectsRefusal.NotForYourRole
    }
}

/**
 * The subjects as they are kept once [to] was allowed: each as it is kept, in the order asked, and a new one with
 * the id [newId] draws for it. Drawing an id is the service's.
 */
fun subjectsMade(to: List<SubjectDraft>, newId: () -> SubjectId): List<QuestionSubject> =
    to.map { it.asKept() }.map { QuestionSubject(it.id ?: newId(), it.name, it.about) }

/**
 * This live, as it is asked anything, with the question [subjects] as an owner has them now. "A change shows from the
 * next live; a live that is running keeps its subjects" (O7): so one that has not begun follows them, whenever it
 * was set, and one that has begun keeps those it began with.
 */
fun LiveState.offering(subjects: Set<SubjectId>): LiveState = if (beganAt == null) copy(subjects = subjects) else this

// The announcement line (O8).

/**
 * The announcement line as it is kept (O8): its words, and whether it is shown. A line that is not shown keeps its
 * words, so that the switch brings back what was written. [told]: these very words were sent to the phones as a
 * notification, by their own press ([tellingRefusal]). [lastSent] is when a line was last sent, of these words or of
 * others; null where none was, or the service does not say.
 */
data class Announcement(
    val text: String,
    val shown: Boolean,
    val told: Boolean = false,
    val lastSent: Moment? = null,
) {
    /** What everyone is shown: the words while the switch is on, and nothing otherwise. */
    val line: String? get() = text.takeIf { shown && it.isNotEmpty() }
}

object AnnouncementRules {
    /** "One line, up to 80 characters, no links" (ADR 0041). */
    const val LONGEST = 80

    /** PROPOSED: how long after one line was sent as a notification another may be. One a day, at the most. */
    val APART: Duration = 1.days
}

enum class AnnouncementRefusal {
    NeedsAccount,

    /** Only an owner writes the line. */
    NotForYourRole,

    /** More than eighty characters. */
    TooLong,

    /** "No links": an address anyone could follow. */
    HasALink,

    /** Shown, with no words to show. */
    NothingToShow,
}

/** The line as it is kept: one line, without the spaces around it and with one space wherever there were several. */
fun announcementAsKept(text: String): String = nameAsKept(text)

/**
 * Whether [text] holds a link. PROPOSED (ADR 0041 says "no links" and not what one is): a scheme («https://»), a
 * «www.», or a name with a dot and an ending in Latin letters («albayt.app»), which a phone would let a person
 * follow. A sentence's own full stop is none of them.
 */
fun hasALink(text: String): Boolean = LINK.containsMatchIn(text)

private val LINK = Regex("""://|\bwww\.|[A-Za-z0-9-]+\.[A-Za-z]{2,}""", RegexOption.IGNORE_CASE)

/** Whether [by] may make the announcement line [text], [shown] or not. */
fun announcementRefusal(by: Role, text: String, shown: Boolean): AnnouncementRefusal? {
    val kept = announcementAsKept(text)
    return when (houseRefusal(by, HouseAsk.SetAnnouncement)) {
        HouseRefusal.NeedsAccount -> AnnouncementRefusal.NeedsAccount
        null -> when {
            kept.length > AnnouncementRules.LONGEST -> AnnouncementRefusal.TooLong
            hasALink(kept) -> AnnouncementRefusal.HasALink
            shown && kept.isEmpty() -> AnnouncementRefusal.NothingToShow
            else -> null
        }
        else -> AnnouncementRefusal.NotForYourRole
    }
}

/** The line as it was last sent to the phones as a notification: its words then, and when. */
data class ToldLine(val text: String, val at: Moment)

enum class TellingRefusal {
    NeedsAccount,

    /** Only an owner sends the line. */
    NotForYourRole,

    /** The line is no longer the words the page was showing: another owner changed it. */
    ChangedElsewhere,

    /** The line is not shown, or has no words. */
    NotShown,

    /** These very words were sent already. */
    ToldAlready,

    /** Another line was sent less than [AnnouncementRules.APART] ago. */
    TooSoon,
}

/**
 * Whether [by] may send the announcement line to the phones as a notification (ADR 0054, amended a fourth time).
 * [kept] is the line as it is, [read] the words the page that asks was showing, and [last] what was last sent. It is
 * a press of its own: a line written, corrected, shown or hidden tells nobody.
 */
fun tellingRefusal(by: Role, kept: Announcement, read: String, last: ToldLine?, now: Moment): TellingRefusal? =
    when (houseRefusal(by, HouseAsk.SetAnnouncement)) {
        HouseRefusal.NeedsAccount -> TellingRefusal.NeedsAccount
        null -> when {
            kept.text != read -> TellingRefusal.ChangedElsewhere
            kept.line == null -> TellingRefusal.NotShown
            last?.text == kept.text -> TellingRefusal.ToldAlready
            last != null && now < last.at + AnnouncementRules.APART -> TellingRefusal.TooSoon
            else -> null
        }
        else -> TellingRefusal.NotForYourRole
    }

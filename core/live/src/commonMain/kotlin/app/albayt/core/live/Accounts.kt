package app.albayt.core.live

import kotlin.jvm.JvmInline

/**
 * What an account may be made of, and what its person may ask of it. The documents give the numbers (the answers,
 * round 2; ADR 0041; ADR 0054); the service refuses with these same rules, and a phone uses them to say why before
 * it asks.
 */
object AccountRules {
    /** "2 to 30 characters" (the answers, round 2). */
    const val SHORTEST_NAME = 2
    const val LONGEST_NAME = 30

    /** "One of 36, or none" (ADR 0054). A picture is known by its number, from 1. */
    const val PICTURES = 36

    /** "Eight digits" (ADR 0041). */
    const val NUMBER_DIGITS = 8
}

/** Why something a person asked of their own account was refused. */
enum class AccountRefusal {
    /** The person is not signed in. */
    NeedsAccount,

    /** Fewer than two characters once the spaces around it are gone. */
    NameTooShort,

    /** More than thirty characters. */
    NameTooLong,

    /** Not one of the thirty-six pictures. */
    NoSuchPicture,

    /**
     * An owner's account is not deleted from the app. PROPOSED (the map of stage 5, point 7): ownership is given
     * up first, where owners are named.
     */
    AnOwnerStays,

    /** It is so already. */
    AlreadySo,
}

/**
 * The account number a person can read and send: eight digits, the first of them not a zero. PROPOSED (the map of
 * stage 5, point 6): it is drawn at random and never reused, so it says nothing of how many accounts there are;
 * drawing it is the service's.
 */
@JvmInline
value class AccountNumber(val digits: String) {
    val wellFormed: Boolean
        get() = digits.length == AccountRules.NUMBER_DIGITS && digits.all { it in '0'..'9' } && digits[0] != '0'
}

/** A name as it is kept: without the spaces around it, and with one space wherever there were several. */
fun nameAsKept(name: String): String = name.trim().split(Regex("\\s+")).joinToString(" ")

/**
 * Whether [name] may be the name people see: "2 to 30 characters", and it "need not be unique" (the answers,
 * round 2). What else a name may or may not hold (a role's word alone, a link, marks only) is not decided (the map
 * of stage 5, point 12), and nothing more is refused here.
 */
fun nameRefusal(name: String): AccountRefusal? {
    val kept = nameAsKept(name)
    return when {
        kept.length < AccountRules.SHORTEST_NAME -> AccountRefusal.NameTooShort
        kept.length > AccountRules.LONGEST_NAME -> AccountRefusal.NameTooLong
        else -> null
    }
}

/** Whether [picture] may be an account's picture: none, or one of the thirty-six. */
fun pictureRefusal(picture: Int?): AccountRefusal? =
    AccountRefusal.NoSuchPicture.takeIf { picture != null && picture !in 1..AccountRules.PICTURES }

/**
 * Whether a person who holds [role] may delete their own account («احذف حسابي»). PROPOSED (the map of stage 5,
 * point 7): everyone but an owner, whose ownership is given up first; so the top owner, whom "nobody can remove",
 * is not removed this way either.
 */
fun deleteRefusal(role: Role): AccountRefusal? = when {
    !role.signedIn -> AccountRefusal.NeedsAccount
    role.isOwner -> AccountRefusal.AnOwnerStays
    else -> null
}

/** What the owner's page («إدارة البيت», O1 to O8) is asked for. Giving and taking a role is [changeRole]'s. */
enum class HouseAsk {
    /** The list of everyone (O2). */
    Browse,

    /** One person, found by name, account number or the whole email (O3). */
    Find,

    /** The record of changes (O5). */
    ReadRecord,

    /** What is open for whom (O6). */
    ReadParts,

    /** Open or close a part, for chosen people or for everyone (O4, O6). */
    SetPart,

    /** The question subjects as the owner sets them (O7). What a live offers its listeners is the live's own. */
    ReadSubjects,

    /** Add, rename, reorder and remove the question subjects (O7). */
    SetSubjects,

    /** The announcement line as it is kept, shown or not (O8). The line everyone sees is not asked for here. */
    ReadAnnouncement,

    /** Write the announcement line, and show or hide it (O8). */
    SetAnnouncement,
}

enum class HouseRefusal {
    NeedsAccount,

    /** The person's role does not hold this. */
    NotForYourRole,

    /** There is no such part of the app. */
    NoSuchPart,

    /** A part is opened for accounts: one of the people named is not one. */
    NoSuchPerson,

    /** A part that is open for everyone is not opened or closed for one person: there is nothing to choose. */
    OpenForEveryone,
}

/**
 * Who may ask what of the owner's page (ADR 0040, ADR 0041).
 *
 * | Ask | Who |
 * |---|---|
 * | The list of everyone | owners ("Who sees the list of everyone: owners only") |
 * | Finding one person | owners and a «مشرف أول», who "has no list" |
 * | The record of changes | owners ("a list the owners can read") |
 * | What is open, and opening it | owners ("only owners see «مفتوح له»", O4) |
 * | The question subjects, the announcement line | owners ("What the owner sets", the brief, 8b) |
 */
fun houseRefusal(by: Role, ask: HouseAsk): HouseRefusal? {
    val allowed = when (ask) {
        HouseAsk.Browse -> by.browsesAccounts
        HouseAsk.Find -> by.findsAPerson
        HouseAsk.ReadRecord, HouseAsk.ReadParts, HouseAsk.SetPart,
        HouseAsk.ReadSubjects, HouseAsk.SetSubjects, HouseAsk.ReadAnnouncement, HouseAsk.SetAnnouncement,
        -> by.isOwner
    }
    return when {
        allowed -> null
        !by.signedIn -> HouseRefusal.NeedsAccount
        else -> HouseRefusal.NotForYourRole
    }
}

/** A part of the app that can be opened (ADR 0040). The parts are the service's data: one joins without new code. */
@JvmInline
value class PartId(val value: String)

/** "Each part that can be opened is in one of three states" (ADR 0040). */
sealed interface PartAccess {
    data object Closed : PartAccess

    /** "The people named. They must be signed in." */
    data class Chosen(val people: Set<PersonId>) : PartAccess

    /** "Everyone, signed in or not." */
    data object Everyone : PartAccess

    /** Whether the part is open for [person], who is null when nobody is signed in. */
    fun opensFor(person: PersonId?): Boolean = when (this) {
        Closed -> false
        is Chosen -> person != null && person in people
        Everyone -> true
    }
}

package app.albayt.core.accounts

import app.albayt.core.common.Cause
import app.albayt.core.live.Role
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.RequestForm
import kotlinx.serialization.json.JsonObject

// What the session, the account and the owner's page need of the phone and of Firebase, as four narrow things. The
// rules of this module are written over them and name no library (`AccountsOnFirebase`, `HouseOnFirebase`); Android
// answers each with the library that owns it, or with the app's own HTTP client (docs/specs/realtime.md, "The
// Android side"; ADR 0057). The iPhone answers them when its turn comes.

/** What the provider's own sheet came back with. */
internal sealed interface SheetAnswer {
    /**
     * The person chose an account. [idToken] is the provider's signed word for who they are, which only the
     * service can check; [firstName] is the first name the provider gave, if it gave one.
     */
    class Chosen(val idToken: String, val firstName: String?) : SheetAnswer

    /** The person closed the sheet. Nothing happened. */
    data object Closed : SheetAnswer

    /** This phone cannot show the sheet at all: it has nothing of the provider's to show it with. */
    data object NoneHere : SheetAnswer

    data class Failed(val cause: Cause) : SheetAnswer
}

/** Google's own sheet, where a person chooses the account they sign in with. */
internal interface ProviderSheet {
    suspend fun ask(): SheetAnswer

    /**
     * The provider forgets which account it last gave this app, so that the next sheet offers every account of the
     * phone again. It is asked at every sign-out, and never fails: a provider that cannot be told is not waited for.
     */
    suspend fun forget()
}

/** What the service's own sign-in answered to the provider's word. */
internal sealed interface Entered {
    /** Signed in. [id] is the service's own id for the person, the key of their account. */
    class As(val id: String) : Entered
    data class Failed(val cause: Cause) : Entered
}

/** The sign-in's pass, which every request to a function carries. */
internal sealed interface Pass {
    /** [role] is the role the pass itself says its person holds (the claim), or null when it says none. */
    class Held(val word: String, val role: String?) : Pass

    /** The sign-in is no more: its person was deleted or closed by the service, or nobody is signed in. */
    data object Ended : Pass
    data class Failed(val cause: Cause) : Pass
}

/** The sign-in as the service's own library keeps it on this phone (Firebase Authentication). */
internal interface SignIns {
    /** The id of the sign-in this phone keeps from an earlier start, or null. Read without waiting. */
    val kept: String?

    /** Hands the provider's word to the service, which checks it with the provider. */
    suspend fun enter(idToken: String): Entered

    /** The pass as the phone holds it, or a new one when [renew] is asked or the old one has run out. */
    suspend fun pass(renew: Boolean): Pass

    /** Forgets the sign-in on this phone. It asks nobody and never fails. */
    fun leave()
}

/** What a function answered. */
internal sealed interface Asked {
    class Done(val given: JsonObject) : Asked

    /** The rules said no; [why] is their own word. */
    class Refused(val why: String) : Asked

    /**
     * The function did not take the pass. [noAccount]: it said that whoever asks has no account any more, which is
     * so when the account or its sign-in was deleted.
     */
    class Unknown(val noAccount: Boolean) : Asked
    data class Failed(val cause: Cause) : Asked
}

/** The service's functions, asked as whoever holds [pass]. */
internal fun interface Functions {
    suspend fun ask(function: String, pass: String, asked: JsonObject): Asked
}

/**
 * What the phone keeps of the session between two starts, in a small file of its own that the phone's backup
 * leaves out: the account as the service last gave it, so that a person is signed in, and holds their role, from
 * the app's first moment and with no connection; and whether the way in was last shown.
 */
internal interface KeptSession {
    /** The account kept, or null when there is none or it cannot be read. */
    fun account(): Account?

    /** Keeps [account], or forgets it with null. False when the phone could not write it. */
    fun keep(account: Account?): Boolean

    /** Whether the way in was offered when the app last knew, so that the first frame of the next start is right. */
    var wayIn: Boolean

    /**
     * The record of changes as the service last gave it to an owner, in the service's own words, or null. It is
     * kept so that an owner's pages say what was last known from the first moment of a start and with no
     * connection, and it goes with the account: [keep] with null forgets it too.
     */
    var record: String?

    /**
     * What the service last said of the house for whoever is signed in, in its own words, or null: what is open
     * for them, the announcement line and, for an owner, the parts, the question subjects and the line as it is
     * kept. It is kept so that "offline, the app keeps the last answer it had" (ADR 0040), and it says whose it is,
     * so that nobody is shown what was another person's. It goes with the account: [keep] with null forgets it too.
     */
    var house: String?

    /**
     * What [person] is writing to ask to become a reciter (ADR 0054), or null when this phone keeps nothing of
     * theirs. It is kept here until it is sent: a request still being written is its person's alone. It is kept by
     * whose it is, so that nobody who signs in on the same phone afterwards is given another person's words.
     */
    fun draft(person: String): RequestForm?

    /** Keeps [form] as what [person] is writing, or forgets it with null. False when the phone could not write it. */
    fun keepDraft(person: String, form: RequestForm?): Boolean

    /**
     * The person turned the account's notices off on this phone. It is the phone's own choice, so it stays through
     * a sign-out: a phone that was told to stay quiet stays quiet for whoever signs in on it next.
     */
    var noticesOff: Boolean

    /**
     * The address the messaging service last said this phone is reached at (the install's own id), or null. It is
     * read so that it can be given to the service for a signed-in person who lets the app notify, and for nothing
     * else.
     */
    var address: String?

    /**
     * The address the service was last given for an account, or null when the service holds none of this phone. It
     * is kept so that it can be taken back, and so that nothing is shown that was meant for another person. [keep]
     * with null forgets it too.
     */
    var given: GivenAddress?

    /**
     * When the announcement line this phone last showed as a notification was sent, by the service's clock, or 0. It
     * is kept so that no line is shown twice. It says nothing of a person, and stays through a sign-out.
     */
    var lineShown: Long
}

// What telling this phone of its person's account needs of the phone (ADR 0054; docs/specs/realtime.md, "A phone is
// told"): its address at the messaging service, its own notifications, and a clock. Android answers them with
// Firebase Cloud Messaging and its own notification manager.

/** What the messaging service answered when asked where this phone is reached. */
internal sealed interface Reached {
    /** The phone is registered with the messaging service under [address], the install's own id. */
    class At(val address: String) : Reached
    data class Failed(val cause: Cause) : Reached
}

/** This phone at the messaging service. */
internal fun interface PhoneAddress {
    /** Registers the phone if it is not yet, and says the address it is reached at. */
    suspend fun now(): Reached
}

/**
 * The subject the service says on that the lives' schedule moved (ADR 0054, amended a third time). Neither of the
 * two is waited for or fails: what is asked is done in the order it was asked, now or when there is a connection.
 */
internal interface LivesSubject {
    fun listen()

    fun stop()
}

/** What hearing that word needs of the phone: the subject, and whether the app is in front now. */
internal class Hearing(val subject: LivesSubject, val inFront: () -> Boolean)

/** The page a notice is about: the one its tap opens, and the place it takes among the phone's notifications. */
internal enum class NoticePlace { Account, OwnRequest, RequestsToAnswer, Live, Line }

/**
 * What a notice of a live says: what was announced, and who recites, by the name they chose. Either is null when
 * it is not known (the schedule could not be asked) or not there (a reciter with no name yet). Never a verse.
 */
internal class LiveWords(val title: String?, val reciter: String?)

/**
 * What a phone shows its person of their account. The service sends the kind alone (`firebase/functions/src/accounts/
 * house.ts`, `PhoneWord`). None names another person, and one alone holds words anyone wrote: the announcement line,
 * which an owner wrote for everyone ([Line]).
 */
internal sealed interface Notice {
    val place: NoticePlace

    /** They were given [role]. */
    data class RoleGiven(val role: Role) : Notice {
        override val place get() = NoticePlace.Account
    }

    /** Their request to recite was accepted. */
    data object Accepted : Notice {
        override val place get() = NoticePlace.OwnRequest
    }

    /** Their request to recite was declined. */
    data object Declined : Notice {
        override val place get() = NoticePlace.OwnRequest
    }

    /** The house wrote in their request's conversation. */
    data object Message : Notice {
        override val place get() = NoticePlace.OwnRequest
    }

    /** For one who answers: a request to recite arrived. */
    data object NewRequest : Notice {
        override val place get() = NoticePlace.RequestsToAnswer
    }

    /** For one who answers: a request's person wrote in its conversation. */
    data object MessageToAnswer : Notice {
        override val place get() = NoticePlace.RequestsToAnswer
    }

    /** «ذكّرني»: a live they asked to be reminded of is a little before its hour. */
    data class LiveSoon(val title: String?, val reciter: String?) : Notice {
        override val place get() = NoticePlace.Live
    }

    /** «إعلانات البيت»: the announcement line, as ذِكر shows it. */
    data class Line(val text: String) : Notice {
        override val place get() = NoticePlace.Line
    }

    /** A live they asked for, or any live when they asked for every one, has begun. */
    data class LiveBegan(val title: String?, val reciter: String?) : Notice {
        override val place get() = NoticePlace.Live
    }
}

/** The phone's own notifications, as the account uses them. */
internal interface NoticeBoard {
    /** Whether the phone lets the app notify of the account: its leave, and the account's channel not turned off. */
    fun allowed(): Boolean

    /** Shows [notice] in its place, over what that place said before. */
    fun show(notice: Notice)

    /** What [place] said is seen or no longer so: its notice goes. */
    fun clear(place: NoticePlace)
}

/** What telling this phone needs of it. [now] is the phone's clock, in milliseconds. */
internal class Telling(val address: PhoneAddress, val board: NoticeBoard, val now: () -> Long)

/** The address the service holds of this phone: whose account it was given for, and when it was last given. */
internal data class GivenAddress(val person: String, val address: String, val at: Long)

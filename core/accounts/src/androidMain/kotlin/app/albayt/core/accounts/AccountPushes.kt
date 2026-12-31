package app.albayt.core.accounts

import android.content.Intent

/**
 * What the app's messaging service hands the account's side (ADR 0054): a word that arrived, and the address the
 * messaging service gave this phone. The app has one messaging service, the shell's, which also hears that a
 * version was published (ADR 0049); it asks here first, and the account's side says whether the word was its own.
 * The word that the lives' schedule moved is handed in here too.
 */
interface AccountPushes {
    /** A word arrived. True when it was one of the account's or the schedule's, whatever was then done with it. */
    fun told(data: Map<String, String>): Boolean

    /** The messaging service registered this phone under [address], at a start or because it changed. */
    fun registered(address: String)

    /** The messaging service gave this phone a new number of the older kind, which is no address of an account's. */
    fun renewed()
}

/** The page a notice of the account is about. */
enum class AccountPage {
    /** حسابي, where a role given is seen. */
    Account,

    /** «طلبك أن تتلو», the person's own request. */
    OwnRequest,

    /** «طلبات التلاوة», for those who answer. */
    RequestsToAnswer,

    /** ذِكر, where the live a reminder was about stands, and the announcement line. */
    Dhikr,
}

/**
 * The page [intent] asks for, when it is the tap on one of the account's notices, or null. Opened again from the
 * recent apps, a screen comes with the intent it was first opened by: nobody tapped a notice that time.
 */
fun accountPageOf(intent: Intent?): AccountPage? {
    val place = intent?.getStringExtra(AccountNoticeBoard.EXTRA_PAGE) ?: return null
    if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
    return when (NoticePlace.entries.firstOrNull { it.name == place }) {
        NoticePlace.Account -> AccountPage.Account
        NoticePlace.OwnRequest -> AccountPage.OwnRequest
        NoticePlace.RequestsToAnswer -> AccountPage.RequestsToAnswer
        NoticePlace.Live, NoticePlace.Line -> AccountPage.Dhikr
        null -> null
    }
}

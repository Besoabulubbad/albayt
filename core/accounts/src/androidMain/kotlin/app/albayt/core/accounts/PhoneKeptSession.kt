package app.albayt.core.accounts

import android.content.Context
import app.albayt.core.live.AccountNumber
import app.albayt.core.live.LocalDay
import app.albayt.core.live.PersonId
import app.albayt.core.live.Role
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.RequestForm

/**
 * What the phone keeps of the session between two starts: a small file of the app's own, `session`, which the
 * phone's backup leaves out (`app/android/src/main/res/xml`: both sets of backup rules). It holds the account as
 * the service last gave it, whether the way in was last shown, and, for an owner, the record of changes as the
 * service last gave it; and nothing else. Signing out, a deleted account and a sign-in the service ended each
 * empty it.
 *
 * A file that cannot be read, or that holds an account this version cannot understand, is as good as none: the
 * phone starts signed out and the person signs in again.
 *
 * The same file holds what a person is writing to ask to become a reciter (ADR 0054), by whose it is, until it is
 * sent, deleted or taken back ([draft]). It stays through a sign-out, so that its person finds it again; nobody
 * else who signs in on this phone is given it.
 *
 * And it holds what telling this phone of an account needs (docs/specs/realtime.md, "A phone is told"): whether
 * the person turned the account's notices off here, the phone's address at the messaging service, and the address
 * the service was last given, for whom and when. The last goes with the account; the first two are the phone's own
 * and stay.
 */
internal class PhoneKeptSession(context: Context, name: String = FILE) : KeptSession {

    private val file = context.getSharedPreferences(name, Context.MODE_PRIVATE)

    @Suppress("ReturnCount") // each thing an account must have, or there is none
    override fun account(): Account? = try {
        val id = file.getString(ID, null) ?: return null
        val number = file.getString(NUMBER, null)?.let(::AccountNumber)?.takeIf { it.wellFormed } ?: return null
        val role = Role.entries.firstOrNull { it.name == file.getString(ROLE, null) && it.signedIn } ?: return null
        if (!file.contains(SINCE)) return null
        Account(
            id = PersonId(id),
            number = number,
            name = file.getString(NAME, null),
            picture = if (file.contains(PICTURE)) file.getInt(PICTURE, 0) else null,
            role = role,
            since = LocalDay(file.getInt(SINCE, 0)),
        )
    } catch (@Suppress("SwallowedException") e: ClassCastException) {
        null
    }

    override fun keep(account: Account?): Boolean {
        val edit = file.edit()
        listOf(ID, NUMBER, NAME, PICTURE, ROLE, SINCE).forEach(edit::remove)
        // What an owner was given of the house is the account's: it goes when the account does, and so does the
        // note of the address the service was given for it.
        if (account == null) (GIVEN + RECORD + HOUSE).forEach(edit::remove)
        if (account != null) {
            edit.putString(ID, account.id.value)
            edit.putString(NUMBER, account.number.digits)
            account.name?.let { edit.putString(NAME, it) }
            account.picture?.let { edit.putInt(PICTURE, it) }
            edit.putString(ROLE, account.role.name)
            edit.putInt(SINCE, account.since.epochDay)
        }
        // Written before the answer: a sign-in that could not be kept is said as one (the cause "storage").
        return edit.commit()
    }

    override fun draft(person: String): RequestForm? = try {
        if (file.getString(DRAFT_OF, null) != person) {
            null
        } else {
            // In the order the page asks them, then the phone's time zone. A file written before the question
            // about the reading was struck (26 December 2026) holds one answer more, which is not read.
            val words = DRAFT.map { file.getString(it, null).orEmpty() }.iterator()
            RequestForm(words.next(), words.next(), words.next(), words.next(), words.next())
        }
    } catch (@Suppress("SwallowedException") e: ClassCastException) {
        null
    }

    override fun keepDraft(person: String, form: RequestForm?): Boolean {
        // Forgetting what another person was writing is not this person's to ask.
        if (form == null && file.getString(DRAFT_OF, null) != person) return true
        val edit = file.edit()
        (DRAFT + DRAFT_OF + STRUCK).forEach(edit::remove)
        if (form != null) {
            edit.putString(DRAFT_OF, person)
            val words = listOf(
                form.wouldRecite,
                form.lookingFor,
                form.recitedBefore,
                form.suitableTimes,
                form.timeZone,
            )
            DRAFT.zip(words).forEach { (key, text) -> edit.putString(key, text) }
        }
        // Written before the answer: words that could not be kept are said as such (the cause "storage").
        return edit.commit()
    }

    override var wayIn: Boolean
        get() = try {
            file.getBoolean(WAY_IN, false)
        } catch (@Suppress("SwallowedException") e: ClassCastException) {
            false
        }
        set(value) = file.edit().putBoolean(WAY_IN, value).apply()

    override var record: String?
        get() = try {
            file.getString(RECORD, null)
        } catch (@Suppress("SwallowedException") e: ClassCastException) {
            null
        }
        set(value) = file.edit().apply { if (value == null) remove(RECORD) else putString(RECORD, value) }.apply()

    override var house: String?
        get() = try {
            file.getString(HOUSE, null)
        } catch (@Suppress("SwallowedException") e: ClassCastException) {
            null
        }
        set(value) = file.edit().apply { if (value == null) remove(HOUSE) else putString(HOUSE, value) }.apply()

    override var noticesOff: Boolean
        get() = try {
            file.getBoolean(NOTICES_OFF, false)
        } catch (@Suppress("SwallowedException") e: ClassCastException) {
            false
        }
        set(value) = file.edit().apply { if (value) putBoolean(NOTICES_OFF, true) else remove(NOTICES_OFF) }.apply()

    override var address: String?
        get() = try {
            file.getString(ADDRESS, null)
        } catch (@Suppress("SwallowedException") e: ClassCastException) {
            null
        }
        set(value) = file.edit().apply { if (value == null) remove(ADDRESS) else putString(ADDRESS, value) }.apply()

    override var given: GivenAddress?
        get() = try {
            val person = file.getString(GIVEN_TO, null)
            val address = file.getString(GIVEN_ADDRESS, null)
            if (person == null || address == null) null else GivenAddress(person, address, file.getLong(GIVEN_AT, 0))
        } catch (@Suppress("SwallowedException") e: ClassCastException) {
            null
        }
        set(value) {
            val edit = file.edit()
            GIVEN.forEach(edit::remove)
            if (value != null) {
                edit.putString(GIVEN_TO, value.person)
                edit.putString(GIVEN_ADDRESS, value.address)
                edit.putLong(GIVEN_AT, value.at)
            }
            edit.apply()
        }

    override var lineShown: Long
        get() = try {
            file.getLong(LINE_SHOWN, 0)
        } catch (@Suppress("SwallowedException") e: ClassCastException) {
            0
        }
        set(value) = file.edit().putLong(LINE_SHOWN, value).apply()

    companion object {
        /** The file's name, as the backup rules name it. */
        const val FILE = "session"
        private const val ID = "id"
        private const val NUMBER = "number"
        private const val NAME = "name"
        private const val PICTURE = "picture"
        private const val ROLE = "role"
        private const val SINCE = "since"
        private const val WAY_IN = "wayIn"
        private const val LINE_SHOWN = "line.shown"
        private const val DRAFT_OF = "draft.of"

        /** A request's four answers, in the order the page asks them, and the phone's time zone. */
        private val DRAFT = listOf("draft.what", "draft.seeking", "draft.before", "draft.times", "draft.zone")

        /**
         * The answer to a question the page no longer asks, which a file of an earlier version may still hold. It
         * is never read, and goes at the file's next writing.
         */
        private const val STRUCK = "draft.riwayah"
        private const val RECORD = "record"
        private const val HOUSE = "house"
        private const val NOTICES_OFF = "notices.off"
        private const val ADDRESS = "notices.address"
        private const val GIVEN_TO = "notices.given.to"
        private const val GIVEN_ADDRESS = "notices.given.address"
        private const val GIVEN_AT = "notices.given.at"
        private val GIVEN = listOf(GIVEN_TO, GIVEN_ADDRESS, GIVEN_AT)
    }
}

package app.albayt.core.accounts

import android.content.Context
import app.albayt.core.live.AccountNumber
import app.albayt.core.live.LocalDay
import app.albayt.core.live.PersonId
import app.albayt.core.live.Role
import app.albayt.core.realtime.Account

/**
 * What the phone keeps of the session between two starts: a small file of the app's own, `session`, which the
 * phone's backup leaves out (`app/android/src/main/res/xml`: both sets of backup rules). It holds the account as
 * the service last gave it, whether the way in was last shown, and, for an owner, the record of changes as the
 * service last gave it; and nothing else. Signing out, a deleted account and a sign-in the service ended each
 * empty it.
 *
 * A file that cannot be read, or that holds an account this version cannot understand, is as good as none: the
 * phone starts signed out and the person signs in again.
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
        // What an owner was given of the house is the account's: it goes when the account does.
        if (account == null) edit.remove(RECORD)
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
        private const val RECORD = "record"
    }
}

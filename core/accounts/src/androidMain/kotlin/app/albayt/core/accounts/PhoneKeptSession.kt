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
 * the service last gave it and whether the way in was last shown, and nothing else. Signing out, a deleted account
 * and a sign-in the service ended each empty it.
 *
 * A file that cannot be read, or that holds an account this version cannot understand, is as good as none: the
 * phone starts signed out and the person signs in again.
 *
 * The same file holds what a person is writing to ask to become a reciter ([KeptDraft]; ADR 0054), by whose it is,
 * until it is sent, deleted or taken back. It stays through a sign-out, so that its person finds it again; nobody
 * else who signs in on this phone is given it.
 */
internal class PhoneKeptSession(context: Context, name: String = FILE) : KeptSession, KeptDraft {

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

    override fun read(person: String): RequestForm? = try {
        if (file.getString(DRAFT_OF, null) != person) {
            null
        } else {
            RequestForm(
                wouldRecite = file.getString(DRAFT + 0, null).orEmpty(),
                lookingFor = file.getString(DRAFT + 1, null).orEmpty(),
                riwayah = file.getString(DRAFT + 2, null).orEmpty(),
                recitedBefore = file.getString(DRAFT + 3, null).orEmpty(),
                suitableTimes = file.getString(DRAFT + 4, null).orEmpty(),
                timeZone = file.getString(DRAFT + 5, null).orEmpty(),
            )
        }
    } catch (@Suppress("SwallowedException") e: ClassCastException) {
        null
    }

    override fun keep(person: String, form: RequestForm?): Boolean {
        // Forgetting what another person was writing is not this person's to ask.
        if (form == null && file.getString(DRAFT_OF, null) != person) return true
        val edit = file.edit()
        edit.remove(DRAFT_OF)
        DRAFT_FIELDS.forEach { edit.remove(DRAFT + it) }
        if (form != null) {
            edit.putString(DRAFT_OF, person)
            val words = listOf(
                form.wouldRecite,
                form.lookingFor,
                form.riwayah,
                form.recitedBefore,
                form.suitableTimes,
                form.timeZone,
            )
            words.forEachIndexed { index, text -> edit.putString(DRAFT + index, text) }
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
        private const val DRAFT_OF = "draft.of"
        private const val DRAFT = "draft."
        private val DRAFT_FIELDS = 0..5
    }
}

package app.albayt.core.common

/**
 * A few short words the phone keeps apart from the person's own database, and outside the phone's backup where the
 * platform has such a place (Android: the preferences file `usage`, which the backup rules leave out; the iPhone:
 * its user defaults).
 *
 * It exists for what must outlive that database or must not depend on it: that the person turned the usage counts
 * off, which may not be lost when the database is (tracking plan, rule 1); that they hold a role, so that they are
 * not counted before the service has said so again (rule 6); and the codes of problems that wait to be said, which a
 * full phone could not write into the database (tracking plan, "When a problem is counted"). Nothing of the person
 * is ever kept here: a choice, one word that says a role is held and not which, and codes.
 */
interface KeptApart {
    /** The word kept under [key], or null when there is none. It throws when the place cannot be read. */
    fun get(key: String): String?

    /**
     * Keeps [value] under [key]; null forgets it. Answers whether that was done: false when the phone could not
     * write it. It does not throw.
     */
    fun put(key: String, value: String?): Boolean
}

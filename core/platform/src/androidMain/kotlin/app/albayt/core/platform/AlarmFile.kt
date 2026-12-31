package app.albayt.core.platform

import android.content.Context
import android.os.UserManager
import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.channels.OverlappingFileLockException
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
import kotlin.time.Instant

/**
 * What [AndroidAlarms] keeps, in a small file of the app's own: the alarms to come, their words, the one that rings,
 * and the size of text its page is drawn at. It is read again by a receiver that Android starts with nothing in
 * memory.
 *
 * **Where it is kept (ADR 0064).** In the part of the app's storage that the phone can read before it is unlocked
 * for the first time after a restart, since an alarm rings then too. Nothing else of the app is kept there, and
 * nothing that is not shown on the alarm's page over a locked screen anyway.
 *
 * **Two processes read and write it:** the app's own, which sets the alarms, and the alarm's, which rings them. It
 * is therefore one document, written whole and swapped in at once, so a reader never sees half of it; and a change
 * that reads before it writes is made under a lock that holds across both ([locked]).
 */
internal class AlarmFile(context: Context) {

    private val app: Context = context.applicationContext ?: context
    private val folder: File = app.createDeviceProtectedStorageContext().filesDir
    private val kept = AtomicFile(File(folder, FILE))
    private val gate = File(folder, "$FILE.lock")

    init {
        locked { bringOld() }
    }

    /**
     * Does [work] while nothing else, in this process or the other, changes the file. A change that reads the file
     * and then writes what it read (one alarm rung and the rest kept, a new list set) is made inside it. Where the
     * lock cannot be had the work is still done: an alarm is not lost for want of a lock.
     */
    fun <T> locked(work: () -> T): T = turn.withLock {
        // Held already by this thread: the outer call holds the file's lock too.
        if (held++ > 0) return@withLock try { work() } finally { held-- }
        try { acrossProcesses(work) } finally { held-- }
    }

    private fun <T> acrossProcesses(work: () -> T): T {
        val channel = try {
            folder.mkdirs()
            RandomAccessFile(gate, "rw").channel
        } catch (_: IOException) {
            return work()
        }
        return channel.use { open ->
            val lock = try {
                open.lock()
            } catch (_: IOException) {
                null
            } catch (_: OverlappingFileLockException) {
                // Held by this process already, through a way around [turn]: the work is done all the same.
                null
            }
            try { work() } finally { runCatching { lock?.release() } }
        }
    }

    /** The words every alarm shares; null until any was set, or where what was written cannot be read. */
    var words: AlarmWords?
        get() = whole().optJSONObject(WORDS)?.let { whole ->
            runCatching {
                val quiet = ReminderChannel(
                    whole.getString(QUIET_ID),
                    whole.getString(QUIET_NAME),
                    whole.getString(QUIET_ABOUT),
                    whole.optBoolean(QUIET_HEARD),
                )
                AlarmWords(
                    name = whole.getString(NAME),
                    about = whole.getString(ABOUT),
                    read = whole.getString(READ),
                    later = whole.getString(LATER),
                    notNow = whole.getString(NOT_NOW),
                    quiet = quiet,
                )
            }.getOrNull()
        }
        set(value) = change { if (value == null) remove(WORDS) else put(WORDS, value.written()) }

    /** The alarm that rings, kept so that an answer finds it after the app's process was ended. */
    var ringing: AlarmCall?
        get() = whole().optJSONObject(RINGING)?.let(::read)
        set(value) = change { if (value == null) remove(RINGING) else put(RINGING, value.written()) }

    /**
     * The size of text the alarm's page is drawn at, as the app last said it; 1 until it has. Kept here because the
     * page may be shown before the phone is unlocked, when the person's settings cannot be read.
     */
    var textScale: Float
        get() = whole().optDouble(SCALE, 1.0).toFloat()
        set(value) = change { put(SCALE, value.toDouble()) }

    /** Every alarm still to come, nearest first. One that cannot be read is left out. */
    fun items(): List<AlarmCall> {
        val items = whole().optJSONArray(ITEMS) ?: return emptyList()
        return (0 until items.length()).mapNotNull { index -> items.optJSONObject(index)?.let(::read) }
            .sortedBy { it.at }
    }

    fun keep(calls: List<AlarmCall>) {
        val items = JSONArray()
        calls.sortedBy { it.at }.forEach { items.put(it.written()) }
        change { put(ITEMS, items) }
    }

    /** The document as it stands; empty where there is none yet, or where it cannot be read. */
    private fun whole(): JSONObject = onDisk() ?: JSONObject()

    /** The document that is written; null where there is none, or where it cannot be read. */
    private fun onDisk(): JSONObject? = try {
        JSONObject(kept.readFully().decodeToString())
    } catch (_: IOException) {
        null
    } catch (_: JSONException) {
        null
    }

    /** Reads the document, changes it and writes it whole, with nothing else changing it meanwhile. */
    private fun change(how: JSONObject.() -> Unit) {
        locked {
            val document = whole()
            document.how()
            write(document)
        }
    }

    /**
     * Writes the document whole; false where it could not be. A write that fails (a full phone) leaves the file as
     * it was: the alarm that was set before still rings.
     */
    private fun write(document: JSONObject): Boolean {
        var out: FileOutputStream? = null
        return try {
            folder.mkdirs()
            out = kept.startWrite()
            out.write(document.toString().encodeToByteArray())
            kept.finishWrite(out)
            true
        } catch (_: IOException) {
            kept.failWrite(out)
            false
        }
    }

    /**
     * What a version before this one kept, where the phone reads only once it is unlocked: brought here once, and
     * taken from there. Before the first unlock it cannot be read, and waits for the next time this is made.
     *
     * While the old file is there, nothing was set by this version yet (whatever sets an alarm has made this file,
     * unlocked, and so brought the old one first): the old alarms are the person's, and take the place of what a
     * locked phone may have written here meanwhile.
     */
    private fun bringOld() {
        if (!unlocked() || !File(app.dataDir, "shared_prefs/$OLD_FILE.xml").exists()) return
        val old = app.getSharedPreferences(OLD_FILE, Context.MODE_PRIVATE)
        val document = whole()
        listOf(WORDS, RINGING).forEach { key ->
            val kept = old.getString(key, null)?.let { runCatching { JSONObject(it) }.getOrNull() }
            if (kept == null) document.remove(key) else document.put(key, kept)
        }
        val items = old.getString(ITEMS, null)?.let { runCatching { JSONArray(it) }.getOrNull() }
        if (items == null) document.remove(ITEMS) else document.put(ITEMS, items)
        // Only once it is here: a write that failed leaves the old file to be brought the next time.
        if (write(document)) app.deleteSharedPreferences(OLD_FILE)
    }

    private fun unlocked(): Boolean = app.getSystemService(UserManager::class.java)?.isUserUnlocked ?: true

    private fun AlarmWords.written() = JSONObject()
        .put(NAME, name).put(ABOUT, about)
        .put(READ, read).put(LATER, later).put(NOT_NOW, notNow)
        .put(QUIET_ID, quiet.id).put(QUIET_NAME, quiet.name).put(QUIET_ABOUT, quiet.about)
        .put(QUIET_HEARD, quiet.heard)

    private fun AlarmCall.written() = JSONObject()
        .put(ID, id).put(AT, at.toEpochMilliseconds())
        .put(TITLE, title).put(TEXT, text).put(TIME, time).put(LOOK, look)
        .put(CALL_NAME, name).put(WHAT, what).put(WHERE, where).put(CAN_WAIT, canWait)

    private fun read(item: JSONObject): AlarmCall? = runCatching {
        AlarmCall(
            id = item.getString(ID),
            at = Instant.fromEpochMilliseconds(item.getLong(AT)),
            title = item.getString(TITLE),
            text = item.getString(TEXT),
            time = item.getString(TIME),
            look = item.getString(LOOK),
            name = item.optString(CALL_NAME),
            what = item.optString(WHAT),
            where = item.optString(WHERE),
            canWait = item.optBoolean(CAN_WAIT, true),
        )
    }.getOrNull()

    private companion object {
        /** One for the process: every [AlarmFile] of it is over the same file. */
        val turn = ReentrantLock()
        var held = 0

        const val FILE = "alarms.json"

        /** The file of the versions before ADR 0064, among the app's kept choices. */
        const val OLD_FILE = "alarms"
        const val WORDS = "words"
        const val ITEMS = "items"
        const val RINGING = "ringing"
        const val SCALE = "textScale"
        const val ID = "id"
        const val AT = "at"
        const val TITLE = "title"
        const val TEXT = "text"
        const val TIME = "time"
        const val LOOK = "look"
        const val CALL_NAME = "callName"
        const val WHAT = "what"
        const val WHERE = "where"
        const val CAN_WAIT = "canWait"
        const val NAME = "name"
        const val ABOUT = "about"
        const val READ = "read"
        const val LATER = "later"
        const val NOT_NOW = "notNow"
        const val QUIET_ID = "quietId"
        const val QUIET_NAME = "quietName"
        const val QUIET_ABOUT = "quietAbout"
        const val QUIET_HEARD = "quietHeard"
    }
}

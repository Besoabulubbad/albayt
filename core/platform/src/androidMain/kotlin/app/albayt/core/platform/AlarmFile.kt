package app.albayt.core.platform

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.time.Instant

/**
 * What [AndroidAlarms] keeps, in a small file of the app's own: the alarms to come, their words, and the one that
 * rings. It is read again by a receiver that Android starts with nothing in memory.
 */
internal class AlarmFile(context: Context) {

    private val kept = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** The words every alarm shares; null until any was set, or where what was written cannot be read. */
    var words: AlarmWords?
        get() = kept.getString(WORDS, null)?.let { written ->
            runCatching {
                val whole = JSONObject(written)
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
        set(value) {
            if (value == null) return kept.edit().remove(WORDS).apply()
            val whole = JSONObject()
                .put(NAME, value.name).put(ABOUT, value.about)
                .put(READ, value.read).put(LATER, value.later).put(NOT_NOW, value.notNow)
                .put(QUIET_ID, value.quiet.id).put(QUIET_NAME, value.quiet.name).put(QUIET_ABOUT, value.quiet.about)
                .put(QUIET_HEARD, value.quiet.heard)
            kept.edit().putString(WORDS, whole.toString()).apply()
        }

    /** The alarm that rings, kept so that an answer finds it after the app's process was ended. */
    var ringing: AlarmCall?
        get() = kept.getString(RINGING, null)?.let { runCatching { JSONObject(it) }.getOrNull() }?.let(::read)
        set(value) {
            if (value == null) return kept.edit().remove(RINGING).apply()
            kept.edit().putString(RINGING, value.written().toString()).apply()
        }

    /** Every alarm still to come, nearest first. One that cannot be read is left out. */
    fun items(): List<AlarmCall> {
        val items = kept.getString(ITEMS, null)?.let { runCatching { JSONArray(it) }.getOrNull() } ?: return emptyList()
        return (0 until items.length()).mapNotNull { index -> read(items.getJSONObject(index)) }.sortedBy { it.at }
    }

    fun keep(calls: List<AlarmCall>) {
        val items = JSONArray()
        calls.sortedBy { it.at }.forEach { items.put(it.written()) }
        kept.edit().putString(ITEMS, items.toString()).apply()
    }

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
        const val FILE = "alarms"
        const val WORDS = "words"
        const val ITEMS = "items"
        const val RINGING = "ringing"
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

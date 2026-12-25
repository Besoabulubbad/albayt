package app.albayt.core.testing

import app.albayt.core.common.KeptApart

/**
 * What a phone keeps apart from the person's database, as a test holds it: [kept] is what is there. While it is
 * [unreadable] a read throws, as a place that cannot be read does; while it is [full] nothing can be written.
 */
class FakeKeptApart(vararg kept: Pair<String, String>) : KeptApart {
    val kept = kept.toMap().toMutableMap()
    var unreadable = false
    var full = false

    override fun get(key: String): String? {
        check(!unreadable) { "the place apart cannot be read" }
        return kept[key]
    }

    override fun put(key: String, value: String?): Boolean {
        if (full) return false
        if (value == null) kept.remove(key) else kept[key] = value
        return true
    }
}

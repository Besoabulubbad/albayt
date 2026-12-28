@file:OptIn(ExperimentalJsExport::class)

package app.albayt.server.rules

import app.albayt.core.live.Ayah
import app.albayt.core.live.LiveNumbers
import app.albayt.core.live.PlaceHead
import app.albayt.core.live.PlaceHeard
import app.albayt.core.live.Portion
import app.albayt.core.live.placeHeardFrom
import app.albayt.core.live.placeSetFrom
import app.albayt.core.live.portionFromWord
import app.albayt.core.live.word

// The words of the place on a live's reciter (docs/specs/realtime.md, "The wheel that follows him"), as the program that
// hears him reads and writes them. Nothing is decided here: `:core:live` does it (`PlaceWords.kt`).

/** The word `set` as `{"count","ayah":[surah,ayah]|null,"reciting"}`, or null when it is not one. */
@JsExport
fun readPlaceSet(word: String?): String? = placeSetFrom(word)?.let {
    said("count" to it.count, "ayah" to it.ayah?.let(::pair), "reciting" to it.reciting)
}

/** The word `heard`, this program's own, as `{"count","ayah":[surah,ayah]|null}`, or null when it is not one. */
@JsExport
fun readPlaceHeard(word: String?): String? = placeHeardFrom(word)?.let {
    said("count" to it.count, "ayah" to it.ayah?.let(::pair))
}

/**
 * The word `heard`: the [count] it stands on, the [ayah] as [surah, ayah], or empty for none, what the wheel's [head]
 * says, by its name in the rules, and [said], a number that rises.
 */
@JsExport
fun writePlaceHeard(count: Int, ayah: Array<Int>, head: String, said: Double): String {
    val at = if (ayah.isEmpty()) null else Ayah(ayah[0], ayah[1])
    return PlaceHeard(count, at, PlaceHead.valueOf(head), said.toLong()).word()
}

/** The word `portion` as a person at the Mac would type it (`67`, `juz 29`, `67:1-67:15`), or null when it is not one. */
@JsExport
fun readPortion(word: String?): String? = when (val portion = portionFromWord(word)) {
    null -> null
    is Portion.Surah -> "${portion.number}"
    is Portion.Juz -> "juz ${portion.number}"
    is Portion.Hizb -> "hizb ${portion.number}"
    is Portion.Range -> "${portion.from.surah}:${portion.from.ayah}-${portion.to.surah}:${portion.to.ayah}"
}

/** How often the word `heard` is said though nothing changed, in milliseconds. */
@JsExport
fun heardSaidEvery(): Double = LiveNumbers().heardSaidEvery.inWholeMilliseconds.toDouble()

private fun pair(ayah: Ayah): Array<Int> = arrayOf(ayah.surah, ayah.ayah)

private fun said(vararg parts: Pair<String, Any?>): String {
    val out: dynamic = js("({})")
    for ((name, value) in parts) out[name] = value
    return JSON.stringify(out.unsafeCast<Any>())
}

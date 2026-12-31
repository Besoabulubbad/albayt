@file:OptIn(ExperimentalJsExport::class)

package app.albayt.firebase.rules

import app.albayt.core.live.Ayah
import app.albayt.core.live.placeHeardFrom
import app.albayt.core.live.placeSetFrom

// Two of the words of the place on a live's reciter (docs/specs/realtime.md, "The wheel that follows him"), as the
// program beside the voice server reads them. Nothing is decided here: `:core:live` does it (`PlaceWords.kt`).

/** The word `set` as `{"count","ayah":"67:5"|null,"reciting","number"}`, or null when it is not one. */
@JsExport
fun readPlaceSet(word: String?): String? = placeSetFrom(word)?.let {
    text(
        json(
            "count" to it.count,
            "ayah" to it.ayah?.address,
            "reciting" to it.reciting,
            "number" to it.number.toDouble(),
        ),
    )
}

/** The word `heard` as `{"count","ayah":"67:6"|null}`, or null when it is not one. */
@JsExport
fun readPlaceHeard(word: String?): String? = placeHeardFrom(word)?.let {
    text(json("count" to it.count, "ayah" to it.ayah?.address))
}

private val Ayah.address: String get() = "$surah:$ayah"

package app.albayt.core.audio.radio

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import java.io.File

/**
 * The timings of the app's one reciter, علي جابر, read where the `recitation` function keeps them
 * (`firebase/functions/src/timings/ali-jaber.json`): every surah's ayahs as (from, to) in milliseconds of its file,
 * in the surahs' order. The file is not in the app; the radio's table is made from it at build time. JVM only.
 */
internal fun reciterTimings(): List<List<Pair<Long, Long>>> {
    val file = generateSequence(File("").absoluteFile) { it.parentFile }
        .map { File(it, "firebase/functions/src/timings/ali-jaber.json") }
        .first { it.exists() }
    val surahs = Json.parseToJsonElement(file.readText()).jsonObject
    return (1..surahs.size).map { surah ->
        surahs.getValue("$surah").jsonObject.getValue("ayahs").jsonArray.map { ayah ->
            ayah.jsonArray[0].jsonPrimitive.long to ayah.jsonArray[1].jsonPrimitive.long
        }
    }
}

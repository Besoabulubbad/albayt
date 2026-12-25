package app.albayt.buildlogic.radio

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long

/**
 * Turns a reciter's timings (`firebase/functions/src/timings/<reciter>.json`, the ones the `recitation` function
 * answers with) into the radio's table for `core:audio` (ADR 0052): for each surah, where its time on air begins in
 * its file and how long it lasts. The app holds the table and never the timings file.
 *
 * **The rule (ADR 0052, "What a surah's time on air is").** A surah is on air from the beginning of its file's
 * recitation, so what is recited before the first ayah is on air too, to the end of its last ayah. A start the
 * timings give below zero is taken as zero. So:
 * - a surah's time on air begins at the first ayah's start or at the file's beginning, whichever comes first, and
 *   never before the file's beginning: that is always the file's beginning, 0;
 * - it lasts until the last ayah's end, counted from there.
 *
 * A timings file that does not hold exactly the surahs 1 to [SURAHS] in whole milliseconds, or a surah with no ayah
 * or one whose last ayah ends at or before its start, fails the build: a table must never be made from half a file.
 */
object RadioTableCodegen {

    const val PACKAGE = "app.albayt.core.audio.radio"
    const val SURAHS = 114

    /** One surah's time on air in its file. */
    data class Row(val startMs: Long, val lengthMs: Long)

    /** The table the rule gives for [timingsJson], one row for each surah in order. */
    fun rows(timingsJson: String): List<Row> {
        val surahs = Json.parseToJsonElement(timingsJson).jsonObject
        require(surahs.keys == (1..SURAHS).map { "$it" }.toSet()) {
            "The timings must hold the surahs 1 to $SURAHS and nothing else; they hold ${surahs.keys.size} entries"
        }
        return (1..SURAHS).map { surah ->
            val ayahs = surahs.getValue("$surah").jsonObject.getValue("ayahs").jsonArray.map { ayah ->
                ayah.jsonArray[0].jsonPrimitive.long to ayah.jsonArray[1].jsonPrimitive.long
            }
            require(ayahs.isNotEmpty()) { "Surah $surah has no ayah in the timings" }
            // From the file's beginning, or from a first ayah that starts before it, taken as zero.
            val start = minOf(ayahs.first().first, FILE_BEGINS).coerceAtLeast(FILE_BEGINS)
            val length = ayahs.last().second - start
            require(length > 0) { "Surah $surah's last ayah ends at ${ayahs.last().second} ms: it has no time on air" }
            Row(startMs = start, lengthMs = length)
        }
    }

    /** The Kotlin source of the table named [name], made from the file at [sourcePath] (said in its head). */
    fun generate(timingsJson: String, name: String, sourcePath: String): String {
        val rows = rows(timingsJson)
        return buildString {
            appendLine("// Generated from $sourcePath by albayt.radio.table. Do not edit: the timings are the source.")
            appendLine("@file:Suppress(\"MagicNumber\", \"ktlint\")")
            appendLine()
            appendLine("package $PACKAGE")
            appendLine()
            appendLine("/**")
            appendLine(" * The part of each surah's file that is on air (ADR 0052): from the file's beginning to its")
            appendLine(" * last ayah's end. One row for each surah, in order.")
            appendLine(" *")
            appendLine(" * One whole loop is ${rows.sumOf(Row::lengthMs)} ms.")
            appendLine(" */")
            appendLine("internal object $name {")
            appendLine("    val rows: List<StationSurah> = listOf(")
            rows.forEachIndexed { index, row ->
                val surah = index + 1
                appendLine("        StationSurah(lengthMs = ${row.lengthMs}L, startMs = ${row.startMs}L), // $surah")
            }
            appendLine("    )")
            appendLine("}")
        }
    }

    private const val FILE_BEGINS = 0L
}

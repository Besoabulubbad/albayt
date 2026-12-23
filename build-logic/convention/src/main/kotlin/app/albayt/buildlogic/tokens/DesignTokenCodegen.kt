package app.albayt.buildlogic.tokens

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.double
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Turns `design/tokens.json` (design v8, ADR 0022) into Kotlin source for `core:designsystem` (ADR 0001). Every value
 * the app may use comes from here; nothing is typed by hand.
 *
 * - `space`, `layout`, `radius`, `size`, `border` become `Dp` objects (`Space.s16`, `Layout.screenPadding`).
 * - `color.light` and `color.dark` become one palette with the same roles in both themes; `color.moon` and
 *   `color.mushafLight` become fixed colours. `#RRGGBB` and `#RRGGBBAA` are accepted.
 * - `type` becomes text roles bound to the bundled fonts by the theme. `font` is `ui` unless it names the card Quran
 *   font, which the app draws with Digital Khatt (ADR 0013, ADR 0018).
 * - `motion` becomes durations and easings.
 *
 * Keys starting with `$` and prose entries (rules, notes, the icon set, widget sizes) are documentation and are not
 * generated.
 */
object DesignTokenCodegen {

    const val PACKAGE = "app.albayt.core.designsystem.tokens"

    private val DIMENSION_GROUPS = listOf(
        "space" to "Space",
        "layout" to "Layout",
        "radius" to "Radius",
        "size" to "Size",
        "border" to "Border",
    )

    /** The weights v8 uses; the theme bundles exactly these. */
    private val WEIGHTS = setOf(400, 500)

    /** One generated file: its name and content. */
    data class GeneratedFile(val name: String, val content: String)

    fun generate(tokensJson: String): List<GeneratedFile> {
        val root = Json.parseToJsonElement(tokensJson).jsonObject
        return listOf(
            GeneratedFile("Dimensions.kt", dimensions(root)),
            GeneratedFile("Palette.kt", palette(root)),
            GeneratedFile("TextRoles.kt", textRoles(root)),
            GeneratedFile("Motion.kt", motion(root)),
        )
    }

    private fun header(imports: List<String>) = buildString {
        appendLine("// Generated from design/tokens.json by albayt.tokens. Do not edit: change the token file.")
        appendLine("@file:Suppress(\"MagicNumber\", \"ktlint\")")
        appendLine()
        appendLine("package $PACKAGE")
        appendLine()
        imports.forEach { appendLine("import $it") }
        if (imports.isNotEmpty()) appendLine()
    }

    private fun JsonObject.entries(): List<Pair<String, JsonElement>> =
        entries.filterNot { it.key.startsWith("$") }.map { it.key to it.value }

    private fun dimensions(root: JsonObject) = buildString {
        append(header(listOf("androidx.compose.ui.unit.Dp", "androidx.compose.ui.unit.dp")))
        DIMENSION_GROUPS.forEach { (key, objectName) ->
            appendLine("/** `$key` tokens. */")
            appendLine("object $objectName {")
            root.getValue(key).jsonObject.entries().forEach { (name, value) ->
                val number = requireNotNull((value as? JsonPrimitive)?.doubleOrNull) { "$key.$name is not a number" }
                // Space keys are numbers ("16"); they become s16.
                val id = if (name.first().isDigit()) "s$name" else identifier(name)
                appendLine("    val $id: Dp = ${number.literal()}.dp")
            }
            appendLine("}")
            appendLine()
        }
    }.trimEnd() + "\n"

    private fun palette(root: JsonObject) = buildString {
        append(header(listOf("androidx.compose.runtime.Immutable", "androidx.compose.ui.graphics.Color")))
        val colors = root.getValue("color").jsonObject
        val light = colors.getValue("light").jsonObject.entries()
        val dark = colors.getValue("dark").jsonObject.entries().toMap()
        require(light.map { it.first }.toSet() == dark.keys) { "light and dark colour roles differ" }
        appendLine("/** Every colour role of one theme (design v8 §2). Light and dark have the same roles. */")
        appendLine("@Immutable")
        appendLine("class AppPalette(")
        light.forEach { (role, _) -> appendLine("    val ${identifier(role)}: Color,") }
        appendLine(")")
        appendLine()
        listOf("Light" to light.toMap(), "Dark" to dark).forEach { (name, theme) ->
            appendLine("/** `color.${name.lowercase()}`. */")
            appendLine("val ${name}Palette: AppPalette = AppPalette(")
            light.forEach { (role, _) -> appendLine("    ${identifier(role)} = ${color(theme.getValue(role))},") }
            appendLine(")")
            appendLine()
        }
        colors.entries().filter { it.first !in setOf("light", "dark") }.forEach { (group, values) ->
            val objectName = group.replaceFirstChar { it.uppercase() } + "Colors"
            appendLine("/** `color.$group`: the same in both themes. */")
            appendLine("object $objectName {")
            values.jsonObject.entries().forEach { (role, hex) -> appendLine("    val ${identifier(role)}: Color = ${color(hex)}") }
            appendLine("}")
            appendLine()
        }
    }.trimEnd() + "\n"

    private fun textRoles(root: JsonObject) = buildString {
        append(
            header(
                listOf(
                    "androidx.compose.runtime.Immutable",
                    "androidx.compose.ui.text.TextStyle",
                    "androidx.compose.ui.text.font.FontFamily",
                    "androidx.compose.ui.text.font.FontWeight",
                    "androidx.compose.ui.unit.TextUnit",
                    "androidx.compose.ui.unit.sp",
                ),
            ),
        )
        appendLine("/** Which bundled family a role uses: the UI font or the Quran card font (design v8 §3). */")
        appendLine("enum class FontRole { Ui, Quran }")
        appendLine()
        appendLine("/** One text role: font, size in sp, weight, and line height as a multiple of the size (0: the font's). */")
        appendLine("@Immutable")
        appendLine("class TextRoleSpec(val font: FontRole, val sizeSp: Float, val weight: Int, val lineHeight: Float)")
        appendLine()
        val roles = root.getValue("type").jsonObject.entries()
        appendLine("/** The only text styles in the app (design v8 §3). The theme binds them to fonts. */")
        appendLine("object TextRoles {")
        roles.forEach { (name, spec) ->
            val s = spec.jsonObject
            val font = when (val f = s["font"]?.jsonPrimitive?.content ?: "ui") {
                "ui" -> "FontRole.Ui"
                "quranCard" -> "FontRole.Quran"
                else -> error("type.$name has unknown font '$f'")
            }
            val weight = s["weight"]?.jsonPrimitive?.int ?: DEFAULT_WEIGHT
            require(weight in WEIGHTS) { "type.$name weight $weight is not one of $WEIGHTS" }
            val lineHeight = s["lineHeight"]?.jsonPrimitive?.double ?: 0.0
            appendLine(
                "    val ${identifier(name)}: TextRoleSpec = TextRoleSpec($font, " +
                    "${s.getValue("size").jsonPrimitive.double.literal()}f, $weight, ${lineHeight.literal()}f)",
            )
        }
        appendLine("}")
        appendLine()
        appendLine("/** Every text role as a ready style, bound to the bundled fonts by the theme. */")
        appendLine("@Immutable")
        appendLine("class AppTextStyles(")
        roles.forEach { (name, _) -> appendLine("    val ${identifier(name)}: TextStyle,") }
        appendLine(")")
        appendLine()
        appendLine("/** Builds [AppTextStyles] from the role specs and the two font families. */")
        appendLine("fun appTextStyles(ui: FontFamily, quran: FontFamily): AppTextStyles = AppTextStyles(")
        roles.forEach { (name, _) -> appendLine("    ${identifier(name)} = TextRoles.${identifier(name)}.style(ui, quran),") }
        appendLine(")")
        appendLine()
        appendLine("private fun TextRoleSpec.style(ui: FontFamily, quran: FontFamily): TextStyle = TextStyle(")
        appendLine("    fontFamily = if (font == FontRole.Quran) quran else ui,")
        appendLine("    fontSize = sizeSp.sp,")
        appendLine("    fontWeight = FontWeight(weight),")
        appendLine("    lineHeight = if (lineHeight > 0f) (sizeSp * lineHeight).sp else TextUnit.Unspecified,")
        appendLine(")")
    }

    private fun motion(root: JsonObject) = buildString {
        append(header(listOf("androidx.compose.animation.core.CubicBezierEasing", "androidx.compose.animation.core.Easing")))
        val motion = root.getValue("motion").jsonObject
        appendLine("/** `motion` durations, in milliseconds (design v8 §motion). */")
        appendLine("object Durations {")
        motion.entries().filter { (it.second as? JsonPrimitive)?.doubleOrNull != null }.forEach { (name, ms) ->
            appendLine("    const val ${identifier(name)}: Int = ${ms.jsonPrimitive.int}")
        }
        appendLine("}")
        appendLine()
        appendLine("/** `motion.easing`, cubic Bézier control points. */")
        appendLine("object Easings {")
        motion.getValue("easing").jsonObject.entries().forEach { (name, points) ->
            val p = (points as JsonArray).map { it.jsonPrimitive.double.literal() + "f" }
            require(p.size == BEZIER_POINTS) { "motion.easing.$name needs 4 control points" }
            appendLine("    val ${identifier(name)}: Easing = CubicBezierEasing(${p.joinToString(", ")})")
        }
        appendLine("}")
    }

    /** `#RRGGBB` or `#RRGGBBAA` (alpha last, as CSS) to a Compose `Color(0xAARRGGBB)`. */
    private fun color(value: JsonElement): String {
        val hex = value.jsonPrimitive.content
        require(Regex("#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?").matches(hex)) { "colour '$hex' is not #RRGGBB or #RRGGBBAA" }
        val rgb = hex.substring(1, 7).uppercase()
        val alpha = if (hex.length == 9) hex.substring(7, 9).uppercase() else "FF"
        return "Color(0x$alpha$rgb)"
    }

    /** Token names are already camelCase; guard against anything that is not a valid Kotlin identifier. */
    private fun identifier(name: String): String {
        require(Regex("[a-zA-Z][a-zA-Z0-9]*").matches(name)) { "token name '$name' is not a valid identifier" }
        return name
    }

    private fun Double.literal(): String = if (this % 1.0 == 0.0) toLong().toString() else toString()

    private const val DEFAULT_WEIGHT = 400
    private const val BEZIER_POINTS = 4
}

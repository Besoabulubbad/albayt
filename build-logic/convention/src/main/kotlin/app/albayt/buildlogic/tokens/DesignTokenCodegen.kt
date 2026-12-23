package app.albayt.buildlogic.tokens

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.double
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Turns `design/v10/tokens.json` (design v10, ADR 0036) into Kotlin source for `core:designsystem` (ADR 0001). Every
 * value the design names comes from here; nothing is typed by hand.
 *
 * - `color` becomes one palette with the same roles in both themes; `colorFixed`, `mushafPage` and `brand` become
 *   colours that do not follow the theme. `#RRGGBB`, `#RRGGBBAA` and `transparent` are accepted.
 * - `type` becomes the text roles, all on the app's font; the theme binds them to the bundled family.
 * - `space`, `radius` and `size` become `Dp` objects (`Space.s16`, `Space.screenGutter`, `Radius.card`).
 * - `border` and `measure`, the widths of a line and the sizes of the shared components, become `Dp` objects that
 *   only the design system sees: a screen composes components and never sizes one.
 * - `motion` becomes durations and easings; `elevation` becomes the three shadows.
 * - `verseSize`, `textScale`, `share`, `chat` and `live` become plain numbers, so no screen types the designer's
 *   values.
 *
 * Prose entries (notes, uses, units) are documentation and are not generated. A group this generator does not know
 * fails the build, so a new part of the token file is never silently left out.
 */
object DesignTokenCodegen {

    const val PACKAGE = "app.albayt.core.designsystem.tokens"

    /** One generated file: its name and content. */
    data class GeneratedFile(val name: String, val content: String)

    fun generate(tokensJson: String): List<GeneratedFile> {
        val root = Json.parseToJsonElement(tokensJson).jsonObject
        val unknown = root.keys - GROUPS
        require(unknown.isEmpty()) { "tokens.json has groups the generator does not know: $unknown" }
        return listOf(
            GeneratedFile("Dimensions.kt", dimensions(root)),
            GeneratedFile("Palette.kt", palette(root)),
            GeneratedFile("TextRoles.kt", textRoles(root)),
            GeneratedFile("Motion.kt", motion(root)),
            GeneratedFile("Elevation.kt", elevation(root)),
            GeneratedFile("Numbers.kt", numbers(root)),
        )
    }

    private fun header(imports: List<String>) = buildString {
        appendLine("// Generated from design/v10/tokens.json by albayt.tokens. Do not edit: change the token file.")
        appendLine("@file:Suppress(\"MagicNumber\", \"ktlint\")")
        appendLine()
        appendLine("package $PACKAGE")
        appendLine()
        imports.forEach { appendLine("import $it") }
        if (imports.isNotEmpty()) appendLine()
    }

    /** The entries that are values: prose (`note`, `use`, `unit`, ...) is left out. */
    private fun JsonObject.values(): List<Pair<String, JsonElement>> =
        entries.filterNot { it.key in PROSE }.map { it.key to it.value }

    private fun JsonObject.group(name: String): JsonObject =
        requireNotNull(this[name] as? JsonObject) { "tokens.json has no group '$name'" }

    private fun number(group: String, name: String, value: JsonElement): Double =
        requireNotNull((value as? JsonPrimitive)?.takeUnless { it.isString }?.doubleOrNull) {
            "$group.$name is not a number"
        }

    private fun dimensions(root: JsonObject) = buildString {
        append(header(listOf("androidx.compose.ui.unit.Dp", "androidx.compose.ui.unit.dp")))
        val space = root.group("space")
        appendLine("/** `space`: the steps (`s16` is 16 dp) and the roles the design names. */")
        appendLine("object Space {")
        space.values().filter { it.first != "roles" }.forEach { (name, value) ->
            require(name.all(Char::isDigit)) { "space.$name is not a step; roles go under space.roles" }
            appendLine("    val s$name: Dp = ${number("space", name, value).literal()}.dp")
        }
        space.group("roles").values().forEach { (name, value) ->
            appendLine("    val ${identifier(name)}: Dp = ${number("space.roles", name, value).literal()}.dp")
        }
        appendLine("}")
        appendLine()
        DP_GROUPS.forEach { (key, objectName, inside) ->
            appendLine("/** `$key` tokens. */")
            appendLine("${if (inside) "internal " else ""}object $objectName {")
            root.group(key).values().forEach { (name, value) ->
                appendLine("    val ${identifier(name)}: Dp = ${number(key, name, value).literal()}.dp")
            }
            appendLine("}")
            appendLine()
        }
    }.trimEnd() + "\n"

    private fun palette(root: JsonObject) = buildString {
        append(header(listOf("androidx.compose.runtime.Immutable", "androidx.compose.ui.graphics.Color")))
        val roles = root.group("color").values().map { (role, themes) ->
            val both = requireNotNull(themes as? JsonObject) { "color.$role needs a light and a dark value" }
            require(both.keys == THEMES) { "color.$role needs exactly a light and a dark value" }
            Triple(identifier(role), color(both.getValue("light")), color(both.getValue("dark")))
        }
        appendLine("/** Every colour role of one theme (design v10, brief §10). Light and dark have the same roles. */")
        appendLine("@Immutable")
        appendLine("class AppPalette(")
        roles.forEach { (role, _, _) -> appendLine("    val $role: Color,") }
        appendLine(")")
        appendLine()
        listOf("Light" to { r: Triple<String, String, String> -> r.second }, "Dark" to { r -> r.third })
            .forEach { (name, pick) ->
                appendLine("/** `color.*.${name.lowercase()}`. */")
                appendLine("val ${name}Palette: AppPalette = AppPalette(")
                roles.forEach { appendLine("    ${it.first} = ${pick(it)},") }
                appendLine(")")
                appendLine()
            }
        appendLine("/** `colorFixed`: the same in both themes. */")
        appendLine("object FixedColors {")
        root.group("colorFixed").values().forEach { (role, hex) ->
            appendLine("    val ${identifier(role)}: Color = ${color(hex)}")
        }
        appendLine("}")
        appendLine()
        val pages = root.group("mushafPage")
        val parts = pages.group("light").values().map { identifier(it.first) }
        appendLine("/** The colours of a Mushaf page; only these change with «لون الصفحة». */")
        appendLine("@Immutable")
        appendLine("class MushafPaper(")
        parts.forEach { appendLine("    val $it: Color,") }
        appendLine(")")
        appendLine()
        appendLine("/** `mushafPage`: the light page and the dark one. */")
        appendLine("object MushafPapers {")
        THEMES.forEach { theme ->
            val page = pages.group(theme).values()
            require(page.map { it.first } == parts) { "mushafPage.$theme does not name the same colours as light" }
            appendLine("    val $theme: MushafPaper = MushafPaper(")
            page.forEach { (part, hex) -> appendLine("        $part = ${color(hex)},") }
            appendLine("    )")
        }
        appendLine("}")
        appendLine()
        val brand = root.group("brand")
        val onBlack = brand.group("markOnBlack")
        appendLine("/** `brand`: the lit door's colours, the same in both themes. */")
        appendLine("object BrandColors {")
        appendLine("    val iconBackground: Color = ${color(brand.getValue("iconBackground"))}")
        appendLine("    val mark: Color = ${color(brand.getValue("mark"))}")
        appendLine("    val archOnBlack: Color = ${color(onBlack.getValue("arch"))}")
        appendLine("    val doorOnBlack: Color = ${color(onBlack.getValue("door"))}")
        appendLine("}")
    }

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
        val weights = root.group("font").getValue("weights").jsonArray.map { it.jsonPrimitive.int }.toSet()
        appendLine("/** One text role: size in sp, weight, and line height as a multiple of the size (0: the font's). */")
        appendLine("@Immutable")
        appendLine("class TextRoleSpec(val sizeSp: Float, val weight: Int, val lineHeight: Float)")
        appendLine()
        val roles = root.group("type").values()
        appendLine("/** The only text styles of the app's words (design v10, brief §10). The theme binds them to the font. */")
        appendLine("object TextRoles {")
        roles.forEach { (name, spec) ->
            val s = spec.jsonObject
            val weight = s["weight"]?.jsonPrimitive?.int ?: DEFAULT_WEIGHT
            require(weight in weights) { "type.$name weight $weight is not one of $weights" }
            val lineHeight = s["lineHeight"]?.jsonPrimitive?.double ?: 0.0
            appendLine(
                "    val ${identifier(name)}: TextRoleSpec = TextRoleSpec(" +
                    "${number("type.$name", "size", s.getValue("size")).literal()}f, $weight, ${lineHeight.literal()}f)",
            )
        }
        appendLine("}")
        appendLine()
        appendLine("/** Every text role as a ready style, bound to the bundled font by the theme. */")
        appendLine("@Immutable")
        appendLine("class AppTextStyles(")
        roles.forEach { (name, _) -> appendLine("    val ${identifier(name)}: TextStyle,") }
        appendLine(")")
        appendLine()
        appendLine("/** Builds [AppTextStyles] from the role specs and the app's font family. */")
        appendLine("fun appTextStyles(ui: FontFamily): AppTextStyles = AppTextStyles(")
        roles.forEach { (name, _) -> appendLine("    ${identifier(name)} = TextRoles.${identifier(name)}.style(ui),") }
        appendLine(")")
        appendLine()
        appendLine("private fun TextRoleSpec.style(ui: FontFamily): TextStyle = TextStyle(")
        appendLine("    fontFamily = ui,")
        appendLine("    fontSize = sizeSp.sp,")
        appendLine("    fontWeight = FontWeight(weight),")
        appendLine("    lineHeight = if (lineHeight > 0f) (sizeSp * lineHeight).sp else TextUnit.Unspecified,")
        appendLine(")")
    }

    private fun motion(root: JsonObject) = buildString {
        append(header(listOf("androidx.compose.animation.core.CubicBezierEasing", "androidx.compose.animation.core.Easing")))
        val motion = root.group("motion")
        appendLine("/** `motion.durationMs`, in milliseconds. With reduced motion the theme makes every one 0. */")
        appendLine("object Durations {")
        motion.group("durationMs").values().forEach { (name, ms) ->
            appendLine("    const val ${identifier(name)}: Int = ${number("motion.durationMs", name, ms).literal()}")
        }
        appendLine("}")
        appendLine()
        appendLine("/** `motion.easing`, cubic Bézier control points. */")
        appendLine("object Easings {")
        motion.group("easing").values().forEach { (name, points) ->
            val p = (points as JsonArray).map { it.jsonPrimitive.double.literal() + "f" }
            require(p.size == BEZIER_POINTS) { "motion.easing.$name needs 4 control points" }
            appendLine("    val ${identifier(name)}: Easing = CubicBezierEasing(${p.joinToString(", ")})")
        }
        appendLine("}")
    }

    private fun elevation(root: JsonObject) = buildString {
        append(
            header(
                listOf(
                    "androidx.compose.runtime.Immutable",
                    "androidx.compose.ui.graphics.Color",
                    "androidx.compose.ui.unit.Dp",
                    "androidx.compose.ui.unit.dp",
                ),
            ),
        )
        appendLine("/** One shadow: how far it falls, how soft it is, and its colour. */")
        appendLine("@Immutable")
        appendLine("class ShadowSpec(val offsetY: Dp, val blur: Dp, val color: Color)")
        appendLine()
        appendLine("/** `elevation`: the app is flat; these three are for what floats (design answers §25). */")
        appendLine("object Elevations {")
        root.group("elevation").values().filter { it.first != "0" }.forEach { (level, value) ->
            require(level.all(Char::isDigit)) { "elevation.$level is not a level" }
            val css = value.jsonPrimitive.content
            val match = requireNotNull(SHADOW.matchEntire(css)) { "elevation.$level '$css' is not '0 Ypx Bpx #RRGGBBAA'" }
            val (y, blur, hex) = match.destructured
            appendLine("    val level$level: ShadowSpec = ShadowSpec($y.dp, $blur.dp, ${color(JsonPrimitive(hex))})")
        }
        appendLine("}")
    }

    private fun numbers(root: JsonObject) = buildString {
        append(header(emptyList()))
        fun group(key: String, objectName: String, doc: String, float: Boolean) {
            appendLine("/** $doc */")
            appendLine("object $objectName {")
            root.group(key).values().forEach { (name, value) ->
                val n = number(key, name, value)
                if (float) {
                    appendLine("    const val ${identifier(name)}: Float = ${n}f")
                } else {
                    require(n % 1.0 == 0.0) { "$key.$name must be a whole number" }
                    appendLine("    const val ${identifier(name)}: Int = ${n.literal()}")
                }
            }
            appendLine("}")
            appendLine()
        }
        group("verseSize", "VerseSizes", "`verseSize`: a verse's size as a share of the page's letter on that phone.", true)
        group("textScale", "TextScales", "`textScale`: how far the app's words may grow. Never the Mushaf page.", true)
        group("share", "Shares", "`share`: a part of a whole, from 0 to 1.", true)
        group("chat", "ChatLimits", "`chat`: the length of a message.", false)
        group("live", "LiveTimings", "`live`: the live's waits and limits.", false)
    }.trimEnd() + "\n"

    /** `#RRGGBB`, `#RRGGBBAA` (alpha last, as CSS) or `transparent`, to a Compose `Color(0xAARRGGBB)`. */
    private fun color(value: JsonElement): String {
        val hex = value.jsonPrimitive.content
        if (hex == "transparent") return "Color(0x00000000)"
        require(Regex("#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?").matches(hex)) {
            "colour '$hex' is not #RRGGBB, #RRGGBBAA or transparent"
        }
        val rgb = hex.substring(RGB_START, RGB_END).uppercase()
        val alpha = if (hex.length == HEX_WITH_ALPHA) hex.substring(RGB_END).uppercase() else "FF"
        return "Color(0x$alpha$rgb)"
    }

    /** Token names are already camelCase; guard against anything that is not a valid Kotlin identifier. */
    private fun identifier(name: String): String {
        require(Regex("[a-zA-Z][a-zA-Z0-9]*").matches(name)) { "token name '$name' is not a valid identifier" }
        return name
    }

    private fun Double.literal(): String = if (this % 1.0 == 0.0) toLong().toString() else toString()

    private val GROUPS = setOf(
        "_note", "color", "colorFixed", "colorNotes", "font", "type", "textScale", "radius", "size", "brand",
        "mushafPage", "space", "motion", "elevation", "verseSize", "chat", "live", "border", "measure", "share",
    )

    /** The groups in dp: the token group, its object, and whether only the design system may see it. */
    private val DP_GROUPS = listOf(
        Triple("radius", "Radius", false),
        Triple("size", "Size", false),
        Triple("border", "Border", true),
        Triple("measure", "Measure", true),
    )
    private val PROSE = setOf("note", "use", "unit", "dark", "reducedMotion")
    private val THEMES = setOf("light", "dark")
    private val SHADOW = Regex("""0 (\d+)px (\d+)px (#[0-9A-Fa-f]{8})""")
    private const val DEFAULT_WEIGHT = 400
    private const val BEZIER_POINTS = 4
    private const val RGB_START = 1
    private const val RGB_END = 7
    private const val HEX_WITH_ALPHA = 9
}

package app.albayt.buildlogic.pictures

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.w3c.dom.Element
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import org.xml.sax.InputSource

/**
 * Turns the design's profile pictures (`design/v10/brand/avatars`: `avatars.json`, and 36 SVG files for each theme)
 * into Kotlin source for `core:designsystem`. The app draws a picture from the design's own shapes, so there is no
 * copy of a picture in the app's tree to drift from its original: a picture is changed in the design's folder, and
 * the next build draws it.
 *
 * The files come in two sets, one a theme, in fixed colours. The app keeps one set of shapes and draws it in the six
 * tones the token file names (`avatarDisc`, `avatarLine`, `avatarDark`, `avatarLight`, `avatarFace`,
 * `avatarAccent`), so a picture follows the theme as every other colour does. Which tone a shape has is read from
 * its two colours together: `#0B0B0C` in light is the line's tone when its dark twin is `#F2F2F0`, and dark hair when
 * the twin stays `#0B0B0C`.
 *
 * What is held here, and fails the build when it does not hold:
 * - `avatars.json` names every picture once, and each has its file in both sets; no file is left over.
 * - The six tones of `avatars.json` are the six `avatar` colours of `tokens.json`, in both themes.
 * - The two files of a picture are the same drawing: the same shapes with the same numbers, differing in colour only.
 * - Every colour is one of the six tones. A line is always in the line's tone, with round caps and joins.
 * - A file is the 48 by 48 box cut by its circle, with the disc's ground first.
 * - Only what the app can draw is in a file: a path, a circle, an ellipse, a polygon, and a group or a shape moved,
 *   turned and scaled evenly. Anything else is refused, so nothing of a picture is silently left out.
 */
object PersonPictureCodegen {

    const val PACKAGE = "app.albayt.core.designsystem.person"
    const val FILE = "PersonPictureDrawings.kt"

    /** The side of the box every picture is drawn on. */
    const val BOX = 48

    /** The six tones, by their name in `avatars.json`, with the token of each and its name in the app. */
    enum class Tone(val key: String, val token: String) {
        Disc("disc", "avatarDisc"),
        Line("line", "avatarLine"),
        Dark("dark", "avatarDark"),
        Light("light", "avatarLight"),
        Face("face", "avatarFace"),
        Accent("acc", "avatarAccent"),
    }

    /** One shape of a picture, already where it is drawn: [matrix] is null when it was not moved. */
    data class Shape(
        val path: String,
        val fill: Tone?,
        val stroke: Tone?,
        val width: Double,
        val matrix: List<Double>?,
    )

    data class Picture(val id: String, val shapes: List<Shape>)

    data class Group(val id: String, val pictures: List<String>)

    data class Pictures(val groups: List<Group>, val pictures: List<Picture>)

    /**
     * Reads the design's pictures: [index] is `avatars.json`, [tokens] is `tokens.json`, and [light] and [dark] hold
     * each set's files by the picture's id (the file's name without `.svg`).
     */
    fun read(index: String, tokens: String, light: Map<String, String>, dark: Map<String, String>): Pictures {
        val root = Json.parseToJsonElement(index).jsonObject
        val pairs = tones(root, Json.parseToJsonElement(tokens).jsonObject)
        val groups = root.getValue("groups").jsonArray.map { group ->
            val g = group.jsonObject
            Group(
                id = g.getValue("id").jsonPrimitive.content,
                pictures = g.getValue("pictures").jsonArray.map { it.jsonObject.getValue("id").jsonPrimitive.content },
            )
        }
        val ids = groups.flatMap { it.pictures }
        require(ids.size == ids.toSet().size) { "avatars.json names a picture twice: ${ids.groupBy { it }.filter { it.value.size > 1 }.keys}" }
        require(groups.map { it.id }.let { it.size == it.toSet().size }) { "avatars.json names a group twice" }
        require(light.keys == ids.toSet()) { "light/ and avatars.json differ: ${light.keys - ids.toSet()} ${ids.toSet() - light.keys}" }
        require(dark.keys == ids.toSet()) { "dark/ and avatars.json differ: ${dark.keys - ids.toSet()} ${ids.toSet() - dark.keys}" }
        val pictures = ids.map { id -> Picture(id, shapes(id, light.getValue(id), dark.getValue(id), pairs)) }
        return Pictures(groups, pictures)
    }

    /** The Kotlin source: the groups in the design's order, and each picture's shapes by its id. */
    fun generate(index: String, tokens: String, light: Map<String, String>, dark: Map<String, String>): String =
        write(read(index, tokens, light, dark))

    /** (the colour in light, the colour in dark) to the tone that has those two, read from both files. */
    private fun tones(index: JsonObject, tokens: JsonObject): Map<Pair<String, String>, Tone> {
        val named = index.getValue("tones").jsonObject
        val lightSet = named.getValue("light").jsonObject
        val darkSet = named.getValue("dark").jsonObject
        require(lightSet.keys == Tone.entries.map { it.key }.toSet() && darkSet.keys == lightSet.keys) {
            "avatars.json must name exactly the six tones: ${lightSet.keys} ${darkSet.keys}"
        }
        val colors = tokens.getValue("color").jsonObject
        val pairs = Tone.entries.associateBy { tone ->
            val l = lightSet.getValue(tone.key).jsonPrimitive.content.uppercase()
            val d = darkSet.getValue(tone.key).jsonPrimitive.content.uppercase()
            val token = requireNotNull(colors[tone.token] as? JsonObject) { "tokens.json has no color.${tone.token}" }
            require(token.getValue("light").jsonPrimitive.content.uppercase() == l) {
                "${tone.key} in light: avatars.json says $l, tokens.json says ${token.getValue("light")}"
            }
            require(token.getValue("dark").jsonPrimitive.content.uppercase() == d) {
                "${tone.key} in dark: avatars.json says $d, tokens.json says ${token.getValue("dark")}"
            }
            l to d
        }
        require(pairs.size == Tone.entries.size) { "two tones have the same colours in both themes" }
        return pairs
    }

    private fun parse(id: String, set: String, svg: String): Element {
        val factory = DocumentBuilderFactory.newInstance()
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        val root = factory.newDocumentBuilder().parse(InputSource(StringReader(svg))).documentElement
        require(root.tagName == "svg" && root.getAttribute("viewBox") == "0 0 $BOX $BOX") {
            "$set/$id.svg is not a picture on the $BOX by $BOX box"
        }
        return root
    }

    private fun Element.children(): List<Element> =
        (0 until childNodes.length).map { childNodes.item(it) }.also { nodes ->
            require(nodes.none { it.nodeType == org.w3c.dom.Node.TEXT_NODE && it.textContent.isNotBlank() }) {
                "<$tagName> holds words: ${textContent.trim()}"
            }
        }.filterIsInstance<Element>()

    private fun Element.attributes(): Map<String, String> =
        (0 until attributes.length).associate { attributes.item(it).nodeName to attributes.item(it).nodeValue }

    /** The drawing inside a file: the group cut by the circle of the whole box, without the disc's ground. */
    private fun drawing(id: String, set: String, svg: String): List<Element> {
        val parts = parse(id, set, svg).children()
        require(parts.size == 2 && parts[0].tagName == "defs" && parts[1].tagName == "g") {
            "$set/$id.svg is not <defs> and one <g>"
        }
        val clip = parts[0].children().single().also { require(it.tagName == "clipPath") { "$set/$id.svg: no clipPath" } }
        val circle = clip.children().single().attributes()
        val half = (BOX / 2).toString()
        require(circle == mapOf("cx" to half, "cy" to half, "r" to half)) { "$set/$id.svg is not cut by its whole circle" }
        require(parts[1].attributes() == mapOf("clip-path" to "url(#${clip.getAttribute("id")})")) {
            "$set/$id.svg: the drawing is not the one group cut by the circle"
        }
        return parts[1].children()
    }

    private fun shapes(id: String, light: String, dark: String, tones: Map<Pair<String, String>, Tone>): List<Shape> {
        val l = drawing(id, "light", light)
        val d = drawing(id, "dark", dark)
        fun fail(what: String): Nothing = throw IllegalArgumentException("$id.svg: $what")
        require(l.isNotEmpty() && l.size == d.size) { "$id.svg: light and dark are not the same drawing" }

        fun tone(lightColor: String?, darkColor: String?): Tone? {
            if (lightColor == null || lightColor == "none") {
                if (darkColor != lightColor) fail("a shape is painted in one theme only")
                return null
            }
            return tones[lightColor.uppercase() to darkColor.orEmpty().uppercase()]
                ?: fail("$lightColor in light with $darkColor in dark is none of the six tones")
        }

        // The ground: the whole box in the disc's tone. The app draws it as the circle itself.
        val ground = l.first().attributes()
        val groundDark = d.first().attributes()
        if (l.first().tagName != "rect" || ground.keys != setOf("width", "height", "fill") ||
            ground["width"] != "$BOX" || ground["height"] != "$BOX" ||
            tone(ground["fill"], groundDark["fill"]) != Tone.Disc
        ) {
            fail("the first shape is not the disc's ground")
        }

        val out = mutableListOf<Shape>()
        fun walk(a: Element, b: Element, outer: Matrix) {
            val attrs = a.attributes()
            val twin = b.attributes()
            if (a.tagName != b.tagName || attrs.keys != twin.keys) fail("light and dark are not the same drawing")
            (attrs.keys - PAINT).forEach { if (attrs[it] != twin[it]) fail("'$it' differs between light and dark") }
            val matrix = attrs["transform"]?.let { outer * transform(it, ::fail) } ?: outer
            if (a.tagName == "g") {
                if (attrs.keys != setOf("transform")) fail("a group may only be moved: ${attrs.keys}")
                val inner = a.children()
                val innerTwin = b.children()
                if (inner.size != innerTwin.size) fail("light and dark are not the same drawing")
                inner.zip(innerTwin).forEach { (x, y) -> walk(x, y, matrix) }
                return
            }
            val geometry = GEOMETRY[a.tagName] ?: fail("<${a.tagName}> is not a shape the app draws")
            val unknown = attrs.keys - geometry - PAINT - STROKE - "transform"
            if (unknown.isNotEmpty()) fail("<${a.tagName}> has $unknown, which the app does not draw")
            if (!attrs.keys.containsAll(geometry)) fail("<${a.tagName}> lacks one of $geometry")
            val fill = tone(attrs["fill"], twin["fill"])
            val stroke = tone(attrs["stroke"], twin["stroke"])
            if (fill == null && stroke == null) fail("a shape that paints nothing")
            if (stroke != null && stroke != Tone.Line) fail("a line in ${stroke.key}, not in the line's tone")
            if (stroke != null && (attrs["stroke-linecap"] != "round" || attrs["stroke-linejoin"] != "round")) {
                fail("a line without round caps and joins")
            }
            val width = if (stroke == null) 0.0 else attrs["stroke-width"]?.toDoubleOrNull() ?: fail("a line with no width")
            out += Shape(
                path = path(a.tagName, attrs, ::fail),
                fill = fill,
                stroke = stroke,
                // A line drawn inside a scaled group is scaled with it.
                width = width * matrix.scale(::fail),
                matrix = matrix.takeUnless { it == Matrix.SAME }?.values(),
            )
        }
        l.drop(1).zip(d.drop(1)).forEach { (a, b) -> walk(a, b, Matrix.SAME) }
        if (out.isEmpty()) fail("nothing is drawn on the disc")
        return out
    }

    private fun path(tag: String, a: Map<String, String>, fail: (String) -> Nothing): String {
        fun n(name: String) = a.getValue(name).toDoubleOrNull() ?: fail("$name is not a number")
        return when (tag) {
            "path" -> a.getValue("d").trim().also { d ->
                if (!d.startsWith("M")) fail("a path that does not begin with M")
                val unknown = d.filter { it.isLetter() }.toSet() - PATH_COMMANDS
                if (unknown.isNotEmpty()) fail("a path with $unknown, which this generator has not met")
            }
            "circle" -> oval(n("cx"), n("cy"), n("r"), n("r"))
            "ellipse" -> oval(n("cx"), n("cy"), n("rx"), n("ry"))
            else -> { // polygon
                val points = a.getValue("points").trim().split(Regex("[\\s,]+")).map {
                    it.toDoubleOrNull() ?: fail("a polygon's point is not a number")
                }
                if (points.size < MIN_POLYGON || points.size % 2 != 0) fail("a polygon without whole points")
                points.chunked(2).joinToString(" L", prefix = "M", postfix = " Z") { (x, y) -> "${fmt(x)} ${fmt(y)}" }
            }
        }
    }

    /** A circle or an ellipse as two half turns. */
    private fun oval(cx: Double, cy: Double, rx: Double, ry: Double): String =
        "M${fmt(cx - rx)} ${fmt(cy)} " +
            "a${fmt(rx)} ${fmt(ry)} 0 1 0 ${fmt(2 * rx)} 0 " +
            "a${fmt(rx)} ${fmt(ry)} 0 1 0 ${fmt(-2 * rx)} 0 Z"

    /** `translate(x y) rotate(degrees) scale(s)`, any of them, in SVG's order: the first is applied last. */
    private fun transform(text: String, fail: (String) -> Nothing): Matrix {
        var rest = text.trim()
        var matrix = Matrix.SAME
        while (rest.isNotEmpty()) {
            val match = TRANSFORM.find(rest)?.takeIf { it.range.first == 0 } ?: fail("transform '$text' is not understood")
            val numbers = match.groupValues[2].trim().split(Regex("[\\s,]+")).map {
                it.toDoubleOrNull() ?: fail("transform '$text' is not understood")
            }
            matrix *= when (match.groupValues[1]) {
                "translate" -> when (numbers.size) {
                    1 -> Matrix(1.0, 0.0, 0.0, 1.0, numbers[0], 0.0)
                    2 -> Matrix(1.0, 0.0, 0.0, 1.0, numbers[0], numbers[1])
                    else -> fail("transform '$text' is not understood")
                }
                "rotate" -> {
                    if (numbers.size != 1) fail("a turn about a point is not understood: '$text'")
                    val r = Math.toRadians(numbers[0])
                    Matrix(cos(r), sin(r), -sin(r), cos(r), 0.0, 0.0)
                }
                else -> { // scale
                    if (numbers.size != 1) fail("an uneven scale would bend a line's width: '$text'")
                    Matrix(numbers[0], 0.0, 0.0, numbers[0], 0.0, 0.0)
                }
            }
            rest = rest.substring(match.range.last + 1).trim()
        }
        return matrix
    }

    /** SVG's matrix: x' = a x + c y + e, y' = b x + d y + f. */
    private data class Matrix(val a: Double, val b: Double, val c: Double, val d: Double, val e: Double, val f: Double) {
        operator fun times(o: Matrix) = Matrix(
            a = a * o.a + c * o.b,
            b = b * o.a + d * o.b,
            c = a * o.c + c * o.d,
            d = b * o.c + d * o.d,
            e = a * o.e + c * o.f + e,
            f = b * o.e + d * o.f + f,
        )

        fun values() = listOf(a, b, c, d, e, f)

        /** How much it scales a line's width. Only a move, a turn and an even scale keep a line even. */
        fun scale(fail: (String) -> Nothing): Double {
            val x = hypot(a, b)
            val y = hypot(c, d)
            if (abs(x - y) > EVEN || abs(a * c + b * d) > EVEN) fail("a transform that bends a line's width")
            return x
        }

        companion object {
            val SAME = Matrix(1.0, 0.0, 0.0, 1.0, 0.0, 0.0)
            private const val EVEN = 1e-9
        }
    }

    private fun write(pictures: Pictures) = buildString {
        appendLine("// Generated from design/v10/brand/avatars by albayt.tokens. Do not edit: change the design's files.")
        appendLine("@file:Suppress(\"MagicNumber\", \"MaxLineLength\", \"LongMethod\", \"CyclomaticComplexMethod\", \"ktlint\")")
        appendLine()
        appendLine("package $PACKAGE")
        appendLine()
        appendLine("/** The groups of `avatars.json`, in its order, each with its pictures in theirs. */")
        appendLine("internal val pictureGroups: List<PictureGroup> = listOf(")
        pictures.groups.forEach { group ->
            appendLine("    PictureGroup(\"${group.id}\", listOf(${group.pictures.joinToString { "\"$it\"" }})),")
        }
        appendLine(")")
        appendLine()
        appendLine("/** The shapes of the picture the design names [id], or null when it names none so. */")
        appendLine("internal fun pictureDrawing(id: String): PictureDrawing? = when (id) {")
        pictures.pictures.forEachIndexed { index, picture ->
            appendLine("    \"${picture.id}\" -> picture$index()")
        }
        appendLine("    else -> null")
        appendLine("}")
        pictures.pictures.forEachIndexed { index, picture ->
            appendLine()
            appendLine("/** `${picture.id}.svg`. */")
            appendLine("private fun picture$index() = PictureDrawing(")
            appendLine("    listOf(")
            picture.shapes.forEach { shape ->
                val matrix = shape.matrix?.joinToString(prefix = "floatArrayOf(", postfix = ")") { "${fmt(it)}f" } ?: "null"
                appendLine(
                    "        PictureShape(\"${shape.path}\", ${shape.fill.code()}, ${shape.stroke.code()}, " +
                        "${fmt(shape.width)}f, $matrix),",
                )
            }
            appendLine("    ),")
            appendLine(")")
        }
    }

    private fun Tone?.code() = if (this == null) "null" else "PictureTone.$name"

    /** A number as the files write it: no trailing zeros, and never an exponent. */
    private fun fmt(value: Double): String {
        val text = java.math.BigDecimal(value).setScale(DECIMALS, java.math.RoundingMode.HALF_EVEN)
            .stripTrailingZeros().toPlainString()
        return if (text == "-0") "0" else text
    }

    private val PAINT = setOf("fill", "stroke")
    private val STROKE = setOf("stroke-width", "stroke-linecap", "stroke-linejoin")
    private val GEOMETRY = mapOf(
        "path" to setOf("d"),
        "circle" to setOf("cx", "cy", "r"),
        "ellipse" to setOf("cx", "cy", "rx", "ry"),
        "polygon" to setOf("points"),
    )

    /** The path commands the design's files use; the app's own parser reads all of them. */
    private val PATH_COMMANDS = "MmLlHhVvCcSsQqTtAaZz".toSet()
    private val TRANSFORM = Regex("(translate|rotate|scale)\\(([^)]*)\\)")
    private const val MIN_POLYGON = 6
    private const val DECIMALS = 6
}

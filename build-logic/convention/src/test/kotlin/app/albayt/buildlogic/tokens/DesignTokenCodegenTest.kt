package app.albayt.buildlogic.tokens

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** The generator against the real design/v10/tokens.json, and against broken inputs it must refuse. */
class DesignTokenCodegenTest {

    private val realTokens = File(System.getProperty("albayt.tokensFile")).readText()
    private val files = DesignTokenCodegen.generate(realTokens).associate { it.name to it.content }

    @Test
    fun `generates the six token files`() {
        assertEquals(
            setOf("Dimensions.kt", "Palette.kt", "TextRoles.kt", "Motion.kt", "Elevation.kt", "Numbers.kt"),
            files.keys,
        )
    }

    @Test
    fun `dimensions come straight from the token file`() {
        val dims = files.getValue("Dimensions.kt")
        assertTrue("val s16: Dp = 16.dp" in dims, dims) // numeric space keys become s16
        assertTrue("val screenGutter: Dp = 16.dp" in dims) // a role of space
        assertTrue("val mainSquare: Dp = 32.dp" in dims) // radius
        assertTrue("val tapTarget: Dp = 48.dp" in dims) // size
        assertTrue("val iconStroke: Dp = 1.75.dp" in dims) // a fraction keeps its fraction
        assertTrue("val inner: Dp = 12.dp" in dims) // a corner by its name
        assertTrue("val columnMaxWidth: Dp = 560.dp" in dims) // the sizes of the layout
        assertTrue("val sroles" !in dims && "val roles" !in dims, "the roles are flattened into Space")
    }

    @Test
    fun `line widths and component sizes are for the design system only`() {
        val dims = files.getValue("Dimensions.kt")
        assertTrue("internal object Border {" in dims, dims)
        assertTrue("    val strong: Dp = 1.5.dp" in dims)
        assertTrue("    val focusGap: Dp = 2.dp" in dims)
        assertTrue("internal object Measure {" in dims)
        assertTrue("    val barButton: Dp = 56.dp" in dims)
        assertTrue("\nobject Radius {" in dims && "\nobject Size {" in dims, "a screen may name a corner or a size")
    }

    @Test
    fun `both themes produce a palette with the same roles, alpha included`() {
        val palette = files.getValue("Palette.kt")
        assertTrue("val LightPalette: AppPalette" in palette)
        assertTrue("val DarkPalette: AppPalette" in palette)
        assertTrue("accent = Color(0xFFF2B705)," in palette, palette) // light
        assertTrue("accent = Color(0xFFFFD43B)," in palette) // dark
        assertTrue("scrim = Color(0x550B0B0C)," in palette) // #0B0B0C55: alpha moves to the front
        assertTrue("searchHighlight = Color(0x00000000)," in palette) // transparent, in dark
        assertTrue("colorNotes" !in palette && "Only for what is happening now" !in palette, "notes are not tokens")
    }

    @Test
    fun `the colours that do not follow the theme are generated`() {
        val palette = files.getValue("Palette.kt")
        assertTrue("val mushafPage: Color = Color(0xFFFBF8F1)" in palette, palette)
        assertTrue("class MushafPaper(\n    val paper: Color,\n    val ink: Color,\n    val muted: Color," in palette)
        val dark = palette.substringAfter("val dark: MushafPaper = MushafPaper(").substringBefore("    )")
        assertTrue("paper = Color(0xFF121214)," in dark && "ink = Color(0xFFE8E4D8)," in dark, dark)
        assertTrue("neutral = Color(0xFF2C2C30)," in dark && "shownRing = Color(0xFFFFD43B)," in dark)
        assertTrue("val moonLit: Color = Color(0xFFF1E9D2)" in palette) // colorFixed
        assertTrue("avatarFace = Color(0xFF4A4A4E)," in palette) // a profile picture's tone, in dark
        assertTrue("val doorOnBlack: Color = Color(0xFFFFD43B)" in palette)
    }

    @Test
    fun `text roles keep size, weight and line height`() {
        val text = files.getValue("TextRoles.kt")
        assertTrue("val body: TextRoleSpec = TextRoleSpec(15f, 400, 1.6f)" in text, text)
        assertTrue("val title: TextRoleSpec = TextRoleSpec(20f, 500, 1.35f)" in text)
        assertTrue("val count: TextRoleSpec = TextRoleSpec(17f, 500, 0f)" in text) // no line height: the font's own
        assertTrue("val button: TextRoleSpec = TextRoleSpec(14f, 500, 1.4f)" in text)
        assertTrue("val metaStrong: TextRoleSpec = TextRoleSpec(12f, 500, 1.5f)" in text)
        assertTrue("    caption = TextRoles.caption.style(ui)," in text, "every role gets a ready style")
    }

    @Test
    fun `motion has durations and easings`() {
        val motion = files.getValue("Motion.kt")
        assertTrue("const val base: Int = 200" in motion, motion)
        assertTrue("const val onAirPulse: Int = 1600" in motion)
        assertTrue("val leaving: Easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)" in motion)
        assertTrue("reducedMotion" !in motion && "a press, a switch" !in motion, "prose is not generated")
    }

    @Test
    fun `elevation has the three shadows and no level zero`() {
        val elevation = files.getValue("Elevation.kt")
        assertTrue("val level1: ShadowSpec = ShadowSpec(1.dp, 3.dp, Color(0x33000000))" in elevation, elevation)
        assertTrue("val level3: ShadowSpec = ShadowSpec(6.dp, 24.dp, Color(0x55000000))" in elevation)
        assertTrue("level0" !in elevation)
    }

    @Test
    fun `the designer's numbers are generated by name`() {
        val numbers = files.getValue("Numbers.kt")
        assertTrue("const val searchResult: Float = 0.75f" in numbers, numbers)
        assertTrue("const val lineHeight: Float = 1.9f" in numbers) // verseSize, measured with the page fonts
        assertTrue("const val max: Float = 2.0f" in numbers) // textScale
        assertTrue("const val large: Float = 1.5f" in numbers) // textScale: where large-text layouts start
        assertTrue("const val pressedWash: Float = 0.1f" in numbers) // share
        assertTrue("const val maxChars: Int = 300" in numbers) // chat
        assertTrue("const val autoReturnSeconds: Int = 20" in numbers) // live
        assertTrue("unit" !in numbers, "prose is not generated")
    }

    @Test
    fun `refuses a colour that is not hex`() {
        val broken = realTokens.replace("\"#F2B705\"", "\"yellow\"")
        assertFailsWith<IllegalArgumentException> { DesignTokenCodegen.generate(broken) }
    }

    @Test
    fun `refuses a Mushaf page whose two sides do not name the same colours`() {
        val broken = realTokens.replaceFirst(Regex("\"shownRing\": \"#FFD43B\""), "\"ring\": \"#FFD43B\"")
        assertFailsWith<IllegalArgumentException> { DesignTokenCodegen.generate(broken) }
    }

    @Test
    fun `refuses a colour with one theme only`() {
        val broken = realTokens.replaceFirst(Regex("\"light\": \"#FFFFFF\",\\s*"), "")
        assertFailsWith<IllegalArgumentException> { DesignTokenCodegen.generate(broken) }
    }

    @Test
    fun `refuses a weight the design does not use`() {
        val broken = realTokens.replaceFirst("\"weight\": 500", "\"weight\": 700")
        assertFailsWith<IllegalArgumentException> { DesignTokenCodegen.generate(broken) }
    }

    @Test
    fun `refuses a group it does not know`() {
        val broken = realTokens.replaceFirst("\"chat\":", "\"sound\": {\"volume\": 1}, \"chat\":")
        assertFailsWith<IllegalArgumentException> { DesignTokenCodegen.generate(broken) }
    }

    @Test
    fun `refuses a shadow it cannot read`() {
        val broken = realTokens.replace("0 1px 3px #00000033", "inset 0 0 0 1px red")
        assertFailsWith<IllegalArgumentException> { DesignTokenCodegen.generate(broken) }
    }
}

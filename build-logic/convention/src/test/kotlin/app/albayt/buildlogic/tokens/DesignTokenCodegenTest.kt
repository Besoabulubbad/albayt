package app.albayt.buildlogic.tokens

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** The generator against the real design/tokens.json, and against broken inputs it must refuse. */
class DesignTokenCodegenTest {

    private val realTokens = File(System.getProperty("albayt.tokensFile")).readText()
    private val files = DesignTokenCodegen.generate(realTokens).associate { it.name to it.content }

    @Test
    fun `generates the four token files`() {
        assertEquals(setOf("Dimensions.kt", "Palette.kt", "TextRoles.kt", "Motion.kt"), files.keys)
    }

    @Test
    fun `dimensions come straight from the token file`() {
        val dims = files.getValue("Dimensions.kt")
        assertTrue("val s16: Dp = 16.dp" in dims, dims) // numeric space keys become s16
        assertTrue("val screenPadding: Dp = 16.dp" in dims) // layout
        assertTrue("val pill: Dp = 999.dp" in dims) // radius
        assertTrue("val touchMin: Dp = 48.dp" in dims) // size
        assertTrue("val hairline: Dp = 1.dp" in dims) // border
    }

    @Test
    fun `both themes produce a palette with the same roles, alpha included`() {
        val palette = files.getValue("Palette.kt")
        assertTrue("val LightPalette: AppPalette" in palette)
        assertTrue("val DarkPalette: AppPalette" in palette)
        assertTrue("accent = Color(0xFF2F4A7A)," in palette, palette)
        assertTrue("scrim = Color(0x661D1C1A)," in palette) // #1D1C1A66: alpha moves to the front
        assertTrue("object MoonColors {" in palette && "val lit: Color = Color(0xFFF1E9D2)" in palette)
        assertTrue("\$note" !in palette, "notes are documentation, not tokens")
    }

    @Test
    fun `text roles keep font, size, weight and line height`() {
        val text = files.getValue("TextRoles.kt")
        assertTrue("val body: TextRoleSpec = TextRoleSpec(FontRole.Ui, 15f, 400, 1.6f)" in text, text)
        assertTrue("val title: TextRoleSpec = TextRoleSpec(FontRole.Ui, 18f, 500, 1.4f)" in text)
        // The card Quran font is drawn with Digital Khatt (ADR 0013, ADR 0018); no weight means 400.
        assertTrue("val quranCard: TextRoleSpec = TextRoleSpec(FontRole.Quran, 18f, 400, 2.15f)" in text)
        assertTrue("val verseNumber: TextRoleSpec = TextRoleSpec(FontRole.Ui, 13f, 400, 0f)" in text) // the font's own
        assertTrue("    quranCard = TextRoles.quranCard.style(ui, quran)," in text, "every role gets a ready style")
    }

    @Test
    fun `motion has durations and easings`() {
        val motion = files.getValue("Motion.kt")
        assertTrue("const val sheet: Int = 280" in motion, motion)
        assertTrue("val standard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)" in motion)
        assertTrue("reducedMotion" !in motion, "prose is not generated")
    }

    @Test
    fun `refuses a colour that is not hex`() {
        val broken = realTokens.replace("\"#2F4A7A\"", "\"navy\"")
        assertFailsWith<IllegalArgumentException> { DesignTokenCodegen.generate(broken) }
    }

    @Test
    fun `refuses a weight the design does not use`() {
        val broken = realTokens.replaceFirst("\"weight\": 500", "\"weight\": 700")
        assertFailsWith<IllegalArgumentException> { DesignTokenCodegen.generate(broken) }
    }
}

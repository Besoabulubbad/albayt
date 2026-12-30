package app.albayt.core.designsystem.tokens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import app.albayt.core.designsystem.LightMushafPage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * WCAG AA contrast for every pair of colours the components put together, in both themes and on both Mushaf pages
 * (docs/guides/quality-bar.md). Words need 4.5:1; the outline of a control needs 3:1 and is marked so.
 *
 * The accent as a fill is not in this list against the background: in the light theme it is never text or a thin
 * line on white, and what it marks is also said in words (design v10, `colorNotes`).
 */
class ContrastTest {

    private data class Pair(val name: String, val text: Color, val background: Color, val minimum: Double)

    private fun pairs(p: AppPalette, theme: String) = listOf(
        Pair("$theme text on bg", p.text, p.bg, NORMAL),
        Pair("$theme text on surface", p.text, p.surface, NORMAL),
        Pair("$theme text on surface2", p.text, p.surface2, NORMAL),
        Pair("$theme textMuted on bg", p.textMuted, p.bg, NORMAL),
        Pair("$theme textMuted on surface", p.textMuted, p.surface, NORMAL),
        Pair("$theme textMuted on surface2", p.textMuted, p.surface2, NORMAL),
        Pair("$theme onAccent on accent (a main button, the play button)", p.onAccent, p.accent, NORMAL),
        Pair("$theme accentInk on bg", p.accentInk, p.bg, NORMAL),
        Pair("$theme accentInk on surface", p.accentInk, p.surface, NORMAL),
        Pair("$theme onAccentTint on accentTint", p.onAccentTint, p.accentTint, NORMAL),
        Pair("$theme danger on bg", p.danger, p.bg, NORMAL),
        Pair("$theme bg on text (a chosen chip, a line of confirmation, the ayah bar)", p.bg, p.text, NORMAL),
        Pair("$theme line on bg (the outline of a field, a chip, a button)", p.line, p.bg, GRAPHIC),
    )

    /** A matched word: on its band in the light theme; in the dark theme no band, and the word is the accent. */
    private fun match(p: AppPalette, theme: String) = if (p.searchHighlight.alpha > 0f) {
        Pair("$theme text on searchHighlight", p.text, p.searchHighlight, NORMAL)
    } else {
        Pair("$theme matched word in accentInk on bg", p.accentInk, p.bg, NORMAL)
    }

    private fun page(page: MushafPaper, name: String) = listOf(
        Pair("$name page: ink on paper", page.ink, page.paper, NORMAL),
        Pair("$name page: the quiet words on paper", page.muted, page.paper, NORMAL),
        Pair("$name page: ink on the band of a selected ayah", page.ink, page.neutral, NORMAL),
        Pair("$name page: ink on the band of the recited ayah", page.ink, page.recited, NORMAL),
        Pair("$name page: ink on the band of the ayah shown to the listeners", page.ink, page.shown, NORMAL),
        Pair("$name page: the ring of the shown ayah on paper", page.shownRing, page.paper, GRAPHIC),
    )

    /**
     * What the app's own components draw straight on the page's paper, in the palette of the page's side (`OnPaper`):
     * the words and the outlined button of a page that could not be opened, the focus ring of the reader's controls,
     * the fill of the ayah bar and of the line of confirmation, which must stand out from the paper under them, and
     * the reader's player bar, whose outline is its edge on the paper. «لون الصفحة» may set the page apart from the
     * app, and these follow the page. What the player bar holds is on its own `bg`, the pairs of its palette above.
     */
    private fun onPaper(p: AppPalette, page: MushafPaper, name: String) = listOf(
        Pair("$name page: the app's text on paper", p.text, page.paper, NORMAL),
        Pair("$name page: the app's textMuted on paper", p.textMuted, page.paper, NORMAL),
        Pair("$name page: the outline of a button on paper", p.line, page.paper, GRAPHIC),
        Pair("$name page: the focus ring on paper", p.accentInk, page.paper, GRAPHIC),
        Pair("$name page: the ayah bar and the line of confirmation on paper", p.text, page.paper, GRAPHIC),
        Pair("$name page: the player bar's outline on paper", p.line, page.paper, GRAPHIC),
    )

    /**
     * A pressed component is washed with a tenth of the ink on its fill (the board's K1). Its words must still be
     * read on the washed fill: the rule was chosen so that every fill keeps its colour and its contrast.
     */
    private fun pressed(p: AppPalette, theme: String) = listOf(
        Triple("bg", p.bg, p.text),
        Triple("surface", p.surface, p.text),
        Triple("surface2", p.surface2, p.text),
        Triple("accent (the main button)", p.accent, p.onAccent),
        Triple("text (a chosen chip, the ayah bar, a line of confirmation)", p.text, p.bg),
        Triple("accentTint", p.accentTint, p.onAccentTint),
        Triple("bg, by the delete button", p.bg, p.danger),
    ).map { (name, fill, ink) ->
        Pair("$theme pressed $name", ink, ink.copy(alpha = Shares.pressedWash).compositeOver(fill), NORMAL)
    }

    /** The focus ring stands on the page, outside its component. */
    private fun focus(p: AppPalette, theme: String) =
        listOf(Pair("$theme focus ring on bg", p.accentInk, p.bg, GRAPHIC))

    @Test
    fun `the_recited_band_is_the_accent_tint_of_its_own_side`() {
        assertEquals(LightPalette.accentTint, MushafPapers.light.recited)
        assertEquals(DarkPalette.accentTint, MushafPapers.dark.recited)
    }

    @Test
    fun `every_pair_meets_WCAG_AA_in_both_themes_and_on_both_pages`() {
        val all = pairs(LightPalette, "light") + pairs(DarkPalette, "dark") +
            match(LightPalette, "light") + match(DarkPalette, "dark") +
            pressed(LightPalette, "light") + pressed(DarkPalette, "dark") +
            focus(LightPalette, "light") + focus(DarkPalette, "dark") +
            page(LightMushafPage, "light") + page(MushafPapers.dark, "dark") +
            onPaper(LightPalette, LightMushafPage, "light") + onPaper(DarkPalette, MushafPapers.dark, "dark")
        val report = all.map { it to ratio(it.text, it.background) }
        val failures = report.filter { (pair, value) -> value < pair.minimum }
        assertTrue(
            failures.isEmpty(),
            "Below WCAG AA:\n" + failures.joinToString("\n") { (pair, value) ->
                "  ${pair.name}: ${round(value)}:1 (needs ${pair.minimum}:1)"
            },
        )
    }

    private fun ratio(a: Color, b: Color): Double {
        val la = a.luminance() + 0.05
        val lb = b.luminance() + 0.05
        return maxOf(la, lb) / minOf(la, lb)
    }

    private fun round(value: Double) = (value * 100).toInt() / 100.0

    private companion object {
        const val NORMAL = 4.5
        const val GRAPHIC = 3.0
    }
}

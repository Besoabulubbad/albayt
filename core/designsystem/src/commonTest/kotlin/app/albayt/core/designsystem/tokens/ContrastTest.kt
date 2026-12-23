package app.albayt.core.designsystem.tokens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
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

    private fun page(paper: MushafPaper, selection: Color, recited: Color, name: String) = listOf(
        Pair("$name page: ink on paper", paper.ink, paper.paper, NORMAL),
        Pair("$name page: ink on the selection band", paper.ink, selection, NORMAL),
        Pair("$name page: ink on the recited band", paper.ink, recited, NORMAL),
    )

    @Test
    fun `every_pair_meets_WCAG_AA_in_both_themes_and_on_both_pages`() {
        val all = pairs(LightPalette, "light") + pairs(DarkPalette, "dark") +
            match(LightPalette, "light") + match(DarkPalette, "dark") +
            page(MushafPapers.light, PageBands.selectionOnLight, LightPalette.accentTint, "light") +
            page(MushafPapers.dark, PageBands.selectionOnDark, DarkPalette.accentTint, "dark")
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

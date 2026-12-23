package app.qurancommunity.core.designsystem.tokens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * WCAG contrast for every pair design v8 §2 lists, in both themes ("Every text pair below passes WCAG AA (4.5:1 for
 * text, 3:1 for icons)"). Text needs 4.5:1; pairs used only for icons or dots need 3:1 and are marked so.
 */
class ContrastTest {

    private data class Pair(val name: String, val text: Color, val background: Color, val minimum: Double)

    // Every text pair design v8 §2 lists with a contrast figure, in both themes.
    private fun pairs(p: AppPalette, theme: String) = listOf(
        Pair("$theme text on bg", p.text, p.bg, NORMAL),
        Pair("$theme text on surface", p.text, p.surface, NORMAL),
        Pair("$theme textMuted on bg", p.textMuted, p.bg, NORMAL),
        Pair("$theme textMuted on surface", p.textMuted, p.surface, NORMAL),
        Pair("$theme textFaint on bg", p.textFaint, p.bg, NORMAL),
        Pair("$theme iconQuiet on bg (icons only, never text)", p.iconQuiet, p.bg, GRAPHIC),
        Pair("$theme accent on bg", p.accent, p.bg, NORMAL),
        Pair("$theme accent on accentTint", p.accent, p.accentTint, NORMAL),
        Pair("$theme onAccent on accent", p.onAccent, p.accent, NORMAL),
        Pair("$theme onAccentMuted on accent", p.onAccentMuted, p.accent, NORMAL),
        Pair("$theme text on selection", p.text, p.selection, NORMAL),
        Pair("$theme onReflectTint on reflectTint", p.onReflectTint, p.reflectTint, NORMAL),
        Pair("$theme noteText on noteBg", p.noteText, p.noteBg, NORMAL),
        Pair("$theme danger on surface", p.danger, p.surface, NORMAL),
        Pair("$theme live dot on bg", p.live, p.bg, GRAPHIC),
        Pair("$theme onInverse on inverse", p.onInverse, p.inverse, NORMAL),
        Pair("$theme onInverseMuted on inverse", p.onInverseMuted, p.inverse, NORMAL),
        Pair("$theme Toast action onAccentMuted on inverse", p.onAccentMuted, p.inverse, NORMAL),
        Pair("$theme formAlt on surface", p.formAlt, p.surface, NORMAL),
        Pair("$theme text on mushafBg", p.text, p.mushafBg, NORMAL),
    )

    @Test
    fun `every_named_pair_meets_WCAG_AA_in_both_themes`() {
        val all = pairs(LightPalette, "light") + pairs(DarkPalette, "dark")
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

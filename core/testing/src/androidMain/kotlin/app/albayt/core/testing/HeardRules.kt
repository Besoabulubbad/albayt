package app.albayt.core.testing

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule

/**
 * What must hold of every page for a person who hears it instead of seeing it (docs/testing/README.md, "Screen
 * readers"). [ScreenshotSuite] asks it of every page it draws, so a new page is held to it without a test of its own:
 *
 * 1. **What can be pressed has a name.** One without is met as a button that says nothing.
 * 2. **What is said to be chosen, or not, can be pressed,** or is off. Where the choice is said by one part and the
 *    press belongs to another, a screen reader meets the press alone and never says what is chosen.
 * 3. **A field has a name,** also once something is written in it.
 */
object HeardRules {

    /** What breaks a rule on the page [compose] shows, each in words; empty when all hold. */
    fun broken(compose: ComposeContentTestRule): List<String> =
        compose.onAllNodes(isRoot()).fetchSemanticsNodes().flatMap(::inside)

    private fun inside(node: SemanticsNode): List<String> = listOfNotNull(fault(node)) + node.children.flatMap(::inside)

    private fun fault(node: SemanticsNode): String? {
        val said = node.config
        val name = said.getOrNull(SemanticsProperties.ContentDescription).orEmpty() +
            said.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
        val named = name.any { it.isNotBlank() }
        val pressed = SemanticsActions.OnClick in said
        val where = "at ${node.boundsInRoot}"
        return when {
            SemanticsProperties.EditableText in said && !named -> "a field without a name $where"
            pressed && !named -> "a press without a name $where"
            SemanticsProperties.Selected in said && !pressed && SemanticsProperties.Disabled !in said ->
                "said to be chosen or not, and cannot be pressed: ${name.joinToString()} $where"
            else -> null
        }
    }
}

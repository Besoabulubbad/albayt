package app.albayt.core.designsystem

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import app.albayt.core.testing.HeardRules
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertContains
import kotlin.test.assertEquals

/**
 * The rule every page of the app is held to where its picture is drawn (`HeardRules`), shown each fault it is there
 * for: one that never failed would prove nothing.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class HeardRulesTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun a_press_without_a_name_is_found() = finds("a press without a name") {
        Box(Modifier.size(48.dp).clickable { })
    }

    @Test
    fun a_choice_said_beside_its_press_is_found() = finds("said to be chosen or not, and cannot be pressed") {
        Box(Modifier.semantics { selected = true }) { BasicText("قرّاء", Modifier.clickable { }) }
    }

    @Test
    fun words_that_take_the_press_with_them_are_found() =
        finds("said to be chosen or not, and cannot be pressed: الليلة ٢٠") {
            val words = Modifier.clearAndSetSemantics {
                contentDescription = "الليلة ٢٠"
                selected = false
            }
            Box(Modifier.size(48.dp).then(words).clickable { })
        }

    @Test
    fun a_field_without_a_name_is_found_also_once_it_is_written_in() = finds("a field without a name") {
        BasicTextField("عمّان", onValueChange = { })
    }

    @Test
    fun a_page_that_keeps_the_rule_has_no_fault() {
        compose.setContent {
            Box {
                BasicText("قرّاء", Modifier.semantics { selected = true }.clickable { })
                BasicTextField("عمّان", onValueChange = { }, Modifier.semantics { contentDescription = "ابحث" })
            }
        }
        assertEquals(emptyList(), HeardRules.broken(compose))
    }

    private fun finds(fault: String, page: @Composable () -> Unit) {
        compose.setContent { page() }
        val broken = HeardRules.broken(compose)
        assertEquals(1, broken.size, "one fault: $broken")
        assertContains(broken.single(), fault)
    }
}

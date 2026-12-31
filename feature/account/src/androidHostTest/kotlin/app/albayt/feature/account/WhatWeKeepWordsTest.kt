package app.albayt.feature.account

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import app.albayt.core.designsystem.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/**
 * What «ما نحفظه عنك» says of the install's number, read on the page itself: the page is longer than any picture of
 * it, and these words are under its edge (docs/specs/screens/account.md, "exactly as it is").
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class WhatWeKeepWordsTest {

    @get:Rule
    val compose = createComposeRule()

    private fun shown(state: WhatWeKeepUiState) = compose.setContent { AppTheme { WhatWeKeepScreen(state, {}) } }

    private fun saying(words: String): Int =
        compose.onAllNodes(hasText(words, substring = true), useUnmergedTree = true).fetchSemanticsNodes().size

    @Test
    fun a_phone_nobody_is_signed_in_on_listens_for_new_versions_alone() {
        shown(WhatWeKeepUiState(counts = true, counting = true, told = true))
        assertEquals(1, saying(HEAD_OF_THE_ROW))
        assertEquals(1, saying("خبر النسخة الجديدة فور نشرها. لا اسم ولا رقم هاتف."))
        assertEquals(0, saying("مواعيد البث تغيّرت"))
    }

    @Test
    fun a_signed_in_persons_phone_also_hears_that_the_lives_schedule_changed() {
        shown(WhatWeKeepUiState(counts = true, counting = true, told = true, signedIn = true))
        assertEquals(1, saying("وأن مواعيد البث تغيّرت أو أن إعلانًا أُرسل ما دمت داخلًا بحسابك. لا اسم ولا رقم هاتف."))
    }

    @Test
    fun and_where_the_number_is_kept_as_the_phones_address_it_says_that_too() {
        shown(WhatWeKeepUiState(counts = true, counting = true, told = true, signedIn = true, addressKept = true))
        val said = "وأن مواعيد البث تغيّرت أو أن إعلانًا أُرسل ما دمت داخلًا بحسابك. " +
            "وهو نفسه عنوان هاتفك المحفوظ مع حسابك."
        assertEquals(1, saying(said))
    }

    @Test
    fun a_thing_that_is_kept_is_heard_with_the_line_under_it() {
        shown(WhatWeKeepUiState(counts = true, counting = true, signedIn = true))
        listOf(
            "بريد الدخول" to "يراه المشرف العام وحده",
            "طلبك أن تتلو ، ومحادثته" to "يُحذفان بعد ثلاثين يومًا من الرد",
            "من له دور في البيت" to "المشرفون والقرّاء لا يُعدّ استخدامهم.",
        ).forEach { (what, more) -> compose.onNode(hasText(what) and hasText(more)).assertExists() }
    }

    @Test
    fun a_build_that_is_told_of_no_version_has_no_such_row() {
        shown(WhatWeKeepUiState(counts = true, counting = true, signedIn = true))
        // Not the row's own title: the row of the usage counts begins with the same words.
        assertEquals(0, saying(HEAD_OF_THE_ROW))
    }

    private companion object {
        const val HEAD_OF_THE_ROW = "ليصلك خبر التحديث"
    }
}

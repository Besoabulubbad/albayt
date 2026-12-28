package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.person.PersonPictures
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A person, as drawn (design v10 A1, A1b, A1d, O3, O4, and the people of L3c and M5): the circle, the role's tag, the
 * account's head and a person's row, laid out for real on the narrowest phone and read from the semantics tree. What
 * a screen reader is told of a person, which number draws a picture and which the letter, how large each target is,
 * and where a button goes at large text.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
class PersonPiecesTest {

    @get:Rule
    val compose = createComposeRule()

    private var scale by mutableFloatStateOf(1f)
    private val pressed = mutableListOf<String>()
    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private val noButton = SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick)

    private fun show(content: @Composable () -> Unit) = compose.setContent {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
            AppTheme { Column(Modifier.fillMaxSize()) { content() } }
        }
    }

    private fun SemanticsNodeInteraction.place(): Rect =
        getBoundsInRoot().let { Rect(it.left.value, it.top.value, it.right.value, it.bottom.value) }

    /** Where a press reaches the node, in dp. */
    private fun SemanticsNodeInteraction.touched(): Rect {
        val node = fetchSemanticsNode()
        val pixels = node.layoutInfo.density.density
        val touch = node.touchBoundsInRoot
        return Rect(touch.left / pixels, touch.top / pixels, touch.right / pixels, touch.bottom / pixels)
    }

    /** The letter a circle draws, wherever a screen reader is told of it or not. */
    private fun letters(letter: String) = compose.onAllNodes(hasText(letter), useUnmergedTree = true)

    @Test
    fun a_circle_draws_the_first_letter_until_a_picture_is_chosen_and_for_any_number_that_is_no_pictures() {
        var picture by mutableStateOf<Int?>(null)
        show { PersonCircle(SALMA, Modifier.testTag(CIRCLE), picture = picture) }
        letters(LETTER).assertCountEquals(1)

        PersonPictures.numbers.forEach { number ->
            picture = number
            letters(LETTER).assertCountEquals(0)
        }
        listOf(0, -1, PersonPictures.COUNT + 1, Int.MAX_VALUE).forEach { number ->
            picture = number
            letters(LETTER).assertCountEquals(1)
        }
    }

    @Test
    fun a_circle_is_32_40_or_52_across_whatever_it_shows_and_whatever_the_text_size() {
        var size by mutableStateOf(PersonCircleSize.Small)
        var picture by mutableStateOf<Int?>(null)
        var voice by mutableStateOf<PersonVoice>(PersonVoice.Still)
        var mic by mutableStateOf<PersonMic?>(null)
        show { PersonCircle(SALMA, Modifier.testTag(CIRCLE), picture, size, voice = voice, mic = mic) }
        fun circle() = compose.onNodeWithTag(CIRCLE).place()

        mapOf(PersonCircleSize.Small to SMALL, PersonCircleSize.Medium to MEDIUM, PersonCircleSize.Large to LARGE)
            .forEach { (which, across) ->
                size = which
                for (number in listOf(null, PICTURE)) {
                    picture = number
                    for (text in listOf(1f, LARGE_TEXT, LARGEST_TEXT)) {
                        scale = text
                        assertEquals(across, circle().width, HAIR, "$which, picture $number, text $text")
                        assertEquals(across, circle().height, HAIR)
                    }
                }
                scale = 1f
                // The ring and the microphone's mark stand outside the circle and take no room of their own.
                voice = PersonVoice.Heard { 1f }
                mic = PersonMic.Open
                assertEquals(across, circle().width, HAIR, "$which, speaking, with the mark")
                assertEquals(across, circle().height, HAIR)
                voice = PersonVoice.Still
                mic = null
            }
    }

    @Test
    fun a_circle_beside_words_that_name_the_person_tells_a_screen_reader_nothing() {
        show { PersonCircle(SALMA, Modifier.testTag(CIRCLE), voice = PersonVoice.Heard(), mic = PersonMic.Closed) }
        compose.onAllNodes(hasText(LETTER)).assertCountEquals(0)
        val node = compose.onNodeWithTag(CIRCLE).fetchSemanticsNode()
        assertEquals(null, node.config.getOrNull(SemanticsProperties.ContentDescription))
        assertEquals(null, node.config.getOrNull(SemanticsProperties.StateDescription))
        compose.onAllNodes(hasClickAction()).assertCountEquals(0)
    }

    @Test
    fun a_circle_that_stands_alone_says_the_name_the_role_and_the_state() {
        var said by mutableStateOf(PersonSaid(PersonRole.Reciter, RECITING))
        var picture by mutableStateOf<Int?>(null)
        show { PersonCircle(ANAN, picture = picture, voice = PersonVoice.Heard(), mic = PersonMic.Open, said = said) }
        compose.onNode(hasContentDescription("$ANAN ، قارئ") and hasStateDescription(RECITING)).assertExists()
        compose.onAllNodes(hasText("ع")).assertCountEquals(0)

        // The same is said with a picture: the picture's own name is for the page where it is chosen.
        picture = PICTURE
        compose.onNode(hasContentDescription("$ANAN ، قارئ") and hasStateDescription(RECITING)).assertExists()

        said = PersonSaid(PersonRole.SeniorModerator, MIC_CLOSED)
        compose.onNode(hasContentDescription("$ANAN ، مشرف أول") and hasStateDescription(MIC_CLOSED)).assertExists()

        // A member holds no role: the name alone, and the state.
        said = PersonSaid(state = HAND)
        compose.onNode(hasContentDescription(ANAN) and hasStateDescription(HAND)).assertExists()

        said = PersonSaid()
        compose.onNodeWithContentDescription(ANAN)
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))
    }

    @Test
    fun a_circle_that_can_be_pressed_is_a_button_of_48_even_at_32() {
        show {
            PersonCircle(ANAN, size = PersonCircleSize.Small, said = PersonSaid(state = RECITING)) { pressed += ANAN }
        }
        val circle = compose.onNode(hasContentDescription(ANAN) and button)
        circle.assertHasClickAction().performClick()
        assertEquals(listOf(ANAN), pressed)
        val touch = circle.touched()
        assertTrue(touch.width >= TARGET - HAIR && touch.height >= TARGET - HAIR, "pressed over $touch")
    }

    @Test
    fun a_roles_tag_says_the_boards_word_for_each_role() {
        show { PersonRole.entries.forEach { RoleTag(it) } }
        val words = mapOf(
            PersonRole.Reciter to "قارئ",
            PersonRole.Moderator to "مشرف",
            PersonRole.SeniorModerator to "مشرف أول",
            PersonRole.Owner to "مشرف عام",
        )
        assertEquals(PersonRole.entries.toSet(), words.keys)
        words.values.forEach { compose.onNodeWithText(it).assertExists() }
    }

    @Test
    fun the_main_pages_head_draws_the_first_letter_of_a_whole_name_by_the_rule_every_circle_has() {
        show {
            MainHead(
                "البيت",
                moon = null,
                account = HeadAccount.Initials(" $FULL_NAME", ACCOUNT) { pressed += ACCOUNT },
            )
        }
        letters(FULL_NAME.take(1)).assertCountEquals(1)
        letters(FULL_NAME).assertCountEquals(0)
    }

    @Test
    fun a_numbered_row_is_read_as_one_its_number_then_its_sentence() {
        show { NumberedRow("٣", "لا إعلانات ولا ترويج.") }
        compose.onNode(hasText("٣") and hasText("لا إعلانات ولا ترويج.")).assertExists()
    }

    @Test
    fun the_main_pages_head_shows_the_persons_picture_and_stays_the_way_to_the_account() {
        var picture by mutableStateOf<Int?>(null)
        show {
            MainHead(
                "البيت",
                moon = null,
                account = HeadAccount.Initials(LETTER, ACCOUNT, picture) { pressed += ACCOUNT },
            )
        }
        letters(LETTER).assertCountEquals(1)
        compose.onNode(hasContentDescription(ACCOUNT) and button).assertHasClickAction()

        picture = PICTURE
        letters(LETTER).assertCountEquals(0)
        val account = compose.onNode(hasContentDescription(ACCOUNT) and button)
        account.assertHasClickAction().performClick()
        assertEquals(listOf(ACCOUNT), pressed)
        assertTrue(account.touched().width >= TARGET - HAIR && account.touched().height >= TARGET - HAIR)
        // What the circle draws is not read out: it says where it leads.
        compose.onAllNodes(hasText(LETTER)).assertCountEquals(0)
    }

    @Composable
    private fun OwnHead(role: PersonRole? = PersonRole.Moderator, picture: Int? = null) = AccountHead(
        name = SALMA,
        pictureNumber = picture,
        role = role,
        line = SINCE,
        number = NUMBER,
        copy = HeadAct(COPY) { pressed += COPY },
        picture = HeadAct(PICTURES) { pressed += PICTURES },
        edit = HeadAct(EDIT) { pressed += EDIT },
    )

    @Test
    fun the_persons_own_head_says_who_they_are_and_offers_the_pictures_the_copy_and_the_edit() {
        show { OwnHead() }
        // One thing for a screen reader: the name, the role's word, since when.
        compose.onNode(hasText(SALMA) and hasText("مشرف") and hasText(SINCE)).assertExists()
        compose.onAllNodes(hasText(LETTER)).assertCountEquals(0)

        compose.onNode(hasContentDescription(PICTURES) and button).performClick()
        compose.onNode(hasText(EDIT) and button).performClick()
        val copy = compose.onNode(hasText(NUMBER) and button)
        val does = copy.fetchSemanticsNode().config[SemanticsActions.OnClick].label
        assertEquals(COPY, does, "a screen reader hears what a press on the number does")
        copy.performClick()
        assertEquals(listOf(PICTURES, EDIT, COPY), pressed)
        compose.onAllNodes(hasClickAction()).assertCountEquals(3)
    }

    @Test
    fun the_heads_three_targets_are_whole_and_the_number_takes_only_its_line() {
        for (text in listOf(1f, LARGE_TEXT, LARGEST_TEXT)) {
            scale = text
            if (text == 1f) show { OwnHead() }
            val copy = compose.onNode(hasText(NUMBER) and button)
            val circle = compose.onNodeWithContentDescription(PICTURES)
            val edit = compose.onNode(hasText(EDIT) and button)
            listOf(copy, circle, edit).forEach { target ->
                val touch = target.touched()
                assertTrue(touch.height >= TARGET - HAIR, "at $text: pressed over $touch")
            }
            assertTrue(circle.touched().width >= TARGET - HAIR)
            assertEquals(LARGE, circle.place().width, HAIR, "the circle of 52 is its own target")
            // The line of the number is as tall as its words: its target lies over what is around it.
            val since = compose.onNode(hasText(SALMA) and hasText(SINCE)).place()
            val number = compose.onNodeWithText(NUMBER, useUnmergedTree = true).place()
            assertTrue(number.top - since.bottom < TARGET / 4, "at $text: the number is pushed away from its head")
        }
    }

    @Test
    fun from_large_text_the_heads_chip_goes_under_its_words_at_the_end() {
        show { OwnHead() }
        fun words() = compose.onNode(hasText(SALMA) and hasText(SINCE)).place()
        fun chip() = compose.onNode(hasText(EDIT) and button).place()
        for (beside in listOf(1f, MID_TEXT)) {
            scale = beside
            assertTrue(chip().top < words().bottom, "at $beside the chip stands beside the words")
            assertTrue(chip().right <= words().left, "at the end: to the left of the words, in Arabic")
        }
        for (under in listOf(LARGE_TEXT, LARGEST_TEXT)) {
            scale = under
            val number = compose.onNodeWithText(NUMBER, useUnmergedTree = true).place()
            assertTrue(chip().top >= number.bottom - HAIR, "at $under the chip is under the words")
            assertEquals(GUTTER, chip().left, TARGET / 2, "and at the end")
        }
    }

    @Test
    fun another_persons_head_shows_what_it_is_given_and_offers_nothing() {
        var email by mutableStateOf<String?>(EMAIL)
        show {
            AccountHead(ABU_YUSUF, role = PersonRole.Moderator, line = FULL_NAME, latin = email, number = NUMBER)
        }
        compose.onNode(
            hasText(ABU_YUSUF) and hasText("مشرف") and hasText(FULL_NAME) and hasText(EMAIL) and hasText(NUMBER),
        )
            .assert(noButton)
        compose.onAllNodes(hasClickAction()).assertCountEquals(0)

        // A «مشرف أول» is given no email, and the head draws none.
        email = null
        compose.onAllNodes(hasText(EMAIL)).assertCountEquals(0)
        compose.onNode(hasText(ABU_YUSUF) and hasText(FULL_NAME) and hasText(NUMBER)).assertExists()
    }

    @Test
    fun a_persons_row_is_read_as_one_and_is_a_button_only_when_it_opens_something() {
        var opens by mutableStateOf(true)
        show {
            RowList {
                PersonRow(
                    name = ABU_YUSUF,
                    role = PersonRole.Moderator,
                    lines = listOf(FULL_NAME),
                    latin = EMAIL,
                    account = true,
                    trailing = RowTrailing.Chevron,
                    onClick = if (opens) ({ pressed += ABU_YUSUF }) else null,
                )
            }
        }
        val row = compose.onNode(hasText(ABU_YUSUF) and hasText("مشرف") and hasText(FULL_NAME) and hasText(EMAIL))
        row.assert(button).performClick()
        assertEquals(listOf(ABU_YUSUF), pressed)
        compose.onAllNodes(hasText("أ")).assertCountEquals(0)
        assertTrue(row.place().height >= ACCOUNT_ROW - HAIR, "a row of the accounts is at least 56: ${row.place()}")

        opens = false
        compose.onNode(hasText(ABU_YUSUF) and hasText(FULL_NAME)).assert(noButton)
        compose.onAllNodes(hasClickAction()).assertCountEquals(0)
    }

    @Test
    fun a_rows_button_stands_beside_its_words_and_goes_under_them_from_large_text() {
        show {
            RowList(inSheet = true) {
                PersonRow(HUDA, lines = listOf(ASKED), trailing = RowTrailing.Button(ACCEPT, { pressed += ACCEPT }))
            }
        }
        fun words() = compose.onNodeWithText(ASKED, useUnmergedTree = true).place()
        fun accept() = compose.onNode(hasText(ACCEPT) and button)
        assertTrue(accept().place().top < words().bottom, "beside the words at ordinary text")
        assertTrue(compose.onNode(hasText(HUDA) and hasText(ASKED)).place().height >= TARGET - HAIR)
        accept().performClick()
        assertEquals(listOf(ACCEPT), pressed)

        scale = LARGE_TEXT
        assertTrue(accept().place().top >= words().bottom - HAIR, "under the words from 150%")
        assertTrue(accept().touched().height >= TARGET - HAIR)
    }

    private companion object {
        const val CIRCLE = "circle"
        const val SALMA = "سلمى"
        const val LETTER = "س"
        const val ANAN = "عنان"
        const val ABU_YUSUF = "أبو يوسف"
        const val FULL_NAME = "أحمد سليم"
        const val EMAIL = "ahmad@example.com"
        const val HUDA = "هدى"
        const val ASKED = "منذ دقيقة"
        const val ACCEPT = "اقبل"
        const val SINCE = "في البيت منذ مارس ٢٠٢٦"
        const val NUMBER = "رقم الحساب ٤٨٢١٧٧٣٠"
        const val ACCOUNT = "حسابي"
        const val COPY = "انسخ"
        const val PICTURES = "صورتك"
        const val EDIT = "عدّل"
        const val RECITING = "يقرأ الآن"
        const val MIC_CLOSED = "الميكروفون مغلق"
        const val HAND = "يطلب الانضمام"

        const val PICTURE = 9
        const val SMALL = 32f
        const val MEDIUM = 40f
        const val LARGE = 52f
        const val TARGET = 48f
        const val ACCOUNT_ROW = 56f
        const val GUTTER = 16f
        const val MID_TEXT = 1.3f
        const val LARGE_TEXT = 1.5f
        const val LARGEST_TEXT = 2f

        /** Half a pixel on the test's screen, in dp. */
        const val HAIR = 0.34f
    }
}

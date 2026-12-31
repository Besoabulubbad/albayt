package app.albayt.feature.live

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.live.Ayah
import app.albayt.core.live.Phase
import app.albayt.core.live.SubjectId
import app.albayt.core.realtime.Subject
import app.albayt.feature.live.LiveSaid.Pressed
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/** A question about an ayah on the listener's page, laid out and read (design v10 L3a, L3d, L3e, L3f). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OwnQuestionScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private var shown by mutableStateOf(LiveUiState())
    private var textScale by mutableStateOf(1f)
    private val asked = mutableListOf<LiveIntent>()
    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private val radio = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)

    private fun show(
        band: Int = 1,
        phase: Phase = Phase.Reciting,
        standing: Standing = Standing.Listens(HandIs.Down),
        sheet: AskSheet? = null,
        said: LiveSaid? = null,
        returning: Boolean = false,
        chatOpen: Boolean = false,
    ) {
        val first = shown == LiveUiState()
        val reciting = phase == Phase.Reciting
        val place = if (reciting) LiveSamples.wheel(band, 1) else LiveSamples.wheel(1, fixed = FixedWhy.Chosen)
        shown = LiveUiState(
            title = "تلاوة المساء",
            page = LivePage.OnAir(OnAirLive(phase, 1420, emptyList(), 9, chatOpen, place), returning),
            signedIn = true,
            standing = standing,
            asks = true,
            askSheet = sheet,
            said = said,
            chat = ChatIs(isOpen = chatOpen, writing = if (chatOpen) Writing.Open else Writing.Closed),
        )
        if (first) {
            compose.setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, textScale)) {
                    AppTheme { LiveScreen(shown, { asked += it }, still = true) }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun press(it: SemanticsNodeInteraction): LiveIntent {
        asked.clear()
        it.performClick()
        return asked.single()
    }

    private fun named(words: String) = compose.onNode(hasText(words) and button)

    @Test
    fun the_button_names_the_ayah_in_the_band_and_stands_beside_the_hand_while_he_recites() {
        show()
        assertEquals(LiveIntent.Ask, press(named("اسأل عن الآية ١٤٣")))
        val hand = compose.onNode(hasContentDescription("اطلب الانضمام") and button)
        hand.assertExists()
        assertTrue(hand.getBoundsInRoot().left > named("اسأل عن الآية ١٤٣").getBoundsInRoot().left, "at the start")
        show(band = 0)
        named("اسأل عن الآية ١٤٢").assertExists()

        show(standing = Standing.None)
        named("اسأل عن الآية ١٤٣").assertExists()
        show(standing = Standing.Seated(OwnMicrophoneIs.HeldClosed))
        named("اسأل عن الآية ١٤٣").assertExists()
        show(returning = true)
        named("اسأل عن الآية ١٤٣").assertIsNotEnabled()
        // In a break it is about the fixed ayah (L4d), until the chat is on, whose field has its place (L4a).
        show(phase = Phase.Break)
        assertEquals(LiveIntent.Ask, press(named("اسأل عن الآية ١٤٣")))
        show(phase = Phase.Break, chatOpen = true)
        compose.onAllNodes(hasText("اسأل عن الآية", substring = true)).assertCountEquals(0)
    }

    @Test
    fun the_sheet_is_heard_as_one_choice_among_the_subjects_and_sends_once_one_is_chosen() {
        show(sheet = SHEET)
        compose.onNodeWithText("سؤالك عن البقرة ١٤٢").assertExists()
        compose.onAllNodes(radio).assertCountEquals(4)
        compose.onNode(hasText("شرح كلمات") and hasText("معنى كلمة في الآية") and radio).assertIsNotSelected()
        named("أرسل السؤال").assertIsNotEnabled()
        val reading = compose.onNode(hasText("التلاوة") and radio)
        assertEquals(LiveIntent.ChooseSubject(SubjectId("reading")), press(reading))

        show(sheet = SHEET.copy(chosen = SubjectId("reading"), asked = setOf(SubjectId("words"))))
        compose.onNode(hasText("التلاوة") and radio).assertIsSelected()
        compose.onNode(hasText("شرح كلمات") and hasText("أُرسل من قبل") and radio).assertIsNotEnabled()
        assertEquals(LiveIntent.SendQuestion, press(named("أرسل السؤال")))
        assertEquals(LiveIntent.CloseAsk, press(named("إلغاء")))

        show(sheet = SHEET.copy(chosen = SubjectId("reading")), returning = true)
        named("أرسل السؤال").assertIsNotEnabled()
    }

    @Test
    fun what_became_of_it_is_said_by_itself_and_only_one_that_arrived_can_be_taken_back() {
        show(said = LiveSaid.QuestionSent(SHEET.about, "شرح كلمات", 5.seconds))
        compose.onNode(hasText("وصل سؤالك عن الآية ١٤٢ ، ", substring = true)).assertExists()
        compose.onNode(hasText("شرح كلمات", substring = true)).assertExists()
        compose.onNode(LIVE).assertExists()
        assertEquals(LiveIntent.TakeBackQuestion, press(named("تراجع")))
        mapOf(
            LiveSaid.QuestionAskedBefore to "وصل هذا السؤال منك من قبل.",
            LiveSaid.QuestionStays to "فات وقت التراجع ، وبقي سؤالك عند القارئ.",
            LiveSaid.NotDone(Pressed.SendQuestion, SERVICE) to
                "تعذّر إرسال السؤال ، الخدمة لا تستجيب الآن ، حاول بعد قليل.",
            LiveSaid.NotDone(Pressed.TakeBackQuestion, SERVICE) to
                "تعذّر التراجع عن السؤال ، الخدمة لا تستجيب الآن ، حاول بعد قليل.",
        ).forEach { (said, words) ->
            show(said = said)
            compose.onNodeWithText(words).assertExists()
            compose.onAllNodes(hasText("تراجع") and button).assertCountEquals(0)
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
    fun at_the_largest_text_on_the_narrowest_phone_every_subject_and_the_way_to_send_are_reached() {
        textScale = 2f
        show(sheet = SHEET.copy(chosen = SubjectId("words")))
        listOf("شرح كلمات", "تأويل", "آيات متصلة", "التلاوة").forEach {
            val tile = compose.onNode(hasText(it) and radio).performScrollTo().getBoundsInRoot()
            assertTrue(tile.left >= 0.dp && tile.right <= 320.dp, "$it: $tile")
        }
        listOf("أرسل السؤال", "إلغاء").forEach {
            val at = named(it).getBoundsInRoot()
            assertTrue(at.bottom <= 640.dp && at.bottom - at.top >= 48.dp, "$it: $at")
        }
        show()
        assertTrue(named("اسأل عن الآية ١٤٣").getBoundsInRoot().let { it.right <= 320.dp && it.bottom <= 640.dp })
    }

    private companion object {
        val LIVE = SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)
        val SERVICE = Problem.of(Cause.Service)
        val SHEET = AskSheet(
            AskedAbout(Ayah(2, 142), "البقرة"),
            listOf(
                Subject(SubjectId("words"), "شرح كلمات", "معنى كلمة في الآية"),
                Subject(SubjectId("meaning"), "تأويل", "المراد بالآية"),
                Subject(SubjectId("related"), "آيات متصلة", "آيات أخرى في معناها"),
                Subject(SubjectId("reading"), "التلاوة", "نطق أو وقف"),
            ),
        )
    }
}

package app.albayt.feature.live

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.DrawnVerse
import app.albayt.core.designsystem.component.LocalVerseProbe
import app.albayt.core.designsystem.component.VerseProbe
import app.albayt.core.domain.LiveVerse
import app.albayt.core.domain.PlaceInMushaf
import app.albayt.core.domain.PortionInMushaf
import app.albayt.core.domain.SoundState
import app.albayt.core.domain.SoundStop
import app.albayt.core.live.EndReason
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.PlaceHead
import app.albayt.core.live.Portion
import app.albayt.core.live.Refusal
import app.albayt.core.model.AyahKey
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The listener's page of a live (design v10 L3a, L3c, L3d, L3h, L5, L6, L6a, L6b, L6d; docs/specs/screens/live.md,
 * "The listener's page"), laid out for real and read and pressed as a screen reader and a finger do: what stands on
 * the page in each of its states, what each line says, what a verse is heard as, what a press asks for, and that
 * everything is reached at the largest text on the narrowest phone. The ayahs are the bundled data's.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@Suppress("TooManyFunctions", "LargeClass") // one test for each state of the page
class LiveScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val asked = mutableListOf<LiveIntent>()
    private var shown by mutableStateOf(LiveUiState())
    private var textScale by mutableStateOf(1f)
    private val heard = mutableStateOf(VoicesHeard())

    /** The verses as they were laid out, the latest last. */
    private val drawn = mutableListOf<DrawnVerse>()

    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
    private val saidByItself = SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)
    private val pressed = SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)

    private fun DpRect.rect() = Rect(left.value, top.value, right.value, bottom.value)

    @Composable
    private fun Scaled(content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, textScale), content = content)
    }

    private fun show(state: LiveUiState, onComposed: () -> Unit = {}) {
        shown = state
        compose.setContent {
            CompositionLocalProvider(LocalVerseProbe provides VerseProbe { drawn += it }) {
                Scaled {
                    AppTheme {
                        SideEffect(onComposed)
                        LiveScreen(state = shown, onIntent = { asked += it }, heard = heard, still = true)
                    }
                }
            }
        }
        // The blocks of a page on its way come after 400 ms: the page is read once they stand.
        compose.mainClock.advanceTimeBy(BLOCKS_AFTER_MS)
        compose.waitForIdle()
    }

    private fun page(page: LivePage, title: String? = TITLE) = show(LiveUiState(title, page))

    private fun live(
        place: PlaceShown,
        phase: Phase = Phase.Reciting,
        returning: Boolean = false,
        chatOpen: Boolean = false,
        state: LiveUiState = LiveUiState(),
        onComposed: () -> Unit = {},
    ) = show(
        state.copy(
            title = TITLE,
            page = LivePage.OnAir(OnAirLive(phase, LISTENERS, stage, SEATS, chatOpen, place), returning),
        ),
        onComposed,
    )

    private fun onAir(place: PlaceShown) =
        LivePage.OnAir(OnAirLive(Phase.Reciting, LISTENERS, stage, SEATS, chatOpen = false, place = place))

    /** What a screen reader hears of a verse on this page: where it is, then its own words with their marks. */
    private fun said(verse: LiveVerse) = "البقرة ${digits(verse.key.ayah)} ، ${verse.spoken}"

    private fun see(words: String) = compose.onNodeWithText(words).assertExists()
    private fun gone(words: String) = compose.onAllNodesWithText(words).assertCountEquals(0)

    // ---- Reciting (L3a)

    @Test
    fun reciting_has_the_bar_the_stage_the_wheel_and_the_sounds_line() {
        live(wheel(1))
        compose.onNode(hasText(TITLE) and heading).assertExists()
        see("١٬٤٢٠ يستمعون")
        see("مباشر ، تلاوة")
        // The strip is one button that opens everyone, heard as who recites and how many are on the stage.
        compose.onNode(
            hasContentDescription("القارئ: ⁨أحمد⁩ ، يقرأ الآن ، ٩ على المنصة ، اضغط لترى من في البث") and button,
        ).performClick()
        assertEquals(listOf<LiveIntent>(LiveIntent.OpenPeople), asked)

        // The wheel's head: which ayah the band holds, its juz, and that it follows the reciter.
        see("البقرة ١٤٣")
        see("الجزء ٢")
        see("يتبع القارئ")
        see("اسحب لتقرأ ما قبلها وما بعدها ، واضغط آية لتختارها")
        // The four ayahs, each heard as one thing by where it is and its own words: never a font's codes.
        verses.forEach { compose.onNodeWithContentDescription(said(it)).assertExists() }
        gone("القارئ هنا")
        gone("تتصفّح")
        // A build with no voice of a live says so in one line, and not by itself.
        see("الاستماع يأتي في إصدار قادم ، وهذه الصفحة تتابع موضع التلاوة.")
        compose.onAllNodes(saidByItself).assertCountEquals(0)
    }

    /**
     * An ayah beside the band shows some of its lines. The words of its other lines are not drawn at all: when they
     * were drawn and cut at the last line's edge, the top of one of their marks stood alone under the verse.
     */
    @Test
    fun an_ayah_beside_the_band_draws_the_words_of_the_lines_it_shows_and_nothing_of_the_others() {
        live(wheel(1))
        val (before, at, next) = verses.take(3).map { verse -> verse.ayah.words.map { it.text } }
        fun words(of: List<String>) = drawn.last { shown ->
            val part = shown.words.map { it.drawn }
            part.isNotEmpty() && (part == of.take(part.size) || part == of.takeLast(part.size))
        }

        assertEquals(at, words(at).words.map { it.drawn }, "the ayah in the band is whole")
        val last = words(before).words
        assertEquals(before.takeLast(last.size), last.map { it.drawn }, "the last lines of the ayah before it")
        val first = words(next).words
        assertEquals(next.take(first.size), first.map { it.drawn }, "the first lines of the ayah after it")
        assertTrue(first.size < next.size, "the ayah after it is longer than what is shown of it")
        listOf(before, at, next).map(::words).forEach { verse ->
            verse.words.forEach { word ->
                val inside = word.box.top >= verse.room.top - 1f && word.box.bottom <= verse.room.bottom + 1f
                assertTrue(inside, "${word.drawn} at ${word.box} is outside ${verse.room}")
            }
        }
    }

    @Test
    fun an_ayah_beside_the_band_is_pressed_to_choose_it_and_the_band_is_moved_by_name() {
        live(wheel(1))
        fun press(verse: LiveVerse) {
            asked.clear()
            // The reciter's own ayah is heard with its mark before it while the person is elsewhere.
            compose.onNode(hasContentDescription(said(verse), substring = true) and button).performClick()
            compose.waitForIdle()
        }
        // The far ayah, the one after the band and the one before it are buttons: each is rolled into the band, which
        // is then no button, and the page is told where the wheel rests.
        listOf(3, 2).forEach { place ->
            shown = shown.copy(page = onAir(wheel(1)))
            press(verses[place])
            assertEquals(listOf<LiveIntent>(LiveIntent.Browse(place, moving = false)), asked)
            compose.onNodeWithContentDescription(said(verses[place])).assert(!pressed)
        }
        press(verses[1])
        assertEquals(listOf<LiveIntent>(LiveIntent.Browse(1, moving = false)), asked, "back with the reciter")
        see("يتبع القارئ")

        // The band is no button: a screen reader moves it by the two actions it is offered, by name.
        fun act(name: String, on: LiveVerse) {
            asked.clear()
            val band = compose.onNodeWithContentDescription(said(on))
            val actions = band.fetchSemanticsNode().config.getOrNull(SemanticsActions.CustomActions).orEmpty()
            assertEquals(listOf("الآية التالية", "الآية السابقة"), actions.map { it.label })
            compose.runOnIdle { actions.first { it.label == name }.action() }
            compose.waitForIdle()
        }
        act("الآية التالية", on = verses[1])
        assertEquals(listOf<LiveIntent>(LiveIntent.Browse(2, moving = false)), asked)
        act("الآية السابقة", on = verses[2])
        act("الآية السابقة", on = verses[1])
        assertEquals(listOf<LiveIntent>(LiveIntent.Browse(0, moving = false)), asked)
        // Before the first there is none: the wheel stays, and says where it is.
        act("الآية السابقة", on = verses[0])
        compose.onNodeWithContentDescription(said(verses[0])).assert(!pressed)
    }

    @Test
    fun the_reciter_alone_with_no_name_is_named_by_the_role() {
        val alone = listOf(OnStage(PersonId("r"), null, null, micOpen = true, isReciter = true))
        show(
            LiveUiState(
                title = TITLE,
                page = LivePage.OnAir(OnAirLive(Phase.Reciting, 0, alone, SEATS, false, wheel(0))),
            ),
        )
        see("لا أحد يستمع الآن")
        compose.onNode(hasContentDescription("القارئ ، يقرأ الآن ، واحد على المنصة ، اضغط لترى من في البث") and button)
            .assertExists()
        // The first of the four has no ayah before it here: the wheel draws three.
        compose.onNodeWithContentDescription(said(verses[0])).assert(!pressed)
        compose.onNode(hasContentDescription(said(verses[1])) and button).assertExists()
    }

    // ---- Browsing (L3d)

    @Test
    fun a_wheel_the_person_moved_says_so_marks_the_reciters_ayah_and_offers_the_way_back() {
        live(LiveSamples.wheel(0, reciter = 1))
        see("البقرة ١٤٢")
        see("تتصفّح")
        gone("يتبع القارئ")
        // The reciter's ayah is the one after the band, and is heard with its mark.
        compose.onNode(hasContentDescription("القارئ هنا ، ${said(verses[1])}") and button).assertExists()
        compose.onNode(hasText("عُد مع القارئ ، الآية ١٤٣") and button).performClick()
        assertEquals(listOf<LiveIntent>(LiveIntent.ReturnToReciter), asked)
    }

    // ---- No place (L3h)

    @Test
    fun a_live_with_no_place_shows_no_verse_and_says_that_the_place_is_not_known() {
        live(PlaceShown.None)
        see("نتأكد من الموضع")
        see("يظهر الموضع هنا حين يُحدَّد.")
        verses.forEach { compose.onAllNodes(hasContentDescription(said(it))).assertCountEquals(0) }
        gone("البقرة ١٤٣")
        gone("يتبع القارئ")
    }

    @Test
    fun the_head_says_each_of_the_trackings_five_states_in_the_boards_words() {
        fun head(head: PlaceHead, place: PlaceShown) = shown.copy(
            page = LivePage.OnAir(OnAirLive(Phase.Reciting, LISTENERS, stage, SEATS, false, place, head)),
        )
        live(wheel(1))
        // By hand, which is all a phone is sent today: following over a place a person set.
        see("يتبع القارئ")
        mapOf(
            PlaceHead.Finding to "يستمع ليجد الموضع",
            PlaceHead.Unsure to "نتأكد من الموضع",
            PlaceHead.Stopped to "التتبّع متوقف ، آخر آية",
            PlaceHead.Following to "يتبع القارئ",
        ).forEach { (state, words) ->
            shown = head(state, wheel(1))
            compose.waitForIdle()
            see(words)
            // The place is where it was last sure: the ayah stays, whatever the head says.
            compose.onNodeWithContentDescription(said(verses[1])).assertExists()
        }
        // Finding, with no place yet: the head says so, and no verse is drawn.
        shown = head(PlaceHead.Finding, PlaceShown.None)
        compose.waitForIdle()
        see("يستمع ليجد الموضع")
        gone("نتأكد من الموضع")
        verses.forEach { compose.onAllNodes(hasContentDescription(said(it))).assertCountEquals(0) }
    }

    @Test
    fun verses_the_phone_could_not_read_are_said_with_their_cause() {
        live(PlaceShown.Unreadable(Problem.of(Cause.Unexpected)))
        see("متوقف")
        see("حدث خلل لم نتوقعه.")
        verses.forEach { compose.onAllNodes(hasContentDescription(said(it))).assertCountEquals(0) }
    }

    // ---- The phone's own connection (L6a)

    @Test
    fun a_lost_connection_turns_the_pill_grey_holds_the_wheel_and_says_that_the_phone_is_trying() {
        live(wheel(1), returning = true)
        see("انقطع الاتصال")
        gone("مباشر ، تلاوة")
        see("متوقف")
        // The wheel holds: its ayahs are there, and none of them is pressed.
        verses.forEach { compose.onNodeWithContentDescription(said(it)).assert(!pressed) }
        // The line is said by itself, once, when it comes.
        compose.onNode(hasText("انقطع الاتصال ، نعيد المحاولة.") and hasAnyAncestor(saidByItself)).assertExists()
    }

    /**
     * A cut lasts, so it is said where what lasts is said: on the tint under the bar, for as long as it does (L6a; the
     * answers, B3), and never over the hand and the question. While the live is recited it has the strip's room, so
     * that the verse keeps its place.
     */
    @Test
    fun the_cuts_line_stands_under_the_bar_over_the_wheel_and_covers_nothing_that_is_pressed() {
        live(wheel(1), returning = true)
        val line = compose.onNodeWithText("انقطع الاتصال ، نعيد المحاولة.").fetchSemanticsNode().boundsInRoot
        val title = compose.onNode(hasText(TITLE) and heading).fetchSemanticsNode().boundsInRoot
        val wheel = compose.onNodeWithText("متوقف").fetchSemanticsNode().boundsInRoot
        assertTrue(title.bottom <= line.top && line.bottom <= wheel.top, "$title, $line, $wheel")
        // The strip gave it its room: it is not there twice, and a screen reader is not told of what is not seen.
        compose.onAllNodes(hasContentDescription("آخر من تكلّم", substring = true)).assertCountEquals(0)
        compose.onAllNodes(pressed).fetchSemanticsNodes().forEach { button ->
            assertTrue(!button.boundsInRoot.overlaps(line), "the line is over ${button.config}")
        }

        // The phone itself has no connection: nothing is tried until it has one, and the line says that.
        val live = (shown.page as LivePage.OnAir).live
        shown = shown.copy(page = LivePage.OnAir(live, returning = true, waits = true))
        compose.waitForIdle()
        compose.onNode(hasText("يُكمل وحده حين يعود الاتصال") and hasAnyAncestor(saidByItself)).assertExists()
        gone("انقطع الاتصال ، نعيد المحاولة.")

        // Back: the tint goes at once, the strip is there again, and the dark line says it for its time.
        shown = shown.copy(page = LivePage.OnAir(live), said = LiveSaid.Returned)
        compose.waitForIdle()
        gone("يُكمل وحده حين يعود الاتصال")
        compose.onNode(hasContentDescription("يقرأ الآن", substring = true)).assertExists()
        see("عدت إلى البث")
    }

    @Test
    fun in_a_break_the_cuts_line_stands_under_the_bar_with_the_stage_under_it() {
        live(fixed(FixedWhy.Chosen), Phase.Break, returning = true)
        val line = compose.onNodeWithText("انقطع الاتصال ، نعيد المحاولة.").fetchSemanticsNode().boundsInRoot
        val strip = compose.onNode(hasContentDescription("اضغط لترى من في البث", substring = true))
            .fetchSemanticsNode().boundsInRoot
        assertTrue(line.bottom <= strip.top, "$line, $strip")
    }

    @Test
    fun the_return_and_the_reciters_return_are_each_said_in_one_line() {
        live(wheel(1), state = LiveUiState(said = LiveSaid.Returned))
        compose.onNode(hasText("عدت إلى البث") and hasAnyAncestor(saidByItself)).assertExists()
        shown = shown.copy(said = LiveSaid.ReciterIsBack)
        compose.waitForIdle()
        compose.onNode(hasText("عاد القارئ") and hasAnyAncestor(saidByItself)).assertExists()
        gone("عدت إلى البث")
    }

    // ---- A break (L4a, L4d, L6b)

    @Test
    fun a_break_has_the_fixed_ayah_and_says_that_the_chat_is_closed() {
        live(fixed(FixedWhy.Chosen), Phase.Break)
        see("مباشر ، استراحة")
        compose.onNode(hasContentDescription("القارئ: ⁨أحمد⁩ ، في الاستراحة ، ٩ على المنصة ، اضغط لترى من في البث"))
            .assertExists()
        // The fixed ayah is heard as one thing: why it is this one, where it is, and its own words.
        compose.onNodeWithContentDescription("اختارها القارئ ، ${said(verses[1])}").assert(!pressed)
        // No wheel: one ayah, and nothing of the ayahs around it.
        listOf(
            verses[0],
            verses[2],
        ).forEach { compose.onAllNodes(hasContentDescription(said(it))).assertCountEquals(0) }
        gone("يتبع القارئ")
        see("المحادثة مغلقة الآن")
        see("يفتحها القارئ حين يشاء.")
    }

    @Test
    fun a_break_that_shows_no_ayah_and_one_whose_reason_is_not_known_say_no_more_than_they_know() {
        live(fixed(null), Phase.Break)
        // Neither reason is said: the ayah is heard by where it is and its words alone.
        compose.onNodeWithContentDescription(said(verses[1])).assertExists()
        val none = OnAirLive(Phase.Break, LISTENERS, stage, SEATS, chatOpen = false, place = PlaceShown.None)
        shown = shown.copy(page = LivePage.OnAir(none))
        compose.waitForIdle()
        see("لا آية معروضة في هذه الاستراحة.")
    }

    @Test
    fun the_reciter_away_is_said_in_a_line_under_the_bar() {
        live(fixed(FixedWhy.LastRecited), Phase.ReciterAway)
        see("مباشر ، استراحة")
        see("انقطع اتصال القارئ ، ننتظر عودته")
        compose.onNode(hasContentDescription("القارئ: ⁨أحمد⁩ ، منقطع الآن ، ٩ على المنصة ، اضغط لترى من في البث"))
            .assertExists()
        compose.onNodeWithContentDescription("آخر آية تُليت ، ${said(verses[1])}").assertExists()
    }

    // ---- Everyone in the live (L3c)

    @Test
    fun the_stage_opens_as_a_sheet_that_names_everyone_and_says_who_is_heard() {
        live(wheel(1), state = LiveUiState(people = true))
        compose.onNode(hasText("في البث") and heading).assertExists()
        // The stage has its own head, with how many of its seats are taken at the line's end (L3c).
        compose.onNode(hasText("على المنصة") and heading).assertExists()
        see("٩ من ٩")
        see("أثناء التلاوة يُسمع القارئ وحده.")
        // Who listens is not on the stage: it is said apart, at the sheet's foot, under everyone.
        val listening = compose.onAllNodesWithText("١٬٤٢٠ يستمعون").fetchSemanticsNodes().maxOf { it.boundsInRoot.top }
        val lowest = stage.drop(1).maxOf { person ->
            compose.onNode(hasContentDescription(checkNotNull(person.name))).fetchSemanticsNode().boundsInRoot.bottom
        }
        assertTrue(listening >= lowest, "the listeners at $listening, the stage's end at $lowest")
        // Each person is heard as one thing: the name, the reciter's role, and as their state that they are heard,
        // or else how their microphone stands.
        val reciter = compose.onNode(hasContentDescription("أحمد ، قارئ"))
        reciter.assertExists()
        assertEquals(
            "يقرأ الآن",
            reciter.fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription),
        )
        stage.drop(1).forEach { person ->
            val node = compose.onNode(hasContentDescription(checkNotNull(person.name)))
            assertEquals(
                "الميكروفون مغلق",
                node.fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription),
            )
            // A press opens what may be done about them («بلّغ», «احجب»).
            node.performClick()
            assertEquals<LiveIntent>(LiveIntent.OpenPerson(person.id), asked.last())
        }
    }

    @Test
    fun in_a_break_the_sheet_does_not_say_that_only_the_reciter_is_heard() {
        live(fixed(FixedWhy.Chosen), Phase.Break, state = LiveUiState(people = true))
        see("في البث")
        gone("أثناء التلاوة يُسمع القارئ وحده.")
    }

    @Test
    fun the_sheet_says_what_is_recited_as_a_row_of_its_own_once_it_is_known() {
        val hizb = PortionInMushaf(
            Portion.Hizb(3),
            PlaceInMushaf(AyahKey(2, 142), "البقرة", 22),
            PlaceInMushaf(AyahKey(2, 202), "البقرة", 31),
        )
        live(wheel(1), state = LiveUiState(people = true))
        gone("الحزب ٣")
        see("٩ من ٩")

        shown = shown.copy(portion = hizb)
        compose.waitForIdle()
        // «الحزب ٣» over «البقرة ١٤٢ إلى ٢٠٢», before the stage (L3c).
        fun drawn(words: String) =
            compose.onNodeWithText(words, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val row = drawn("الحزب ٣")
        val ends = drawn("البقرة ١٤٢ إلى ٢٠٢")
        val stageHead = compose.onNode(hasText("على المنصة") and heading).fetchSemanticsNode().boundsInRoot
        assertTrue(row.top < ends.top && ends.bottom <= stageHead.top, "$row, $ends, $stageHead")
        see("٩ من ٩")
    }

    @Test
    fun in_a_break_whoever_speaks_is_said_to_speak_and_a_quiet_open_microphone_is_only_open() {
        val speaker = stage[1].copy(micOpen = true)
        val quiet = stage[2].copy(micOpen = true)
        val people = listOf(stage[0], speaker, quiet)
        heard.value = VoicesHeard(speaking = setOf(speaker.id), levels = mapOf(speaker.id to 0.6f))
        show(
            LiveUiState(
                title = TITLE,
                page = LivePage.OnAir(OnAirLive(Phase.Break, LISTENERS, people, SEATS, false, fixed(FixedWhy.Chosen))),
                people = true,
            ),
        )
        fun stateOf(person: OnStage) = compose.onNode(hasContentDescription(checkNotNull(person.name)))
            .fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)
        assertEquals("يتحدث الآن", stateOf(speaker))
        assertEquals("الميكروفون مفتوح", stateOf(quiet))
    }

    // ---- The sound of the live

    /** The page with [sound], in place of what it said before. */
    private fun sounds(sound: SoundState, state: LiveUiState = shown) {
        shown = state.copy(sound = sound)
        compose.waitForIdle()
    }

    @Test
    fun a_live_that_is_heard_or_was_never_asked_for_says_nothing_of_its_sound() {
        live(wheel(1), state = LiveUiState(sound = SoundState.On()))
        listOf(
            SoundState.On(),
            SoundState.On(maySpeak = true, microphoneOpen = true),
            SoundState.Off,
        ).forEach { quiet ->
            sounds(quiet)
            listOf(NOT_BUILT, JOINING, REFUSED, RETRY, LISTEN).forEach(::gone)
            assertEquals(0, compose.onAllNodes(hasText("الصوت", substring = true)).fetchSemanticsNodes().size)
        }
    }

    @Test
    fun what_is_said_of_the_sound_stands_in_the_place_of_the_line_of_help_and_gives_it_back() {
        live(wheel(1), state = LiveUiState(sound = SoundState.On()))
        see(HELP)
        sounds(SoundState.Joining)
        see(JOINING)
        gone(HELP)
        sounds(SoundState.Failed(Cause.Service))
        compose.onNode(hasText(RETRY) and button).assertExists()
        gone(HELP)
        sounds(SoundState.On())
        see(HELP)
        // A build with no sound says so under the wheel for good, and the help keeps its place.
        sounds(SoundState.NotBuilt)
        see(HELP)
        see(NOT_BUILT)
    }

    @Test
    fun a_sound_on_its_way_or_on_its_way_back_says_that_it_is_being_joined() {
        live(wheel(1), state = LiveUiState(sound = SoundState.Joining))
        see(JOINING)
        gone(RETRY)
        compose.onAllNodes(saidByItself).assertCountEquals(0)
        sounds(SoundState.On(returning = true))
        see(JOINING)
        gone(NOT_BUILT)
    }

    @Test
    fun a_sound_that_is_not_heard_says_why_by_itself_with_the_one_thing_to_do() {
        live(wheel(1), state = LiveUiState(sound = SoundState.On()))
        listOf(
            Triple(SoundState.Failed(Cause.Offline), "تعذّر وصل الصوت ، لا اتصال الآن.", RETRY),
            Triple(SoundState.Failed(Cause.Lost), "تعذّر وصل الصوت ، لا اتصال الآن.", RETRY),
            Triple(SoundState.Failed(Cause.Service), "تعذّر وصل الصوت ، الخدمة لا تستجيب الآن ، حاول بعد قليل.", RETRY),
            Triple(SoundState.Failed(Cause.Gone), "تعذّر وصل الصوت ، لم يعد هذا موجودًا.", RETRY),
            Triple(SoundState.Stopped(SoundStop.OtherSound), "توقّف صوت البث لأن صوتًا آخر بدأ.", LISTEN),
            Triple(SoundState.Stopped(SoundStop.OtherPhone), "يُسمع هذا البث من هاتف آخر لك.", LISTEN),
            Triple(SoundState.Stopped(SoundStop.RoomClosed), "توقّف صوت البث.", RETRY),
        ).forEach { (sound, words, act) ->
            sounds(sound)
            compose.onNode(hasText(words) and saidByItself).assertExists("$sound")
            asked.clear()
            compose.onNode(hasText(act) and button).performClick()
            assertEquals(listOf<LiveIntent>(LiveIntent.HearAgain), asked, "$sound")
            // The live itself goes on: the wheel is there all the while.
            see("يتبع القارئ")
        }
    }

    @Test
    fun while_the_phone_is_trying_to_return_only_that_is_said() {
        live(wheel(1), returning = true, state = LiveUiState(sound = SoundState.On(returning = true)))
        listOf(SoundState.On(returning = true), SoundState.Joining, SoundState.Failed(Cause.Lost)).forEach { sound ->
            sounds(sound)
            see("انقطع الاتصال ، نعيد المحاولة.")
            gone(JOINING)
            gone(RETRY)
        }
        // A build with no voice says what it said before.
        sounds(SoundState.NotBuilt)
        see(NOT_BUILT)
    }

    @Test
    fun the_leave_for_the_phones_network_is_asked_with_its_reason_and_its_refusal_has_a_way_on() {
        live(wheel(1), state = LiveUiState(sound = SoundState.NeedsLocalNetwork, askingNetwork = true))
        see("ليصلك صوت البث")
        see("صوت البث يأتي من جهاز على شبكة Wi-Fi هذه ، ويحتاج هاتفك إذنك ليصل إليه.")
        compose.onNode(hasText("ليس الآن") and button).performClick()
        assertEquals(listOf<LiveIntent>(LiveIntent.NotNow), asked)
        compose.onAllNodes(hasText("اسمح") and button).onLast().performClick()
        assertEquals(LiveIntent.AllowNetwork(orSettings = false), asked.last())

        // Refused, or put off: the sheet is gone and the foot says what is needed.
        sounds(SoundState.NeedsLocalNetwork, shown.copy(askingNetwork = false))
        gone("ليصلك صوت البث")
        compose.onNode(hasText(REFUSED) and saidByItself).assertExists()
        compose.onNode(hasText("اسمح") and button).performClick()
        assertEquals(LiveIntent.AllowNetwork(orSettings = true), asked.last())
    }

    // ---- The voice is seen

    @Test
    fun in_a_break_whoever_speaks_has_the_strips_first_place_and_the_rest_is_as_it_was() {
        live(fixed(FixedWhy.Chosen), Phase.Break, state = LiveUiState(sound = SoundState.On()))
        fun strip(words: String) = compose.onNode(hasContentDescription(words) and button).assertExists()
        strip("القارئ: ⁨أحمد⁩ ، في الاستراحة ، ٩ على المنصة ، اضغط لترى من في البث")

        val hoda = stage[2]
        heard.value = VoicesHeard(mapOf(hoda.id to 0.7f), setOf(hoda.id), hoda.id)
        compose.waitForIdle()
        strip("هدى ، يتحدث الآن ، ٩ على المنصة ، اضغط لترى من في البث")
        // The reciter in his own break is a person who speaks, and is still named as who he is.
        val reciter = stage[0]
        heard.value = VoicesHeard(mapOf(reciter.id to 0.7f), setOf(reciter.id), reciter.id)
        compose.waitForIdle()
        strip("القارئ: ⁨أحمد⁩ ، يتحدث الآن ، ٩ على المنصة ، اضغط لترى من في البث")
        heard.value = VoicesHeard()
        compose.waitForIdle()
        strip("القارئ: ⁨أحمد⁩ ، في الاستراحة ، ٩ على المنصة ، اضغط لترى من في البث")
    }

    @Test
    fun a_reciter_who_closed_his_microphone_is_said_so_by_itself_and_the_wheel_follows_him_still() {
        live(wheel(1), state = LiveUiState(sound = SoundState.On()))
        compose.onAllNodes(saidByItself).assertCountEquals(0)
        val open = (shown.page as LivePage.OnAir).live
        val muted = open.copy(stage = stage.map { if (it.isReciter) it.copy(micOpen = false) else it })
        shown = shown.copy(page = LivePage.OnAir(muted))
        compose.waitForIdle()
        val strip = "القارئ: ⁨أحمد⁩ ، الميكروفون مغلق الآن ، ٩ على المنصة ، اضغط لترى من في البث"
        // Whoever only hears the page hears silence: they are told why.
        compose.onNode(hasContentDescription(strip) and saidByItself and button).assertExists()
        gone("يقرأ الآن")
        see("مباشر ، تلاوة")
        see("يتبع القارئ")

        // A phone that lost its connection knows only what it last saw: it says the cut, and nothing of his
        // microphone.
        shown = shown.copy(page = LivePage.OnAir(muted, returning = true))
        compose.waitForIdle()
        see("انقطع الاتصال ، نعيد المحاولة.")
        compose.onAllNodes(hasContentDescription("الميكروفون مغلق الآن", substring = true)).assertCountEquals(0)
    }

    @Test
    fun a_voice_that_changes_draws_and_composes_nothing_of_the_page() {
        var composed = 0
        live(wheel(1), state = LiveUiState(sound = SoundState.On())) { composed++ }
        val reciter = stage[0].id
        val before = composed
        val (band, words) = bandAndItsWords()
        repeat(20) { step ->
            heard.value = VoicesHeard(levels = mapOf(reciter to (step + 1) / 20f))
            compose.waitForIdle()
        }
        assertEquals(before, composed, "the page is not composed again for a voice")
        assertEquals(band to words, bandAndItsWords(), "and nothing on it moves")
        // While he recites nobody has his place, whoever is heard.
        heard.value = VoicesHeard(speaking = setOf(stage[2].id), first = stage[2].id)
        compose.waitForIdle()
        compose.onNode(hasContentDescription("القارئ: ⁨أحمد⁩ ، يقرأ الآن", substring = true)).assertExists()
    }

    // ---- What is read keeps its place

    /** The band as a screen reader finds it, and every word of the ayah in it as it was drawn. */
    private fun bandAndItsWords(): Pair<Rect, List<Rect>> {
        val at = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions) or isTheBandHeld())
        val words = verses[1].ayah.words.map { it.text }
        return at.fetchSemanticsNode().boundsInRoot to
            drawn.last { verse -> verse.words.map { it.drawn } == words }.words.map { it.box }
    }

    /** A phone that lost its connection offers nothing on the band: it is found by its ayah. */
    private fun isTheBandHeld() = hasContentDescription(said(verses[1]))

    /**
     * What is read keeps its place. An ayah taller than its room has what the foot leaves free as well: as the foot
     * comes to say something its lower edge alone rises, and never past what is always there.
     */
    @Test
    fun the_band_and_its_words_never_move_with_the_sound_the_connection_or_a_notice_at_any_text_size() {
        live(wheel(1), state = LiveUiState(sound = SoundState.On()))
        val heard = shown
        val sounds = listOf(
            SoundState.On(),
            SoundState.On(maySpeak = true, microphoneOpen = true),
            SoundState.On(returning = true),
            SoundState.Off,
            SoundState.Joining,
            SoundState.NeedsLocalNetwork,
        ) + SoundStop.entries.map(SoundState::Stopped) + Cause.entries.map(SoundState::Failed)
        listOf(1f, 1.3f, 1.5f, LARGEST).forEach { size ->
            textScale = size
            shown = heard
            compose.waitForIdle()
            val (band, words) = bandAndItsWords()
            fun holds(state: LiveUiState, what: String) {
                shown = state
                compose.waitForIdle()
                val (bandNow, wordsNow) = bandAndItsWords()
                assertEquals(band.top, bandNow.top, "the band, at $size, with $what")
                val isWhole = words.last().bottom <= bandNow.bottom
                assertTrue(bandNow.bottom == band.bottom || !isWhole, "its end, at $size, with $what: $bandNow, $band")
                assertEquals(words, wordsNow, "its words, at $size, with $what")
            }
            // Every state of a build that has a sound; one that has none says so for good.
            sounds.forEach { sound ->
                holds(heard.copy(sound = sound), "$sound")
                holds(heard.copy(sound = sound, soundAgain = true), "$sound again")
            }
            // The phone's own connection, and each line that stands over the page for a moment.
            val live = (heard.page as LivePage.OnAir).live
            holds(heard.copy(page = LivePage.OnAir(live, returning = true)), "the connection dropped")
            listOf(LiveSaid.Returned, LiveSaid.ReciterIsBack, LiveSaid.HandSent(stageFull = true)).forEach { said ->
                holds(heard.copy(said = said), "$said")
            }
        }
    }

    /**
     * An ayah in the band is never cut: at the largest text on the narrowest phone, with everything a live's foot can
     * hold, each of its words is reached by a finger on it, whether the wheel is the recitation's or the person's, and
     * whatever is said of the sound.
     */
    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
    fun every_word_of_the_ayah_in_the_band_is_reached_at_the_largest_text_on_the_narrowest_phone() {
        listOf(SoundState.On(), SoundState.Failed(Cause.Unexpected), SoundState.NotBuilt).forEach { sound ->
            if (shown == LiveUiState()) onTheLeastRoom(LiveSamples.wheel(1), sound)
            // It begins at the ayah's first word: the recitation comes to it from another.
            shown = shown.copy(page = onAir(LiveSamples.wheel(2)), sound = sound)
            compose.waitForIdle()
            shown = shown.copy(page = onAir(LiveSamples.wheel(1)))
            compose.waitForIdle()
            assertEquals(emptyList(), notReached(verses[1]), "with $sound")
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
    fun every_word_of_an_ayah_the_person_rolled_to_is_reached_there_too() {
        onTheLeastRoom(LiveSamples.wheel(0, reciter = 1), SoundState.On())
        assertEquals(emptyList(), notReached(verses[0]))
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
    fun and_while_the_foot_says_the_longest_thing_it_can() {
        onTheLeastRoom(LiveSamples.wheel(0, reciter = 1), SoundState.Failed(Cause.Unexpected))
        assertEquals(emptyList(), notReached(verses[0]))
    }

    /** The largest text, with everything a live's foot can hold under the wheel. */
    private fun onTheLeastRoom(place: PlaceShown.At, sound: SoundState) {
        textScale = LARGEST
        val foot = LiveUiState(standing = Standing.Listens(HandIs.Down), asks = true)
        live(place, state = foot.copy(sound = sound, soundAgain = true))
    }

    /** The words of [verse], in the band, that a finger rolling it slowly to its end never brings into sight whole. */
    private fun notReached(verse: LiveVerse): List<String> {
        val all = verse.ayah.words.map { it.text }
        val band = compose.onAllNodes(hasContentDescription(said(verse)))
        val left = all.indices.toMutableSet()
        repeat(SWIPES) {
            // Rolled past its end, the band is the next ayah's.
            val room = band.fetchSemanticsNodes().singleOrNull()?.boundsInRoot ?: return@repeat
            drawn.last { it.words.map { word -> word.drawn } == all }.words.forEachIndexed { at, word ->
                if (word.box.top >= room.top - 1 && word.box.bottom <= room.bottom + 1) left -= at
            }
            if (left.isEmpty()) return emptyList()
            band.onFirst().performTouchInput {
                down(center)
                repeat(STEPS) { moveBy(Offset(0f, -room.height / 5 / STEPS), delayMillis = 60) }
                advanceEventTime(200)
                up()
            }
            compose.waitForIdle()
        }
        return left.sorted().map { all[it] }
    }

    // ---- Entering (L6), and not entered

    @Test
    fun entering_says_so_with_the_pill_off_and_nothing_of_a_live() {
        page(LivePage.Entering(Phase.Reciting))
        compose.onNode(hasText(TITLE) and heading).assertExists()
        compose.onAllNodesWithText("جارٍ الدخول").assertCountEquals(2)
        see("مباشر ، تلاوة")
        gone("يتبع القارئ")
        gone("الاستماع يأتي في إصدار قادم ، وهذه الصفحة تتابع موضع التلاوة.")
    }

    @Test
    fun entering_a_live_whose_title_and_state_are_not_known_says_only_what_it_knows() {
        page(LivePage.Entering(), title = null)
        compose.onNode(hasText("البث المباشر") and heading).assertExists()
        see("مباشر")
        gone("مباشر ، تلاوة")
    }

    @Test
    fun ten_seconds_with_no_answer_says_that_the_phone_did_not_enter_and_offers_to_try_again() {
        page(LivePage.NotEntered(null))
        see("تعذّر الدخول")
        compose.onNode(hasText("أعد المحاولة") and button).performClick()
        assertEquals(listOf<LiveIntent>(LiveIntent.Retry), asked)
    }

    @Test
    fun a_failure_to_enter_is_said_with_its_causes_own_line() {
        page(LivePage.NotEntered(Problem.of(Cause.Service)))
        see("تعذّر الدخول")
        see("الخدمة لا تستجيب الآن ، حاول بعد قليل.")
        compose.onNode(hasText("أعد المحاولة") and button).assertExists()

        // What is gone cannot be tried again: the bar's way back is the way on.
        shown = shown.copy(page = LivePage.NotEntered(Problem.of(Cause.Gone)))
        compose.waitForIdle()
        see("تعذّر الدخول")
        gone("أعد المحاولة")
        compose.onNode(hasContentDescription("رجوع") and button).performClick()
        assertEquals(listOf<LiveIntent>(LiveIntent.Back), asked)
    }

    // ---- A live that is not running

    @Test
    fun a_live_that_has_not_begun_says_so_and_opens_the_schedule() {
        page(LivePage.NotBegun(soon = false))
        see("لم يبدأ هذا البث بعد")
        see("موعده في مواعيد البث ، وتدخله هذه الصفحة حين يبدأ.")
        compose.onNode(hasText("مواعيد البث") and button).performClick()
        assertEquals(listOf<LiveIntent>(LiveIntent.OpenSchedule), asked)

        shown = shown.copy(page = LivePage.NotBegun(soon = true))
        compose.waitForIdle()
        see("يبدأ بعد قليل ، وتدخله هذه الصفحة حين يبدأ.")
    }

    @Test
    fun a_phone_that_stopped_trying_offers_to_enter_again_or_to_leave() {
        page(LivePage.ConnectionLost(Cause.Lost))
        see("تعذّر الاتصال")
        compose.onNode(hasText("أعد المحاولة") and button).performClick()
        compose.onNode(hasText("اخرج") and button).performClick()
        assertEquals(listOf(LiveIntent.Retry, LiveIntent.Back), asked)
    }

    @Test
    fun the_end_of_a_live_is_said_with_how_it_ended() {
        page(LivePage.Ended(EndReason.ByTheReciter))
        see("انتهى البث")
        gone("انتهى البث ، انقطع اتصال القارئ")
        compose.onNode(hasText("مواعيد البث") and button).performClick()
        assertEquals(listOf<LiveIntent>(LiveIntent.OpenSchedule), asked)

        shown = shown.copy(page = LivePage.Ended(EndReason.ReciterAway))
        compose.waitForIdle()
        see("انتهى البث ، انقطع اتصال القارئ")

        shown = shown.copy(page = LivePage.Ended(EndReason.NotBegun))
        compose.waitForIdle()
        see("انتهى البث")
        see("لم يبدأ هذا البث ، وانتهى موعده.")

        shown = shown.copy(page = LivePage.Ended(null))
        compose.waitForIdle()
        see("انتهى البث")
    }

    @Test
    fun a_removed_person_is_told_and_a_refusal_is_said_plainly() {
        page(LivePage.Removed)
        see("أُخرجت من هذا البث")
        see("لا يمكنك دخوله حتى ينتهي. قواعد البيت في حسابي.")
        compose.onNode(hasText("حسنًا") and button).performClick()
        assertEquals(listOf<LiveIntent>(LiveIntent.Back), asked)

        shown = shown.copy(page = LivePage.Refused(Refusal.NotInTheLive))
        compose.waitForIdle()
        see("لا يمكن دخول هذا البث الآن")
        see("لم يقبل البث هذا الدخول. جرّب مرة أخرى من ذِكر.")
    }

    // ---- Sizes

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
    fun at_the_largest_text_on_the_narrowest_phone_everything_is_inside_the_screen_and_reached() {
        textScale = LARGEST
        live(wheel(1))
        val screen = compose.onNode(isRoot()).getBoundsInRoot().rect()
        fun inside(place: Rect, what: String) =
            assertTrue(place.left >= screen.left && place.right <= screen.right, "«$what» leaves the screen: $place")
        // The bar stays: its title and its pill, which has moved under the title (Z7).
        val title = compose.onNodeWithText(TITLE).getBoundsInRoot().rect()
        val pill = compose.onNodeWithText("مباشر ، تلاوة").getBoundsInRoot().rect()
        inside(title, TITLE)
        inside(pill, "the pill")
        assertTrue(pill.top >= title.bottom, "the pill stands under the title: $pill, $title")
        // The middle scrolls where it must: the band, whole, and the sound's line are reached.
        val band = compose.onNodeWithContentDescription(said(verses[1])).performScrollTo().getBoundsInRoot().rect()
        inside(band, "the band")
        assertTrue(band.height > 0f)
        listOf("يتبع القارئ", "الاستماع يأتي في إصدار قادم ، وهذه الصفحة تتابع موضع التلاوة.").forEach { words ->
            inside(compose.onNodeWithText(words).performScrollTo().getBoundsInRoot().rect(), words)
        }
        // A sound that failed twice has the longest words, and its button is reached and pressed.
        shown = shown.copy(sound = SoundState.Failed(Cause.Unexpected), soundAgain = true)
        compose.waitForIdle()
        val again = "تعذّر وصل الصوت ، حدث خلل لم نتوقعه. إن تكرّر ، أغلق البيت وافتحه من جديد."
        inside(compose.onNodeWithText(again).performScrollTo().getBoundsInRoot().rect(), again)
        compose.onNode(hasText(RETRY) and button).performScrollTo().performClick()
        assertEquals(LiveIntent.HearAgain, asked.last())
    }

    @Test
    @Config(sdk = [36], qualifiers = "w740dp-h360dp-land-xxhdpi")
    fun on_a_short_screen_the_stage_folds_into_the_bar_and_the_wheel_keeps_the_ayah_and_the_next() {
        live(wheel(1))
        // The bar's second line says who recites, and a press on it opens everyone (Z3).
        compose.onNode(hasText("أحمد ، يقرأ الآن") and button).performClick()
        assertEquals(listOf<LiveIntent>(LiveIntent.OpenPeople), asked)
        gone("١٬٤٢٠ يستمعون")
        compose.onAllNodes(hasContentDescription("القارئ: ⁨أحمد⁩ ، يقرأ الآن ، ٩ على المنصة ، اضغط لترى من في البث"))
            .assertCountEquals(0)
        // The recited ayah and the next; the ayah before, the far one and the line of help are dropped.
        compose.onNodeWithContentDescription(said(verses[1])).assertExists()
        compose.onNodeWithContentDescription(said(verses[2])).assertExists()
        listOf(
            verses[0],
            verses[3],
        ).forEach { compose.onAllNodes(hasContentDescription(said(it))).assertCountEquals(0) }
        gone("اسحب لتقرأ ما قبلها وما بعدها ، واضغط آية لتختارها")
    }

    @Test
    fun in_a_break_with_a_long_ayah_what_there_is_to_do_about_the_sound_is_on_the_screen() {
        textScale = 1.3f
        live(fixed(FixedWhy.Chosen), Phase.Break, state = LiveUiState(sound = SoundState.Stopped(SoundStop.OtherPhone)))
        val screen = compose.onNode(isRoot()).getBoundsInRoot().rect()
        val listen = compose.onNode(hasText(LISTEN) and button).getUnclippedBoundsInRoot().rect()
        assertTrue(listen.bottom <= screen.bottom, "$listen in $screen")
        see("المحادثة مغلقة الآن")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w740dp-h360dp-land-xxhdpi")
    fun on_a_short_screen_at_the_largest_text_a_verse_is_there_and_a_finger_reaches_the_foot() {
        textScale = LARGEST
        live(wheel(1), state = LiveUiState(sound = SoundState.Failed(Cause.Unexpected), soundAgain = true))
        val band = compose.onNodeWithContentDescription(said(verses[1])).getBoundsInRoot().rect()
        assertTrue(band.height >= 100f, "more than a line of the verse, with everything there is to say: $band")

        // The button is under the screen's edge. A drag on the wheel's head moves the page, not the wheel.
        val retry = compose.onNode(hasText(RETRY) and button)
        val screen = compose.onNode(isRoot()).getBoundsInRoot().rect()
        fun under() = retry.getUnclippedBoundsInRoot().rect().bottom
        assertTrue(under() > screen.bottom, "or this tests nothing: ${under()} in $screen")
        repeat(3) { compose.onNodeWithText("يتبع القارئ").performTouchInput { swipeUp(startY = bottom, endY = -500f) } }
        compose.waitForIdle()
        assertTrue(under() <= screen.bottom, "${under()} in $screen")
        retry.performClick()
        assertEquals(LiveIntent.HearAgain, asked.last())
        assertTrue(asked.none { it is LiveIntent.Browse }, "the wheel was not moved")
    }

    /** With both buttons of its foot, and no height to give: what the page opens on is the ayah. */
    @Test
    @Config(sdk = [36], qualifiers = "w740dp-h360dp-land-xxhdpi")
    fun on_a_short_screen_at_the_largest_text_the_page_opens_on_the_ayah_over_its_two_buttons() {
        onTheLeastRoom(LiveSamples.wheel(1), SoundState.On())
        val band = compose.onNodeWithContentDescription(said(verses[1])).getBoundsInRoot().rect()
        assertTrue(band.height >= 100f, "the band in sight: $band")
        val hand = compose.onNode(hasContentDescription("اطلب الانضمام") and button).getBoundsInRoot().rect()
        val ask = compose.onNode(hasText("اسأل عن الآية ١٤٣") and button).getBoundsInRoot().rect()
        assertTrue(ask.top < hand.bottom && hand.top < ask.bottom, "side by side: $ask, $hand")
        assertEquals(emptyList(), notReached(verses[1]))
    }

    /** A second row under it would leave less than a line: the button of a question gives way there. */
    @Test
    @Config(sdk = [36], qualifiers = "w740dp-h360dp-land-xxhdpi")
    fun and_every_word_is_reached_there_by_a_person_on_the_stage() {
        textScale = LARGEST
        val seated = LiveUiState(standing = Standing.Seated(OwnMicrophoneIs.HeldClosed), asks = true)
        live(LiveSamples.wheel(1), state = seated.copy(sound = SoundState.On()))
        assertEquals(emptyList(), notReached(verses[1]))
    }

    private companion object {
        /** More than any of the sample ayahs needs, a fifth of the band at a time. */
        const val SWIPES = 60
        const val STEPS = 10
        const val TITLE = "تلاوة المساء"
        const val RETRY = "أعد المحاولة"
        const val HELP = "اسحب لتقرأ ما قبلها وما بعدها ، واضغط آية لتختارها"
        const val LISTEN = "استمع"
        const val JOINING = "جارٍ وصل الصوت"
        const val NOT_BUILT = "الاستماع يأتي في إصدار قادم ، وهذه الصفحة تتابع موضع التلاوة."
        const val REFUSED = "لا يصل صوت البث إلا بإذن «الأجهزة المجاورة» في هاتفك."
        const val LISTENERS = 1420
        const val SEATS = 9
        const val LARGEST = 2f
        const val BLOCKS_AFTER_MS = 500L
        const val ARABIC_INDIC_ZERO = '٠'

        val verses = LiveSamples.verses

        val stage = listOf(OnStage(PersonId("ahmad"), "أحمد", 12, micOpen = true, isReciter = true)) +
            listOf("خالد", "هدى", "سارة", "نور", "عمر", "ليلى", "يوسف", "مريم").map { name ->
                OnStage(PersonId(name), name, null, micOpen = false, isReciter = false)
            }

        fun wheel(index: Int) = LiveSamples.wheel(index)

        fun fixed(why: FixedWhy?) = LiveSamples.wheel(1, fixed = why)

        fun digits(number: Int): String = number.toString().map { ARABIC_INDIC_ZERO + (it - '0') }.joinToString("")
    }
}

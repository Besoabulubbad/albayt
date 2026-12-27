package app.albayt.feature.live

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import app.albayt.core.domain.PlaceInMushaf
import app.albayt.core.live.Ayah
import app.albayt.core.live.PersonId
import app.albayt.core.live.SubjectId
import app.albayt.core.model.AyahKey
import app.albayt.core.ui.ScreenState
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The places of the reciter's break, laid out for real and read from what a screen reader is told: the way between
 * them, the room with its people and its requests (design v10 S5 with M5's rows), and the questions with the card of
 * the one that is shown (S6, S6b). What each press asks is read; what comes of it is [ReciteRoomTest]'s and
 * [ReciteQuestionsTest]'s.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class ReciteBreakScreenTest : ReciteScreenCheck() {

    // ---- The room of a break (S5)

    private fun room(live: RecitedLive, about: AboutPerson? = null, busy: Boolean = false) =
        live(live).copy(place = BreakPlace.Room, about = about, busy = busy)

    private fun place(words: String) = compose.onNode(
        hasContentDescription(words) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab),
    )

    @Test
    fun a_break_has_its_two_places_and_says_who_waits() {
        show(live(inTheRoom().copy(heard = Heard.InBreak)))
        assertEquals(true, place("المصحف").fetchSemanticsNode().config[SemanticsProperties.Selected])
        val there = place("الغرفة ٤").fetchSemanticsNode().config
        assertEquals("٤ على المنصة ، ٣ طلبات انضمام", there[SemanticsProperties.StateDescription])
        place("الغرفة ٤").performClick()
        assertEquals(listOf<ReciteIntent>(ReciteIntent.GoTo(BreakPlace.Room)), asked)
        see("التشغيل يكمل التلاوة ، ويفتح ميكروفونك ، ويغلق ميكروفونات غيرك")
        // While he recites there is no other place, and with nobody else on the stage nothing of theirs is closed.
        state = live(reciting())
        compose.waitForIdle()
        gone("المصحف", "الغرفة ٤")
        state = live(aBreak())
        compose.waitForIdle()
        see("التشغيل يكمل التلاوة ، ويفتح ميكروفونك من جديد")
    }

    @Test
    fun the_page_he_was_at_is_there_when_he_comes_back_from_the_room() {
        val page = ScreenState.Content(LiveSamples.page22)
        val on = live(inTheRoom())
        show(on.copy(mushaf = on.mushaf.copy(pages = (21..24).associateWith { page })))
        see("الصفحة ٢٢")
        // He turned a page since the live opened at 22.
        state = state.copy(mushaf = state.mushaf.copy(turnTo = 23))
        compose.waitForIdle()
        state = state.copy(mushaf = state.mushaf.copy(turnTo = null))
        compose.waitForIdle()
        assertTrue(ReciteIntent.Shown(23) in asked, "$asked")
        // The pages beside the one on screen are there too, a screen's width away.
        val width = compose.onNode(isRoot()).fetchSemanticsNode().size.width
        fun isAt(page: String) = compose.onAllNodes(hasText(page)).fetchSemanticsNodes()
            .any { it.positionInRoot.x >= 0f && it.positionInRoot.x < width }
        assertTrue(isAt("الصفحة ٢٣") && !isAt("الصفحة ٢٢"), "the page turned")
        state = state.copy(place = BreakPlace.Room)
        compose.waitForIdle()
        asked.clear()
        state = state.copy(place = BreakPlace.Page)
        compose.waitForIdle()
        assertTrue(isAt("الصفحة ٢٣") && !isAt("الصفحة ٢٢"), "he is where he was")
        assertEquals(emptyList(), asked.filterIsInstance<ReciteIntent.Shown>(), "and nothing turned")
    }

    @Test
    fun the_room_has_everyone_on_the_stage_and_each_request_with_its_two_answers() {
        show(room(inTheRoom()))
        // The first request alone, who has waited longest, and how many wait beside it: a press shows them all.
        see("على المنصة", "٤ من ٩", "منذ ٤ دقائق ، وطلبان آخران")
        gone("طلبات الانضمام", "منذ دقيقة", "الآن")
        compose.onNode(hasText("منذ ٤ دقائق ، وطلبان آخران") and button).performClick()
        compose.waitForIdle()
        see("طلبات الانضمام", "٣", "منذ ٤ دقائق", "منذ دقيقة", "الآن")
        // A person is heard by a screen reader with the microphone as their state, and is a button but for himself.
        val sara = compose.onNode(hasContentDescription("سارة") and button)
        assertEquals("الميكروفون مفتوح", sara.fetchSemanticsNode().config[SemanticsProperties.StateDescription])
        compose.onAllNodes(hasContentDescription("أحمد ، قارئ") and button).assertCountEquals(0)
        see("أحمد ، قارئ")
        // Whose request an answer is for is said with it, after a colon: a name stands in no case.
        press("اقبل الطلب: ⁨هدى⁩")
        press("ارفض الطلب: ⁨زيد⁩")
        sara.performClick()
        assertEquals(
            listOf(
                ReciteIntent.Accept(PersonId("huda")),
                ReciteIntent.Decline(PersonId("zayd")),
                ReciteIntent.OpenPerson(PersonId("sara")),
            ),
            asked,
        )
        press("الأول وحده")
        compose.waitForIdle()
        gone("منذ دقيقة")
        // One that waits alone says what it is.
        state = room(inTheRoom().copy(requests = inTheRoom().requests.take(1)))
        compose.waitForIdle()
        see("طلب انضمام ، منذ ٤ دقائق")
    }

    @Test
    fun a_full_stage_and_an_answer_on_its_way_take_no_press() {
        show(room(inTheRoom().copy(seats = 4)))
        see("المنصة ممتلئة. أنزِل أحدًا لتقبل طلبًا.")
        compose.onNode(hasContentDescription("اقبل الطلب: ⁨هدى⁩") and button).assertIsNotEnabled()
        press("ارفض الطلب: ⁨هدى⁩")
        assertEquals(1, asked.size, "a request may be declined all the same")
        state = room(inTheRoom(), busy = true)
        compose.waitForIdle()
        gone("المنصة ممتلئة. أنزِل أحدًا لتقبل طلبًا.")
        compose.onNode(hasContentDescription("ارفض الطلب: ⁨هدى⁩") and button).assertIsNotEnabled()
        state = room(inTheRoom().copy(requests = emptyList()))
        compose.waitForIdle()
        see("لا طلبات انضمام الآن")
    }

    @Test
    fun a_person_has_three_acts_and_removing_is_asked_once_more() {
        show(room(inTheRoom(), about = AboutPerson(PersonId("sara"))))
        listOf("اكتم الميكروفون", "أنزِل عن المنصة", "أخرِج من البث").forEach { act ->
            compose.onNode(hasText(act)).performClick()
        }
        val threeActs = listOf(ReciteIntent.Mute, ReciteIntent.TakeDown, ReciteIntent.AskRemove)
        assertEquals(threeActs, asked.toList<ReciteIntent>())
        // A microphone that is closed is not muted.
        state = room(inTheRoom(), about = AboutPerson(PersonId("nour")))
        compose.waitForIdle()
        gone("اكتم الميكروفون")
        asked.clear()
        state = room(inTheRoom(), about = AboutPerson(PersonId("nour"), removing = true))
        compose.waitForIdle()
        see("إخراج من البث؟")
        press("تراجع")
        press("أخرِج")
        assertEquals(listOf(ReciteIntent.ClosePerson, ReciteIntent.Remove), asked.toList<ReciteIntent>())
    }

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi")
    fun at_the_largest_text_on_the_narrowest_phone_the_rooms_controls_can_all_be_reached() {
        show(room(inTheRoom()), textScale = 2f)
        listOf("المصحف", "الغرفة ٤").forEach { words ->
            val at = place(words).getBoundsInRoot()
            assertTrue(at.left >= 0.dp && at.right <= 320.dp && at.bottom - at.top >= 40.dp, "«$words»: $at")
        }
        val accept = compose.onNode(hasContentDescription("اقبل الطلب: ⁨هدى⁩") and button)
        accept.performScrollTo()
        val at = accept.getBoundsInRoot()
        assertTrue(at.left >= 0.dp && at.right <= 320.dp, "$at")
        val touched = with(compose.density) { accept.fetchSemanticsNode().touchBoundsInRoot.height.toDp() }
        assertTrue(touched >= 47.9.dp, "a whole target: $touched")
        accept.performClick()
        assertEquals(listOf<ReciteIntent>(ReciteIntent.Accept(PersonId("huda"))), asked)
    }

    // ---- The questions of a break (S6, S6b)

    private fun questions(subject: SubjectId? = null, live: RecitedLive = withQuestions()) =
        live(live).copy(place = BreakPlace.Questions, subject = subject)

    @Test
    fun the_questions_are_by_ayah_with_their_counts_and_a_press_shows_the_ayah() {
        show(questions())
        assertEquals("٣٤ سؤالًا", place("الأسئلة ٣٤").fetchSemanticsNode().config[SemanticsProperties.StateDescription])
        see("أسئلة الآيات", "الأكثر سؤالًا أولًا", "الكل ٣٤", "شرح كلمات ١٤", "تأويل ١٣", "آيات متصلة ٤", "التلاوة ٣")
        see("اضغط آية لتذهب إليها في المصحف وتعرضها للمستمعين ، ثم عُد لتختار غيرها.")
        // A row is one thing to a screen reader, with whether it was shown.
        press("البقرة ١٤٣ ، ٢١ سؤالًا ، شرح كلمات ٩ ، تأويل ٨ ، آيات متصلة ٣ ، التلاوة ١ ، عُرضت للمستمعين")
        press("البقرة ١٤٥ ، ٨ أسئلة ، شرح كلمات ٥ ، تأويل ٢ ، آيات متصلة ١")
        compose.onNode(hasText("تأويل ١٣") and hasClickAction()).performClick()
        assertEquals(
            listOf(
                ReciteIntent.Answer(Ayah(2, 143)),
                ReciteIntent.Answer(Ayah(2, 145)),
                ReciteIntent.Under(SubjectId("meaning")),
            ),
            asked,
        )
    }

    @Test
    fun one_subject_alone_leaves_the_ayahs_nobody_asked_about_under_it_out() {
        show(questions(SubjectId("reading")))
        see("البقرة ١٤٣ ، ٢١ سؤالًا ، شرح كلمات ٩ ، تأويل ٨ ، آيات متصلة ٣ ، التلاوة ١ ، عُرضت للمستمعين")
        see("البقرة ١٤٤ ، ٥ أسئلة ، تأويل ٣ ، التلاوة ٢")
        gone("البقرة ١٤٥ ، ٨ أسئلة ، شرح كلمات ٥ ، تأويل ٢ ، آيات متصلة ١")
        // A subject the live does not have is no way to an empty list.
        state = questions(SubjectId("another"))
        compose.waitForIdle()
        see("البقرة ١٤٥ ، ٨ أسئلة ، شرح كلمات ٥ ، تأويل ٢ ، آيات متصلة ١")
        // From a hundred on the word after the number is another.
        val many = listOf(SubjectCount(words, 100))
        state = questions(
            live = withQuestions().copy(questions = Questions(listOf(AskedAyah(Ayah(2, 143), place(143), many)), many)),
        )
        compose.waitForIdle()
        see("البقرة ١٤٣ ، ١٠٠ سؤال ، شرح كلمات ١٠٠")
        state = questions(live = inTheRoom())
        compose.waitForIdle()
        see("لا أسئلة بعد", "تظهر هنا الآيات التي يسأل عنها المستمعون ، وعدد الأسئلة على كل آية.")
        gone("الكل ٣٤")
    }

    @Test
    fun a_shown_question_has_its_card_with_the_way_back_and_the_next() {
        show(live(withQuestions()).openedByAQuestion())
        see("معروضة للمستمعين ، البقرة ١٤٣ ، ٢١ سؤالًا ، شرح كلمات ٩ ، تأويل ٨ ، آيات متصلة ٣ ، التلاوة ١")
        // Which ayah it is, is said once: the line under the page has only what else he can do.
        see("اضغط آية أخرى لتعرضها.")
        gone("البقرة ١٤٣ معروضة للمستمعين. اضغط آية أخرى لتعرضها.")
        press("القائمة")
        press("التالية: ١٤٥")
        assertEquals(listOf(ReciteIntent.GoTo(BreakPlace.Questions), ReciteIntent.Answer(Ayah(2, 145))), asked)
        // While that press is on its way the button is off, and stands where it stood.
        val stood = edge("التالية: ١٤٥")
        state = state.copy(busy = true)
        compose.waitForIdle()
        isOff("التالية: ١٤٥")
        assertEquals(stood, edge("التالية: ١٤٥"))
        // In another surah the ayah is named with it; after the last there is no next.
        val there = PlaceInMushaf(AyahKey(3, 7), "آل عمران", 50)
        val another = AskedAyah(Ayah(3, 7), there, listOf(SubjectCount(words, 1)))
        val on = withQuestions()
        state = live(on.copy(questions = on.questions.copy(ayahs = on.questions.ayahs.take(1) + another)))
            .openedByAQuestion()
        compose.waitForIdle()
        see("التالية: آل عمران ٧")
        val alone = on.questions.copy(ayahs = on.questions.ayahs.take(1))
        state = live(on.copy(questions = alone)).openedByAQuestion()
        compose.waitForIdle()
        gone("التالية: آل عمران ٧")
        see("القائمة")
        // One he chose on the page himself has no card.
        state = live(on)
        compose.waitForIdle()
        gone("القائمة")
    }

    /** The last ayah of the page stands under the card and the foot until the page brings it into sight. */
    @Test
    fun the_page_goes_down_to_an_ayah_that_is_shown_where_the_card_would_cover_it() {
        val last = AyahKey(2, 145)
        val on = withQuestions().copy(
            shown = PlaceInMushaf(last, "البقرة", 22),
            questions = Questions(listOf(AskedAyah(Ayah(2, 145), place(145), listOf(SubjectCount(words, 2)), true))),
        )
        show(live(on).copy(place = BreakPlace.Questions))
        state = state.openedByAQuestion()
        compose.waitForIdle()
        val card = compose.onNode(hasText("القائمة") and button).getBoundsInRoot()
        val stop = hasContentDescription("البقرة ، الآية ١٤٥", substring = true)
        val first = compose.onAllNodes(stop).fetchSemanticsNodes().minOf { it.boundsInRoot.top }
        assertTrue(first > 0f && first < with(compose.density) { card.top.toPx() }, "$first, the card at $card")
    }

    private fun edge(words: String): DpRect =
        compose.onNode((hasText(words) or hasContentDescription(words)) and button).getBoundsInRoot()

    /** Wherever there is little room: the shown ayah begins over the card, and no control is cut or pressed flat. */
    private fun theCardLeavesRoomFor(ayah: String, textScale: Float) {
        show(live(withQuestions()).copy(place = BreakPlace.Questions), textScale)
        state = state.openedByAQuestion()
        compose.waitForIdle()
        val screen = compose.onNode(isRoot()).getBoundsInRoot()
        listOf("القائمة", "التالية: ١٤٥", "أكمل التلاوة", "افتح الميكروفون").forEach { words ->
            val at = edge(words)
            assertTrue(at.top >= screen.top && at.bottom <= screen.bottom, "«$words» is off the screen: $at")
            assertTrue(at.bottom - at.top >= 44.dp, "«$words» is pressed flat: $at")
        }
        val line = top(ayah)
        val card = with(compose.density) { edge("القائمة").top.toPx() }
        assertTrue(line >= 0f && line < card, "the ayah begins at $line, the card's buttons at $card")
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-xhdpi")
    fun on_a_phone_on_its_side_the_shown_ayah_and_every_control_are_in_sight() = theCardLeavesRoomFor("١٤٣", 1f)

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-xhdpi")
    fun on_its_side_at_middling_text_they_are_too() = theCardLeavesRoomFor("١٤٣", 1.3f)

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-xhdpi")
    fun on_its_side_at_the_largest_text_they_are_too() = theCardLeavesRoomFor("١٤٣", 2f)

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi")
    fun the_page_is_scrolled_as_he_left_it_when_he_comes_back_from_the_room() {
        show(live(withQuestions()))
        val before = top("١٤٥")
        drawThePageUp()
        val left = top("١٤٥")
        assertTrue(left < before, "the page was not scrolled: $left")
        state = state.copy(place = BreakPlace.Room)
        compose.waitForIdle()
        state = state.copy(place = BreakPlace.Page)
        compose.waitForIdle()
        assertEquals(left, top("١٤٥"))
        // The same with the card of an ayah over the foot.
        state = state.copy(place = BreakPlace.Questions)
        compose.waitForIdle()
        state = state.openedByAQuestion()
        compose.waitForIdle()
        drawThePageUp()
        val withCard = top("١٤٥")
        state = state.copy(place = BreakPlace.Room)
        compose.waitForIdle()
        state = state.copy(place = BreakPlace.Page)
        compose.waitForIdle()
        assertEquals(withCard, top("١٤٥"))
    }

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi")
    fun an_ayah_he_presses_himself_moves_nothing_under_his_finger() {
        val nothingShown = withQuestions().copy(shown = null)
        show(live(nothingShown))
        repeat(2) { drawThePageUp() }
        val left = top("١٤٥")
        assertTrue(top("١٤٣") < 0f, "the ayah's beginning is still in sight")
        state = live(withQuestions())
        compose.waitForIdle()
        assertEquals(left, top("١٤٥"))
    }

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi")
    fun at_the_largest_text_the_card_leaves_room_for_the_page_and_every_control_is_on_the_screen() {
        show(live(withQuestions()).openedByAQuestion(), textScale = 2f)
        val screen = compose.onNode(isRoot()).getBoundsInRoot()
        listOf("القائمة", "التالية: ١٤٥", "أكمل التلاوة", "افتح الميكروفون").forEach { words ->
            val at = compose.onNode((hasText(words) or hasContentDescription(words)) and button).getBoundsInRoot()
            assertTrue(at.top >= screen.top && at.bottom <= screen.bottom, "«$words» is off the screen: $at")
        }
        // The places come back with the list, and there no word of theirs is broken: the third has its own row.
        gone("الغرفة ٤")
        state = state.copy(place = BreakPlace.Questions)
        compose.waitForIdle()
        val (page, room, asked) = listOf("المصحف", "الغرفة ٤", "الأسئلة ٣٤").map { place(it).getBoundsInRoot() }
        assertEquals(page.top, room.top)
        assertTrue(asked.top >= page.bottom && asked.right - asked.left > page.right - page.left, "$page, $asked")
        assertEquals(page.bottom - page.top, asked.bottom - asked.top, "each in one line")
    }

    @Test
    fun the_end_says_how_many_asked_and_about_how_many_ayahs() {
        show(live(withQuestions(), sheet = LeavingSheet.End))
        see("الأسئلة", "٣٤ على ٣ آيات")
        state = live(aBreak(), sheet = LeavingSheet.End)
        compose.waitForIdle()
        gone("٣٤ على ٣ آيات")
    }
}

package app.albayt.app.shared.pagecheck

import androidx.compose.runtime.Composable
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.PlaceInMushaf
import app.albayt.core.live.Ayah
import app.albayt.core.live.MessageId
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.SubjectId
import app.albayt.core.model.AyahKey
import app.albayt.core.realtime.Subject
import app.albayt.feature.live.Aside
import app.albayt.feature.live.AskedAyah
import app.albayt.feature.live.ChatIs
import app.albayt.feature.live.ChatLine
import app.albayt.feature.live.Heard
import app.albayt.feature.live.JoinRequest
import app.albayt.feature.live.LiveMushaf
import app.albayt.feature.live.OnStage
import app.albayt.feature.live.PhoneAsks
import app.albayt.feature.live.PhoneLeave
import app.albayt.feature.live.PhoneLeaves
import app.albayt.feature.live.Questions
import app.albayt.feature.live.RecitePage
import app.albayt.feature.live.ReciteSaid
import app.albayt.feature.live.ReciteScreen
import app.albayt.feature.live.ReciteUiState
import app.albayt.feature.live.RecitedLive
import app.albayt.feature.live.SubjectCount
import app.albayt.feature.live.Writer
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import app.albayt.core.live.Moment as LiveMoment

/**
 * The page a live's reciter reads from (docs/specs/screens/live.md, "The reciter's page"), held to the same rules as
 * the reader's page, and to two of its own:
 *
 * - **its letters are never smaller than the reader's** on the same phone;
 * - **it is laid out once for the whole live:** no word of it moves by a pixel, whatever the foot has to say.
 *
 * On the first live the owner held (27 December 2026) neither was so. A line that nobody heard him, and its button,
 * took a fifth of the page's height for 85 seconds, and every page he turned to was drawn with small letters and wide
 * gaps between its words. There is no list of known faults here: this page has none.
 */
internal abstract class ReciterPageCheck : PageCheck() {

    /** Lays [pages] out on [screen] with [letters] at the three text sizes, and passes when nothing is found. */
    protected fun checkReciter(screen: Screen, letters: Letters, pages: Iterable<Int>) {
        assertOn(screen)
        assumeFonts(letters)
        val started = TimeSource.Monotonic.markNow()
        val found = pages.flatMap { page ->
            val drawn = draw(page, letters)
            val reader = read(layOut(drawn, textScale = 1f)).lettersOfWords()
            val problems = TextScales.flatMap { scale ->
                val case = Case(page, Look(screen, letters, scale, live = true))
                val reading = layOut(drawn.lines, drawn.framed, scale) { Reciting(drawn, RECITING) }
                val here = read(reading).also(count::add).lettersOfWords()
                assertTrue(here > reader - HAIR, "$case: its letters are $here pixels, the reader's $reader")
                problemsOf(case, reading, drawn.printed)
            }
            forget(page)
            problems
        }
        val seconds = started.elapsedNow().inWholeSeconds
        println("PAGE CHECK $screen, ${letters.named}, a live's reciter: ${pages.count()} pages, $count, in $seconds s")
        assertEquals(emptyList(), found.take(SHOWN), "${found.size} faults")
    }

    /**
     * [page] through a whole live in one composition, from the first moment to the last state its foot can have, at
     * [textScale]: every word stands where it stood when he began, to the pixel.
     */
    protected fun checkStill(page: Int, letters: Letters, textScale: Float) {
        assumeFonts(letters)
        val drawn = draw(page, letters)
        val moments = WHOLE_LIVE
        var at = 0
        val first = read(layOut(drawn.lines, drawn.framed, textScale) { Reciting(drawn, moments[at]) })
        for (index in moments.indices) {
            at = index
            val now = read(again(drawn.lines, drawn.framed, textScale) { Reciting(drawn, moments[index]) })
            val said = "page $page, ${letters.named}, text ${(textScale * PERCENT).toInt()} %, in ${moments[index]}"
            assertEquals(first.area, now.area, "the page itself: $said")
            assertEquals(first.places(), now.places(), "its words: $said")
        }
    }

    private fun read(reading: PageReading): PageOnScreen =
        (reading as? PageReading.Read)?.page ?: error("not read: ${(reading as PageReading.NotRead).why}")

    /** The size of the letters of the page's words, the least where they are not one; a basmala has its own. */
    private fun PageOnScreen.lettersOfWords(): Float = lines.filter { it.line.kind == DrawnLine.Kind.Words }
        .minOf { line -> line.words.minOf { it.letter } }

    /** Every word of the page: its text, where it is, and how large its letters are. */
    private fun PageOnScreen.places(): List<Triple<String, Box, Float>> =
        lines.flatMap { line -> line.words.map { Triple(it.text, it.box, it.letter) } }

    @Composable
    private fun Reciting(drawn: Drawn, moment: Moment) = ReciteScreen(
        state = ReciteUiState(
            title = "تلاوة المساء",
            page = RecitePage.OnAir(moment.live),
            mushaf = LiveMushaf(
                opening = drawn.state.opening,
                pages = drawn.state.pages,
                fonts = drawn.state.fonts,
                aside = drawn.state.opening?.takeIf { moment.answers }?.let { Aside(PLACE.key, it, nth = 1) },
            ),
            busy = moment.busy,
            said = moment.said,
            chat = moment.chat,
            chatSheet = moment.readsChat,
        ),
        leaves = PhoneLeaves(moment.microphone, PhoneLeave.NotAsked),
        phone = PhoneAsks({}, {}),
        onIntent = {},
        still = true,
    )

    /** A moment of a live as its reciter's page is given it. */
    protected class Moment(
        val live: RecitedLive,
        val microphone: PhoneLeave = PhoneLeave.Allowed,
        val busy: Boolean = false,
        val said: ReciteSaid? = null,
        val answers: Boolean = false,
        val chat: ChatIs = ChatIs(),
        val readsChat: Boolean = false,
    ) {
        override fun toString() = "${live.phase}, ${live.heard}, unheard ${live.unheard}, " +
            "returning ${live.returning}, ${live.listeners} listen, silent ${live.silent}, $microphone, $busy, " +
            "$said, answers $answers, $chat, reads it $readsChat"
    }

    private companion object {
        const val HAIR = 0.01f
        const val SHOWN = 12
        const val PERCENT = 100

        /** The first ayah of a long surah's name: the longest line of words over the page bar. */
        val PLACE = PlaceInMushaf(AyahKey(3, 152), "آل عمران", 69)

        fun live(heard: Heard, phase: Phase = Phase.Reciting) =
            RecitedLive(phase, listeners = 0, onAirFor = 14.seconds, heard = heard)

        val RECITING = Moment(live(Heard.Yes))

        /** From «ابدأ البث» to the end: joined, every reason he is not heard, his place set, breaks, a lost return. */
        val WHOLE_LIVE: List<Moment> = buildList {
            val unheard = listOf(
                Heard.Joining, Heard.NoLeave, Heard.PhoneRefuses, Heard.MicrophoneClosed, Heard.Cut,
                Heard.NeedsLocalNetwork, Heard.OtherPhone, Heard.Stopped,
            ) + Cause.entries.map { Heard.Failed(Problem.of(it)) }
            add(Moment(live(Heard.Joining)))
            add(Moment(live(Heard.Yes).copy(heardNow = true)))
            add(RECITING)
            add(Moment(live(Heard.ClosedByHim)))
            unheard.forEach { heard -> listOf(false, true).forEach { add(Moment(live(heard).copy(unheard = it))) } }
            add(Moment(live(Heard.PhoneRefuses).copy(unheard = true), PhoneLeave.Refused))
            add(Moment(live(Heard.Yes).copy(place = PLACE, listeners = 1_420, onAirFor = 72.minutes)))
            // Who listens, from nobody yet to nobody any more; and a silence that lasts.
            add(Moment(live(Heard.Yes).copy(place = PLACE, listeners = 1, someoneCame = true)))
            add(Moment(live(Heard.Yes).copy(place = PLACE, someoneCame = true)))
            add(Moment(live(Heard.Yes).copy(place = PLACE, silent = true)))
            add(Moment(live(Heard.Yes).copy(place = PLACE), busy = true))
            add(Moment(live(Heard.Yes).copy(place = PLACE), said = ReciteSaid.WillShow(PLACE)))
            add(Moment(live(Heard.Cut).copy(place = PLACE, returning = true)))
            add(Moment(live(Heard.InBreak, Phase.Break)))
            add(Moment(live(Heard.InBreak, Phase.Break).copy(shown = PLACE)))
            add(Moment(live(Heard.Yes, Phase.Break).copy(shown = PLACE)))
            add(Moment(live(Heard.Failed(Problem.of(Cause.Lost)), Phase.Break).copy(shown = PLACE)))
            add(Moment(live(Heard.InBreak, Phase.ReciterAway).copy(shown = PLACE)))
            // Somebody else on the stage, and somebody who asks to join it: other words in the foot, and a dot.
            val others = List(2) { OnStage(PersonId("$it"), "سارة", null, micOpen = true, isReciter = it == 0) }
            val asks = listOf(JoinRequest(PersonId("huda"), "هدى", null, minutes = 1))
            add(Moment(live(Heard.InBreak, Phase.Break).copy(shown = PLACE, stage = others, requests = asks)))
            // S6b: an ayah of the questions is shown, with its card over the foot.
            val counts = listOf(SubjectCount(Subject(SubjectId("words"), "شرح كلمات"), 3))
            val questions = Questions(listOf(AskedAyah(Ayah(3, 152), PLACE, counts, wasShown = true)))
            add(Moment(live(Heard.InBreak, Phase.Break).copy(shown = PLACE, questions = questions), answers = true))
            // The chat: on, with something new, read in its sheet over the page, and in a break in the foot's words.
            val sara = Writer(PersonId("sara"), "سارة", 25)
            val written = ChatLine.Message(MessageId("1"), sara, "أسمعكم", LiveMoment(0))
            val chat = ChatIs(isOpen = true, lines = listOf(written))
            add(Moment(live(Heard.Yes).copy(place = PLACE), chat = chat))
            add(Moment(live(Heard.Yes).copy(place = PLACE), chat = chat.copy(unread = 12)))
            add(Moment(live(Heard.Yes).copy(place = PLACE), chat = chat, readsChat = true))
            add(Moment(live(Heard.Yes).copy(place = PLACE), readsChat = true))
            add(Moment(live(Heard.InBreak, Phase.Break).copy(shown = PLACE), chat = chat))
            add(Moment(live(Heard.InBreak, Phase.Break).copy(shown = PLACE, stage = others), chat = chat))
            add(RECITING)
        }
    }
}

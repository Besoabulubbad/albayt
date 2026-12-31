package app.albayt.core.domain

import app.albayt.core.common.AppResult
import app.albayt.core.live.LiveId
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.Way
import app.albayt.core.model.AyahKey
import app.albayt.core.model.PageFont
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.standin.LiveScript
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/**
 * The verses a live's page draws, over a small Quran (docs/specs/screens/live.md, "The listener's page"): the place
 * of an address in the Mushaf's order, none for an address the Quran does not have, the ayahs of a run of places
 * across the surahs, and a live left after its page has gone.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LivePlaceTest {

    private val quran = ShelfQuran()

    private fun verses(dispatchers: TestDispatcherProvider) =
        LiveVerses(quran, { flowOf(PageFont.Fallback) }, dispatchers)

    private suspend fun LiveVerses.place(surah: Int, ayah: Int): Int? =
        assertIs<AppResult.Success<Int?>>(placeOf(surah, ayah)).value

    private suspend fun LiveVerses.read(places: IntRange): List<LiveVerse> =
        assertIs<AppResult.Success<List<LiveVerse>>>(at(places)).value

    private suspend fun LiveVerses.ayah(surah: Int, ayah: Int): LiveVerse? =
        assertIs<AppResult.Success<LiveVerse?>>(verse(AyahKey(surah, ayah))).value

    @Test
    fun the_ayahs_at_a_run_of_places_come_in_the_mushafs_order_each_whole() = runAppTest { dispatchers ->
        val verses = verses(dispatchers)
        // This small Quran begins at البقرة, so its first ayah is at place 0.
        val at = checkNotNull(verses.place(2, 152))
        assertEquals(151, at)
        val found = verses.read(at - 1..at + 2)
        assertEquals((151..154).map { AyahKey(2, it) }, found.map { it.key })
        assertEquals((150..153).toList(), found.map { it.place })
        val one = found[1]
        assertEquals("البقرة", one.surahName)
        assertEquals(1, one.juz)
        assertEquals("كلمة من الآية", one.spoken, "the verse's own words, for a screen reader")
        assertEquals(4, one.ayah.words.size, "every word of the ayah and its end mark")
    }

    @Test
    fun a_run_crosses_from_one_surah_to_the_next_and_stops_at_the_ends() = runAppTest { dispatchers ->
        val verses = verses(dispatchers)
        val end = checkNotNull(verses.place(113, 5))
        val across = verses.read(end - 1..end + 2)
        assertEquals(
            listOf(AyahKey(113, 4), AyahKey(113, 5), AyahKey(114, 1), AyahKey(114, 2)),
            across.map { it.key },
        )
        assertEquals("الناس", across.last().surahName)
        assertEquals(end + 1, verses.place(114, 1), "the next surah's first ayah is the next place")

        val last = assertIs<AppResult.Success<Int>>(verses.last()).value
        assertEquals(verses.place(114, 6), last)
        assertEquals(listOf(AyahKey(114, 6)), verses.read(last..last + 9).map { it.key }, "nothing after the last")
        assertEquals(listOf(AyahKey(2, 1)), verses.read(-9..0).map { it.key }, "and nothing before the first")
        assertEquals(emptyList(), verses.read(last + 1..last + 9))
    }

    @Test
    fun an_address_the_quran_does_not_have_has_no_place_and_never_a_guess() = runAppTest { dispatchers ->
        val verses = verses(dispatchers)
        assertNull(verses.place(2, 287), "البقرة has 286 ayahs")
        assertNull(verses.place(2, 0))
        assertNull(verses.place(3, 1), "this small Quran has no third surah")
        assertNull(verses.place(115, 1))
        assertNull(verses.place(0, 1))
    }

    /** What a moderator reads before they take a live to it: that ayah, whole, or that there is none. */
    @Test
    fun an_ayah_that_is_named_is_read_whole_at_its_own_place() = runAppTest { dispatchers ->
        val verses = verses(dispatchers)
        for ((surah, ayah) in listOf(2 to 1, 2 to 152, 2 to 286, 113 to 5, 114 to 1, 114 to 6)) {
            val place = checkNotNull(verses.place(surah, ayah))
            assertEquals(verses.read(place..place).single(), verses.ayah(surah, ayah), "$surah:$ayah")
            assertEquals(AyahKey(surah, ayah), verses.ayah(surah, ayah)?.key)
        }
        assertNull(verses.ayah(2, 287), "البقرة has 286 ayahs")
        assertNull(verses.ayah(3, 1), "this small Quran has no third surah")
    }

    @Test
    fun a_quran_that_cannot_be_read_is_a_failure_not_an_empty_wheel() = runAppTest { dispatchers ->
        quran.broken = true
        val verses = verses(dispatchers)
        assertIs<AppResult.Failure>(verses.placeOf(2, 152))
        assertIs<AppResult.Failure>(verses.last())
        assertIs<AppResult.Failure>(verses.at(150..153))
        assertIs<AppResult.Failure>(verses.verse(AyahKey(2, 152)), "and never taken for an ayah that is not there")
    }

    @Test
    fun a_live_is_left_after_its_page_has_gone() = runAppTest { dispatchers ->
        val house = StandInHouse()
        house.script.stepTo(LiveScript.BEGINS)
        val phone = house.phone("listener")
        val live: LiveId = house.scriptedLive
        phone.lives.ask(live, PresenceAsk.Enter(Way.Inside))
        assertIs<LiveLink.In>(phone.lives.state.value)

        LiveLeaving(phone.lives, dispatchers).leave(live)
        advanceUntilIdle()
        assertEquals(LiveLink.Out, phone.lives.state.value)
    }
}

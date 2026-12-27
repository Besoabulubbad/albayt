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
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/**
 * The verses a live's page draws, over a small Quran (docs/specs/screens/live.md, "The listener's page"): the ayah
 * at an address with those around it in the Mushaf's order, nothing for an address the Quran does not have, and a
 * live left after its page has gone.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LivePlaceTest {

    private val quran = ShelfQuran()
    private val verses = LiveVerses(quran) { flowOf(PageFont.Fallback) }

    private suspend fun around(surah: Int, ayah: Int): VersesAround? =
        assertIs<AppResult.Success<VersesAround?>>(verses.around(surah, ayah)).value

    @Test
    fun an_ayah_comes_with_the_one_before_it_and_the_two_after_it_each_whole() = runAppTest {
        val found = checkNotNull(around(2, 152))
        assertEquals(AyahKey(2, 151), found.before?.key)
        assertEquals(AyahKey(2, 152), found.at.key)
        assertEquals(listOf(AyahKey(2, 153), AyahKey(2, 154)), found.after.map { it.key })
        assertEquals("البقرة", found.at.surahName)
        assertEquals(1, found.at.juz)
        assertEquals("كلمة من الآية", found.at.spoken, "the verse's own words, for a screen reader")
        assertEquals(4, found.at.ayah.words.size, "every word of the ayah and its end mark")
    }

    @Test
    fun the_ayahs_around_cross_from_one_surah_to_the_next_and_stop_at_the_ends() = runAppTest {
        val last = checkNotNull(around(113, 5))
        assertEquals(AyahKey(113, 4), last.before?.key)
        assertEquals(listOf(AyahKey(114, 1), AyahKey(114, 2)), last.after.map { it.key })
        assertEquals("الناس", last.after.first().surahName)

        val first = checkNotNull(around(114, 1))
        assertEquals(AyahKey(113, 5), first.before?.key)

        val end = checkNotNull(around(114, 6))
        assertEquals(emptyList(), end.after, "nothing after the last ayah of the Quran")
        val start = checkNotNull(around(2, 1))
        assertNull(start.before, "this small Quran has nothing before البقرة")
    }

    @Test
    fun an_address_the_quran_does_not_have_gives_no_verse_and_never_a_guess() = runAppTest {
        assertNull(around(2, 287), "البقرة has 286 ayahs")
        assertNull(around(2, 0))
        assertNull(around(3, 1), "this small Quran has no third surah")
        assertNull(around(115, 1))
        assertNull(around(0, 1))
    }

    @Test
    fun a_step_from_an_address_is_the_next_address_in_the_mushafs_order() = runAppTest {
        suspend fun step(surah: Int, ayah: Int, by: Int) =
            assertIs<AppResult.Success<AyahKey?>>(verses.step(surah, ayah, by)).value
        assertEquals(AyahKey(2, 153), step(2, 152, 1))
        assertEquals(AyahKey(2, 151), step(2, 152, -1))
        assertEquals(AyahKey(114, 1), step(113, 5, 1))
        assertEquals(AyahKey(113, 5), step(114, 1, -1))
        assertNull(step(114, 6, 1))
        assertNull(step(2, 1, -1))
        assertNull(step(2, 300, 1), "no step from an address that is no ayah")
    }

    @Test
    fun a_quran_that_cannot_be_read_is_a_failure_not_an_empty_wheel() = runAppTest {
        quran.broken = true
        assertIs<AppResult.Failure>(verses.around(2, 152))
        assertIs<AppResult.Failure>(verses.step(2, 152, 1))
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

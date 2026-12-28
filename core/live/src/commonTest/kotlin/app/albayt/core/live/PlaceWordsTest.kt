package app.albayt.core.live

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The place on its way to the phones: its words, read as they were written, and what a phone shows by them. */
class PlaceWordsTest {

    @Test
    fun `each word is read as it was written`() {
        val ayahs = listOf(null, Ayah(1, 1), Ayah(2, 286), Ayah(114, 6))
        for (ayah in ayahs) {
            for (reciting in listOf(true, false)) {
                val set = PlaceSet(8, ayah, reciting, 214)
                assertEquals(set, placeSetFrom(set.word()))
            }
            for (head in PlaceHead.entries) {
                val heard = PlaceHeard(8, ayah, head, 41)
                assertEquals(heard, placeHeardFrom(heard.word()))
            }
        }
        val range = Portion.Range(Ayah(67, 1), Ayah(67, 15))
        val portions = listOf(Portion.Hizb(60), Portion.Juz(29), Portion.Surah(67), range)
        for (portion in portions) assertEquals(portion, portionFromWord(portion.word()))
        // As docs/specs/realtime.md writes them.
        assertEquals("8 67:5 reciting 214", PlaceSet(8, Ayah(67, 5), reciting = true, 214).word())
        assertEquals("8 67:6 Following 41", PlaceHeard(8, Ayah(67, 6), PlaceHead.Following, 41).word())
        assertEquals("Range 67:1 67:15", portions.last().word())
    }

    @Test
    fun `a word that is not whole is not read`() {
        val sets = listOf(
            null,
            "",
            " ",
            "8",
            "8 67:5",
            "8 67:5 reciting",
            "8 67:5 resting 2",
            "8 67:5 reciting ",
            "-1 67:5 reciting 2",
            "8 67 reciting 2",
            "8 67:0 reciting 2",
            "8 115:1 reciting 2",
            "8 67:5:1 reciting 2",
            "8.0 67:5 reciting 2",
            "8 67:5 reciting now",
            "٨ 67:5 reciting 2",
            "99999999999 67:5 reciting 2",
        )
        for (word in sets) assertNull(placeSetFrom(word), "$word")
        val heard = listOf(
            null,
            "",
            "8 67:6 Following",
            "8 67:6 following 41",
            "8 67:6 Sure 41",
            "8 67:6 Following -1",
            "8 67:6 Following 4 1",
            "8 67:6 Following 9999999999999999999",
        )
        for (word in heard) assertNull(placeHeardFrom(word), "$word")
        val portions = listOf(
            null,
            "",
            "Surah",
            "Surah 115",
            "Juz 31",
            "Hizb 0",
            "Surah 67 1",
            "Range 67:1",
            "Range 67:1 -",
            "Page 5",
            "Range 67:15 67:1",
        )
        for (word in portions) assertNull(portionFromWord(word), "$word")
    }

    private val reciter = Kind.Reciter.asker
    private val listener = Kind.Listener.asker
    private val put = begun().go(reciter, PlaceAsk.MovePlace(FIRST_AYAH))

    private fun LiveState.shows(heard: PlaceHeard?, silent: Boolean = false) =
        seenBy(listener).placeSeen(heard, silent)

    @Test
    fun `a phone shows what was heard as soon as it stands on the last place a person put`() {
        val heard = PlaceHeard(put.placeCount, OTHER_AYAH, PlaceHead.Following, 1)
        assertEquals(PlaceSeen(OTHER_AYAH, PlaceHead.Following), put.shows(heard))
        // The engine has not found him yet: the ayah the person put stays, and the head says that it listens.
        val listens = PlaceHeard(put.placeCount, null, PlaceHead.Finding, 1)
        assertEquals(PlaceSeen(FIRST_AYAH, PlaceHead.Finding), put.shows(listens))
        // The Mac heard of the person's word before this phone did.
        assertEquals(PlaceSeen(OTHER_AYAH, PlaceHead.Following), put.shows(heard.copy(count = put.placeCount + 1)))
    }

    @Test
    fun `a phone never shows a place from before a person's word`() {
        val before = PlaceHeard(put.placeCount - 1, OTHER_AYAH, PlaceHead.Following, 9)
        assertEquals(PlaceSeen(FIRST_AYAH, PlaceHead.ByHand), put.shows(before))
    }

    @Test
    fun `with nothing from the Mac the place is by hand and with its silence it says that it stopped`() {
        assertEquals(PlaceSeen(FIRST_AYAH, PlaceHead.ByHand), put.shows(null))
        assertEquals(PlaceSeen(FIRST_AYAH, PlaceHead.ByHand), put.shows(null, silent = true))
        val heard = PlaceHeard(put.placeCount, OTHER_AYAH, PlaceHead.Following, 1)
        assertEquals(PlaceSeen(OTHER_AYAH, PlaceHead.Stopped), put.shows(heard, silent = true))
        // It ended by its own hand and said so: nothing listens, which is not a tracking that stopped.
        val ended = heard.copy(head = PlaceHead.ByHand)
        assertEquals(PlaceSeen(OTHER_AYAH, PlaceHead.ByHand), put.shows(ended, silent = true))
    }

    @Test
    fun `a break shows the ayah of the break whatever was heard`() {
        val onBreak = put.go(reciter, PlaceAsk.ShowAyah(Ayah(2, 160))).go(reciter, StateAsk.StartBreak)
        val heard = PlaceHeard(put.placeCount, OTHER_AYAH, PlaceHead.Following, 1)
        assertEquals(PlaceSeen(Ayah(2, 160), PlaceHead.ByHand), onBreak.shows(heard))
    }

    @Test
    fun `the service says the count and the ayah and whether he recites`() {
        val begun = begun()
        assertEquals(PlaceSet(0, null, reciting = true, begun.revision), begun.placeSet())
        assertEquals(PlaceSet(1, FIRST_AYAH, reciting = true, put.revision), put.placeSet())
        val onBreak = put.go(reciter, StateAsk.StartBreak)
        assertEquals(PlaceSet(1, FIRST_AYAH, reciting = false, onBreak.revision), onBreak.placeSet())
        assertTrue(onBreak.revision > put.revision)
    }
}

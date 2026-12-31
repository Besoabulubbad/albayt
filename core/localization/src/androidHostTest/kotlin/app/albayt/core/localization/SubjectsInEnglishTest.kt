package app.albayt.core.localization

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** The subjects a house begins with are written in the service; their English is held to it here. */
class SubjectsInEnglishTest {
    @Test
    fun every_word_of_the_subjects_a_house_begins_with_has_its_english_and_no_other_is_kept() {
        val service = File("../../firebase/functions/src/accounts/subjects.ts").readText()
        val written = Regex("(?:name|about): \"([^\"]+)\"").findAll(service).map { it.groupValues[1] }.toList()
        assertEquals(6, written.size)
        assertEquals(written.toSet(), SubjectsInEnglish.keys)
    }
}

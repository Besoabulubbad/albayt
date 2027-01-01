package app.albayt.core.domain

import app.albayt.core.model.AyahKey
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The rules of a study's question, its sections and its ties. */
class StudyPartsTest {

    private val collections = ShelfCollections()
    private val actions = AyahActions(ShelfQuran(), collections)
    private val parts = StudyParts(
        StudyPartsInMemory({ collections.named() }) { study, key -> collections.addAll(study, listOf(key)) },
        actions,
    )
    private val sabr = AyahKey(2, 153)

    @Test
    fun a_question_is_kept_without_its_empty_ends_and_one_with_nothing_in_it_is_none() = runAppTest {
        val study = collections.create("الصلاة")
        parts.ask(study, "\n أين وردت؟  \n")
        assertEquals(" أين وردت؟", parts.question(study).first())
        parts.ask(study, "  ")
        assertNull(parts.question(study).first())
        assertEquals(500, StudyQuestion.LIMIT.typed("س".repeat(900)).length)
    }

    @Test
    fun no_two_sections_of_a_study_share_a_name_and_two_studies_may() = runAppTest {
        val (one, two) = listOf(collections.create("الصلاة"), collections.create("الزكاة"))
        assertTrue(parts.newSection(one, " أقام   الصلاة "))
        assertFalse(parts.newSection(one, "أقام الصلاة"))
        assertFalse(parts.newSection(one, "  "))
        assertTrue(parts.newSection(two, "أقام الصلاة"))
        assertTrue(parts.newSection(one, "صلّى على", sabr))
        val sections = parts.sections(one).first()
        assertEquals(listOf("أقام الصلاة", "صلّى على"), sections.map { it.name })
        assertEquals(listOf(emptySet(), setOf(sabr)), sections.map { it.ayahs })
        assertFalse(parts.renameSection(sections[1], "أقام الصلاة"))
        assertTrue(parts.renameSection(sections[1], "صلّى على"), "the name it has is taken as it is")
        assertTrue(parts.renameSection(sections[1], "الصلاة على"))
        assertEquals(setOf(one, two), parts.sections().first().keys)
    }

    @Test
    fun the_other_studies_say_which_are_tied() = runAppTest {
        val (one, two, three) = listOf("الصلاة", "الزكاة", "الصبر").map { collections.create(it) }
        parts.tie(one, two, tied = true)
        assertEquals(
            listOf(three to false, two to true),
            parts.others(one).first().map { (study, tied) -> study.id to tied },
        )
        assertEquals(listOf("الصلاة"), parts.tied(two).first().map { it.name })
    }
}

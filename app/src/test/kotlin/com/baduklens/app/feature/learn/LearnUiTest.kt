package com.baduklens.app.feature.learn

import com.baduklens.app.data.course.CourseFakes
import com.baduklens.app.data.course.CourseProgress
import com.baduklens.core.course.CourseLevel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LearnUiTest {

    private fun state(language: String = "en", picked: CourseLevel? = null, progress: CourseProgress = CourseProgress()) = runBlocking {
        LearnUi.of(CourseFakes.repository(), language, picked, progress)
    }

    @Test
    fun `a new learner sees the first level with its first lesson up next`() {
        val state = state()
        assertEquals(LearnStatus.READY, state.status)
        assertEquals(listOf("Beginner", "Intermediate"), state.levels.map { it.name })
        assertEquals(CourseLevel.BEGINNER, state.level)
        assertEquals("Start here.", state.about)
        assertEquals(0, state.done)
        assertEquals(2, state.total)

        val chapter = state.chapters.single()
        assertEquals("Basics", chapter.name)
        assertEquals(
            listOf(
                LessonRow("stones", 1, "Stones", "What a stone is.", done = false, isNext = true),
                LessonRow("capture", 2, "Capturing", "How stones are taken.", done = false, isNext = false),
            ),
            chapter.lessons,
        )
    }

    @Test
    fun `finished lessons are marked and the next one moves on`() {
        val state = state(progress = CourseProgress(done = setOf("stones"), level = CourseLevel.BEGINNER))
        val lessons = state.chapters.single().lessons
        assertEquals(1, state.done)
        assertTrue(lessons[0].done)
        assertFalse(lessons[0].isNext)
        assertTrue(lessons[1].isNext)
    }

    @Test
    fun `a learner who finished a level is shown the next one`() {
        val state = state(progress = CourseProgress(done = setOf("stones", "capture"), level = CourseLevel.BEGINNER))
        assertEquals(CourseLevel.INTERMEDIATE, state.level)
        assertEquals("Fighting", state.chapters.single().name)
        assertTrue(state.chapters.single().lessons.single().isNext)
    }

    @Test
    fun `the level the learner picks is the one that is listed`() {
        val state = state(picked = CourseLevel.BEGINNER, progress = CourseProgress(setOf("stones", "capture"), CourseLevel.BEGINNER))
        assertEquals(CourseLevel.BEGINNER, state.level)
        assertEquals(2, state.done)
        assertTrue("the next lesson is in another level", state.chapters.single().lessons.none { it.isNext })
    }

    @Test
    fun `the words follow the language, and English fills the gaps`() {
        val state = state(language = "es")
        assertEquals(listOf("Principiante", "Intermedio"), state.levels.map { it.name })
        assertEquals("Empieza aquí.", state.about)
        assertEquals("Lo básico", state.chapters.single().name)
        assertEquals(listOf("Piedras", "Capturing"), state.chapters.single().lessons.map { it.title })
    }

    @Test
    fun `a level the course does not have shows the first one, and no course shows nothing`() {
        assertEquals(CourseLevel.BEGINNER, state(picked = CourseLevel.PRO).level)

        val missing = runBlocking { LearnUi.of(CourseFakes.repository(emptyMap()), "en", null, CourseProgress()) }
        assertEquals(LearnStatus.MISSING, missing.status)
    }
}

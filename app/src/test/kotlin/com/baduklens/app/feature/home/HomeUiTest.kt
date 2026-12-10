package com.baduklens.app.feature.home

import com.baduklens.app.data.course.CourseFakes
import com.baduklens.app.data.course.CourseProgress
import com.baduklens.core.course.CourseLevel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeUiTest {

    private fun state(progress: CourseProgress, language: String = "en") = runBlocking {
        HomeUi.of(CourseFakes.repository(), language, progress)
    }

    @Test
    fun `a new learner is asked where to start`() {
        val state = state(CourseProgress())
        assertEquals(HomeStatus.CHOOSE_LEVEL, state.status)
        assertEquals(
            listOf(
                LevelOffer(CourseLevel.BEGINNER, "Beginner", "Start here."),
                LevelOffer(CourseLevel.INTERMEDIATE, "Intermediate", "For those who know the rules."),
            ),
            state.levels,
        )
        assertNull(state.place)
    }

    @Test
    fun `a learner with a level sees their progress and the next lesson`() {
        val state = state(CourseProgress(done = setOf("stones"), level = CourseLevel.BEGINNER))
        assertEquals(HomeStatus.LEARNING, state.status)
        assertEquals(LearnerPlace("Beginner", done = 1, total = 2, next = NextLesson("capture", "Capturing", "How stones are taken.")), state.place)
    }

    @Test
    fun `starting higher up skips the easier lessons`() {
        val state = state(CourseProgress(level = CourseLevel.INTERMEDIATE))
        assertEquals(LearnerPlace("Intermediate", done = 0, total = 1, next = NextLesson("races", "Races", "Who is faster.")), state.place)
    }

    @Test
    fun `a finished level leads on to the next one`() {
        val state = state(CourseProgress(done = setOf("stones", "capture"), level = CourseLevel.BEGINNER))
        assertEquals("Intermediate", state.place?.levelName)
        assertEquals("races", state.place?.next?.id)
    }

    @Test
    fun `when every lesson is done there is no next lesson`() {
        val state = state(CourseProgress(done = setOf("stones", "capture", "races"), level = CourseLevel.INTERMEDIATE))
        assertEquals(LearnerPlace("Intermediate", done = 1, total = 1, next = null), state.place)
    }

    @Test
    fun `the words follow the language, and English fills the gaps`() {
        val start = state(CourseProgress(level = CourseLevel.BEGINNER), language = "es")
        assertEquals(LearnerPlace("Principiante", 0, 2, NextLesson("stones", "Piedras", "Qué es una piedra.")), start.place)

        val second = state(CourseProgress(setOf("stones"), CourseLevel.BEGINNER), language = "es")
        assertEquals("Capturing", second.place?.next?.title)
    }

    @Test
    fun `without the course's files the home screen has no course to show`() {
        val state = runBlocking { HomeUi.of(CourseFakes.repository(emptyMap()), "en", CourseProgress(level = CourseLevel.BEGINNER)) }
        assertEquals(HomeStatus.NO_COURSE, state.status)
    }
}

package com.baduklens.app.feature.exam

import com.baduklens.app.data.course.CourseFakes
import com.baduklens.app.data.course.CourseProgress
import com.baduklens.app.data.course.ExamScore
import com.baduklens.app.feature.home.HomeUi
import com.baduklens.app.feature.learn.ExamRow
import com.baduklens.app.feature.learn.LearnUi
import com.baduklens.core.course.CourseLevel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The ways into an exam: the card at the end of a level's lessons, and the level test on the home screen. */
class ExamEntriesTest {

    private val withExams = ExamFixtures.repository()
    private val withoutExams = CourseFakes.repository()

    @Test
    fun `a level lists its exam with what it asks and the best result so far`() = runBlocking {
        val fresh = LearnUi.of(withExams, "en", CourseLevel.BEGINNER, CourseProgress())
        assertEquals(ExamRow("first-exam", "First exam", "Four questions.", questions = 3, needed = 2, best = null), fresh.exam)

        val best = ExamScore(2, 3, passed = true)
        val sat = LearnUi.of(withExams, "en", CourseLevel.BEGINNER, CourseProgress(exams = mapOf("first-exam" to best)))
        assertEquals(best, sat.exam?.best)
    }

    @Test
    fun `every level lists its own exam`() = runBlocking {
        val second = LearnUi.of(withExams, "en", CourseLevel.INTERMEDIATE, CourseProgress())
        assertEquals("second-exam", second.exam?.id)
        assertEquals(1, second.exam?.questions)
    }

    @Test
    fun `a level without an exam lists none`() = runBlocking {
        assertNull(LearnUi.of(withoutExams, "en", null, CourseProgress()).exam)
    }

    @Test
    fun `the level test is offered when the course has exams, before and after a level was chosen`() = runBlocking {
        assertTrue(HomeUi.of(withExams, "en", CourseProgress()).hasLevelTest)
        assertTrue(HomeUi.of(withExams, "en", CourseProgress(level = CourseLevel.BEGINNER)).hasLevelTest)
        assertFalse(HomeUi.of(withoutExams, "en", CourseProgress()).hasLevelTest)
        assertFalse(HomeUi.of(withoutExams, "en", CourseProgress(level = CourseLevel.BEGINNER)).hasLevelTest)
    }
}

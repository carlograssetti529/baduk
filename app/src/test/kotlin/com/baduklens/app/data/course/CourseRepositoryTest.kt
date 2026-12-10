package com.baduklens.app.data.course

import com.baduklens.core.course.CourseLevel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CourseRepositoryTest {

    @Test
    fun `the course is read from its files`() = runBlocking {
        val course = CourseFakes.repository()
        assertEquals(listOf("stones", "capture", "races"), course.outline().lessonIds)
        assertEquals("Beginner", course.names("en").level(CourseLevel.BEGINNER))
        assertEquals("Piedras", course.texts("stones", "es")?.title)
    }

    @Test
    fun `words that are not translated are shown in English`() = runBlocking {
        val course = CourseFakes.repository()
        assertEquals("Capturing", course.texts("capture", "es")?.title)
        assertEquals("Beginner", course.names("ko").level(CourseLevel.BEGINNER))
    }

    @Test
    fun `a missing course is an empty one`() = runBlocking {
        val course = CourseFakes.repository(emptyMap())
        assertTrue(course.outline().levels.isEmpty())
        assertNull(course.lesson("stones"))
        assertNull(course.texts("stones", "en"))
        assertNull(course.names("en").level(CourseLevel.BEGINNER))
    }

    @Test
    fun `a broken file is treated like a missing one`() = runBlocking {
        val broken = CourseFakes.FILES + ("lessons/beginner/stones.lesson" to "this is not a lesson") + ("index.txt" to "lesson first-of-all")
        assertTrue(CourseFakes.repository(broken).outline().levels.isEmpty())

        val course = CourseFakes.repository(CourseFakes.FILES + ("lessons/beginner/stones.lesson" to "this is not a lesson"))
        assertNull(course.lesson("stones"))
        assertNull("the course has no such lesson", course.lesson("nowhere"))
    }
}

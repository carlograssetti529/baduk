package com.baduklens.app.data.course

import com.baduklens.core.course.ChapterOutline
import com.baduklens.core.course.CourseLevel
import com.baduklens.core.course.CourseOutline
import com.baduklens.core.course.LevelOutline
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CoursePathTest {

    private val outline = CourseOutline(
        listOf(
            LevelOutline(CourseLevel.BEGINNER, listOf(ChapterOutline("one", listOf("a", "b")))),
            LevelOutline(CourseLevel.INTERMEDIATE, listOf(ChapterOutline("two", listOf("c")), ChapterOutline("three", listOf("d")))),
            LevelOutline(CourseLevel.PRO, listOf(ChapterOutline("four", listOf("e")))),
        ),
    )

    private fun next(level: CourseLevel?, vararg done: String) = CoursePath.nextLesson(outline, CourseProgress(done.toSet(), level))

    @Test
    fun `a new learner starts with the first lesson of their level`() {
        assertEquals("a", next(null))
        assertEquals("a", next(CourseLevel.BEGINNER))
        assertEquals("c", next(CourseLevel.INTERMEDIATE))
        assertEquals("e", next(CourseLevel.PRO))
    }

    @Test
    fun `the next lesson is the first one that is not done, and the levels follow each other`() {
        assertEquals("b", next(CourseLevel.BEGINNER, "a"))
        assertEquals("a", next(CourseLevel.BEGINNER, "b"))
        assertEquals("c", next(CourseLevel.BEGINNER, "a", "b"))
        assertEquals("e", next(CourseLevel.INTERMEDIATE, "c", "d"))
    }

    @Test
    fun `after the last level the easier lessons that were left out come next`() {
        assertEquals("a", next(CourseLevel.PRO, "e"))
        assertEquals("d", next(CourseLevel.PRO, "e", "a", "b", "c"))
        assertNull(next(CourseLevel.PRO, "a", "b", "c", "d", "e"))
    }

    @Test
    fun `a level the course does not have means the beginning`() {
        assertEquals("a", next(CourseLevel.EXPERT))
        assertEquals("c", next(CourseLevel.EXPERT, "a", "b"))
    }

    @Test
    fun `the learner's level is the level of their next lesson`() {
        fun level(picked: CourseLevel?, vararg done: String) = CoursePath.currentLevel(outline, CourseProgress(done.toSet(), picked))

        assertEquals(CourseLevel.BEGINNER, level(null))
        assertEquals(CourseLevel.INTERMEDIATE, level(CourseLevel.INTERMEDIATE))
        assertEquals("the learner has moved on", CourseLevel.INTERMEDIATE, level(CourseLevel.BEGINNER, "a", "b"))
        assertEquals("nothing is left: the level they picked", CourseLevel.PRO, level(CourseLevel.PRO, "a", "b", "c", "d", "e"))
        assertNull(CoursePath.currentLevel(CourseOutline(emptyList()), CourseProgress()))
    }

    @Test
    fun `the lessons done are counted level by level`() {
        val progress = CourseProgress(setOf("a", "c", "d", "gone"))
        assertEquals(1, CoursePath.doneIn(outline.levels[0], progress))
        assertEquals(2, CoursePath.doneIn(outline.levels[1], progress))
        assertEquals(0, CoursePath.doneIn(outline.levels[2], progress))
    }
}

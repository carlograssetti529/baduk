package com.baduklens.core.course

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Exams in the table of contents and in the library. */
class CourseExamsTest {

    private val files = mapOf(
        "index.txt" to "level beginner\nchapter a\nlesson x\nexam first-exam\nlevel expert\nchapter b\nlesson y",
        "exams/first-exam.exam" to "exam first-exam\nquiz q\nfrom x\noptions 2\nanswer 1",
        "en/exams/first-exam.txt" to "title: First exam\nabout: A test.\n\n[q]\nask: Yes?\n1: Yes\n2: No\nexplain: Yes.\n",
        "es/exams/first-exam.txt" to "title: Primer examen\nabout: Una prueba.\n",
    )
    private val library = CourseLibrary { path -> files[path] }

    @Test
    fun `the exam of a level is read from the table of contents`() {
        val outline = library.outline()
        assertEquals("first-exam", outline.level(CourseLevel.BEGINNER)?.exam)
        assertNull(outline.level(CourseLevel.EXPERT)?.exam)
        assertEquals(listOf("first-exam"), outline.examIds)
        assertEquals(CourseLevel.BEGINNER, outline.levelOfExam("first-exam"))
        assertNull(outline.levelOfExam("x"))
        // An exam is not a lesson: the order of the lessons is as before.
        assertEquals(listOf("x", "y"), outline.lessonIds)
    }

    @Test
    fun `an exam needs a level, and a level has only one`() {
        assertIndexFails("an exam needs a level before it", "exam e")
        assertIndexFails("level \"beginner\" has two exams", "level beginner\nexam e\nexam f")
        assertIndexFails("exam \"e\" is listed twice", "level beginner\nexam e\nlevel expert\nexam e")
    }

    @Test
    fun `the library reads an exam and its words`() {
        val exam = library.exam("first-exam")
        assertNotNull(exam)
        assertEquals(listOf("x"), exam!!.questions.map { it.lessonId })
        assertEquals("First exam", library.examTexts("first-exam", "en")?.title)
        assertEquals("Primer examen", library.examTexts("first-exam", "es")?.title)
        // Korean has no file: English is used.
        assertEquals("First exam", library.examTexts("first-exam", "ko")?.title)
    }

    @Test
    fun `an exam the table of contents does not list is not read`() {
        assertNull(library.exam("x"))
        assertNull(library.exam("other-exam"))
        assertNull(library.examTexts("other-exam", "en"))
    }

    @Test
    fun `a file with another exam's name is refused`() {
        val wrong = CourseLibrary { path -> if (path == "exams/first-exam.exam") "exam other\nquiz q\noptions 2\nanswer 1" else files[path] }
        val error = assertThrows(CourseFormatException::class.java) { wrong.exam("first-exam") }
        assertTrue(error.message!!.contains("is the exam \"other\", not \"first-exam\""))
    }

    private fun assertIndexFails(expected: String, text: String) {
        val error = assertThrows(CourseFormatException::class.java) { CourseIndexParser.parse(text) }
        assertTrue("\"${error.message}\" should contain \"$expected\"", error.message!!.contains(expected))
    }
}

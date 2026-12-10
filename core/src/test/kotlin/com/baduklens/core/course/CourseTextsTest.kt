package com.baduklens.core.course

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** The table of contents, the text files, and the checks that compare a lesson with its texts. */
class CourseTextsTest {

    private val index = """
        # the course
        level beginner
        chapter first-steps
        lesson the-board
        lesson liberties
        chapter catching
        lesson ladder

        level pro
        chapter study
        lesson with-the-engine
    """.trimIndent()

    @Test
    fun `the table of contents keeps levels, chapters and lessons in order`() {
        val outline = CourseIndexParser.parse(index)
        assertEquals(listOf(CourseLevel.BEGINNER, CourseLevel.PRO), outline.levels.map { it.level })
        assertEquals(listOf("first-steps", "catching"), outline.levels[0].chapters.map { it.id })
        assertEquals(listOf("the-board", "liberties", "ladder", "with-the-engine"), outline.lessonIds)
        assertEquals(CourseLevel.PRO, outline.levelOf("with-the-engine"))
        assertEquals("ladder", outline.after("liberties"))
        assertEquals("with-the-engine", outline.after("ladder")) // on to the next level
        assertNull(outline.after("with-the-engine"))
        assertNull(outline.after("no-such-lesson"))
    }

    @Test
    fun `mistakes in the table of contents are named with their line`() {
        assertIndexFails("line 1: there is no level \"master\"", "level master")
        assertIndexFails("line 1: a lesson needs a chapter", "lesson a")
        assertIndexFails("line 4: lesson \"a\" is listed twice", "level pro\nchapter c\nlesson a\nlesson a")
        assertIndexFails("line 2: expected two words", "level pro\nchapter")
    }

    @Test
    fun `texts have names, go on over several lines and have paragraphs`() {
        val texts = CourseFixtures.texts()
        assertEquals("A sample", texts.title)
        assertEquals("One step of every kind.", texts.about)
        assertEquals("First paragraph, which goes on here.\n\nSecond paragraph.", texts.of("intro", "text"))
        assertEquals("Two", texts.of("count", "2"))
        assertEquals("From this side White gets out at C2.", texts.of("chase", "wrong.d1"))
        assertNull(texts.of("chase", "hint"))
        assertNull(texts.of("no-such-step", "ask"))
        assertEquals(setOf("ask", "right", "wrong", "hint"), texts.namesOf("capture"))
    }

    @Test
    fun `mistakes in a text file are named with their line`() {
        assertTextFails("line 2: \"title\" is written twice", "title: a\ntitle: b")
        assertTextFails("line 1: a line must begin with a name", "Just some words")
        assertTextFails("line 1: this line goes on with a text", "  goes on with nothing")
        assertTextFails("line 3: \"[a]\" is in the file twice", "[a]\ntext: x\n[a]")
    }

    @Test
    fun `the names of levels and chapters are read from the same kind of file`() {
        val names = CourseNames.parse("level.pro: Pro\nlevel.pro.about: For dan players.\nchapter.study: How to study", "names.txt")
        assertEquals("Pro", names.level(CourseLevel.PRO))
        assertEquals("For dan players.", names.levelAbout(CourseLevel.PRO))
        assertEquals("How to study", names.chapter("study"))
        assertNull(names.level(CourseLevel.BEGINNER))
    }

    @Test
    fun `the library finds a lesson and its words, and falls back to English`() {
        val files = mapOf(
            "index.txt" to "level beginner\nchapter basics\nlesson sample",
            "lessons/beginner/sample.lesson" to CourseFixtures.LESSON,
            "en/beginner/sample.txt" to CourseFixtures.TEXTS,
            "ko/beginner/sample.txt" to CourseFixtures.TEXTS.replace("title: A sample", "title: 견본"),
            "en/names.txt" to "level.beginner: Beginner\nchapter.basics: Basics",
        )
        val library = CourseLibrary(files::get)
        assertEquals(listOf("sample"), library.outline().lessonIds)
        assertEquals(6, library.lesson("sample")!!.steps.size)
        assertNull(library.lesson("no-such-lesson"))
        assertEquals("견본", library.texts("sample", "ko")!!.title)
        assertEquals("A sample", library.texts("sample", "es")!!.title) // there is no Spanish file
        assertEquals("Basics", library.names("es").chapter("basics"))
    }

    @Test
    fun `the sample lesson and its texts are complete`() {
        assertEquals(emptyList<String>(), LessonChecks.problemsOf(CourseFixtures.lesson()))
        assertEquals(emptyList<String>(), LessonChecks.textProblemsOf(CourseFixtures.lesson(), CourseFixtures.texts()))
    }

    @Test
    fun `missing, misspelt and unused texts are found`() {
        val broken = CourseFixtures.TEXTS
            .replace("right: Taken.\nwrong: Not this one.", "rigth: Taken.\nwrong: Not this one.")
            .replace("3: Three\n", "")
            .replace("title: A sample\n", "") + "\n\n[extra]\ntext: nobody shows this"
        val found = LessonChecks.textProblemsOf(CourseFixtures.lesson(), LessonTexts.parse(broken, "sample.txt"))
        assertEquals(
            setOf(
                "the title is missing",
                "[extra] is not a step of the lesson",
                "[count] \"3\" is missing",
                "[capture] \"right\" is missing",
                "[capture] \"rigth\" is not a text this step uses",
            ),
            found.toSet(),
        )
    }

    @Test
    fun `a line of play the rules do not allow is found`() {
        // Move 1 at A1 would have no liberty and capture nothing.
        val lesson = LessonParser.parse("lesson x\nplay a\nboard 3\n. . .\nO . .\n1 O .")
        val found = LessonChecks.problemsOf(lesson)
        assertEquals(listOf("step \"a\": move 1 of line 1 is not allowed: SUICIDE"), found)
    }

    @Test
    fun `a wrong try that reaches the goal is found`() {
        val lesson = LessonParser.parse("lesson x\nplay a\nboard 3\n. X .\nX O a\n. X .\ngoal capture\nwrong a")
        assertTrue(LessonChecks.problemsOf(lesson).single().contains("reaches the goal \"capture\""))
    }

    private fun assertIndexFails(expected: String, text: String) {
        val error = assertThrows(CourseFormatException::class.java) { CourseIndexParser.parse(text) }
        assertTrue("\"${error.message}\" should contain \"$expected\"", error.message!!.contains(expected))
    }

    private fun assertTextFails(expected: String, text: String) {
        val error = assertThrows(CourseFormatException::class.java) { KeyedTextParser.parse(text, "file.txt") }
        assertTrue("\"${error.message}\" should contain \"$expected\"", error.message!!.contains(expected))
    }
}

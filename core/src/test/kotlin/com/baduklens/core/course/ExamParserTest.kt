package com.baduklens.core.course

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ExamParserTest {

    private val exam = ExamParser.parse(EXAM)

    @Test
    fun `an exam has its questions, the number asked and the share that passes`() {
        assertEquals("sample-exam", exam.id)
        assertEquals(listOf("count", "take", "idea"), exam.questions.map { it.id })
        assertEquals(2, exam.asked)
        assertEquals(60, exam.passPercent)
        assertTrue(exam.questions[0].step is QuizStep)
        assertTrue(exam.questions[1].step is PlayStep)
        assertNull(exam.questions[2].step.diagram)
    }

    @Test
    fun `a question remembers the lesson it comes from`() {
        assertEquals(listOf("liberties", "capture", null), exam.questions.map { it.lessonId })
    }

    @Test
    fun `without ask and pass every question is asked and eighty per cent pass`() {
        val plain = ExamParser.parse("exam x\nquiz a\noptions 2\nanswer 1\nquiz b\noptions 2\nanswer 2")
        assertEquals(2, plain.asked)
        assertEquals(ExamParser.DEFAULT_PASS, plain.passPercent)
    }

    @Test
    fun `the number of right answers needed is rounded up`() {
        val eighty = exam.copy(passPercent = 80)
        assertEquals(16, eighty.neededOf(20))
        assertEquals(12, eighty.neededOf(15))
        assertEquals(4, eighty.neededOf(5))
        assertEquals(3, eighty.neededOf(3))
    }

    @Test
    fun `what is not an exam is refused with the reason`() {
        assertFails("an exam has only questions", "exam x\npage a")
        assertFails("\"ask 3\" does not fit", "exam x\nask 3\nquiz a\noptions 2\nanswer 1")
        assertFails("from 1 to 100", "exam x\npass 0\nquiz a\noptions 2\nanswer 1")
        assertFails("\"ask\" needs one number", "exam x\nask many\nquiz a\noptions 2\nanswer 1")
        assertFails("must begin with \"exam <name>\"", "quiz a\noptions 2\nanswer 1")
        assertFails("exam x has no steps", "exam x\nask 1")
        assertFails("exam x, line 3: \"from\" needs the name of one lesson", "exam x\nquiz a\nfrom\noptions 2\nanswer 1")
    }

    @Test
    fun `a lesson cannot have the words of an exam`() {
        val from = assertThrows(CourseFormatException::class.java) { LessonParser.parse("lesson x\nquiz a\nfrom y\noptions 2\nanswer 1") }
        assertTrue(from.message!!.contains("\"from\" belongs to a question of an exam"))
        val ask = assertThrows(CourseFormatException::class.java) { LessonParser.parse("lesson x\nask 3\nquiz a\noptions 2\nanswer 1") }
        assertTrue(ask.message!!.contains("\"ask\" must come after a step"))
    }

    @Test
    fun `the sample exam and its texts are complete`() {
        assertEquals(emptyList<String>(), ExamChecks.problemsOf(exam, setOf("liberties", "capture")))
        assertEquals(emptyList<String>(), ExamChecks.textProblemsOf(exam, LessonTexts.parse(TEXTS, "sample-exam.txt")))
    }

    @Test
    fun `a question about a lesson the course does not have is found`() {
        assertEquals(listOf("question \"take\": there is no lesson \"capture\""), ExamChecks.problemsOf(exam, setOf("liberties")))
    }

    @Test
    fun `a move the rules do not allow is found in an exam too`() {
        val broken = ExamParser.parse("exam x\nplay a\nboard 3\n. . .\nO . .\n1 O .")
        assertEquals(listOf("step \"a\": move 1 of line 1 is not allowed: SUICIDE"), ExamChecks.problemsOf(broken, emptySet()))
    }

    @Test
    fun `missing and unused texts of an exam are found`() {
        val broken = TEXTS.replace("explain: Three points next to it are empty.\n", "")
            .replace("2: Three\n", "")
            .replace("about: A short test.\n", "")
            .replace("explain: The stone had one liberty left.\n", "explain: The stone had one liberty left.\nhint: nobody shows this\n") +
            "\n[extra]\nask: no such question\n"
        val found = ExamChecks.textProblemsOf(exam, LessonTexts.parse(broken, "sample-exam.txt"))
        assertEquals(
            setOf(
                "\"about\" is missing",
                "[extra] is not a question of the exam",
                "[count] \"2\" is missing",
                "[count] \"explain\" is missing",
                "[take] \"hint\" is not a text a question uses",
            ),
            found.toSet(),
        )
    }

    private fun assertFails(expected: String, text: String) {
        val error = assertThrows(CourseFormatException::class.java) { ExamParser.parse(text) }
        assertTrue("\"${error.message}\" should contain \"$expected\"", error.message!!.contains(expected))
    }

    private companion object {
        val EXAM = """
            # An exam for the tests.
            exam sample-exam
            ask 2
            pass 60

            quiz count
            from liberties
            board 5
              . . . . .
              . . O . .
              . . B . .
              . . . . .
              . . . . .
            options 3
            answer 2

            play take
            from capture
            board 5
              . . . . .
              . . X . .
              . X O 1 .
              . . X . .
              . . . . .

            quiz idea
            options 2
            answer 1
        """.trimIndent()

        val TEXTS = """
            title: Sample exam
            about: A short test.

            [count]
            ask: How many liberties does the marked stone have?
            1: Two
            2: Three
            3: Four
            explain: Three points next to it are empty.

            [take]
            ask: Black to play. Capture the white stone.
            explain: The stone had one liberty left.

            [idea]
            ask: Is a stone with one liberty in atari?
            1: Yes
            2: No
            explain: One liberty left is called atari.
        """.trimIndent() + "\n"
    }
}

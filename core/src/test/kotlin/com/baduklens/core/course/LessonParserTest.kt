package com.baduklens.core.course

import com.baduklens.core.course.CourseFixtures.at
import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonParserTest {

    private val lesson = CourseFixtures.lesson()

    @Test
    fun `the steps come in the order of the file`() {
        assertEquals("sample", lesson.id)
        assertEquals(listOf("intro", "count", "weakest", "capture", "chase", "either"), lesson.steps.map { it.id })
    }

    @Test
    fun `a board picture gives stones, marks, letters, numbers and rings`() {
        val diagram = (lesson.steps[0] as PageStep).diagram!!
        assertEquals(Stone.BLACK, diagram.position.board[at("E6")])
        assertEquals(Stone.BLACK, diagram.position.board[at("D5")])
        assertEquals(Stone.WHITE, diagram.position.board[at("E5")])
        assertEquals(Stone.BLACK, diagram.position.board[at("F5")])
        assertEquals(4, diagram.position.board.stoneCount)
        assertEquals(setOf(at("D5")), diagram.marked)
        assertEquals(mapOf(at("E7") to 'a'), diagram.letters)
        assertEquals(listOf(at("E4"), at("F3")), diagram.numbered)
        assertEquals(setOf(at("G7"), at("A1")), diagram.ringed)
        assertNull(diagram.shown)
    }

    @Test
    fun `the numbered moves of a page are played by the rules`() {
        val played = (lesson.steps[0] as PageStep).diagram!!.played()!!
        assertEquals(listOf(Stone.BLACK, Stone.WHITE), played.stones.map { it.stone })
        assertEquals(listOf(1, 2), played.stones.map { it.number })
        assertEquals(setOf(at("E5")), played.captured) // move 1 takes the white stone's last liberty
    }

    @Test
    fun `a quiz and a tap step keep their answers`() {
        val quiz = lesson.steps[1] as QuizStep
        assertEquals(3, quiz.options)
        assertEquals(2, quiz.answer)
        assertEquals(setOf(at("E5")), (lesson.steps[2] as TapStep).rightPoints)
    }

    @Test
    fun `the numbers of a problem are its answer, and wrong tries are kept with their names`() {
        val first = CourseFixtures.playStep("chase").solution.firstMoves
        assertEquals(listOf(at("C2"), at("D1"), at("B2")), first.map { it.move })
        assertEquals(listOf(true, false, false), first.map { it.isRight })
        assertEquals(listOf(null, "d1", "a"), first.map { it.name })
        assertEquals(listOf(at("D1")), first[0].next.map { it.move }) // White's reply to the right move
        // After the reply, E1 is right and B2 is a mistake with a name of its own.
        assertEquals(listOf(at("E1"), at("B2")), first[0].next[0].next.map { it.move })
        assertEquals(listOf(null, "late"), first[0].next[0].next.map { it.name })
        assertEquals(listOf(at("C2")), first[1].next.map { it.move }) // the reply that punishes D1
        assertTrue(first[2].next.isEmpty())
    }

    @Test
    fun `a goal alone is enough for a problem`() {
        val step = CourseFixtures.playStep("either")
        assertEquals(ProblemGoal.CAPTURE, step.goal)
        assertTrue(step.solution.firstMoves.isEmpty())
    }

    @Test
    fun `a corner of a big board is written with its own rows only`() {
        val step = LessonParser.parse(
            """
            lesson corner
            page a
            board 19 top-right 3
              . . X
              . . .
              O . .
            to-play white
            """.trimIndent(),
        ).steps.single()
        val diagram = step.diagram!!
        assertEquals(ShownPart(left = 16, top = 0, lines = 3), diagram.shown)
        assertEquals(Stone.BLACK, diagram.position.board[Point(18, 0)])
        assertEquals(Stone.WHITE, diagram.position.board[Point(16, 2)])
        assertEquals(Stone.WHITE, diagram.position.toPlay)
        assertEquals(19, diagram.size)
    }

    @Test
    fun `a page and a question may be written without a board`() {
        val steps = LessonParser.parse("lesson x\npage a\nquiz b\noptions 2\nanswer 1").steps
        assertNull(steps[0].diagram)
        assertNull(steps[1].diagram)
        assertEquals(1, (steps[1] as QuizStep).answer)
    }

    @Test
    fun `mistakes in a file are named with their line`() {
        assertFails("must begin with", "page a\nboard 3")
        assertFails("row 1 of the board has 2 points", "lesson x\npage a\nboard 3\n. .\n. . .\n. . .")
        assertFails("\"Z\" is not a symbol", "lesson x\npage a\nboard 3\n. Z .\n. . .\n. . .")
        assertFails("2 is missing", "lesson x\npage a\nboard 3\n1 . 3\n. . .\n. . .")
        assertFails("belongs to a play step", "lesson x\npage a\nboard 3\n. . .\n. . .\n. . .\nline A1")
        assertFails("from 1 to 2", "lesson x\nquiz a\nboard 3\n. . .\n. . .\n. . .\noptions 2\nanswer 3")
        assertFails("no right move", "lesson x\nplay a\nboard 3\n. . .\n. . .\n. . .")
        assertFails("a problem needs a board", "lesson x\nplay a\nright A1")
        assertFails("\"K9\" is not a point", "lesson x\nplay a\nboard 3\n. . .\n. . .\n. . .\nright K9")
        assertFails("rows of the board are missing", "lesson x\npage a\nboard 3\n. . .")
        assertFails("has no steps", "lesson x")
    }

    private fun assertFails(expected: String, text: String) {
        val error = assertThrows(CourseFormatException::class.java) { LessonParser.parse(text) }
        assertTrue("\"${error.message}\" should contain \"$expected\"", error.message!!.contains(expected))
    }
}

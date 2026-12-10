package com.baduklens.app.feature.exam

import com.baduklens.app.feature.lesson.StepProgress
import com.baduklens.app.feature.lesson.Verdict
import com.baduklens.core.course.CourseLevel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExamPaperTest {

    private val course = ExamFixtures.repository()

    private fun paper(id: String): ExamPaper? = runBlocking { ExamPapers.of(course, id) }

    @Test
    fun `the paper of an exam says how much is asked and what passes`() {
        val paper = paper("first-exam")!!
        assertFalse(paper.isLevelTest)
        assertEquals(3, paper.questionCount)
        assertEquals("60 per cent of three questions, rounded up", 2, paper.needed)
    }

    @Test
    fun `an exam the course does not have has no paper`() {
        assertNull(paper("no-such-exam"))
    }

    @Test
    fun `a sitting asks a part of the questions, each once`() {
        val asked = paper("first-exam")!!.start(seed = 7).asked.map { it.question.id }
        assertEquals(3, asked.size)
        assertEquals(asked.size, asked.toSet().size)
        assertTrue(ExamFixtures.EXAM.questions.map { it.id }.containsAll(asked))
    }

    @Test
    fun `the same seed asks the same questions, and another seed may ask others`() {
        val paper = paper("first-exam")!!
        fun ids(seed: Long) = paper.start(seed).asked.map { it.question.id }
        assertEquals(ids(42), ids(42))
        assertTrue("twenty sittings were all alike", (1L..20L).map(::ids).toSet().size > 1)
    }

    @Test
    fun `an interrupted sitting goes on with the first question that has no answer`() {
        val paper = paper("first-exam")!!
        val fresh = paper.start(seed = 9)
        val resumed = paper.resume(seed = 9, answers = listOf(true, false))!!
        assertEquals(fresh.asked, resumed.asked)
        assertEquals(2, resumed.index)
        assertEquals(listOf(true, false), resumed.answers)
        assertFalse(resumed.isAnswered)
        assertEquals("the question is shown as it is first asked", StepProgress.startOf(fresh.asked[2].question.step), resumed.progress)
    }

    @Test
    fun `a sitting interrupted before its first answer starts with the same questions`() {
        val paper = paper("first-exam")!!
        assertEquals(paper.start(seed = 9), paper.resume(seed = 9, answers = emptyList()))
    }

    @Test
    fun `a sitting interrupted after its last answer shows that question with its verdict`() {
        val paper = paper("first-exam")!!
        val resumed = paper.resume(seed = 9, answers = listOf(false, true, false))!!
        assertEquals(2, resumed.index)
        assertTrue(resumed.isOver)
        assertEquals(Verdict.WRONG, resumed.verdict)
        assertEquals(listOf(false, true, false), resumed.answers)
        assertEquals(Verdict.RIGHT, paper.resume(seed = 9, answers = listOf(false, true, true))!!.verdict)
    }

    @Test
    fun `answers that are more than the sitting asks are not resumed`() {
        assertNull(paper("first-exam")!!.resume(seed = 9, answers = listOf(true, true, true, true)))
    }

    @Test
    fun `a level test that had stopped stays stopped when it is resumed`() {
        val test = paper(ExamPapers.LEVEL_TEST)!!
        val stopped = test.resume(seed = 4, answers = listOf(true, false))!!
        assertEquals(1, stopped.index)
        assertTrue("the first level went badly: nothing more is asked", stopped.isOver)
        val goesOn = test.resume(seed = 4, answers = listOf(true, true))!!
        assertEquals(2, goesOn.index)
        assertFalse(goesOn.isOver)
    }

    @Test
    fun `the level test asks every level, easiest first, and no more than the smallest exam has`() {
        val paper = paper(ExamPapers.LEVEL_TEST)
        assertNotNull(paper)
        paper!!
        assertTrue(paper.isLevelTest)
        assertEquals(listOf(CourseLevel.BEGINNER, CourseLevel.INTERMEDIATE), paper.pools.map { it.level })
        assertEquals("the second exam has only two questions", 2, paper.perPool)
        assertEquals(2, paper.needed)

        val session = paper.start(seed = 3)
        assertEquals(listOf("first-exam", "first-exam", "second-exam", "second-exam"), session.asked.map { it.examId })
        assertEquals(2, session.blockSize)
        assertEquals(2, session.blockNeeded)
    }
}

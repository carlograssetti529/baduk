package com.baduklens.app.feature.training

import com.baduklens.app.data.play.Mistakes
import com.baduklens.app.feature.training.TrainingFixtures.deck
import com.baduklens.core.course.CourseLevel
import com.baduklens.core.course.PageStep
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrainingDeckTest {

    @Test
    fun `a learner who has finished no lesson has nothing to train`() {
        assertEquals(emptyList<DrillItem>(), deck())
    }

    @Test
    fun `a finished lesson gives its exercises, and the exam questions about it`() {
        assertEquals(
            listOf("stones/count", "stones/weakest", "stones/capture", "first-exam#weakest", "first-exam#capture", "first-exam#chase"),
            deck("stones").map { it.key },
        )
    }

    @Test
    fun `the exercises come in the order of the course`() {
        assertEquals(TrainingFixtures.ALL_KEYS, deck("stones", "numbers").map { it.key })
    }

    @Test
    fun `pages are not exercises`() {
        assertTrue(deck("numbers", "stones").none { it.step is PageStep })
    }

    @Test
    fun `an exercise knows where its words are`() {
        val lesson = TrainingFixtures.item("stones/count")
        assertEquals("stones", lesson.source)
        assertEquals(false, lesson.fromExam)

        val exam = TrainingFixtures.item("first-exam#count")
        assertEquals("first-exam", exam.source)
        assertEquals(true, exam.fromExam)
        assertEquals(CourseLevel.BEGINNER, exam.level)

        assertTrue("a lesson and an exam may have the same name", lesson.wordsKey != exam.copy(source = "stones").wordsKey)
    }

    @Test
    fun `a lesson without a file gives only the exam questions about it`() {
        // "races" is in the table of contents, but this course has no file for it.
        assertEquals(listOf("second-exam#deep", "second-exam#deeper"), deck("races").map { it.key })
    }

    @Test
    fun `a lesson the course does not have gives nothing`() {
        assertEquals(emptyList<DrillItem>(), deck("no-such-lesson"))
    }

    @Test
    fun `the learner's own mistakes come before the exercises of the lessons`() {
        val own = listOf(Mistakes.capture(gameId = 2_000L, moveNumber = 12), Mistakes.capture(gameId = 1_000L, moveNumber = 7))
        val deck = runBlocking { TrainingDeck.of(TrainingFixtures.repository(), setOf("numbers"), own) }

        assertEquals(listOf("game:1jk-12", "game:rs-7", "numbers/sum", "first-exam#count"), deck.map { it.key })
        assertEquals(own, deck.mapNotNull { it.own })
    }

    @Test
    fun `own mistakes are trained although no lesson is finished`() {
        val deck = runBlocking { TrainingDeck.of(TrainingFixtures.repository(), emptySet(), listOf(Mistakes.capture())) }

        assertEquals(listOf("game:rs-7"), deck.map { it.key })
    }
}

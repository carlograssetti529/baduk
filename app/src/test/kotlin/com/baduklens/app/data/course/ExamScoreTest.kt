package com.baduklens.app.data.course

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExamScoreTest {

    @Test
    fun `scores are read back as they were stored`() {
        val scores = mapOf("beginner-exam" to ExamScore(13, 15, passed = true), "pro-exam" to ExamScore(2, 8, passed = false))
        assertEquals(scores, ExamScore.readAll(ExamScore.writeAll(scores)))
    }

    @Test
    fun `a stored text that cannot be read is left out`() {
        val stored = setOf("a=3/5/p", "nonsense", "=3/5/p", "b=x/5/p", "c=6/5/p", "d=1/0/f", "e=4/5")
        assertEquals(mapOf("a" to ExamScore(3, 5, true), "e" to ExamScore(4, 5, false)), ExamScore.readAll(stored))
    }

    @Test
    fun `a passed sitting is better than one that was not, whatever the numbers`() {
        assertTrue(ExamScore(12, 15, true).isBetterThan(ExamScore(11, 12, false)))
        assertFalse(ExamScore(11, 12, false).isBetterThan(ExamScore(12, 15, true)))
    }

    @Test
    fun `between two of a kind the larger share of right answers is better`() {
        assertTrue(ExamScore(14, 15, true).isBetterThan(ExamScore(12, 15, true)))
        assertTrue("7 of 8 is more than 12 of 15", ExamScore(7, 8, true).isBetterThan(ExamScore(12, 15, true)))
        assertFalse("the same share is not better", ExamScore(4, 5, true).isBetterThan(ExamScore(8, 10, true)))
        assertTrue("any sitting is better than none", ExamScore(0, 5, false).isBetterThan(null))
    }
}

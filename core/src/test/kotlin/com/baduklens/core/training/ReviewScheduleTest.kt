package com.baduklens.core.training

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewScheduleTest {

    private val today = 20_000L

    @Test
    fun `an exercise got right for the first time comes back tomorrow`() {
        assertEquals(Review(box = 1, due = today + 1), ReviewSchedule.after(null, clean = true, today))
    }

    @Test
    fun `every right answer on its day moves an exercise further into the future`() {
        var review: Review? = null
        var day = today
        val gaps = (1..6).map {
            review = ReviewSchedule.after(review, clean = true, day)
            (review!!.due - day).also { day = review!!.due }
        }
        assertEquals(listOf(1L, 3L, 7L, 16L, 35L, 35L), gaps)
        assertEquals(ReviewSchedule.LAST_BOX, review!!.box)
    }

    @Test
    fun `a right answer after its day counts like one on its day`() {
        assertEquals(Review(box = 3, due = today + 7), ReviewSchedule.after(Review(box = 2, due = today - 40), clean = true, today))
    }

    @Test
    fun `a right answer before its day does not move an exercise up`() {
        val known = Review(box = 2, due = today + 1)
        assertEquals(Review(box = 2, due = today + 3), ReviewSchedule.after(known, clean = true, today))
        // Not earlier than it was planned either.
        assertEquals(Review(box = 2, due = today + 9), ReviewSchedule.after(Review(box = 2, due = today + 9), clean = true, today))
        // Asked twice on one day: the second right answer changes nothing.
        val once = ReviewSchedule.after(null, clean = true, today)
        assertEquals(once, ReviewSchedule.after(once, clean = true, today))
    }

    @Test
    fun `a mistake brings an exercise back to tomorrow, however well it was known`() {
        val known = Review(box = 5, due = today)
        assertEquals(Review(box = 1, due = today + 1), ReviewSchedule.after(known, clean = false, today))
        assertEquals(Review(box = 1, due = today + 1), ReviewSchedule.after(null, clean = false, today))
    }

    @Test
    fun `an exercise is due on its day and after it, and at once if it was never asked`() {
        assertTrue(ReviewSchedule.isDue(null, today))
        assertTrue(ReviewSchedule.isDue(Review(2, today), today))
        assertTrue(ReviewSchedule.isDue(Review(2, today - 9), today))
        assertFalse(ReviewSchedule.isDue(Review(2, today + 1), today))
    }

    @Test
    fun `a box the schedule does not have is read as the nearest one`() {
        assertEquals(1, ReviewSchedule.daysOf(0))
        assertEquals(35, ReviewSchedule.daysOf(99))
    }
}

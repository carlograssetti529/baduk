package com.baduklens.vision.internal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecognitionTextTest {

    @Test
    fun `a successful answer is read completely`() {
        val answer = RecognitionText.parse(
            "status=ok\nsize=2\nconfidence=0.52583900000000003\nsource=slab\n" +
                "corners=222,354,750,356.5,775,895,155,890\nrow=.B\nrow=W.\n",
        )

        assertTrue(answer.isOk)
        assertEquals(2, answer.boardSize)
        assertEquals(0.525839, answer.confidence, 1e-12)
        assertEquals("slab", answer.source)
        assertEquals(listOf(222.0, 354.0, 750.0, 356.5, 775.0, 895.0, 155.0, 890.0), answer.corners)
        assertEquals(listOf(".B", "W."), answer.rows)
    }

    @Test
    fun `a failure keeps its reason, even one with an equals sign`() {
        val answer = RecognitionText.parse("status=failed:ambiguous board size (margin=0.4)\nsize=0\nconfidence=0\nsource=\n")

        assertFalse(answer.isOk)
        assertEquals("ambiguous board size (margin=0.4)", answer.failureReason)
        assertNull(answer.corners)
        assertTrue(answer.rows.isEmpty())
    }

    @Test
    fun `a failure that still carries a grid is a grid the recogniser gave up on`() {
        val grid = "size=19\nconfidence=0\nsource=texture\ncorners=1,2,3,4,5,6,7,8\n"

        assertTrue(RecognitionText.parse("status=failed:ambiguous board size (margin 0.31)\n$grid").isDoubted)
        assertFalse("no grid at all", RecognitionText.parse("status=failed:no board found\nsize=0\n").isDoubted)
        assertFalse("the grid was found, only the stones are unsure", RecognitionText.parse("status=failed:low_confidence\n$grid").isDoubted)
        assertFalse(RecognitionText.parse("status=ok\n$grid").isDoubted)
    }

    @Test
    fun `text that is no answer counts as a failure`() {
        assertEquals("no_answer", RecognitionText.parse("").failureReason)
        assertEquals("unknown", RecognitionText.parse("status=failed:").failureReason)
    }

    @Test
    fun `broken numbers do not get through`() {
        val answer = RecognitionText.parse("status=ok\nsize=abc\nconfidence=nan\ncorners=1,2,3,4,5,6,7\n")

        assertEquals(0, answer.boardSize)
        assertEquals(0.0, answer.confidence, 0.0)
        assertNull("seven numbers are not four corners", answer.corners)
        assertNull(RecognitionText.parse("corners=1,2,3,4,5,6,7,inf").corners)
    }
}

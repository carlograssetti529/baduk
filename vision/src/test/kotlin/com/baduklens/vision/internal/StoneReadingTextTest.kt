package com.baduklens.vision.internal

import com.baduklens.core.model.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class StoneReadingTextTest {

    /** The shape of what `stones_stage_json` writes (cpp/gobanrecog/gr_stones.cpp). */
    private val text = """{"stage": "stones", "board_size": 2, "rect_width": 128, "rect_height": 128, """ +
        """"rows": ["B.", ".W"], "confidence": 0.125, "confidence_legacy": 0.0625, "margins": [[1, 0.125], [0.5, 0.75]]}"""

    @Test
    fun `reads rows, confidences and the certainty of every point`() {
        val reading = StoneReadingText.parse(text, boardSize = 2)!!

        assertEquals(listOf("B.", ".W"), reading.rows)
        assertEquals(0.125, reading.confidence, 0.0)
        assertEquals(0.0625, reading.legacyConfidence, 0.0)
        assertEquals(listOf(Point(1, 0)), reading.unsurePoints)
    }

    @Test
    fun `a number that is not a number counts as not sure at all`() {
        val reading = StoneReadingText.parse(text.replace("[1, 0.125]", "[NaN, 1]").replace("0.0625", "Infinity"), boardSize = 2)!!

        assertEquals(listOf(Point(0, 0)), reading.unsurePoints)
        assertEquals(1.0, reading.legacyConfidence, 0.0)
    }

    @Test
    fun `anything that is not a complete reading of that board size gives null`() {
        assertNotNull(StoneReadingText.parse(text, boardSize = 2))
        assertNull("another board size", StoneReadingText.parse(text, boardSize = 3))
        assertNull("a row is too long", StoneReadingText.parse(text.replace("\"B.\"", "\"B..\""), boardSize = 2))
        assertNull("a margin is missing", StoneReadingText.parse(text.replace("[0.5, 0.75]", "[0.5]"), boardSize = 2))
        assertNull("no margins at all", StoneReadingText.parse(text.replace("\"margins\"", "\"other\""), boardSize = 2))
        assertNull("rows are not a list", StoneReadingText.parse(text.replace("[\"B.\", \".W\"]", "7"), boardSize = 2))
        assertNull("not JSON", StoneReadingText.parse("failed:bad_input", boardSize = 2))
        assertNull(StoneReadingText.parse("", boardSize = 2))
    }
}

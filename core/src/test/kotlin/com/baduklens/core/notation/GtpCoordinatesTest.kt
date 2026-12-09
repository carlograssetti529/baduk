package com.baduklens.core.notation

import com.baduklens.core.model.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class GtpCoordinatesTest {

    @Test
    fun `rows are counted from the bottom`() {
        assertEquals("A19", GtpCoordinates.format(Point(0, 0), 19))
        assertEquals("T1", GtpCoordinates.format(Point(18, 18), 19))
        assertEquals("Q16", GtpCoordinates.format(Point(15, 3), 19))
        assertEquals("A9", GtpCoordinates.format(Point(0, 0), 9))
    }

    @Test
    fun `there is no column I`() {
        assertEquals("H19", GtpCoordinates.format(Point(7, 0), 19))
        assertEquals("J19", GtpCoordinates.format(Point(8, 0), 19))
        assertEquals("J", GtpCoordinates.columnLabel(8))
        assertEquals(Point(8, 18), GtpCoordinates.parse("J1", 19))
    }

    @Test
    fun `text is read back in either case`() {
        assertEquals(Point(15, 3), GtpCoordinates.parse("Q16", 19))
        assertEquals(Point(15, 3), GtpCoordinates.parse("q16", 19))
        assertEquals(Point(3, 5), GtpCoordinates.parse(" D4 ", 9))
    }

    @Test
    fun `a pass is written as pass`() {
        assertEquals("pass", GtpCoordinates.format(null, 19))
        assertNull(GtpCoordinates.parse("pass", 19))
        assertNull(GtpCoordinates.parse("PASS", 19))
    }

    @Test
    fun `every point survives writing and reading`() {
        for (size in listOf(9, 13, 19)) {
            for (y in 0 until size) {
                for (x in 0 until size) {
                    val point = Point(x, y)
                    assertEquals(point, GtpCoordinates.parse(GtpCoordinates.format(point, size), size))
                }
            }
        }
    }

    @Test
    fun `row labels count down from the top`() {
        assertEquals("19", GtpCoordinates.rowLabel(0, 19))
        assertEquals("1", GtpCoordinates.rowLabel(18, 19))
        assertEquals("9", GtpCoordinates.rowLabel(0, 9))
    }

    @Test
    fun `text that is not a point on the board is refused`() {
        for (bad in listOf("", "I5", "A0", "A20", "Z1", "16Q", "A1x", "K10x", "A-1", "A")) {
            assertThrows("\"$bad\" should be refused", IllegalArgumentException::class.java) {
                GtpCoordinates.parse(bad, 19)
            }
        }
        assertThrows(IllegalArgumentException::class.java) { GtpCoordinates.parse("K10", 9) }
        assertThrows(IllegalArgumentException::class.java) { GtpCoordinates.format(Point(9, 0), 9) }
    }
}

package com.baduklens.vision.internal

import com.baduklens.core.model.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SecondLookTest {

    private val image = BgrImage(ByteArray(3), width = 1, height = 1, placement = Placement(1f))
    private val corners = listOf(0.0, 0.0, 9.0, 0.0, 9.0, 9.0, 0.0, 9.0)

    /**
     * Hands out [readings] one after the other and counts how often it was asked. The board it cuts
     * out is [picture], or one plain grey surface: no grid lines, so [LineCheck] has nothing to say.
     */
    private class FakeReader(
        private val readings: List<StoneReading?>,
        private val canFlatten: Boolean = true,
        private val picture: FlatBoard? = null,
    ) : StoneReader {
        var reads = 0

        override fun flatten(image: BgrImage, corners: DoubleArray, boardSize: Int): FlatBoard? = when {
            !canFlatten -> null
            else -> picture ?: FlatBoard(ByteArray(FlatBoard.byteCountFor(boardSize)) { 128.toByte() }, boardSize)
        }

        override fun read(board: FlatBoard): StoneReading? = readings.getOrNull(reads++)
    }

    @Test
    fun `a solid reading is kept without trying any repair`() {
        val solid = reading(bigBoard(40, 40))
        val reader = FakeReader(listOf(solid))

        val look = SecondLook(reader).at(image, corners, boardSize = 19)!!

        assertSame(solid, look.reading)
        assertFalse(look.fromRepairedPicture)
        assertEquals(1, reader.reads)
    }

    @Test
    fun `a doubtful reading is compared with readings of every repaired picture`() {
        val whitesMissing = reading(bigBoard(40, 0))
        val better = reading(bigBoard(40, 38))
        val reader = FakeReader(listOf(whitesMissing, whitesMissing, better, whitesMissing, whitesMissing))

        val look = SecondLook(reader).at(image, corners, boardSize = 19)!!

        assertSame(better, look.reading)
        assertTrue(look.fromRepairedPicture)
        assertEquals(1 + ContrastRepair.CURVES.size, reader.reads)
    }

    @Test
    fun `the original is kept when no repair helps or the repaired pictures cannot be read`() {
        val doubtful = reading(bigBoard(40, 40), unsure = firstPoints(4))

        val noBetter = SecondLook(FakeReader(listOf(doubtful, doubtful, doubtful, doubtful, doubtful))).at(image, corners, 19)!!
        val unreadable = SecondLook(FakeReader(listOf(doubtful))).at(image, corners, 19)!!

        assertSame(doubtful, noBetter.reading)
        assertFalse(noBetter.fromRepairedPicture)
        assertSame(doubtful, unreadable.reading)
    }

    @Test
    fun `a white stone that the grid lines show through is taken away and marked as doubtful`() {
        val truth = listOf(".....", ".W...", "..B..", ".....", ".....")
        val read = listOf(".....", ".W...", "..B..", "...W.", ".....") // the reader saw a stone at an empty point
        val reader = FakeReader(listOf(reading(read)), picture = TestPictures.flatBoard(truth))

        val look = SecondLook(reader).at(image, corners, boardSize = 5)!!

        assertEquals(truth, look.reading.rows)
        assertEquals(listOf(Point(3, 3)), look.reading.unsurePoints)
        assertEquals(1, look.falseWhites)
        assertFalse(look.fromRepairedPicture)
    }

    @Test
    fun `there is no look when the board cannot be cut out or read`() {
        assertNull(SecondLook(FakeReader(listOf(reading(bigBoard(1, 1))), canFlatten = false)).at(image, corners, 19))
        assertNull(SecondLook(FakeReader(emptyList())).at(image, corners, 19))
    }
}

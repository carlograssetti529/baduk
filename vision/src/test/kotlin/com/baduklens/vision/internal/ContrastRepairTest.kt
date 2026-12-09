package com.baduklens.vision.internal

import org.junit.Assert.assertEquals
import org.junit.Test

class ContrastRepairTest {

    private val size = 2
    private val side = FlatBoard.sideFor(size)   // 128 pixels
    private val rim = FlatBoard.PAD / 2          // 24 pixels are left out of the measuring

    /**
     * A pale picture: "wood" in the middle, five rows of dark grey "black stones" and five rows of
     * light grey "white stones". The rim, which must not count, is pure black on the left half and
     * pure white on the right half.
     */
    private val pale = flatBoard { x, y ->
        val inRim = x < rim || y < rim || x >= side - rim || y >= side - rim
        when {
            inRim -> if (x < side / 2) Bgr(0, 0, 0) else Bgr(255, 255, 255)
            y < rim + 5 -> Bgr(60, 70, 80)
            y >= side - rim - 5 -> Bgr(200, 210, 220)
            else -> Bgr(100, 150, 180)
        }
    }

    @Test
    fun `the darkest and brightest parts of the board set the levels, the rim does not`() {
        assertEquals(
            listOf(ChannelLevels(60, 200), ChannelLevels(70, 210), ChannelLevels(80, 220)),
            ContrastRepair.levelsOf(pale),
        )
    }

    @Test
    fun `a few stray pixels do not set the levels`() {
        val withSpecks = flatBoard { x, y -> if (x == 60 && y in 60..62) Bgr(0, 0, 255) else pale.pixel(x, y) }

        assertEquals(ContrastRepair.levelsOf(pale), ContrastRepair.levelsOf(withSpecks))
    }

    @Test
    fun `stretching makes the dark parts black and the bright parts white`() {
        val repaired = ContrastRepair.repair(pale, ContrastRepair.levelsOf(pale), curve = 1.0)

        assertEquals(Bgr(0, 0, 0), repaired.pixel(64, rim))
        assertEquals(Bgr(255, 255, 255), repaired.pixel(64, side - rim - 1))
        // Wood: (100 - 60) / 140 of 255 = 73, (150 - 70) / 140 of 255 = 146, (180 - 80) / 140 of 255 = 182.
        assertEquals(Bgr(73, 146, 182), repaired.pixel(64, 64))
        assertEquals("the picture itself is not changed", Bgr(100, 150, 180), pale.pixel(64, 64))
    }

    @Test
    fun `a stronger curve darkens the middle tones and keeps black and white`() {
        val repaired = ContrastRepair.repair(pale, ContrastRepair.levelsOf(pale), curve = 2.0)

        assertEquals(Bgr(0, 0, 0), repaired.pixel(64, rim))
        assertEquals(Bgr(255, 255, 255), repaired.pixel(64, side - rim - 1))
        // Wood: 255 * (40 / 140)^2 = 21, 255 * (80 / 140)^2 = 83, 255 * (100 / 140)^2 = 130.
        assertEquals(Bgr(21, 83, 130), repaired.pixel(64, 64))
    }

    @Test
    fun `a picture of one flat colour does not break the repair`() {
        val flat = flatBoard { _, _ -> Bgr(90, 90, 90) }
        val levels = ContrastRepair.levelsOf(flat)

        assertEquals(List(3) { ChannelLevels(90, 91) }, levels)
        assertEquals(Bgr(0, 0, 0), ContrastRepair.repair(flat, levels, curve = 3.0).pixel(64, 64))
    }

    private data class Bgr(val blue: Int, val green: Int, val red: Int)

    private fun flatBoard(colourAt: (x: Int, y: Int) -> Bgr): FlatBoard {
        val bytes = ByteArray(FlatBoard.byteCountFor(size))
        for (y in 0 until side) for (x in 0 until side) {
            val colour = colourAt(x, y)
            val index = (y * side + x) * FlatBoard.CHANNELS
            bytes[index] = colour.blue.toByte()
            bytes[index + 1] = colour.green.toByte()
            bytes[index + 2] = colour.red.toByte()
        }
        return FlatBoard(bytes, size)
    }

    private fun FlatBoard.pixel(x: Int, y: Int): Bgr {
        val index = (y * side + x) * FlatBoard.CHANNELS
        return Bgr(bytes[index].toInt() and 0xFF, bytes[index + 1].toInt() and 0xFF, bytes[index + 2].toInt() and 0xFF)
    }
}

package com.baduklens.vision.internal

import com.baduklens.vision.BoardCorners
import com.baduklens.vision.ImagePoint
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests for the small pieces of arithmetic: colours, sizes, areas and coordinates. */
class PictureMathTest {

    @Test
    fun `a pixel is written as blue, green, red`() {
        val bytes = ByteArray(8)

        BgrPixels.write(intArrayOf(0xFF112233.toInt(), 0x00FFFE80), count = 2, target = bytes, offset = 1)

        assertArrayEquals(byteArrayOf(0, 0x33, 0x22, 0x11, 0x80.toByte(), 0xFE.toByte(), 0xFF.toByte(), 0), bytes)
    }

    @Test
    fun `a small picture is not scaled`() {
        assertTrue(PictureSize.stepsDown(1280, 960, maxSide = 1280).isEmpty())
        assertTrue(PictureSize.stepsDown(300, 200, maxSide = 1280).isEmpty())
    }

    @Test
    fun `a large picture shrinks by at most a half per step`() {
        assertEquals(listOf(1280 to 960), PictureSize.stepsDown(2048, 1536, maxSide = 1280))
        assertEquals(listOf(2000 to 1500, 1280 to 960), PictureSize.stepsDown(4000, 3000, maxSide = 1280))
        assertEquals(listOf(4000 to 500, 2000 to 250, 1280 to 160), PictureSize.stepsDown(8000, 1000, maxSide = 1280))
    }

    @Test
    fun `decoding never goes below the wanted size`() {
        assertEquals(1, PictureSize.sampleSize(longSide = 2048, maxSide = 2048))
        assertEquals(1, PictureSize.sampleSize(longSide = 4000, maxSide = 2048))
        assertEquals(2, PictureSize.sampleSize(longSide = 4096, maxSide = 2048))
        assertEquals(4, PictureSize.sampleSize(longSide = 12000, maxSide = 2048))
        assertEquals(1, PictureSize.sampleSize(longSide = 100, maxSide = 2048))
    }

    private val corners = BoardCorners(ImagePoint(100f, 200f), ImagePoint(300f, 210f), ImagePoint(310f, 420f), ImagePoint(90f, 400f))

    @Test
    fun `coordinates go to the recogniser's picture and back`() {
        val placement = Placement(scale = 2f, left = 50f, top = 100f)

        val inPicture = placement.toPicture(corners)

        assertArrayEquals(doubleArrayOf(25.0, 50.0, 125.0, 55.0, 130.0, 160.0, 20.0, 150.0), inPicture, 1e-6)
        assertEquals(corners, placement.toPhoto(inPicture.toList()))
    }

    @Test
    fun `a part of the recogniser's picture is found again in the photo`() {
        val placement = Placement(scale = 2.5f, left = 50f, top = 100f)

        assertEquals(Area(75, 150, 550, 600), placement.toPhoto(Area(10, 20, 200, 200), photoWidth = 4000, photoHeight = 3000))
        assertEquals("cut to the photo", Area(75, 150, 500, 580), placement.toPhoto(Area(10, 20, 200, 200), photoWidth = 500, photoHeight = 580))
    }

    @Test
    fun `the search area is the corners' frame with a margin, cut to the photo`() {
        // x 90..310 (margin 17.6), y 200..420 (margin 17.6)
        assertEquals(Area(72, 182, 328, 438), SearchArea.around(corners, photoWidth = 1000, photoHeight = 1000))
        assertEquals(Area(72, 182, 320, 430), SearchArea.around(corners, photoWidth = 320, photoHeight = 430))
    }

    @Test
    fun `a tiny area is not worth a search`() {
        val tiny = BoardCorners(ImagePoint(10f, 10f), ImagePoint(40f, 10f), ImagePoint(40f, 40f), ImagePoint(10f, 40f))
        assertNull(SearchArea.around(tiny, photoWidth = 1000, photoHeight = 1000))
    }
}

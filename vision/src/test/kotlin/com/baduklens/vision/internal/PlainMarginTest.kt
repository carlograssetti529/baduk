package com.baduklens.vision.internal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** [PlainMargin] with its two helpers, [PaperCells] and [BusyBlock], on painted pages ([TestPage]). */
class PlainMarginTest {

    /** Where the board is painted - on purpose not on the borders of the 4-pixel cells. */
    private val board = Area(183, 121, 618, 563)

    /** The cut that is expected for it: two pixels into the wood on every side. */
    private val boardCut = Area(185, 123, 616, 561)

    private fun page(paper: Int = 255) = TestPage(width = 800, height = 700, paper)

    @Test
    fun `a board on a plain page is cut out, two pixels into its wood`() {
        for (paper in listOf(255, 235, 128, 0)) {
            assertEquals("paper of brightness $paper", boardCut, PlainMargin.inside(page(paper).board(board).image()))
        }
    }

    @Test
    fun `text above, below and beside the board is left out`() {
        val withText = page()
            .text(left = 183, top = 40, right = 600).text(left = 183, top = 64, right = 520).text(left = 183, top = 88, right = 610)
            .board(board)
            .text(left = 20, top = 300, right = 150)
            .text(left = 183, top = 600, right = 480)

        assertEquals(boardCut, PlainMargin.inside(withText.image()))
    }

    @Test
    fun `a rough margin, as in a photo or a JPEG, is cut away all the same`() {
        assertEquals(boardCut, PlainMargin.inside(page(235).board(board).roughened(most = 10).image()))
    }

    @Test
    fun `a frame thinner than a cell is cut away too`() {
        val framed = TestPage(width = 400, height = 400, paper = 255).board(Area(2, 2, 398, 398))

        assertEquals(Area(4, 4, 396, 396), PlainMargin.inside(framed.image()))
    }

    @Test
    fun `a side without a margin stays where it is`() {
        val betweenTwoMargins = TestPage(width = 700, height = 300, paper = 255).board(Area(200, 0, 500, 300))

        assertEquals(Area(202, 0, 498, 300), PlainMargin.inside(betweenTwoMargins.image()))
    }

    @Test
    fun `a diagram drawn on the paper itself keeps a strip of paper around its lines`() {
        val part = PlainMargin.inside(page().grid(Area(200, 150, 600, 550), lines = 19).image())!!

        val keptPaper = listOf(200 - part.left, 150 - part.top, part.right - 600, part.bottom - 550)
        assertTrue("paper kept on the four sides: $keptPaper", keptPaper.all { it in 4..16 })
    }

    @Test
    fun `where there is nothing to cut away, nothing is cut`() {
        val emptyPage = page()
        val onlyALogo = page().block(Area(100, 100, 140, 140), 60)
        // a photo that fills the picture: no two neighbouring columns have the same brightness
        val photo = BgrImage(ByteArray(300 * 200 * 3) { ((it / 3) % 300 * 255 / 300).toByte() }, 300, 200, Placement(1f))

        assertNull(PlainMargin.inside(emptyPage.image()))
        assertNull("too small to hold a board", PlainMargin.inside(onlyALogo.image()))
        assertNull(PlainMargin.inside(photo))
        assertNull(PaperCells.of(photo))
    }

    @Test
    fun `the paper has the colour of the picture's edge, and what is drawn on it is busy`() {
        val cells = PaperCells.of(page(235).board(board).roughened(most = 10).image())!!

        assertEquals(200, cells.columns)
        assertEquals(175, cells.rows)
        assertFalse(cells.isBusy(column = 10, row = 10))
        assertTrue(cells.isBusy(column = 100, row = 80))
        assertTrue(cells.isPaperPixel(x = 5, y = 690))
        assertFalse(cells.isPaperPixel(x = 400, y = 300))
    }

    @Test
    fun `of two things on a page the bigger one is the block, and a speck of dirt changes nothing`() {
        val twoThings = TestPage(width = 600, height = 400, paper = 255)
            .block(Area(40, 40, 140, 140), 60)
            .block(Area(200, 60, 500, 360), 90)
            .block(Area(540, 200, 546, 206), 0) // the speck: two cells wide and high

        val block = BusyBlock.largest(PaperCells.of(twoThings.image())!!)

        assertEquals("in cells of 4 pixels", Area(50, 15, 125, 90), block)
        assertNull(BusyBlock.largest(PaperCells.of(TestPage(600, 400, paper = 255).image())!!))
    }
}

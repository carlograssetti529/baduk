package com.baduklens.vision.internal

import kotlin.math.max
import kotlin.math.min

/**
 * Finds the board in a picture that has a plain margin around it, so that the margin can be cut away.
 *
 * The recogniser was made for photos in which the board fills most of the picture. A board in the
 * middle of a white page it often does not find at all: the bright paper misleads it, and a strip
 * of paper a few pixels wide is enough for that. So the picture is cut to the biggest block that is
 * not paper ([PaperCells], [BusyBlock]), and every side of the cut is then set exactly:
 *  - where the block begins with a solid edge - the wood of a board - the cut goes [CUT_IN] pixels
 *    into the wood, so that nothing of the paper is left;
 *  - where it begins with thin lines - a diagram drawn on the paper itself - a strip of paper is
 *    kept, so that the outermost line of the board is not cut off.
 */
internal object PlainMargin {

    /** A line of pixels belongs to a solid edge if this share of it is not paper. */
    private const val SOLID = 0.6

    /** ... and if the same holds for this many lines of pixels behind it (a drawn line is thinner than that). */
    private const val DEEP = 6

    /** The solid edge is looked for along this many lines of pixels, from one cell outside the block inwards. */
    private const val LOOK_FOR_EDGE = 3 * PaperCells.CELL

    /** How far the cut goes into a solid edge, in pixels. */
    private const val CUT_IN = 2

    /** The strip of paper kept around thin lines: this share of the block's shorter side, at least [LEAST_PAPER] pixels. */
    private const val KEPT_PAPER = 0.03
    private const val LEAST_PAPER = 4

    /** Smaller parts than this cannot hold a readable board. */
    private const val MIN_SIDE = 64

    /** The part of [image] to look at instead of the whole; `null` if there is no plain margin to cut away. */
    fun inside(image: BgrImage): Area? {
        val cells = PaperCells.of(image) ?: return null
        val block = BusyBlock.largest(cells) ?: return null
        val cell = PaperCells.CELL
        val rough = Area(block.left * cell, block.top * cell, min(block.right * cell, image.width), min(block.bottom * cell, image.height))
        val paper = max(LEAST_PAPER, (KEPT_PAPER * min(rough.width, rough.height)).toInt())

        fun inColumn(x: Int) = (rough.top until rough.bottom).count { !cells.isPaperPixel(x, it) } / rough.height.toDouble()
        fun inRow(y: Int) = (rough.left until rough.right).count { !cells.isPaperPixel(it, y) } / rough.width.toDouble()
        val left = edge(rough.left, inward = 1, last = image.width - 1, paper, ::inColumn)
        val top = edge(rough.top, inward = 1, last = image.height - 1, paper, ::inRow)
        val right = edge(rough.right - 1, inward = -1, last = image.width - 1, paper, ::inColumn) + 1
        val bottom = edge(rough.bottom - 1, inward = -1, last = image.height - 1, paper, ::inRow) + 1

        val part = Area(left, top, right, bottom)
        val isWhole = part == Area(0, 0, image.width, image.height)
        return part.takeIf { !isWhole && it.width >= MIN_SIDE && it.height >= MIN_SIDE }
    }

    /**
     * One side of the cut: the first line of pixels to keep. [rough] is where the block begins on
     * that side (give or take a cell), [inward] is +1 or -1: the way into the block. [notPaper] tells
     * which share of the line of pixels at a position is not paper; positions run from 0 to [last].
     */
    private fun edge(rough: Int, inward: Int, last: Int, paper: Int, notPaper: (Int) -> Double): Int {
        fun isSolid(at: Int) = at in 0..last && notPaper(at) >= SOLID
        val withPaper = (rough - inward * paper).coerceIn(0, last)
        // Start one cell outside the block. At the picture's own edge there may still be a frame thinner than a cell.
        var at = (rough - inward * PaperCells.CELL).coerceIn(0, last)
        if (at == rough && isSolid(at)) return rough // the block begins at the picture's edge: no margin on this side
        repeat(LOOK_FOR_EDGE) {
            if (isSolid(at)) {
                val staysSolid = (2 until 2 + DEEP).all { isSolid(at + inward * it) }
                return if (staysSolid) at + inward * CUT_IN else withPaper
            }
            at += inward
        }
        return withPaper
    }
}

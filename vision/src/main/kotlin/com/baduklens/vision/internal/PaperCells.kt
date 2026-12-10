package com.baduklens.vision.internal

import kotlin.math.abs
import kotlin.math.min

/**
 * A picture seen as "paper" and "not paper", for pictures that have a plain margin: a diagram on a
 * white page, a screenshot with empty space around the board, a thin white frame.
 *
 * The paper is the colour of the picture's outermost pixels. The picture is looked at in small
 * square cells (the average colour of a cell is free of noise); a cell that is not of the paper's
 * colour is "busy": something is drawn there.
 */
internal class PaperCells private constructor(
    private val image: BgrImage,
    val columns: Int,
    val rows: Int,
    /** Blue, green and red of the paper. */
    private val paper: IntArray,
    private val busy: BooleanArray,
) {
    fun isBusy(column: Int, row: Int): Boolean = busy[row * columns + column]

    /** Whether the pixel ([x], [y]) of the picture has the paper's colour. */
    fun isPaperPixel(x: Int, y: Int): Boolean = isNear(image, y * image.width + x, paper, PIXEL_TOLERANCE)

    companion object {
        /** The side of a cell, in pixels. */
        const val CELL = 4

        /** A cell is paper if each of its three colours is this close to the paper's (steps of 0..255). */
        private const val CELL_TOLERANCE = 12

        /** The same for a single pixel. Single pixels are noisy, so more is allowed. */
        private const val PIXEL_TOLERANCE = 24

        /** Only if this share of the outermost pixels has one colour does the picture have a plain margin. */
        private const val MOST_OF_EDGE = 0.5

        private const val CHANNELS = BgrPixels.BYTES_PER_PIXEL

        /** `null` if [image] has no plain margin. */
        fun of(image: BgrImage): PaperCells? {
            val columns = (image.width + CELL - 1) / CELL
            val rows = (image.height + CELL - 1) / CELL
            if (columns < 3 || rows < 3) return null

            val edge = outermostPixels(image)
            val paper = IntArray(CHANNELS) { channel -> edge.map { image.bytes[it * CHANNELS + channel].toInt() and 0xFF }.sorted()[edge.size / 2] }
            if (edge.count { isNear(image, it, paper, PIXEL_TOLERANCE) } < MOST_OF_EDGE * edge.size) return null

            val colours = averageColours(image, columns, rows)
            val busy = BooleanArray(columns * rows) { cell -> (0 until CHANNELS).any { abs(colours[cell * CHANNELS + it] - paper[it]) > CELL_TOLERANCE } }
            return PaperCells(image, columns, rows, paper, busy)
        }

        /** Whether each colour of the pixel with the number [pixel] is within [tolerance] of [colour]. */
        private fun isNear(image: BgrImage, pixel: Int, colour: IntArray, tolerance: Int): Boolean =
            (0 until CHANNELS).all { abs((image.bytes[pixel * CHANNELS + it].toInt() and 0xFF) - colour[it]) <= tolerance }

        /** The numbers of the pixels on the four edges of the picture. */
        private fun outermostPixels(image: BgrImage): List<Int> {
            val lastRow = (image.height - 1) * image.width
            val topAndBottom = (0 until image.width).flatMap { listOf(it, lastRow + it) }
            val leftAndRight = (1 until image.height - 1).flatMap { listOf(it * image.width, it * image.width + image.width - 1) }
            return topAndBottom + leftAndRight
        }

        /** The average blue, green and red of every cell, one cell after the other. */
        private fun averageColours(image: BgrImage, columns: Int, rows: Int): IntArray {
            val sums = IntArray(columns * rows * CHANNELS)
            for (y in 0 until image.height) {
                val rowOfCells = (y / CELL) * columns
                var at = y * image.width * CHANNELS
                for (x in 0 until image.width) {
                    val cell = (rowOfCells + x / CELL) * CHANNELS
                    for (channel in 0 until CHANNELS) sums[cell + channel] += image.bytes[at++].toInt() and 0xFF
                }
            }
            for (cell in 0 until columns * rows) {
                val wide = min(CELL, image.width - (cell % columns) * CELL)
                val high = min(CELL, image.height - (cell / columns) * CELL)
                for (channel in 0 until CHANNELS) sums[cell * CHANNELS + channel] /= wide * high
            }
            return sums
        }
    }
}

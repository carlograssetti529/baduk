package com.baduklens.vision.internal

/**
 * The board cut out of the photo and straightened ("flat"): a square picture in which the grid point
 * in column c and row r sits exactly at pixel (PAD + c * SPACING, PAD + r * SPACING).
 * The C++ side makes it ([RecognizerNative.flatten]) and reads the stones from it ([RecognizerNative.readStones]).
 *
 * [bytes] hold [side] x [side] pixels of 3 bytes each - blue, green, red - row after row from the top.
 */
internal class FlatBoard(val bytes: ByteArray, val boardSize: Int) {

    /** Width and height in pixels. */
    val side: Int = sideFor(boardSize)

    init {
        require(bytes.size == byteCountFor(boardSize)) {
            "A flat $boardSize x $boardSize board needs ${byteCountFor(boardSize)} bytes, got ${bytes.size}"
        }
    }

    /** How bright the pixel at ([x], [y]) is: 0 is black, 255 is white. */
    fun brightness(x: Int, y: Int): Int {
        val at = (y * side + x) * CHANNELS
        val blue = bytes[at].toInt() and 0xFF
        val green = bytes[at + 1].toInt() and 0xFF
        val red = bytes[at + 2].toInt() and 0xFF
        return (29 * blue + 150 * green + 77 * red) shr 8 // the usual weights: the eye sees green best
    }

    companion object {
        /** Pixels between two neighbouring grid lines. Must match SP in cpp/gobanrecog/gr_constants.h. */
        const val SPACING = 32

        /** Pixels between the outermost lines and the picture's edge. Must match PAD in the same file. */
        const val PAD = 48

        /** Bytes per pixel. */
        const val CHANNELS = 3

        fun sideFor(boardSize: Int): Int = 2 * PAD + (boardSize - 1) * SPACING

        fun byteCountFor(boardSize: Int): Int = sideFor(boardSize) * sideFor(boardSize) * CHANNELS
    }
}

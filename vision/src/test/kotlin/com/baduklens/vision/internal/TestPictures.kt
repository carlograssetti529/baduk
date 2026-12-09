package com.baduklens.vision.internal

/** Paints flat boards for tests: grey "wood", dark grid lines two pixels wide, and round stones. */
internal object TestPictures {

    /** How bright the wood is. */
    const val WOOD = 190

    /** How bright a clearly visible grid line is. */
    const val DARK_LINE = 40

    private const val STONE_RADIUS = 15

    /**
     * The board of [rows] ('.', 'B', 'W'). [line] is the brightness of the grid lines;
     * [stoneShift] moves every stone that many pixels to the right of its point.
     */
    fun flatBoard(rows: List<String>, line: Int = DARK_LINE, stoneShift: Int = 0): FlatBoard {
        val size = rows.size
        val side = FlatBoard.sideFor(size)
        val grey = IntArray(side * side) { WOOD }
        val first = FlatBoard.PAD
        val last = FlatBoard.PAD + (size - 1) * FlatBoard.SPACING
        for (index in 0 until size) {
            val at = FlatBoard.PAD + index * FlatBoard.SPACING
            for (along in first..last) for (width in 0..1) {
                grey[(at + width) * side + along] = line // a line from left to right
                grey[along * side + at + width] = line   // a line from top to bottom
            }
        }
        rows.forEachIndexed { y, row ->
            row.forEachIndexed { x, what ->
                val centreX = FlatBoard.PAD + x * FlatBoard.SPACING + stoneShift
                val centreY = FlatBoard.PAD + y * FlatBoard.SPACING
                if (what != '.') disc(grey, side, centreX, centreY, brightness = if (what == 'W') 235 else 25)
            }
        }
        return FlatBoard(ByteArray(side * side * FlatBoard.CHANNELS) { grey[it / FlatBoard.CHANNELS].toByte() }, size)
    }

    /**
     * A photo of [width] x [height] pixels with the lines of a [boardSize] grid whose corners are at
     * [corners] (x0, y0, ... x3, y3) - the grid may be seen at an angle. No stones.
     */
    fun photo(width: Int, height: Int, corners: DoubleArray, boardSize: Int): BgrImage {
        val grey = IntArray(width * height) { WOOD }
        val shape = GridShape(corners, boardSize)
        val last = boardSize - 1
        fun dot(x: Double, y: Double) {
            // a square of 2 x 2 pixels makes the line about two pixels thick
            for (dy in 0..1) for (dx in 0..1) {
                val px = x.toInt() + dx
                val py = y.toInt() + dy
                if (px in 0 until width && py in 0 until height) grey[py * width + px] = DARK_LINE
            }
        }
        for (line in 0..last) {
            var along = 0.0
            while (along <= last) {
                dot(shape.x(along, line.toDouble()), shape.y(along, line.toDouble()))
                dot(shape.x(line.toDouble(), along), shape.y(line.toDouble(), along))
                along += 0.01
            }
        }
        val bytes = ByteArray(width * height * BgrPixels.BYTES_PER_PIXEL) { grey[it / BgrPixels.BYTES_PER_PIXEL].toByte() }
        return BgrImage(bytes, width, height, Placement(1f))
    }

    private fun disc(grey: IntArray, side: Int, centreX: Int, centreY: Int, brightness: Int) {
        for (dy in -STONE_RADIUS..STONE_RADIUS) for (dx in -STONE_RADIUS..STONE_RADIUS) {
            if (dx * dx + dy * dy <= STONE_RADIUS * STONE_RADIUS) grey[(centreY + dy) * side + centreX + dx] = brightness
        }
    }
}

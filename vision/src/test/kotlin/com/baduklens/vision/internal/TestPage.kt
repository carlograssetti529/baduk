package com.baduklens.vision.internal

/**
 * Paints pages for tests: plain paper of one brightness, with blocks, grids of thin lines and "text" on it.
 * Every method paints onto the same page and returns it, so the calls can be chained.
 */
internal class TestPage(private val width: Int, private val height: Int, paper: Int) {

    private val bytes = ByteArray(width * height * BgrPixels.BYTES_PER_PIXEL) { paper.toByte() }

    /** A filled block. One number paints grey; three paint a colour. */
    fun block(area: Area, blue: Int, green: Int = blue, red: Int = blue): TestPage {
        val colour = byteArrayOf(blue.toByte(), green.toByte(), red.toByte())
        for (y in area.top until area.bottom) for (x in area.left until area.right) {
            colour.copyInto(bytes, (y * width + x) * BgrPixels.BYTES_PER_PIXEL)
        }
        return this
    }

    /** A board: a block in the colour of wood with [lines] x [lines] grid lines on it, [edge] pixels from its sides. */
    fun board(area: Area, lines: Int = 19, edge: Int = 24): TestPage {
        block(area, WOOD_BLUE, WOOD_GREEN, WOOD_RED)
        return grid(Area(area.left + edge, area.top + edge, area.right - edge, area.bottom - edge), lines)
    }

    /** [lines] x [lines] dark lines, two pixels wide. The outermost ones lie on the sides of [area]. */
    fun grid(area: Area, lines: Int): TestPage {
        for (line in 0 until lines) {
            val x = area.left + line * (area.width - 2) / (lines - 1)
            val y = area.top + line * (area.height - 2) / (lines - 1)
            block(Area(x, area.top, x + 2, area.bottom), INK)
            block(Area(area.left, y, area.right, y + 2), INK)
        }
        return this
    }

    /** A line of "text" as it looks from afar: dark words with gaps between them, 12 pixels high. */
    fun text(left: Int, top: Int, right: Int): TestPage {
        var x = left
        var word = 0
        while (x < right) {
            val wide = 20 + 17 * (word++ % 4)
            block(Area(x, top, minOf(x + wide, right), top + 12), INK)
            x += wide + 10
        }
        return this
    }

    /** Every colour of every pixel changed by up to [most] steps, up or down (always the same "random" pattern). */
    fun roughened(most: Int): TestPage {
        val random = java.util.Random(3)
        for (index in bytes.indices) {
            val value = (bytes[index].toInt() and 0xFF) + random.nextInt(2 * most + 1) - most
            bytes[index] = value.coerceIn(0, 255).toByte()
        }
        return this
    }

    fun image(): BgrImage = BgrImage(bytes.copyOf(), width, height, Placement(1f))

    companion object {
        const val WOOD_BLUE = 110
        const val WOOD_GREEN = 170
        const val WOOD_RED = 215
        private const val INK = 40
    }
}

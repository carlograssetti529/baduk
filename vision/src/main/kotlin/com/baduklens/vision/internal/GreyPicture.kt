package com.baduklens.vision.internal

/**
 * The brightness of a picture, one number per pixel (0 = black, 255 = white), slightly blurred.
 * It can be read BETWEEN pixels, which is what fitting a grid needs ([LineFit]).
 */
internal class GreyPicture(val width: Int, val height: Int, private val values: ByteArray) {

    /** The brightness at ([x], [y]); places outside the picture count as its nearest edge. */
    fun at(x: Double, y: Double): Double {
        val fx = x.coerceIn(0.0, width - 1.0)
        val fy = y.coerceIn(0.0, height - 1.0)
        val left = minOf(fx.toInt(), width - 2).coerceAtLeast(0)
        val top = minOf(fy.toInt(), height - 2).coerceAtLeast(0)
        val right = minOf(left + 1, width - 1)
        val below = minOf(top + 1, height - 1)
        val wx = fx - left
        val wy = fy - top
        val upper = value(left, top) * (1 - wx) + value(right, top) * wx
        val lower = value(left, below) * (1 - wx) + value(right, below) * wx
        return upper * (1 - wy) + lower * wy
    }

    private fun value(x: Int, y: Int): Int = values[y * width + x].toInt() and 0xFF

    companion object {
        /** The weights of the blur: each pixel is mixed with two neighbours on either side. They add up to 16. */
        private val BLUR = intArrayOf(1, 4, 6, 4, 1)

        /** The brightness of [image], blurred a little so that a line one pixel beside its place still counts. */
        fun blurredFrom(image: BgrImage): GreyPicture {
            val width = image.width
            val height = image.height
            val grey = IntArray(width * height) { pixel ->
                val at = pixel * BgrPixels.BYTES_PER_PIXEL
                val blue = image.bytes[at].toInt() and 0xFF
                val green = image.bytes[at + 1].toInt() and 0xFF
                val red = image.bytes[at + 2].toInt() and 0xFF
                (29 * blue + 150 * green + 77 * red) shr 8
            }
            val acrossRows = IntArray(width * height) { pixel ->
                val x = pixel % width
                val rowStart = pixel - x
                BLUR.indices.sumOf { k -> BLUR[k] * grey[rowStart + (x + k - 2).coerceIn(0, width - 1)] }
            }
            val values = ByteArray(width * height) { pixel ->
                val x = pixel % width
                val y = pixel / width
                val sum = BLUR.indices.sumOf { k -> BLUR[k] * acrossRows[(y + k - 2).coerceIn(0, height - 1) * width + x] }
                ((sum + 128) shr 8).toByte() // both passes multiplied by 16
            }
            return GreyPicture(width, height, values)
        }
    }
}

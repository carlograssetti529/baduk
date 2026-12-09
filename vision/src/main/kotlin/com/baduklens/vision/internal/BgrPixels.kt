package com.baduklens.vision.internal

/**
 * Colour conversion for the recogniser. Android gives a pixel as one number, 0xAARRGGBB;
 * the recogniser (OpenCV) wants three bytes per pixel in the order blue, green, red.
 */
internal object BgrPixels {

    const val BYTES_PER_PIXEL = 3

    /** Writes the first [count] pixels of [argb] into [target], starting at byte [offset]. */
    fun write(argb: IntArray, count: Int, target: ByteArray, offset: Int) {
        var position = offset
        for (index in 0 until count) {
            val pixel = argb[index]
            target[position++] = pixel.toByte()           // blue
            target[position++] = (pixel shr 8).toByte()   // green
            target[position++] = (pixel shr 16).toByte()  // red
        }
    }
}

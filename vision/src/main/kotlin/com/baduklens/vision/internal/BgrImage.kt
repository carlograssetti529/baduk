package com.baduklens.vision.internal

import android.graphics.Bitmap

/** A picture the way the recogniser wants it (see [RecognizerNative]), and where it sits in the photo. */
internal class BgrImage(val bytes: ByteArray, val width: Int, val height: Int, val placement: Placement)

/** Makes a [BgrImage] from a photo. */
internal object BgrImages {

    /**
     * The recogniser's thresholds were tuned on pictures up to 1280 pixels on the longer side.
     * Larger photos are scaled down to that; it also keeps the work short.
     */
    const val MAX_SIDE = 1280

    /** How many rows of pixels are converted in one go. Keeps the extra memory small. */
    private const val ROWS_PER_STRIP = 64

    /**
     * Copies [photo] - or only its part [area] - into a [BgrImage] of at most [MAX_SIDE] pixels.
     * [photo] itself is left as it is.
     */
    fun from(photo: Bitmap, area: Area? = null): BgrImage {
        val temporary = ArrayList<Bitmap>()
        fun keepTrackOf(bitmap: Bitmap, madeFrom: Bitmap): Bitmap = bitmap.also { if (it !== madeFrom) temporary += it }

        try {
            // A "hardware" bitmap lives in graphics memory and cannot be read; work on a normal copy.
            var picture = if (photo.config == Bitmap.Config.HARDWARE) {
                keepTrackOf(photo.copy(Bitmap.Config.ARGB_8888, false), photo)
            } else {
                photo
            }
            if (area != null) {
                picture = keepTrackOf(Bitmap.createBitmap(picture, area.left, area.top, area.width, area.height), picture)
            }
            val fullWidth = picture.width
            for ((width, height) in PictureSize.stepsDown(picture.width, picture.height, MAX_SIDE)) {
                picture = keepTrackOf(Bitmap.createScaledBitmap(picture, width, height, true), picture)
            }
            val placement = Placement(
                scale = fullWidth.toFloat() / picture.width,
                left = (area?.left ?: 0).toFloat(),
                top = (area?.top ?: 0).toFloat(),
            )
            return BgrImage(bytesOf(picture), picture.width, picture.height, placement)
        } finally {
            temporary.forEach { it.recycle() }
        }
    }

    private fun bytesOf(picture: Bitmap): ByteArray {
        val width = picture.width
        val height = picture.height
        val bytes = ByteArray(width * height * BgrPixels.BYTES_PER_PIXEL)
        val strip = IntArray(width * ROWS_PER_STRIP)
        var row = 0
        while (row < height) {
            val rows = minOf(ROWS_PER_STRIP, height - row)
            picture.getPixels(strip, 0, width, 0, row, width, rows)
            BgrPixels.write(strip, width * rows, bytes, row * width * BgrPixels.BYTES_PER_PIXEL)
            row += rows
        }
        return bytes
    }
}

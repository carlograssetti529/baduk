package com.baduklens.vision.internal

import com.baduklens.vision.BoardCorners
import com.baduklens.vision.ImagePoint

/**
 * Where the picture given to the recogniser sits in the user's photo. The recogniser gets a smaller
 * copy of the photo, or of a part of it, and answers in the pixels of that copy.
 *
 * [scale] is how many photo pixels one pixel of the copy covers; ([left], [top]) is the photo pixel
 * at which the copy starts.
 */
internal data class Placement(val scale: Float, val left: Float = 0f, val top: Float = 0f) {

    /** Corners in the copy's pixels (x0, y0, ... x3, y3) -> corners in the photo's pixels. */
    fun toPhoto(corners: List<Double>): BoardCorners =
        BoardCorners.fromList(
            corners.chunked(2).map { (x, y) -> ImagePoint(left + x.toFloat() * scale, top + y.toFloat() * scale) },
        )

    /** Corners in the photo's pixels -> the 8 numbers the recogniser wants, in the copy's pixels. */
    fun toPicture(corners: BoardCorners): DoubleArray =
        corners.toList()
            .flatMap { listOf((it.x - left) / scale, (it.y - top) / scale) }
            .map { it.toDouble() }
            .toDoubleArray()
}

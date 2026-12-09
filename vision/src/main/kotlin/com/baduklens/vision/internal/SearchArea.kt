package com.baduklens.vision.internal

import com.baduklens.vision.BoardCorners
import kotlin.math.roundToInt

/** A rectangular part of a photo, in pixels. [right] and [bottom] are just outside it. */
internal data class Area(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
}

/** The part of a photo to search when the user has pointed at the board only roughly. */
internal object SearchArea {

    /** The recogniser looks for the board's edge too, so leave some room around the corners. */
    private const val MARGIN = 0.08f

    /** Smaller areas than this cannot hold a readable board. */
    private const val MIN_SIDE = 64

    /**
     * The rectangle around [corners], a little enlarged and cut to the photo.
     * `null` if it is too small to be worth a search.
     */
    fun around(corners: BoardCorners, photoWidth: Int, photoHeight: Int): Area? {
        val points = corners.toList()
        val minX = points.minOf { it.x }
        val maxX = points.maxOf { it.x }
        val minY = points.minOf { it.y }
        val maxY = points.maxOf { it.y }
        val marginX = (maxX - minX) * MARGIN
        val marginY = (maxY - minY) * MARGIN

        val area = Area(
            left = (minX - marginX).roundToInt().coerceIn(0, photoWidth),
            top = (minY - marginY).roundToInt().coerceIn(0, photoHeight),
            right = (maxX + marginX).roundToInt().coerceIn(0, photoWidth),
            bottom = (maxY + marginY).roundToInt().coerceIn(0, photoHeight),
        )
        return area.takeIf { it.width >= MIN_SIDE && it.height >= MIN_SIDE }
    }
}

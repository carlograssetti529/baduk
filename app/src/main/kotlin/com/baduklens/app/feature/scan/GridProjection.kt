package com.baduklens.app.feature.scan

import com.baduklens.vision.BoardCorners
import com.baduklens.vision.ImagePoint
import kotlin.math.abs

/**
 * Where the points of a board's grid are in a photo, given its four corner points.
 * A board seen at an angle is a perspective picture of a square, so the lines get closer together
 * with distance; this does that calculation (a "homography" from the unit square to the corners).
 */
internal class GridProjection(corners: BoardCorners) {

    private val a: Float
    private val b: Float
    private val c: Float
    private val d: Float
    private val e: Float
    private val f: Float
    private val g: Float
    private val h: Float

    init {
        val (p0, p1, p2, p3) = corners.toList() // top-left, top-right, bottom-right, bottom-left
        val dx1 = p1.x - p2.x
        val dx2 = p3.x - p2.x
        val sx = p0.x - p1.x + p2.x - p3.x
        val dy1 = p1.y - p2.y
        val dy2 = p3.y - p2.y
        val sy = p0.y - p1.y + p2.y - p3.y
        val determinant = dx1 * dy2 - dx2 * dy1
        // A flat (collapsed) set of corners has no perspective to work out; fall back to plain stretching.
        val usable = abs(determinant) > 1e-6f
        g = if (usable) (sx * dy2 - dx2 * sy) / determinant else 0f
        h = if (usable) (dx1 * sy - sx * dy1) / determinant else 0f
        a = p1.x - p0.x + g * p1.x
        b = p3.x - p0.x + h * p3.x
        c = p0.x
        d = p1.y - p0.y + g * p1.y
        e = p3.y - p0.y + h * p3.y
        f = p0.y
    }

    /** The place in the photo of the board position ([u], [v]): (0, 0) is the top-left corner point, (1, 1) the bottom-right. */
    fun at(u: Float, v: Float): ImagePoint {
        val w = g * u + h * v + 1f
        return ImagePoint((a * u + b * v + c) / w, (d * u + e * v + f) / w)
    }

    /** The place in the photo of the grid point in [column] and [row] of a board with [boardSize] lines. */
    fun gridPoint(column: Int, row: Int, boardSize: Int): ImagePoint {
        val last = (boardSize - 1).coerceAtLeast(1).toFloat()
        return at(column / last, row / last)
    }
}

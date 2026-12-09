package com.baduklens.vision.internal

/**
 * Where the points of a grid are in a picture, when the grid is seen at an angle.
 *
 * Built from the four outer corners of the grid (x0, y0, ... x3, y3: top-left, top-right,
 * bottom-right, bottom-left, in pixels). After that [x] and [y] give the pixel of any grid point -
 * also of places between the points, such as column 2.5.
 *
 * The arithmetic is the standard "square to quadrilateral" projection.
 */
internal class GridShape(corners: DoubleArray, boardSize: Int) {

    private val last = (boardSize - 1).toDouble()
    private val a: Double
    private val b: Double
    private val c: Double
    private val d: Double
    private val e: Double
    private val f: Double
    private val g: Double
    private val h: Double

    init {
        val (x0, y0, x1, y1) = corners
        val x2 = corners[4]
        val y2 = corners[5]
        val x3 = corners[6]
        val y3 = corners[7]
        val dx1 = x1 - x2
        val dx2 = x3 - x2
        val dy1 = y1 - y2
        val dy2 = y3 - y2
        val sx = x0 - x1 + x2 - x3
        val sy = y0 - y1 + y2 - y3
        val bottom = dx1 * dy2 - dy1 * dx2
        // "bottom" is 0 only for corners that lie on one line - not a grid; then the picture is treated as flat.
        g = if (bottom == 0.0) 0.0 else (sx * dy2 - sy * dx2) / bottom
        h = if (bottom == 0.0) 0.0 else (dx1 * sy - dy1 * sx) / bottom
        a = x1 - x0 + g * x1
        b = x3 - x0 + h * x3
        c = x0
        d = y1 - y0 + g * y1
        e = y3 - y0 + h * y3
        f = y0
    }

    /** The picture's x of the grid place ([column], [row]). */
    fun x(column: Double, row: Double): Double {
        val u = column / last
        val v = row / last
        return (a * u + b * v + c) / (g * u + h * v + 1.0)
    }

    /** The picture's y of the grid place ([column], [row]). */
    fun y(column: Double, row: Double): Double {
        val u = column / last
        val v = row / last
        return (d * u + e * v + f) / (g * u + h * v + 1.0)
    }
}

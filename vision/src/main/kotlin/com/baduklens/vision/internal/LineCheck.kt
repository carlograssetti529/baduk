package com.baduklens.vision.internal

import com.baduklens.core.model.Point

/**
 * Finds "white stones" that cannot be stones: points where the grid lines are plain to see.
 *
 * The recogniser tells a white stone from the wood mostly by colour (wood is warmer). That goes wrong
 * where the wood itself looks pale or bluish: in a photo of a SCREEN, which is covered in coloured
 * stripes, in a reflection of a lamp, or next to something white at the edge of the board. But a
 * stone hides the grid lines under it, and nothing else does - see [GridLines].
 *
 * The limits were chosen with the test pictures; the numbers are in vision/README.md.
 */
internal object LineCheck {

    /** If the lines show less than this even at empty points, the picture is too poor to judge by them. */
    private const val MIN_TYPICAL = 0.03

    /** "Plain to see" = at least this share of how clearly the lines show at a typical empty point. */
    private const val CLEAR_SHARE = 0.6

    /** The points that [reading] took for white stones although the lines show through them on [board]. */
    fun falseWhites(board: FlatBoard, reading: StoneReading): Set<Point> {
        val visibility = GridLines.visibility(board)
        val atEmptyPoints = reading.pointsWith('.').map { visibility[it.y][it.x] }.sorted()
        if (atEmptyPoints.isEmpty()) return emptySet()
        val typical = (atEmptyPoints[(atEmptyPoints.size - 1) / 2] + atEmptyPoints[atEmptyPoints.size / 2]) / 2 // the median
        if (typical < MIN_TYPICAL) return emptySet()
        return reading.pointsWith('W').filter { visibility[it.y][it.x] >= CLEAR_SHARE * typical }.toSet()
    }
}

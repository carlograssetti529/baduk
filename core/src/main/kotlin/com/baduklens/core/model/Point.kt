package com.baduklens.core.model

/**
 * One intersection of the board.
 *
 * [x] counts columns from the left and [y] counts rows from the TOP, both starting at 0 -
 * the same way the board is drawn on screen. (Go notation such as "Q16" counts rows from the
 * bottom; see `GtpCoordinates` for the conversion.)
 */
data class Point(val x: Int, val y: Int)

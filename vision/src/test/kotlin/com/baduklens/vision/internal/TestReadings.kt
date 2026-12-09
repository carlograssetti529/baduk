package com.baduklens.vision.internal

import com.baduklens.core.model.Point

/** A [StoneReading] for tests: every point is read clearly, except the [unsure] ones. */
internal fun reading(
    rows: List<String>,
    confidence: Double = 0.9,
    legacy: Double = confidence,
    unsure: Set<Point> = emptySet(),
): StoneReading {
    val certainty = List(rows.size) { y -> DoubleArray(rows.size) { x -> if (Point(x, y) in unsure) 0.05 else 0.9 } }
    return StoneReading(rows, confidence, legacy, certainty)
}

/** A 19 x 19 board with [black] black stones followed by [white] white stones, filled in from the top-left. */
internal fun bigBoard(black: Int, white: Int): List<String> {
    val cells = "B".repeat(black) + "W".repeat(white) + ".".repeat(19 * 19 - black - white)
    return cells.chunked(19)
}

/** The first [count] points of a 19 x 19 board. */
internal fun firstPoints(count: Int): Set<Point> = (0 until count).map { Point(it % 19, it / 19) }.toSet()

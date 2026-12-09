package com.baduklens.vision.internal

import com.baduklens.core.model.Point

/**
 * The stones read from one [FlatBoard], and how sure the reader is about them.
 *
 * @param rows the board, top row first: '.' empty, 'B' black, 'W' white.
 * @param confidence how clear the LEAST clear point was, from 0.0 to 1.0.
 * @param legacyConfidence the same by the reader's older rule for white stones; only [isTrusted] needs it.
 * @param certainty how clear each point was, `certainty[row][column]`, from 0.0 to 1.0.
 */
internal class StoneReading(
    val rows: List<String>,
    val confidence: Double,
    val legacyConfidence: Double,
    private val certainty: List<DoubleArray>,
) {
    val blackStones: Int = rows.sumOf { row -> row.count { it == 'B' } }
    val whiteStones: Int = rows.sumOf { row -> row.count { it == 'W' } }

    /** The points that were close calls, row by row from the top-left. */
    val unsurePoints: List<Point> = certainty.flatMapIndexed { y, row ->
        row.indices.filter { x -> row[x] < UNSURE_BELOW }.map { x -> Point(x, y) }
    }

    /**
     * The reader's own rule for "this board can be shown as read"
     * (CONF_FLOOR and CONF_FLOOR_RESCUE in cpp/gobanrecog/gr_run.cpp).
     */
    val isTrusted: Boolean
        get() = confidence >= FLOOR && (legacyConfidence >= FLOOR || confidence >= RESCUE_FLOOR)

    /**
     * Many stones of one colour and next to none of the other. Real positions are almost never like
     * that; it is the mark of a washed-out photo, in which the white stones fade into the wood.
     */
    val isLopsided: Boolean
        get() {
            val more = maxOf(blackStones, whiteStones)
            val fewer = minOf(blackStones, whiteStones)
            return more >= LOPSIDED_FROM && fewer * LOPSIDED_FACTOR <= more
        }

    /**
     * Not a single stone was found. Nobody photographs an empty board, so it is far more likely that
     * the stones were missed (in a very hazy photo they all fade away) than that there are none.
     */
    val isEmpty: Boolean
        get() = blackStones + whiteStones == 0

    /** Nothing about this reading calls for a second opinion. */
    val isSolid: Boolean
        get() = isTrusted && !isLopsided && !isEmpty && unsurePoints.isEmpty()

    /** All points that were read as [what]: '.', 'B' or 'W'. */
    fun pointsWith(what: Char): List<Point> =
        rows.flatMapIndexed { y, row -> row.indices.filter { x -> row[x] == what }.map { x -> Point(x, y) } }

    /**
     * The same reading, except that the [points] are empty - and doubtful, so that the user is
     * asked to look at them. Used when a "stone" turns out not to be one ([LineCheck]).
     */
    fun withEmptied(points: Set<Point>): StoneReading {
        if (points.isEmpty()) return this
        val newRows = rows.mapIndexed { y, row ->
            String(CharArray(row.length) { x -> if (Point(x, y) in points) '.' else row[x] })
        }
        val newCertainty = certainty.mapIndexed { y, row ->
            DoubleArray(row.size) { x -> if (Point(x, y) in points) 0.0 else row[x] }
        }
        return StoneReading(newRows, confidence, legacyConfidence, newCertainty)
    }

    companion object {
        /** A point with less certainty than this is shown to the user as doubtful. */
        const val UNSURE_BELOW = 0.2

        private const val FLOOR = 0.049
        private const val RESCUE_FLOOR = 0.45

        /** "Lopsided" starts at this many stones of the bigger colour ... */
        private const val LOPSIDED_FROM = 12

        /** ... when it has at least this many times the stones of the smaller colour. */
        private const val LOPSIDED_FACTOR = 6
    }
}

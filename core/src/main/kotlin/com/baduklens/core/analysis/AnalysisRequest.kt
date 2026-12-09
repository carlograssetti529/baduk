package com.baduklens.core.analysis

import com.baduklens.core.model.GameSettings
import com.baduklens.core.model.Point
import com.baduklens.core.model.Position

/** What to ask the engine about one position. */
data class AnalysisRequest(
    /** The position to analyse. */
    val position: Position,
    val settings: GameSettings = GameSettings(),
    /** How many playouts the search may use. More is stronger and slower. */
    val maxVisits: Int = 200,
    /** Also report which side is expected to own each point at the end of the game. */
    val includeOwnership: Boolean = true,
    /** Seconds between progress reports while the search is still running. */
    val reportEverySeconds: Double = 0.5,
    /** Longest "expected continuation" to report for each candidate move. */
    val maxVariationLength: Int = 15,
    /**
     * How [position] came about, when that is known. With it the engine can apply the ko rule
     * correctly and judges the position a little better. `null` for a position that was set up
     * as a whole (for example read from a photo).
     */
    val history: PositionHistory? = null,
    /** Also report the expected owner of every point for each candidate move (see `MoveSuggestion.ownership`). */
    val includeMoveOwnership: Boolean = false,
    /**
     * When set, the first move of the search is chosen among these moves only (`null` in the list
     * stands for a pass). Used to ask "what is the best move in this part of the board?".
     */
    val firstMoveAmong: List<Point?>? = null,
)

/**
 * A starting position and the moves played from it, in order. The first move is played by
 * `start.toPlay` and the colours alternate; a `null` move is a pass.
 * Playing all [moves] from [start] must give the position that is analysed.
 */
data class PositionHistory(val start: Position, val moves: List<Point?>)

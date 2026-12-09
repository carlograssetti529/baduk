package com.baduklens.core.analysis

import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone

/**
 * One candidate move found by the engine.
 *
 * Winrates and scores are always from BLACK's point of view, whoever is to move. Use
 * [AnalysisResult.winrateFor] / [AnalysisResult.scoreLeadFor] to see them from one player's side.
 */
data class MoveSuggestion(
    /** Where to play; `null` means pass. */
    val move: Point?,
    /** 0 for the engine's first choice, 1 for the second, ... */
    val order: Int,
    /** How many playouts went into this move. More playouts = a more trustworthy number. */
    val visits: Int,
    /** Black's chance of winning after this move, 0.0 .. 1.0. */
    val blackWinrate: Double,
    /** Black's expected lead in points after this move; negative when White is ahead. */
    val blackScoreLead: Double,
    /** The neural network's first guess for this move before any search, 0.0 .. 1.0. */
    val prior: Double,
    /** The expected continuation, starting with [move]. `null` entries are passes. */
    val variation: List<Point?>,
    /**
     * Expected owner of every point if this move is played, in the form of [AnalysisResult.ownership].
     * `null` unless the request asked for it (`AnalysisRequest.includeMoveOwnership`).
     */
    val ownership: List<Float>? = null,
)

/** The engine's view of one position. */
data class AnalysisResult(
    val boardSize: Int,
    val toPlay: Stone,
    /** Candidate moves, best first. Empty only if the search was stopped before it found anything. */
    val suggestions: List<MoveSuggestion>,
    /** Black's chance of winning from this position, 0.0 .. 1.0. */
    val blackWinrate: Double,
    /** Black's expected lead in points; negative when White is ahead. */
    val blackScoreLead: Double,
    /** Playouts searched so far. */
    val visits: Int,
    /**
     * Expected owner of every point at the end of the game, row by row from the top-left
     * (index = y * boardSize + x): +1 = surely Black, -1 = surely White, 0 = undecided.
     * `null` if ownership was not requested.
     */
    val ownership: List<Float>?,
    /** `false` while the search is still running and better results will follow. */
    val isFinal: Boolean,
) {
    val best: MoveSuggestion?
        get() = suggestions.firstOrNull()

    fun winrateFor(stone: Stone): Double = if (stone == Stone.BLACK) blackWinrate else 1.0 - blackWinrate

    fun scoreLeadFor(stone: Stone): Double = if (stone == Stone.BLACK) blackScoreLead else -blackScoreLead
}

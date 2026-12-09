package com.baduklens.app.feature.analysis

import com.baduklens.core.analysis.AnalysisResult
import com.baduklens.core.analysis.MoveSuggestion
import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone
import com.baduklens.core.notation.GtpCoordinates

/** One move the engine suggests, with its numbers seen from the side of the player to move. */
data class CandidateMove(
    /** "A" for the best move, "B" for the next ... The same letter marks the move on the board. */
    val label: String,
    /** Where to play; `null` means pass. */
    val move: Point?,
    /** The move's coordinate as players write it, for example "D16". */
    val coordinate: String,
    /** The mover's chance of winning after this move, 0.0 .. 1.0. */
    val winrate: Double,
    /** The mover's expected lead in points after this move; negative when behind. */
    val scoreLead: Double,
    val visits: Int,
    /** 1.0 = as good as the best move, 0.0 = clearly worse. */
    val quality: Float,
    /** The expected continuation, starting with [move]. `null` entries are passes. */
    val variation: List<Point?>,
    /** Who is expected to own each point after this move (see `MoveSuggestion.ownership`); `null` if unknown. */
    val ownership: List<Float>? = null,
)

/** Turns the engine's answer into the list of moves the screen shows. */
object Candidates {

    /** A move that loses this much winrate, or this many points, against the best one counts as clearly worse. */
    private const val CLEARLY_WORSE_WINRATE = 0.12
    private const val CLEARLY_WORSE_POINTS = 6.0

    fun from(result: AnalysisResult, limit: Int): List<CandidateMove> {
        val mover = result.toPlay
        val best = result.best ?: return emptyList()
        return result.suggestions.take(limit).mapIndexed { index, suggestion ->
            CandidateMove(
                label = ('A' + index).toString(),
                move = suggestion.move,
                coordinate = GtpCoordinates.format(suggestion.move, result.boardSize),
                winrate = winrate(suggestion, mover),
                scoreLead = score(suggestion, mover),
                visits = suggestion.visits,
                quality = quality(suggestion, best, mover),
                variation = suggestion.variation,
                ownership = suggestion.ownership,
            )
        }
    }

    private fun winrate(suggestion: MoveSuggestion, mover: Stone): Double =
        if (mover == Stone.BLACK) suggestion.blackWinrate else 1.0 - suggestion.blackWinrate

    private fun score(suggestion: MoveSuggestion, mover: Stone): Double =
        if (mover == Stone.BLACK) suggestion.blackScoreLead else -suggestion.blackScoreLead

    private fun quality(suggestion: MoveSuggestion, best: MoveSuggestion, mover: Stone): Float {
        val winrateLoss = (winrate(best, mover) - winrate(suggestion, mover)).coerceAtLeast(0.0)
        val pointsLoss = (score(best, mover) - score(suggestion, mover)).coerceAtLeast(0.0)
        val loss = maxOf(winrateLoss / CLEARLY_WORSE_WINRATE, pointsLoss / CLEARLY_WORSE_POINTS)
        return (1.0 - loss).coerceIn(0.0, 1.0).toFloat()
    }
}

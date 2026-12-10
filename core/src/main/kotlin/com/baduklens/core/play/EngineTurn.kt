package com.baduklens.core.play

import com.baduklens.core.analysis.AnalysisResult
import com.baduklens.core.analysis.MoveSuggestion
import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone

/** What the engine does when it is its turn in a teaching game. */
sealed interface EngineDecision {
    /** It plays at [point]; `null` is a pass. */
    data class Move(val point: Point?) : EngineDecision

    data object Resign : EngineDecision
}

/**
 * Decides the engine's turn from what its search found in the position.
 *
 * At full strength it plays its first choice. As a teacher it does so too while the game is even
 * or the learner is ahead; while it is ahead itself it gives points back, a few with every move,
 * by choosing a weaker move among those that still look natural. So the learner's mistakes are
 * not the end of the game, and a close finish decides it.
 */
object EngineTurn {

    /** The teacher gives points back until its lead is down to this. */
    private const val LEAD_KEPT = 0.0

    /** A move the neural network gives less than this share to does not look natural: the teacher does not play it. */
    private const val NATURAL = 0.02

    /** The engine gives up a game that is nearly over when it is this sure to lose it. */
    private const val LOST_WINRATE = 0.03

    /**
     * @param result the search of the position; the engine is the side to move in it.
     * @param movesPlayed how many moves the game has so far.
     */
    fun decide(result: AnalysisResult, opponent: Opponent, movesPlayed: Int): EngineDecision {
        val best = result.best ?: return EngineDecision.Move(null)
        if (givesUp(result, best, movesPlayed)) return EngineDecision.Resign
        return EngineDecision.Move(if (opponent == Opponent.TEACHER) teachersMove(result, best) else best.move)
    }

    /** The most points the teacher gives back with one move. On a small board a move is worth less. */
    fun largestGift(boardSize: Int): Double = when {
        boardSize >= 19 -> 6.0
        boardSize >= 13 -> 5.0
        else -> 4.0
    }

    private fun teachersMove(result: AnalysisResult, best: MoveSuggestion): Point? {
        val me = result.toPlay
        val ahead = lead(best, me)
        // A pass ends the game; and a teacher that is not ahead has nothing to give.
        if (best.move == null || ahead <= LEAD_KEPT) return best.move
        val least = maxOf(LEAD_KEPT, ahead - largestGift(result.boardSize))
        val gentlest = result.suggestions
            .filter { it.move != null && it.prior >= NATURAL && lead(it, me) in least..ahead }
            .minByOrNull { lead(it, me) }
        return (gentlest ?: best).move
    }

    /**
     * A handicap game starts far behind, and the engine is meant to catch up - so it only resigns
     * late in the game, when it is far behind and nearly sure to lose.
     */
    private fun givesUp(result: AnalysisResult, best: MoveSuggestion, movesPlayed: Int): Boolean {
        val size = result.boardSize
        val me = result.toPlay
        return movesPlayed >= size * size / 2 && lead(best, me) <= -(size + 6.0) && result.winrateFor(me) <= LOST_WINRATE
    }

    private fun lead(suggestion: MoveSuggestion, stone: Stone): Double =
        if (stone == Stone.BLACK) suggestion.blackScoreLead else -suggestion.blackScoreLead
}

package com.baduklens.core.play

import com.baduklens.core.model.Point
import com.baduklens.core.model.Position
import com.baduklens.core.model.Stone
import com.baduklens.core.rules.GoRules

/** One move of the learner, with what it cost. */
data class RatedMove(
    /** The move's number in the game, counted from 0: it was played in position [index]. */
    val index: Int,
    /** Points lost against the engine's first choice. Small numbers - also below zero - are noise. */
    val lost: Double,
    /** The positions before and after the move were both searched to the end. */
    val sure: Boolean,
    /** The engine's own move was tried as well (see [Check]): [lost] compares like with like. */
    val checked: Boolean = false,
)

/** A search the review asks for. */
sealed interface ReviewSearch {
    /** Position [index] of the game. */
    data class Played(val index: Int) : ReviewSearch

    /** The board after [move], the engine's first choice in position [index], instead of the learner's move. */
    data class Instead(val index: Int, val move: Point) : ReviewSearch
}

/**
 * The review of a finished teaching game: the learner's biggest mistakes.
 *
 * A move is rated in two steps. The first is rough and costs nothing: the game collected the
 * engine's number for every position while it was played, and the number before a move minus the
 * number after it says which moves may be mistakes. But these two numbers are not measured alike -
 * one looks one move ahead, the other two - and where much is at stake, the side that moved last
 * looks better than it is. So the second step checks a move before it is called a mistake: the
 * engine's own move is played instead, the board after it is searched just as the board after the
 * learner's move was, and the difference of these two numbers is what the move lost (see [Check]).
 *
 * [next] names the searches that are still missing, one at a time.
 */
object GameReview {

    /** The review names this many mistakes at most. */
    const val MOST = 3

    /** A move that lost fewer points than this is no mistake worth an exercise. */
    const val SMALLEST = 3.0

    /** The review checks this many moves at most: every check is a search the learner waits for. */
    const val MOST_CHECKS = 6

    /** A move this close to the engine's first choice is a right answer too. */
    private const val AS_GOOD = 1.0

    /** Every move of the learner that can be rated from what is known, in the order of the game. */
    fun rated(game: TeachingGame): List<RatedMove> {
        val sign = if (game.learner == Stone.BLACK) 1 else -1
        val moves = game.record.moves
        return moves.indices.filter { game.moverOf(it) == game.learner }.mapNotNull { index ->
            val here = game.judgements[index]
            val after = game.judgements[index + 1] ?: return@mapNotNull null
            val sure = here?.complete == true && after.complete
            // A check counts as long as the move it tried is still the engine's first choice.
            val check = game.checks[index]?.takeIf { sure && it.move == here?.choices?.firstOrNull()?.move }
            // A position the engine has not thought about: its search one move earlier says what it expected of its own move.
            val before = check?.blackLead
                ?: here?.blackLead
                ?: game.judgements[index - 1]?.leadAfter(moves[index - 1])
                ?: return@mapNotNull null
            RatedMove(index, lost = hundredths(sign * (before - after.blackLead)), sure = sure, checked = check != null)
        }
    }

    /** 7.8 - 0.36 is 7.4399999999999995 to a computer. The number is shown, and saved on the phone: it is kept tidy. */
    private fun hundredths(points: Double): Double = Math.round(points * 100) / 100.0

    /**
     * What the engine should search next, so that the review can be made; `null` when nothing is
     * missing - or the game is not over. First the position the game is counted from, then the
     * start if the learner moved there before the engine had looked at it, then what the biggest
     * mistakes need: their two positions searched to the end, and the check.
     */
    fun next(game: TeachingGame): ReviewSearch? {
        if (!game.isOver) return null
        game.countedAt?.let { if (game.judgements[it]?.complete != true) return ReviewSearch.Played(it) }
        // A first move of the game has no search of the engine before it that it could be rated by.
        if (game.record.moves.isNotEmpty() && game.moverOf(0) == game.learner && game.judgements[0] == null) return ReviewSearch.Played(0)
        val positions = game.positions()
        var found = 0
        for (move in candidates(game)) {
            if (found == MOST) break
            when {
                move.checked -> if (mistakeAt(game, move, positions) != null) found++
                // After so many checks the review stands as it is.
                game.checks.size >= MOST_CHECKS -> return null
                !move.sure -> return ReviewSearch.Played(listOf(move.index, move.index + 1).first { game.judgements[it]?.complete != true })
                else -> mistakeAt(game, move, positions)?.let { return ReviewSearch.Instead(move.index, it.better.first()) }
            }
        }
        return null
    }

    /** The review is made: nothing is left to search. */
    fun isDone(game: TeachingGame): Boolean = game.isOver && next(game) == null

    /** The learner's biggest mistakes, the biggest first. Only moves that were checked count. */
    fun mistakes(game: TeachingGame): List<Mistake> {
        val positions = game.positions()
        return candidates(game).filter { it.checked }.mapNotNull { mistakeAt(game, it, positions) }.take(MOST)
    }

    /** The moves that may be mistakes, the biggest loss first - checked or, for the time being, rough. */
    private fun candidates(game: TeachingGame): List<RatedMove> =
        rated(game).filter { it.lost >= SMALLEST }.sortedByDescending { it.lost }

    /**
     * `null` where there is nothing to learn: the engine would pass, the learner played the
     * engine's own move, or the engine itself found the learner's move as good as its first choice.
     */
    private fun mistakeAt(game: TeachingGame, rated: RatedMove, positions: List<Position>): Mistake? {
        val position = positions[rated.index]
        val played = game.record.moves[rated.index]
        val choices = game.judgements[rated.index]?.choices.orEmpty()
        val first = choices.firstOrNull() ?: return null
        val best = first.move?.takeIf { it != played && GoRules.isLegal(position, it) } ?: return null

        // A move the search hardly looked at has no number to trust.
        val enough = maxOf(2, first.visits / 4)
        fun asGoodAsFirst(choice: Choice) = choice.visits >= enough && choice.leadFor(game.learner) >= first.leadFor(game.learner) - AS_GOOD
        // The search of this position looked at the learner's move and found it as good as its
        // first choice: there is nothing to check, and a review must not teach a wrong lesson.
        if (choices.any { it.move == played && asGoodAsFirst(it) }) return null
        val asGood = choices.drop(1)
            .filter(::asGoodAsFirst)
            .mapNotNull { it.move }
            .filter { it != played && GoRules.isLegal(position, it) }
        return Mistake(
            gameId = game.id,
            moveNumber = rated.index + 1,
            position = position,
            lastMove = game.record.moves.getOrNull(rated.index - 1),
            played = played,
            lost = rated.lost,
            better = listOf(best) + asGood,
        )
    }
}

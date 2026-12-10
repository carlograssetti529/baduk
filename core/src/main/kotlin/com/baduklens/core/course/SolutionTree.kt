package com.baduklens.core.course

import com.baduklens.core.model.Point

/**
 * The answer to a problem as a tree of moves. The learner's moves and the lesson's replies take
 * turns: [firstMoves] are the learner's, the [SolutionNode.next] of each are replies, and so on.
 */
class SolutionTree(val firstMoves: List<SolutionNode>)

class SolutionNode(
    val move: Point,
    /** For a move of the learner: whether it is a right move. A reply of the lesson is always `true`. */
    val isRight: Boolean,
    /** For a wrong move the lesson knows: its name. The texts may explain it under "wrong.<name>". */
    val name: String?,
    /** What can follow. The first entry of a reply list is the reply the lesson plays. */
    val next: List<SolutionNode>,
)

/**
 * One line of play through a problem, as its author wrote it: the learner's move, the reply, the
 * learner's move ... In a wrong line the learner's LAST move is the mistake, and [name] is its name.
 */
class SolutionLine(val moves: List<Point>, val isRight: Boolean, val name: String? = null) {

    /** The place of the mistake in [moves]; only meaningful for a wrong line. */
    val mistakeAt: Int
        get() = if (moves.size % 2 == 1) moves.size - 1 else moves.size - 2
}

/** Joins lines that begin with the same moves into one [SolutionTree]. */
object SolutionTrees {

    fun of(lines: List<SolutionLine>): SolutionTree = SolutionTree(nodesAt(lines, depth = 0))

    private fun nodesAt(lines: List<SolutionLine>, depth: Int): List<SolutionNode> =
        lines.filter { it.moves.size > depth }
            .groupBy { it.moves[depth] } // keeps the order in which the moves were first written
            .map { (move, through) ->
                val isLearnersMove = depth % 2 == 0
                SolutionNode(
                    move = move,
                    isRight = !isLearnersMove || through.any { it.isRight },
                    name = through.firstOrNull { !it.isRight && it.mistakeAt == depth }?.name,
                    next = nodesAt(through, depth + 1),
                )
            }
}

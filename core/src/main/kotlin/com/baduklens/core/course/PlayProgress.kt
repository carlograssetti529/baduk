package com.baduklens.core.course

import com.baduklens.core.model.Point
import com.baduklens.core.model.Position
import com.baduklens.core.rules.GoRules
import com.baduklens.core.rules.IllegalMove
import com.baduklens.core.rules.MoveOutcome

/** How far the learner is with a problem. */
enum class PlayOutcome {
    /** The learner is to move. */
    SOLVING,
    SOLVED,

    /** The last move was a mistake. The problem starts again from the beginning. */
    WRONG,
}

/**
 * A problem while the learner plays it: the stones now, and what the lesson says about the last
 * move. Immutable - [play] returns the next state.
 */
data class PlayProgress(
    val step: PlayStep,
    /** The stones now: after the learner's last move and the lesson's reply to it. */
    val position: Position,
    /** The stones between the learner's move and the reply, to be shown for a moment; `null` if nobody replied. */
    val beforeReply: Position? = null,
    /** The stone played last, the learner's or the lesson's. */
    val lastMove: Point? = null,
    val outcome: PlayOutcome = PlayOutcome.SOLVING,
    /** After a mistake the lesson knows: its name. The texts may explain it under "wrong.<name>". */
    val wrongName: String? = null,
    /** Set when the last tap was a move the rules do not allow. Nothing was played. */
    val notAllowed: IllegalMove? = null,
    /** The learner's moves the lesson knows at this point. */
    private val known: List<SolutionNode>,
    private val movesPlayed: Int = 0,
) {
    /** A right move at this point, for "show me the answer"; `null` once the problem is over. */
    val rightMove: Point?
        get() {
            if (outcome != PlayOutcome.SOLVING) return null
            known.firstOrNull { it.isRight }?.let { return it.move }
            // Only the goal says what is right: the first point of the board that reaches it.
            val goal = step.goal?.takeIf { movesPlayed == 0 } ?: return null
            val size = position.size
            return (0 until size * size).map { Point(it % size, it / size) }.firstOrNull { goal.isMetBy(position, it) }
        }

    /** The learner taps [point]. */
    fun play(point: Point): PlayProgress {
        if (outcome != PlayOutcome.SOLVING) return this
        val played = when (val tried = GoRules.play(position, point)) {
            is MoveOutcome.Rejected -> return copy(notAllowed = tried.reason)
            is MoveOutcome.Played -> tried.position
        }
        val node = known.firstOrNull { it.move == point }
        return when {
            node != null -> answered(node, played)
            movesPlayed == 0 && step.goal?.isMetBy(position, point) == true -> ended(played, point, PlayOutcome.SOLVED)
            else -> ended(played, point, PlayOutcome.WRONG)
        }
    }

    /** The learner played a move the lesson knows; [played] is the position after it. */
    private fun answered(node: SolutionNode, played: Position): PlayProgress {
        val verdict = if (node.isRight) PlayOutcome.SOLVED else PlayOutcome.WRONG
        val reply = node.next.firstOrNull() ?: return ended(played, node.move, verdict, node)
        // A reply the rules do not allow is left out. (LessonChecks finds such a lesson before it is shipped.)
        val replied = (GoRules.play(played, reply.move) as? MoveOutcome.Played)?.position
            ?: return ended(played, node.move, verdict, node)
        val goesOn = node.isRight && reply.next.isNotEmpty()
        return copy(
            position = replied,
            beforeReply = played,
            lastMove = reply.move,
            outcome = if (goesOn) PlayOutcome.SOLVING else verdict,
            wrongName = node.name.takeIf { !node.isRight },
            notAllowed = null,
            known = if (goesOn) reply.next else emptyList(),
            movesPlayed = movesPlayed + 1,
        )
    }

    private fun ended(position: Position, move: Point, outcome: PlayOutcome, node: SolutionNode? = null): PlayProgress = copy(
        position = position,
        beforeReply = null,
        lastMove = move,
        outcome = outcome,
        wrongName = node?.name.takeIf { outcome == PlayOutcome.WRONG },
        notAllowed = null,
        known = emptyList(),
        movesPlayed = movesPlayed + 1,
    )

    companion object {
        /** The problem as the learner first sees it. */
        fun start(step: PlayStep): PlayProgress =
            PlayProgress(step = step, position = step.diagram.position, known = step.solution.firstMoves)
    }
}

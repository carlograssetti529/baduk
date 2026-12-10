package com.baduklens.core.course

import com.baduklens.core.insight.MoveFactsFinder
import com.baduklens.core.model.Point
import com.baduklens.core.model.Position

/**
 * What a problem asks for, when the rules alone can tell whether a move does it. A first move that
 * reaches the goal is right even if the lesson's file does not list it - so "capture a stone" accepts
 * every move that captures. [id] is the word used in lesson files.
 */
enum class ProblemGoal(val id: String) {
    /** Take at least one stone off the board. */
    CAPTURE("capture"),

    /** Leave stones of the opponent with a single liberty, with a stone that cannot be taken at once itself. */
    ATARI("atari"),

    /** Make stones safe that could have been captured: after the move they have more than one liberty. */
    SAVE("save"),
    ;

    /** `true` if the side to move reaches this goal by playing at [move]. */
    fun isMetBy(position: Position, move: Point): Boolean {
        val facts = MoveFactsFinder.of(position, move) ?: return false
        return when (this) {
            CAPTURE -> facts.captured.isNotEmpty()
            ATARI -> facts.inAtari.isNotEmpty() && facts.liberties > 1
            SAVE -> facts.rescued.isNotEmpty()
        }
    }

    companion object {
        fun withId(id: String): ProblemGoal? = entries.firstOrNull { it.id == id }
    }
}

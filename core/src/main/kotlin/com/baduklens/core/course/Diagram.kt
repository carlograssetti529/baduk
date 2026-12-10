package com.baduklens.core.course

import com.baduklens.core.model.Board
import com.baduklens.core.model.Point
import com.baduklens.core.model.Position
import com.baduklens.core.model.Stone
import com.baduklens.core.rules.GoRules
import com.baduklens.core.rules.MoveOutcome

/**
 * The picture of a lesson step: the stones, whose turn it is, and what is drawn on top of them.
 *
 * In a step where the learner plays, the letters and the numbers are not drawn. There they only
 * give points a name, and the numbers are the answer.
 */
data class Diagram(
    val position: Position,
    /** Stones with a mark: "the stones the text is about". */
    val marked: Set<Point> = emptySet(),
    /** Letters on empty points. */
    val letters: Map<Point, Char> = emptyMap(),
    /** Moves played one after another, the first by the side to move: move 1, move 2 ... */
    val numbered: List<Point> = emptyList(),
    /** Points with a ring around them. */
    val ringed: Set<Point> = emptySet(),
    /** The part of the board that is shown; `null` shows all of it. */
    val shown: ShownPart? = null,
) {
    val size: Int
        get() = position.size
}

/** A square part of the board: [lines] lines wide and high, its top-left point at column [left] and row [top]. */
data class ShownPart(val left: Int, val top: Int, val lines: Int)

/** One of the numbered moves of a [Diagram], with the colour that played it. Move 1 has [number] 1. */
data class NumberedStone(val point: Point, val stone: Stone, val number: Int)

/** What the board looks like after the numbered moves of a [Diagram] were played. */
data class PlayedLine(
    /** The stones after the last move. */
    val board: Board,
    val stones: List<NumberedStone>,
    /** The stones the moves took off the board. */
    val captured: Set<Point>,
)

/** Plays the numbered moves by the rules of the game; `null` if one of them is not allowed. */
fun Diagram.played(): PlayedLine? {
    var current = position
    val stones = ArrayList<NumberedStone>()
    val captured = LinkedHashSet<Point>()
    numbered.forEachIndexed { index, point ->
        val mover = current.toPlay
        val outcome = GoRules.play(current, point) as? MoveOutcome.Played ?: return null
        stones.add(NumberedStone(point, mover, index + 1))
        captured.addAll(outcome.captured)
        current = outcome.position
    }
    return PlayedLine(current.board, stones, captured)
}

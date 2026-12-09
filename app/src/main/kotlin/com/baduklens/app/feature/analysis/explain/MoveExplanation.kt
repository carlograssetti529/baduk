package com.baduklens.app.feature.analysis.explain

import com.baduklens.app.feature.analysis.CandidateMove
import com.baduklens.app.ui.board.BoardWindow
import com.baduklens.app.ui.board.VariationStone
import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone

/** Everything the "why this move" card shows for one suggested move. Built by [ExplanationBuilder]. */
internal data class MoveExplanation(
    val candidate: CandidateMove,
    /** The player whose move is explained. */
    val mover: Stone,
    /** `true` for the engine's first choice. */
    val isBest: Boolean,
    /** What the move does at once. */
    val moveReasons: List<Reason>,
    /** What it means to get here before the opponent does. Empty until the engine has compared. */
    val comparisonReasons: List<Reason>,
    /** How the move stands against the other suggestions. */
    val rivalReasons: List<Reason>,
    /** Picture 1: the move and the expected answers. `null` for a pass. */
    val ifPlayed: Picture?,
    /** Picture 2: the opponent moves here first. `null` while that is unknown, or if the opponent has no good move here. */
    val ifNot: Picture?,
    /** `true` while the engine is still working out picture 2. */
    val isComparing: Boolean,
) {
    /** `true` if the pictures mark stones or shade points, so that the card must say what the marks mean. */
    val hasMarks: Boolean get() = ifPlayed != null && (ifPlayed.marked.isNotEmpty() || ifPlayed.forecast != null)
}

/** One picture of an explanation: a part of the board with the numbered stones of a line of play. */
internal data class Picture(
    val window: BoardWindow,
    val stones: List<VariationStone>,
    /** The stones that the moves of the picture capture. They are drawn faintly. */
    val captured: Set<Point>,
    /** The stones whose life depends on who moves here first. They get a triangle. */
    val marked: Set<Point>,
    /**
     * The engine's forecast for the empty points whose owner depends on who moves here first, in the
     * form of `BoardDecorations.ownership` (0 at all other points). `null` if there are none.
     */
    val forecast: List<Float>?,
)

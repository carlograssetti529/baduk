package com.baduklens.app.feature.analysis.explain

import com.baduklens.app.feature.analysis.CandidateMove
import com.baduklens.app.feature.analysis.SearchState
import com.baduklens.core.analysis.AnalysisResult
import com.baduklens.core.analysis.MoveSuggestion
import com.baduklens.core.model.Board
import com.baduklens.core.model.Point
import com.baduklens.core.model.Position
import com.baduklens.core.model.Stone
import com.baduklens.core.notation.GtpCoordinates

/** A position from text rows, top row first: '.' empty, 'B' black, 'W' white. */
internal fun position(toPlay: Stone, vararg rows: String) = Position(Board.fromRows(rows.toList()), toPlay)

/** A suggested move with numbers from the mover's side. */
internal fun candidate(
    move: Point?,
    label: String = "A",
    winrate: Double = 0.5,
    scoreLead: Double = 0.0,
    variation: List<Point?> = listOf(move),
    ownership: List<Float>? = null,
    boardSize: Int = 5,
) = CandidateMove(label, move, GtpCoordinates.format(move, boardSize), winrate, scoreLead, visits = 10, quality = 1f, variation, ownership)

/** A forecast for a 5 x 5 board that is 0 (undecided) everywhere except at the given points. Positive = Black's. */
internal fun forecast(vararg values: Pair<Point, Float>): List<Float> =
    MutableList(25) { 0f }.also { list -> values.forEach { (point, value) -> list[point.y * 5 + point.x] = value } }

/** The finished search of "the opponent moves here first" on a 5 x 5 board: its best line and what it expects. */
internal fun opponentFirst(
    opponent: Stone,
    line: List<Point?>,
    blackScoreLead: Double = 0.0,
    ownership: List<Float>? = null,
): SearchState {
    val best = MoveSuggestion(line.first(), order = 0, visits = 10, blackWinrate = 0.5, blackScoreLead, prior = 0.1, variation = line)
    val result = AnalysisResult(5, opponent, listOf(best), 0.5, blackScoreLead, visits = 10, ownership = ownership, isFinal = true)
    return SearchState.Finished(result, maxVisits = 10)
}

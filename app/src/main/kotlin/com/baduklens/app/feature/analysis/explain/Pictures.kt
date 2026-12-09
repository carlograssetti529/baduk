package com.baduklens.app.feature.analysis.explain

import com.baduklens.app.feature.analysis.CandidateMove
import com.baduklens.app.feature.analysis.CapturedStones
import com.baduklens.app.ui.board.BoardWindow
import com.baduklens.app.ui.board.VariationStone
import com.baduklens.core.model.Point
import com.baduklens.core.model.Position

/** Lays out the two pictures of an explanation. Both show the same part of the board, so they can be compared. */
internal object Pictures {

    /** Picture 1 (the move is played) and picture 2 (the opponent moves here first); see [MoveExplanation]. */
    fun of(position: Position, candidate: CandidateMove, comparison: Comparison): Pair<Picture?, Picture?> {
        val move = candidate.move ?: return null to null
        val board = position.board
        val mover = position.toPlay
        val played = LocalArea.startOf(candidate.variation, mover, board)
        val reply = comparison.reply?.let { LocalArea.startOf(it.variation, mover.opponent, board) }.orEmpty()
        val shift = comparison.shift
        val stones = shift?.let { it.saved + it.killed }.orEmpty().toSet()
        val area = shift?.gained.orEmpty()

        val window = BoardWindow.around(played.map { it.point } + reply.map { it.point } + stones + area + move, board.size)
        fun picture(line: List<VariationStone>, forecast: List<Float>?) =
            Picture(window, line, CapturedStones.during(line, board), stones, forecastAt(area, forecast, board.size))
        return picture(played, candidate.ownership) to reply.takeIf { it.isNotEmpty() }?.let { picture(it, comparison.forecastIfNot) }
    }

    /** [forecast] at the [points] and 0 everywhere else, so that only those points get a mark. */
    private fun forecastAt(points: List<Point>, forecast: List<Float>?, boardSize: Int): List<Float>? {
        if (points.isEmpty() || forecast == null || forecast.size != boardSize * boardSize) return null
        val marks = FloatArray(forecast.size)
        points.forEach { point -> marks[point.y * boardSize + point.x] = forecast[point.y * boardSize + point.x] }
        return marks.asList()
    }
}

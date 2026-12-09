package com.baduklens.app.feature.analysis

import com.baduklens.core.analysis.AnalysisResult
import com.baduklens.core.analysis.MoveSuggestion
import com.baduklens.core.model.Point
import com.baduklens.core.model.Position
import com.baduklens.core.model.Stone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CandidatesTest {

    private fun suggestion(move: Point?, order: Int, blackWinrate: Double, blackLead: Double) =
        MoveSuggestion(move, order, visits = 10, blackWinrate, blackLead, prior = 0.1, variation = listOf(move))

    private fun result(toPlay: Stone, vararg suggestions: MoveSuggestion) =
        AnalysisResult(19, toPlay, suggestions.toList(), 0.5, 0.0, visits = 30, ownership = null, isFinal = true)

    @Test
    fun `numbers are shown from the mover's side`() {
        val forWhite = Candidates.from(result(Stone.WHITE, suggestion(Point(3, 3), 0, blackWinrate = 0.4, blackLead = -2.0)), limit = 5)

        assertEquals("A", forWhite[0].label)
        assertEquals("D16", forWhite[0].coordinate)
        assertEquals(0.6, forWhite[0].winrate, 1e-9)
        assertEquals(2.0, forWhite[0].scoreLead, 1e-9)
    }

    @Test
    fun `quality falls with the loss against the best move`() {
        val moves = Candidates.from(
            result(
                Stone.BLACK,
                suggestion(Point(3, 3), 0, blackWinrate = 0.60, blackLead = 3.0),
                suggestion(Point(15, 3), 1, blackWinrate = 0.54, blackLead = 2.5),
                suggestion(Point(9, 9), 2, blackWinrate = 0.30, blackLead = -9.0),
                suggestion(null, 3, blackWinrate = 0.62, blackLead = 3.5),
            ),
            limit = 10,
        )

        assertEquals(listOf("A", "B", "C", "D"), moves.map { it.label })
        assertEquals(1f, moves[0].quality, 0f)
        assertEquals(0.5f, moves[1].quality, 0.001f)
        assertEquals(0f, moves[2].quality, 0f)
        assertEquals("a move that looks better than the first choice is not punished", 1f, moves[3].quality, 0f)
        assertNull(moves[3].move)
    }

    @Test
    fun `the list is cut to the wanted length`() {
        val many = Array(8) { suggestion(Point(it, 0), it, 0.5, 0.0) }
        assertEquals(3, Candidates.from(result(Stone.BLACK, *many), limit = 3).size)
        assertTrue(Candidates.from(result(Stone.BLACK), limit = 3).isEmpty())
    }

    @Test
    fun `a previewed line alternates colours and skips passes`() {
        val line = MoveSuggestion(Point(3, 3), 0, 10, 0.5, 0.0, 0.1, variation = listOf(Point(3, 3), null, Point(4, 4)))
        val state = AnalysisUiState(
            record = com.baduklens.core.game.GameRecord.startingFrom(Position.empty(19).copy(toPlay = Stone.WHITE)),
            search = SearchState.Finished(result(Stone.WHITE, line), maxVisits = 30),
            previewed = 0,
        )

        val marks = BoardMarks.of(state)

        assertTrue(marks.suggestions.isEmpty())
        assertEquals(listOf(1, 3), marks.variation.map { it.number })
        assertEquals(listOf(Stone.WHITE, Stone.WHITE), marks.variation.map { it.stone })
    }
}

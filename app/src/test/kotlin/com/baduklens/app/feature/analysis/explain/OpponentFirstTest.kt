package com.baduklens.app.feature.analysis.explain

import com.baduklens.app.feature.analysis.AnalysisUiState
import com.baduklens.app.feature.analysis.EditTool
import com.baduklens.app.feature.analysis.SearchState
import com.baduklens.core.analysis.AnalysisResult
import com.baduklens.core.analysis.MoveSuggestion
import com.baduklens.core.game.GameRecord
import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone
import com.baduklens.engine.EngineModel
import com.baduklens.engine.EngineState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpponentFirstTest {

    // Black to play. A1 would be suicide for White (Black stones at A2 and B1).
    private val position = position(Stone.BLACK, ".....", ".W...", ".....", "B....", ".B...")
    private val ready = EngineState.Ready(EngineModel("m", "M", "", "m.bin.gz", sizeBytes = 1, recommendedVisits = 100), "1.0")

    private fun suggestion(move: Point?, order: Int) =
        MoveSuggestion(move, order, visits = 10, blackWinrate = 0.5, blackScoreLead = 0.0, prior = 0.1, variation = listOf(move))

    private val result = AnalysisResult(
        5, Stone.BLACK, listOf(suggestion(Point(2, 2), 0), suggestion(null, 1)), 0.5, 0.0, visits = 20, ownership = null, isFinal = true,
    )

    private fun state(
        search: SearchState = SearchState.Finished(result, maxVisits = 2000),
        previewed: Int? = 0,
        engine: EngineState = ready,
        editTool: EditTool? = null,
    ) = AnalysisUiState(GameRecord.startingFrom(position), engine = engine, search = search, editTool = editTool, previewed = previewed)

    @Test
    fun `the same stones are searched with the opponent to move, near the explained move`() {
        val key = OpponentFirst.keyFor(state())!!

        assertEquals(position.board, key.record.current.board)
        assertEquals(Stone.WHITE, key.record.current.toPlay)
        assertTrue(key.active && key.withOwnership)
        assertEquals("not more playouts than a comparison needs", 600, key.maxVisits)

        val allowed = key.firstMoveAmong!!
        assertTrue("the explained point itself", Point(2, 2) in allowed)
        assertTrue("passing is allowed, so that a bad move is never forced", null in allowed)
        assertFalse("occupied", Point(1, 1) in allowed)
        assertFalse("suicide for White", Point(0, 4) in allowed)
        assertEquals("25 points, 3 stones, 1 suicide, and the pass", 25 - 3 - 1 + 1, allowed.size)
    }

    @Test
    fun `the same question gives the same key, so the search is not started twice`() {
        assertEquals(OpponentFirst.keyFor(state()), OpponentFirst.keyFor(state()))
    }

    @Test
    fun `nothing is searched unless a move on the board is being explained and the main search is done`() {
        assertNull("no move chosen", OpponentFirst.keyFor(state(previewed = null)))
        assertNull("a pass", OpponentFirst.keyFor(state(previewed = 1)))
        assertNull("still searching", OpponentFirst.keyFor(state(search = SearchState.Running(result, maxVisits = 100))))
        assertNull("editing", OpponentFirst.keyFor(state(editTool = EditTool.BLACK)))
        assertNull("engine stopped", OpponentFirst.keyFor(state(engine = EngineState.Stopped)))
    }
}

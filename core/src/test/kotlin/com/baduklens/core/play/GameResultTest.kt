package com.baduklens.core.play

import com.baduklens.core.model.Stone
import org.junit.Assert.assertEquals
import org.junit.Test

class GameResultTest {

    @Test
    fun `the count is the real score nearest to the engine's number`() {
        // With a komi of 6.5 a game ends by 0.5, 1.5, 2.5 ... points.
        assertEquals(GameResult(Stone.BLACK, 3.5), GameResult.counted(blackLead = 3.2, komi = 6.5))
        assertEquals(GameResult(Stone.WHITE, 3.5), GameResult.counted(blackLead = -3.2, komi = 6.5))
        assertEquals(GameResult(Stone.BLACK, 0.5), GameResult.counted(blackLead = 0.1, komi = 0.5))
        assertEquals(GameResult(Stone.WHITE, 0.5), GameResult.counted(blackLead = -0.4, komi = 0.5))
    }

    @Test
    fun `a whole komi allows a draw`() {
        assertEquals(GameResult(winner = null, margin = 0.0), GameResult.counted(blackLead = 0.2, komi = 7.0))
        assertEquals(GameResult(Stone.BLACK, 1.0), GameResult.counted(blackLead = 0.8, komi = 7.0))
        assertEquals(GameResult(Stone.WHITE, 2.0), GameResult.counted(blackLead = -1.6, komi = 7.0))
    }
}

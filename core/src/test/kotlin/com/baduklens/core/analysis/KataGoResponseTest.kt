package com.baduklens.core.analysis

import com.baduklens.core.model.Point
import com.baduklens.core.model.Position
import com.baduklens.core.model.Stone
import com.baduklens.core.resourceLines
import com.baduklens.core.resourceText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reads answers that were recorded from the real engine (see src/test/resources/katago). */
class KataGoResponseTest {

    private val on19 = AnalysisRequest(Position.empty(19).copy(toPlay = Stone.WHITE))
    private val on9 = AnalysisRequest(Position.empty(9))

    private fun read(line: String, vararg requests: Pair<String, AnalysisRequest>): KataGoMessage =
        KataGoProtocol.parseResponse(line) { id -> requests.toMap()[id] }

    private val final19: AnalysisResult by lazy {
        val message = read(resourceText("/katago/response_19x19_final.json").trim(), "q1" to on19)
        (message as KataGoMessage.Analysis).result!!
    }

    @Test
    fun `the numbers of a finished search are read`() {
        assertEquals(19, final19.boardSize)
        assertEquals(Stone.WHITE, final19.toPlay)
        assertEquals(103, final19.visits)
        assertEquals(0.497636036, final19.blackWinrate, 1e-9)
        assertEquals(-0.101257248, final19.blackScoreLead, 1e-9)
        assertTrue(final19.isFinal)
    }

    @Test
    fun `the candidate moves are read best first`() {
        val best = final19.best!!

        assertEquals("D17", Point(3, 2), best.move)
        assertEquals(0, best.order)
        assertEquals(29, best.visits)
        assertEquals(0.495148304, best.blackWinrate, 1e-9)
        assertEquals(-0.143471254, best.blackScoreLead, 1e-9)
        assertEquals(0.306311518, best.prior, 1e-9)
        assertEquals("D17 R6 C14 C3 C4 D3", listOf(Point(3, 2), Point(16, 13), Point(2, 5), Point(2, 16), Point(2, 15), Point(3, 16)), best.variation)
        assertEquals(final19.suggestions.indices.toList(), final19.suggestions.map { it.order })
    }

    @Test
    fun `ownership has one value per point and is positive for Black`() {
        val ownership = final19.ownership!!

        assertEquals(19 * 19, ownership.size)
        // Black has stones at Q16 (top right) and Q3 (bottom right), White at D4 (bottom left).
        assertTrue("the corner next to Black's stone at Q3 leans to Black", ownership[18 * 19 + 18] > 0.2f)
        assertTrue("the corner next to White's stone at D4 leans to White", ownership[18 * 19] < 0f)
    }

    @Test
    fun `every line of a recorded session is understood`() {
        val messages = resourceLines("/katago/session_responses.jsonl").map { read(it, "q2" to on9, "q3" to on19) }

        assertFalse(messages.any { it is KataGoMessage.Unknown })
        assertEquals(KataGoMessage.Version("v1", "1.18.2", "<omitted>"), messages.first())
        assertEquals(2, messages.count { it is KataGoMessage.Warning })
        assertEquals(
            KataGoMessage.Error("bad1", "rules", "Could not parse rules: nonsense"),
            messages.first { it is KataGoMessage.Error },
        )
        assertEquals(
            listOf(KataGoMessage.ActionDone("t1", "terminate"), KataGoMessage.ActionDone("c1", "clear_cache")),
            messages.filterIsInstance<KataGoMessage.ActionDone>(),
        )
        assertEquals("a search stopped before it started has no result", KataGoMessage.Analysis("q3", null), messages.first { it.id == "q3" && it is KataGoMessage.Analysis })
    }

    @Test
    fun `progress reports are followed by exactly one final result`() {
        val results = resourceLines("/katago/session_responses.jsonl")
            .map { read(it, "q2" to on9) }
            .filterIsInstance<KataGoMessage.Analysis>()
            .filter { it.id == "q2" }
            .map { it.result!! }

        assertTrue(results.size > 2)
        assertTrue(results.dropLast(1).none { it.isFinal })
        assertTrue(results.last().isFinal)
        assertEquals("D4 on a 9x9 board", Point(3, 5), results.last().best!!.move)
        assertEquals(9 * 9, results.last().ownership!!.size)
        assertEquals(results.map { it.visits }.sorted(), results.map { it.visits })
    }

    @Test
    fun `lines that cannot be used become Unknown instead of failing`() {
        val analysis = resourceText("/katago/response_19x19_final.json").trim()

        assertTrue(read("not json at all") is KataGoMessage.Unknown)
        assertTrue(read("[1, 2, 3]") is KataGoMessage.Unknown)
        assertTrue(read("{\"hello\": 1}") is KataGoMessage.Unknown)
        assertTrue("an answer to a request nobody sent", read(analysis) is KataGoMessage.Unknown)
        assertNull(read("not json").id)
        // The answer names points of a 19x19 board; on a 9x9 board those moves are dropped, not fatal.
        val onSmallBoard = (read(analysis, "q1" to on9) as KataGoMessage.Analysis).result!!
        assertTrue(onSmallBoard.suggestions.size < final19.suggestions.size)
        assertNull("361 values do not fit 81 points", onSmallBoard.ownership)
    }

    @Test
    fun `a move can carry its own territory forecast`() {
        val values = List(9) { if (it == 4) "-0.5" else "0.25" }.joinToString(",")
        fun answer(ownership: String) = """{"id":"q1","isDuringSearch":false,"moveInfos":[{"move":"B2","order":0,"visits":5,""" +
            """"winrate":0.5,"scoreLead":1.0,"prior":0.1,"pv":["B2"]$ownership}],"rootInfo":{"winrate":0.5,"scoreLead":1.0,"visits":5}}"""
        val on3 = AnalysisRequest(Position.empty(3))
        fun bestOf(line: String) = (read(line, "q1" to on3) as KataGoMessage.Analysis).result!!.best!!

        assertEquals(-0.5f, bestOf(answer(""","ownership":[$values]""")).ownership!![4])
        assertNull("not asked for", bestOf(answer("")).ownership)
        assertNull("for another board size", bestOf(answer(""","ownership":[0.1,0.2]""")).ownership)
    }

    @Test
    fun `a general error has no id`() {
        assertEquals(KataGoMessage.Error(null, null, "boom"), read("""{"error":"boom"}"""))
    }
}

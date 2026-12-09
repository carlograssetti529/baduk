package com.baduklens.core.analysis

import com.baduklens.core.model.GameSettings
import com.baduklens.core.model.Point
import com.baduklens.core.model.Position
import com.baduklens.core.model.RuleSet
import com.baduklens.core.model.Stone
import com.baduklens.core.positionOf
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class KataGoRequestTest {

    private fun parsed(line: String): JsonObject {
        assertFalse("a request must be a single line", '\n' in line)
        return Json.parseToJsonElement(line).jsonObject
    }

    private val position = positionOf(Stone.WHITE, "B..", "...", "..W")

    @Test
    fun `a position without history is sent as stones`() {
        val request = AnalysisRequest(position, GameSettings(RuleSet.CHINESE, 7.5), maxVisits = 123)

        val json = parsed(KataGoProtocol.analyzeRequest("q7", request))

        assertEquals(
            """{"id":"q7","initialStones":[["B","A3"],["W","C1"]],"moves":[],"initialPlayer":"W",""" +
                """"rules":"chinese","komi":7.5,"boardXSize":3,"boardYSize":3,"maxVisits":123,""" +
                """"includeOwnership":true,"analysisPVLen":14,"reportDuringSearchEvery":0.5}""",
            json.toString(),
        )
    }

    @Test
    fun `a position with history is sent as starting stones and moves`() {
        val start = positionOf(Stone.WHITE, "B..", "...", "...")
        val history = PositionHistory(start, listOf(Point(2, 2), null, Point(1, 1)))
        val request = AnalysisRequest(position, history = history)

        val json = parsed(KataGoProtocol.analyzeRequest("q1", request))

        assertEquals("""[["B","A3"]]""", json["initialStones"].toString())
        assertEquals("""[["W","C1"],["B","pass"],["W","B2"]]""", json["moves"].toString())
        assertEquals("\"W\"", json["initialPlayer"].toString())
    }

    @Test
    fun `progress reports are only asked for when wanted`() {
        val request = AnalysisRequest(Position.empty(9), reportEverySeconds = 0.0, includeOwnership = false)

        val json = parsed(KataGoProtocol.analyzeRequest("q1", request))

        assertFalse("reportDuringSearchEvery" in json)
        assertEquals("false", json["includeOwnership"].toString())
    }

    @Test
    fun `the first move can be limited to some points and a pass`() {
        val request = AnalysisRequest(position, firstMoveAmong = listOf(Point(1, 1), Point(2, 0), null))

        val json = parsed(KataGoProtocol.analyzeRequest("q1", request))

        assertEquals("""[{"player":"W","moves":["B2","C3","pass"],"untilDepth":1}]""", json["allowMoves"].toString())
    }

    @Test
    fun `no limit and no territory per move unless asked for`() {
        val plain = parsed(KataGoProtocol.analyzeRequest("q1", AnalysisRequest(position, firstMoveAmong = emptyList())))
        val detailed = parsed(KataGoProtocol.analyzeRequest("q1", AnalysisRequest(position, includeMoveOwnership = true)))

        assertFalse("allowMoves" in plain)
        assertFalse("includeMovesOwnership" in plain)
        assertEquals("true", detailed["includeMovesOwnership"].toString())
    }

    @Test
    fun `values the engine would refuse are brought into range`() {
        val request = AnalysisRequest(
            Position.empty(9),
            GameSettings(RuleSet.KOREAN, komi = 6.7),
            maxVisits = 0,
            maxVariationLength = 1,
        )
        val json = parsed(KataGoProtocol.analyzeRequest("q1", request))

        assertEquals("6.5", json["komi"].toString())
        assertEquals("1", json["maxVisits"].toString())
        assertEquals("1", json["analysisPVLen"].toString())
    }

    @Test
    fun `the short requests`() {
        assertEquals("""{"id":"t1","action":"terminate","terminateId":"q3"}""", KataGoProtocol.terminateRequest("t1", "q3"))
        assertEquals("""{"id":"v1","action":"query_version"}""", KataGoProtocol.versionRequest("v1"))
        assertEquals("""{"id":"c1","action":"clear_cache"}""", KataGoProtocol.clearCacheRequest("c1"))
    }
}

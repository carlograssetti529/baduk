package com.baduklens.engine.internal

import com.baduklens.core.analysis.AnalysisRequest
import com.baduklens.core.analysis.AnalysisResult
import com.baduklens.core.model.Position
import com.baduklens.core.model.Stone
import com.baduklens.engine.EngineException
import com.baduklens.engine.EngineFailure
import kotlinx.coroutines.channels.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class QueryRegistryTest {

    private val request = AnalysisRequest(Position.empty(9))
    private val registry = QueryRegistry()

    private fun result(visits: Int, isFinal: Boolean) =
        AnalysisResult(9, Stone.BLACK, emptyList(), 0.5, 0.0, visits, ownership = null, isFinal = isFinal)

    @Test
    fun `every search gets its own id and remembers its request`() {
        val first = registry.open(request)
        val second = registry.open(request)

        assertEquals("q1", first.id)
        assertEquals("q2", second.id)
        assertSame(request, registry.requestOf("q1"))
        assertNull(registry.requestOf("q99"))
    }

    @Test
    fun `a slow reader gets the newest report and then the end`() = runBlocking {
        val query = registry.open(request)

        registry.deliver(query.id, result(10, isFinal = false))
        registry.deliver(query.id, result(20, isFinal = false))
        registry.deliver(query.id, result(30, isFinal = true))

        assertEquals(listOf(30), query.results.toList().map { it.visits })
        assertNull("a finished search is forgotten", registry.requestOf(query.id))
    }

    @Test
    fun `a search that was stopped without a result just ends`() = runBlocking {
        val query = registry.open(request)

        registry.deliver(query.id, null)

        assertTrue(query.results.toList().isEmpty())
    }

    @Test
    fun `an abandoned search stays known until the engine's last answer`() {
        val query = registry.open(request)

        assertTrue("still running: the engine must be told to stop", registry.abandon(query.id))
        assertSame(request, registry.requestOf(query.id))
        registry.deliver(query.id, result(5, isFinal = true))

        assertNull(registry.requestOf(query.id))
        assertFalse("already over: nothing to stop", registry.abandon(query.id))
    }

    @Test
    fun `a rejected search fails for its reader`() {
        val query = registry.open(request)
        val error = EngineException(EngineFailure.REQUEST, "bad request")

        registry.fail(query.id, error)

        val thrown = assertThrows(EngineException::class.java) { runBlocking { query.results.toList() } }
        assertEquals(EngineFailure.REQUEST, thrown.failure)
        assertEquals("bad request", thrown.detail)
    }

    @Test
    fun `when the engine stops every search fails and no new one can start`() {
        val query = registry.open(request)

        registry.failAll(EngineException(EngineFailure.STOPPED))

        assertThrows(EngineException::class.java) { runBlocking { query.results.toList() } }
        assertThrows(EngineException::class.java) { registry.open(request) }
    }
}

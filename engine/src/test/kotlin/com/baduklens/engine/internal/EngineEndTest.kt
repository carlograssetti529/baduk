package com.baduklens.engine.internal

import com.baduklens.engine.EngineException
import com.baduklens.engine.EngineFailure
import com.baduklens.engine.EngineOptions
import com.baduklens.engine.EngineState
import com.baduklens.engine.internal.FakeNative.Asked
import kotlin.concurrent.thread
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.collect
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** What a search gets when the engine is not there, ends, or is too small for its board. */
class EngineEndTest {

    private val fixture = EngineFixture()
    private val engine = fixture.engine
    private val native = fixture.native
    private val model = fixture.model

    @After
    fun cleanUp() = fixture.close()

    @Test
    fun `a search without an engine fails at once and starts none`() = fixture.test {
        assertEquals(EngineFailure.NOT_RUNNING, fixture.failureOf(9).failure)
        assertEquals(emptyList<Int>(), native.starts)
    }

    @Test
    fun `stopping the engine ends a running search, which is not asked again`() = fixture.test {
        engine.start(model)
        native.answersAtOnce = false
        val running = async { fixture.failureOf(19) }
        fixture.until("the search is with the engine") { native.asked.size == 1 }

        engine.stop()

        assertEquals(EngineFailure.STOPPED, running.await().failure)
        assertEquals(EngineState.Stopped, engine.state.value)
        assertEquals(1, native.asked.size)
        assertEquals(listOf(19), native.starts)
    }

    @Test
    fun `an engine that ends by itself fails the search and is not started again behind anybody's back`() = fixture.test {
        engine.start(model)
        native.answersAtOnce = false
        val running = async { fixture.failureOf(19) }
        fixture.until("the search is with the engine") { native.asked.size == 1 }

        native.crash("out of memory")

        val failure = running.await()
        assertEquals(EngineFailure.STOPPED, failure.failure)
        assertEquals("out of memory", failure.detail)
        assertEquals(EngineState.Failed(EngineFailure.STOPPED, "out of memory"), engine.state.value)
        assertEquals(listOf(19), native.starts)

        val next = fixture.failureOf(9)
        assertEquals("the next search is told the same", EngineFailure.STOPPED, next.failure)
        assertEquals(listOf(19), native.starts)
    }

    @Test
    fun `a larger board than a run was started for never reaches KataGo`() = fixture.test {
        val session = EngineSession(native, LogBuffer(), boardSize = 9) { _, _ -> }

        val failure = try {
            session.analyze(fixture.request(13)).collect()
            throw AssertionError("the search was accepted")
        } catch (e: EngineException) {
            e
        }

        assertEquals(EngineFailure.REQUEST, failure.failure)
        assertEquals(emptyList<Asked>(), native.asked)
    }

    @Test
    fun `nothing of a run that was told to end goes to KataGo`() = fixture.test {
        val session = EngineSession(native, LogBuffer(), boardSize = 9) { _, _ -> }
        session.start(EngineConfigFile.write(fixture.directory, EngineOptions(), boardSize = 9), fixture.directory)
        session.awaitReady()
        native.stopsAtOnce = false
        val stopping = thread(isDaemon = true) { session.stopAndWait() }
        fixture.until("the run was told to end") { native.stopRequested }
        val linesBefore = native.received.size

        // KataGo is still there - and after it another run would be: a line sent now could reach that one.
        val failure = try {
            session.analyze(fixture.request(9)).collect()
            throw AssertionError("the search was accepted")
        } catch (e: EngineException) {
            e
        }

        assertEquals(EngineFailure.NOT_RUNNING, failure.failure)
        assertEquals(emptyList<Asked>(), native.asked)
        assertEquals("not the search and not the message that stops it", linesBefore, native.received.size)
        assertTrue(native.isRunning())
        native.finishStopping()
        stopping.join()
    }
}

package com.baduklens.engine.internal

import com.baduklens.engine.EngineFailure
import com.baduklens.engine.EngineState
import com.baduklens.engine.internal.FakeNative.Asked
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The engine starts KataGo again when a search needs another board size (see [BoardFit]). */
class BoardChangeTest {

    private val fixture = EngineFixture()
    private val engine = fixture.engine
    private val native = fixture.native
    private val model = fixture.model

    @After
    fun cleanUp() = fixture.close()

    @Test
    fun `the first start of all is made for the largest board`() = fixture.test {
        engine.start(model)

        assertTrue(engine.state.value is EngineState.Ready)
        assertEquals(listOf(19), native.starts)
    }

    @Test
    fun `a search on a smaller board starts the engine again for it`() = fixture.test {
        engine.start(model)

        assertTrue(fixture.search(9).isFinal)

        assertEquals(listOf(19, 9), native.starts)
        assertEquals("the search went to the new engine only", listOf(Asked(run = 2, id = "q1", boardSize = 9)), native.asked)
    }

    @Test
    fun `a search on a board the engine already runs for starts nothing`() = fixture.test {
        engine.start(model)

        fixture.search(9)
        fixture.search(9)
        fixture.search(7)

        assertEquals(listOf(19, 9), native.starts)
        assertEquals(3, native.asked.size)
    }

    @Test
    fun `a search on a larger board starts the engine again for it`() = fixture.test {
        engine.start(model)

        fixture.search(9)
        fixture.search(13)
        fixture.search(19)

        assertEquals(listOf(19, 9, 13, 19), native.starts)
        assertEquals(emptyList<Asked>(), native.tooLarge)
    }

    @Test
    fun `nobody outside sees the engine start again`() = fixture.test {
        engine.start(model)
        val ready = engine.state.value
        val seen = CopyOnWriteArrayList<EngineState>()
        val watcher = launch { engine.state.collect { seen += it } }
        fixture.until("the watcher sees the engine") { seen.isNotEmpty() }

        native.loadsAtOnce = false
        val search = async { fixture.search(9) }
        fixture.until("the engine is being started again") { native.starts.size == 2 }
        delay(200)
        assertEquals("in the middle of the change the state is still Ready", listOf(ready), seen.toList())

        native.loadsAtOnce = true
        native.finishLoading()
        assertTrue(search.await().isFinal)
        delay(100)
        watcher.cancel()

        assertTrue(ready is EngineState.Ready)
        assertEquals("Ready and nothing else", listOf(ready), seen.toList())
    }

    @Test
    fun `a search that is running when a larger board comes is asked again on the new engine`() = fixture.test {
        engine.start(model)
        fixture.search(9)
        native.answersAtOnce = false
        val small = async { fixture.search(9) }
        fixture.until("the small search is with the engine") { native.asked.size == 2 }

        val large = async { fixture.search(19) }
        fixture.until("both searches are with the new engine") { native.asked.count { it.run == 3 } == 2 }
        native.answerAll()

        assertTrue(small.await().isFinal)
        assertTrue(large.await().isFinal)
        assertEquals(listOf(19, 9, 19), native.starts)
        assertEquals(setOf(9, 19), native.asked.filter { it.run == 3 }.map { it.boardSize }.toSet())
        assertEquals(emptyList<Asked>(), native.tooLarge)
    }

    @Test
    fun `a smaller board does not take the engine away from a running search`() = fixture.test {
        engine.start(model)
        native.answersAtOnce = false
        val large = async { fixture.search(19) }
        fixture.until("the large search is with the engine") { native.asked.size == 1 }

        val small = async { fixture.search(9) }
        fixture.until("the small search is with the same engine") { native.asked.size == 2 }
        native.answerAll()
        large.await()
        small.await()

        assertEquals("no new start", listOf(19), native.starts)

        native.answersAtOnce = true
        fixture.search(9)

        assertEquals("alone, the small board gets its own size", listOf(19, 9), native.starts)
    }

    @Test
    fun `a caller that goes away in the middle of the change leaves a running engine`() = fixture.test {
        engine.start(model)
        native.loadsAtOnce = false
        val gone = launch { fixture.search(9) }
        fixture.until("the engine is being started again") { native.starts.size == 2 }

        gone.cancel()
        delay(50)
        native.loadsAtOnce = true
        native.finishLoading()
        gone.join()

        assertTrue(engine.state.value is EngineState.Ready)
        assertEquals("the search of the one who left was not sent", emptyList<Asked>(), native.asked)
        assertTrue(fixture.search(9).isFinal)
        assertEquals(listOf(19, 9), native.starts)
    }

    @Test
    fun `an engine that does not come up for the new board fails the search and says why`() = fixture.test {
        engine.start(model)
        native.nextStartFails = "Could not read the network"

        val failure = fixture.failureOf(9)

        assertEquals(EngineFailure.START, failure.failure)
        assertEquals("Could not read the network", failure.detail)
        assertEquals(EngineState.Failed(EngineFailure.START, "Could not read the network"), engine.state.value)

        engine.start(model)
        assertTrue("it can be started again", fixture.search(9).isFinal)
    }

    @Test
    fun `the next start is made for the board of the last one`() = fixture.test {
        engine.start(model)
        fixture.search(9)

        engine.stop()
        engine.start(model)
        assertEquals(listOf(19, 9, 9), native.starts)

        // The app is closed and opened again: a new engine on the same files.
        engine.stop()
        val later = fixture.newEngine()
        later.start(model)
        assertEquals(listOf(19, 9, 9, 9), native.starts)
        assertTrue(fixture.search(13, on = later).isFinal)
        assertEquals(listOf(19, 9, 9, 9, 13), native.starts)
        later.stop()
    }

    @Test
    fun `whatever comes at the same time, no board reaches an engine that is too small for it`() = fixture.test {
        engine.start(model)
        val boards = listOf(9, 19, 13, 9, 19, 5, 13, 19, 9, 13, 17, 9)

        repeat(15) { boards.map { lines -> async { fixture.search(lines) } }.awaitAll().forEach { assertTrue(it.isFinal) } }

        assertEquals(emptyList<Asked>(), native.tooLarge)
        assertTrue(engine.state.value is EngineState.Ready)
    }
}

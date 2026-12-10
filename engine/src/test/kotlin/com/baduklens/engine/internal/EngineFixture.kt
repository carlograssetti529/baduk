package com.baduklens.engine.internal

import com.baduklens.core.analysis.AnalysisRequest
import com.baduklens.core.analysis.AnalysisResult
import com.baduklens.core.model.Position
import com.baduklens.engine.EngineException
import com.baduklens.engine.EngineModel
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.fail

/**
 * The real [KataGoEngine] on a scripted KataGo ([FakeNative]), for tests of how the engine is
 * started, stopped and started again. Everything runs on real threads, as in the app.
 */
internal class EngineFixture {

    val directory: File = Files.createTempDirectory("engine-test").toFile()
    val native = FakeNative()
    val model = EngineModel("test", "Test", "A network for tests.", "test.bin.gz", sizeBytes = 1, recommendedVisits = 10)

    private val networks = object : NetworkFiles {
        override fun isInstalled(model: EngineModel) = true
        override fun install(model: EngineModel) = File(directory, model.fileName)
    }

    val engine = newEngine()

    /** Another engine on the same files, as after the app was closed and opened again. */
    fun newEngine() = KataGoEngine(directory, listOf(model), networks) { native }

    fun request(lines: Int) = AnalysisRequest(Position.empty(lines))

    /** Runs a search on an empty board of [lines] lines to its end and returns the last result. */
    suspend fun search(lines: Int, on: KataGoEngine = engine): AnalysisResult = on.analyze(request(lines)).last()

    /** The same, for a search that is expected to fail. */
    suspend fun failureOf(lines: Int): EngineException =
        try {
            search(lines)
            throw AssertionError("the search on $lines lines did not fail")
        } catch (e: EngineException) {
            e
        }

    /** Waits until [condition] holds; fails the test if it never does. */
    suspend fun until(what: String, condition: () -> Boolean) {
        withTimeoutOrNull(5_000) { while (!condition()) delay(5) } ?: fail("never happened: $what")
    }

    /**
     * Runs a test on several threads. A test that fails or takes too long lets the scripted KataGo
     * answer everything first, so that it ends with its failure instead of waiting for ever.
     */
    fun test(block: suspend CoroutineScope.() -> Unit) = runBlocking(Dispatchers.Default) {
        withTimeout(30_000) {
            try {
                block()
            } finally {
                native.letGo()
            }
        }
    }

    fun close() {
        native.letGo()
        runBlocking { engine.stop() }
        directory.deleteRecursively()
    }
}

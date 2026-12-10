package com.baduklens.app.feature.play

import com.baduklens.app.data.EngineController
import com.baduklens.app.data.FakeSettings
import com.baduklens.app.data.GameStore
import com.baduklens.app.data.play.FakeMistakeBook
import com.baduklens.app.data.play.MemoryGameStore
import com.baduklens.core.model.Point
import com.baduklens.core.notation.GtpCoordinates
import com.baduklens.core.play.TeachingGame
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent

/**
 * The play screen without a device: the view model with a phone's memory and an engine that
 * answers from a book. The tests drive the view model as the screen drives it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class PlayDriver(val games: MemoryGameStore = MemoryGameStore()) {
    val dispatcher = UnconfinedTestDispatcher()
    val engine = FakeEngine()
    val book = FakeMistakeBook()
    val settings = FakeSettings()

    /** The board of the analysis screen. Its file is never touched: the store's own work is switched off. */
    val analysisBoard = GameStore(File("unused"), CoroutineScope(Job().apply { cancel() }))

    /** The time a new game gets as its name. */
    var clock = 1_000L

    val game: TeachingGame
        get() = checkNotNull(games.game) { "there is no game" }

    /** Opens the screen: the view model, watched as the screen watches it. */
    fun open(scope: TestScope): PlayViewModel {
        val controller = EngineController(engine, settings, scope.backgroundScope)
        val model = PlayViewModel(engine, controller, settings, games, book, analysisBoard, now = { clock })
        scope.backgroundScope.launch(dispatcher) { model.state.collect {} }
        return model
    }

    companion object {
        /** How long the engine takes for a move: it never answers faster than this. */
        const val REPLY_MS = 600L

        fun at(name: String, size: Int = 9): Point = GtpCoordinates.parse(name, size)!!

        /** Lets [ms] milliseconds pass, with everything that happens in them. */
        fun TestScope.wait(ms: Long) {
            advanceTimeBy(ms)
            runCurrent()
        }
    }
}

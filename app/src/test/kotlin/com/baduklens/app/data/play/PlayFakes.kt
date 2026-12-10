package com.baduklens.app.data.play

import com.baduklens.core.model.Board
import com.baduklens.core.model.Point
import com.baduklens.core.model.Position
import com.baduklens.core.model.Stone
import com.baduklens.core.play.Mistake
import com.baduklens.core.play.TeachingGame
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** The saved game for tests: it lives as long as the test. [loaded] = `false` is a phone that has not answered yet. */
internal class MemoryGameStore(game: TeachingGame? = null, loaded: Boolean = true) : TeachingGameStore {
    override val saved = MutableStateFlow(if (loaded) SavedGame(game) else null)

    val game: TeachingGame?
        get() = saved.value?.game

    override fun set(game: TeachingGame?) {
        saved.value = SavedGame(game)
    }

    override fun update(change: (TeachingGame) -> TeachingGame) {
        saved.update { now -> now?.game?.let { SavedGame(change(it)) } ?: now }
    }
}

/** The book of mistakes for tests: it changes as the real one does. */
internal class FakeMistakeBook(start: List<Mistake> = emptyList()) : MistakeBook {
    val now = MutableStateFlow(start)
    override val mistakes: Flow<List<Mistake>> = now

    override suspend fun add(found: List<Mistake>) = now.update { MistakeLines.with(it, found) }
}

/** Mistakes for tests. */
internal object Mistakes {

    /**
     * A mistake on a small board: Black is to move and should take the white stone at E5, which
     * has one liberty left (E4). In the game Black played A9.
     */
    fun capture(gameId: Long = 1_000L, moveNumber: Int = 7, lost: Double = 6.0): Mistake {
        val rows = listOf(
            ".........",
            ".........",
            ".........",
            "....B....",
            "...BWB...",
            ".........",
            ".........",
            ".........",
            ".........",
        )
        return Mistake(
            gameId = gameId,
            moveNumber = moveNumber,
            position = Position(Board.fromRows(rows), Stone.BLACK),
            lastMove = Point(4, 4),
            played = Point(0, 0),
            lost = lost,
            better = listOf(Point(4, 5)),
        )
    }
}

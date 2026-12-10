package com.baduklens.app.feature.play

import com.baduklens.core.game.GameRecord
import com.baduklens.core.play.GameEnding
import com.baduklens.core.play.GameSetup
import com.baduklens.core.play.TeachingGame
import com.baduklens.engine.EngineFailure

/**
 * Everything that decides what the engine has to do for the game. A new value means new work:
 * the search that is running is stopped, and the next one starts.
 */
internal data class Work(
    /** The game's name: [TeachingGame.id]. */
    val id: Long,
    val setup: GameSetup,
    val record: GameRecord,
    val ending: GameEnding?,
    /** Playouts for one search. */
    val visits: Int,
    /** Counts the learner's "try again" after a search failed. */
    val attempt: Int = 0,
) {
    val engineToMove: Boolean
        get() = ending == null && record.current.toPlay != setup.learner

    /** This work is about [game] as it is now. */
    fun fits(game: TeachingGame): Boolean = game.id == id && game.record == record && game.ending == ending
}

/** How long the engine thinks in a game. */
internal object GameSearch {

    /**
     * The playouts of one search in a game, for a phone that analyses a position with [usual]
     * playouts. A game needs a search for every move of both sides, and the learner waits for
     * the engine's answer - so a search gets a third of what an analysis gets.
     */
    fun visits(usual: Int): Int = (usual / PART).coerceIn(FEWEST, MOST)

    private const val PART = 3
    private const val FEWEST = 16
    private const val MOST = 300
}

/** What the engine is doing for the game, as far as the screen shows it. [GameThinker] reports it. */
internal sealed interface Thinking {

    /** Nothing to show. (On the learner's turn the engine thinks ahead, quietly.) */
    data object Quiet : Thinking

    /** The engine chooses its move; [progress] goes from 0 to 1. */
    data class Moving(val progress: Float) : Thinking

    /**
     * The game is over: the engine counts it and looks through the learner's moves.
     * [territory] is who owns each point of the final board (see `AnalysisResult.ownership`), once it is counted.
     */
    data class Reviewing(val territory: List<Float>? = null) : Thinking

    /** The review is made. */
    data class Reviewed(val territory: List<Float>? = null) : Thinking

    /** A search ended without an answer. [failure] says why, if the engine said so; [detail] is its own technical text. */
    data class Failed(val failure: EngineFailure?, val detail: String = "") : Thinking
}

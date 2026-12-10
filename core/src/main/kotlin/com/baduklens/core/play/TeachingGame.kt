package com.baduklens.core.play

import com.baduklens.core.game.GameRecord
import com.baduklens.core.model.Point
import com.baduklens.core.model.Position
import com.baduklens.core.model.Stone

/**
 * A game the learner plays against the engine, from the first move to the end.
 * Immutable - every action returns the next state.
 *
 * The positions of the game are numbered by the moves played before them: position 0 is the
 * start, position 1 the board after the first move ... What the engine thinks of them is kept in
 * [judgements] under these numbers; the review of the game is made from it (see [GameReview]).
 */
data class TeachingGame(
    /** When the game was started, in milliseconds since 1970. It names the game. */
    val id: Long,
    val setup: GameSetup,
    val record: GameRecord = GameRecord.startingFrom(setup.start()),
    /** `null` while the game is played. */
    val ending: GameEnding? = null,
    val judgements: Map<Int, Judgement> = emptyMap(),
    /** What the review found when it tried the engine's own move in a position, under the position's number (see [Check]). */
    val checks: Map<Int, Check> = emptyMap(),
) {
    val learner: Stone
        get() = setup.learner

    val isOver: Boolean
        get() = ending != null

    val toPlay: Stone
        get() = record.current.toPlay

    val learnerToMove: Boolean
        get() = !isOver && toPlay == learner

    val engineToMove: Boolean
        get() = !isOver && toPlay != learner

    /** The engine has just passed, and the game goes on: the learner may pass too, to end it. */
    val enginePassed: Boolean
        get() = learnerToMove && record.moves.isNotEmpty() && record.moves.last() == null

    /** Who played move number [index], counted from 0. The players take turns from the start. */
    fun moverOf(index: Int): Stone = if (index % 2 == 0) record.start.toPlay else record.start.toPlay.opponent

    /** The side to move plays a stone. `null` if the rules do not allow it, or the game is over. */
    fun play(point: Point): TeachingGame? = if (isOver) null else record.play(point)?.let { copy(record = it) }

    /** The side to move passes. A pass that answers a pass ends the game. */
    fun pass(): TeachingGame {
        if (isOver) return this
        val answersPass = record.moves.isNotEmpty() && record.moves.last() == null
        return copy(record = record.pass(), ending = if (answersPass) GameEnding.Counted else null)
    }

    fun resign(by: Stone): TeachingGame = if (isOver) this else copy(ending = GameEnding.Resigned(by))

    /** The learner has made a move that can be taken back. */
    val canUndo: Boolean
        get() = !isOver && lastLearnerMove() != null

    /**
     * Takes back the learner's last move - and the engine's answer to it, if there is one already.
     * The learner is to move again.
     */
    fun undo(): TeachingGame {
        if (isOver) return this
        val at = lastLearnerMove() ?: return this
        return copy(record = recordAt(at), judgements = judgements.filterKeys { it <= at })
    }

    private fun lastLearnerMove(): Int? = record.moves.indices.lastOrNull { moverOf(it) == learner }

    /** The game as it was at position [index]. */
    fun recordAt(index: Int): GameRecord = GameRecord.replay(record.start, record.moves.take(index))

    /** Every position of the game, from the start to the one on the board now. */
    fun positions(): List<Position> {
        var now = GameRecord.startingFrom(record.start)
        return listOf(now.current) + record.moves.map { move ->
            now = if (move == null) now.pass() else checkNotNull(now.play(move))
            now.current
        }
    }

    /**
     * Remembers what the engine thinks of the position at the end of [at]. Nothing happens if this
     * game did not pass through that position (the move that led to it was taken back), or if a
     * better judgement of it is known already.
     */
    fun judged(at: GameRecord, judgement: Judgement): TeachingGame {
        val index = at.moves.size
        val passedThrough = at.start == record.start && index <= record.moves.size && record.moves.subList(0, index) == at.moves
        val known = judgements[index]
        if (!passedThrough || (known != null && !judgement.isBetterThan(known))) return this
        return copy(judgements = judgements + (index to judgement))
    }

    /**
     * Remembers what the engine's own move would have led to in position [index] (see [Check]).
     * Only the review of a finished game asks for it, and only for a move that was played.
     */
    fun checked(index: Int, check: Check): TeachingGame =
        if (isOver && index in record.moves.indices) copy(checks = checks + (index to check)) else this

    /**
     * The engine does what it decided in the position of [at], and what it thought there is
     * remembered. Nothing happens if the game has moved on since (the learner took a move back).
     */
    fun engineDid(at: GameRecord, decision: EngineDecision, judgement: Judgement): TeachingGame {
        if (!engineToMove || record != at) return this
        val judged = judged(at, judgement)
        return when (decision) {
            EngineDecision.Resign -> judged.resign(toPlay)
            // A move this app's rules do not allow (the engine's rules differ in rare cases) becomes a pass.
            is EngineDecision.Move -> decision.point?.let { judged.play(it) } ?: judged.pass()
        }
    }

    /** The position the count is taken from: the one before the two passes that ended the game. */
    val countedAt: Int?
        get() = if (ending == GameEnding.Counted) record.moves.size - 2 else null

    /** Who won. `null` while the game is played, and until the engine has counted a game that ended by passes. */
    val result: GameResult?
        get() = when (val end = ending) {
            null -> null
            is GameEnding.Resigned -> GameResult(winner = end.by.opponent, margin = null)
            GameEnding.Counted -> judgements[countedAt]?.takeIf { it.complete }?.let { GameResult.counted(it.blackLead, setup.komi) }
        }

    companion object {
        /** A new game, before its first move. [now] is the time in milliseconds since 1970. */
        fun start(setup: GameSetup, now: Long): TeachingGame = TeachingGame(id = now, setup = setup)
    }
}

package com.baduklens.app.feature.play

import com.baduklens.app.data.play.MistakeBook
import com.baduklens.app.data.play.TeachingGameStore
import com.baduklens.core.analysis.AnalysisRequest
import com.baduklens.core.analysis.AnalysisResult
import com.baduklens.core.game.GameRecord
import com.baduklens.core.play.Check
import com.baduklens.core.play.EngineDecision
import com.baduklens.core.play.EngineTurn
import com.baduklens.core.play.GameReview
import com.baduklens.core.play.Judgement
import com.baduklens.core.play.ReviewSearch
import com.baduklens.core.play.TeachingGame
import com.baduklens.engine.AnalysisEngine
import com.baduklens.engine.EngineException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch

/**
 * The engine's side of a teaching game. For every [Work] it does one of three things:
 *
 *  - its turn: it searches the position and plays (see `EngineTurn` for how it chooses);
 *  - the learner's turn: it searches the position quietly, so that the review knows afterwards
 *    what the position was worth and which move was best;
 *  - the game is over: it counts the game, searches what the review still needs
 *    (see `GameReview.next`), and writes the learner's biggest mistakes into the book.
 *
 * What it finds goes into the game in [store]; the flow only tells the screen what is going on.
 */
internal class GameThinker(
    private val engine: AnalysisEngine,
    private val store: TeachingGameStore,
    private val book: MistakeBook,
) {
    /** The flow ends when the work is done; cancelling it stops the search. */
    fun work(work: Work): Flow<Thinking> = flow {
        try {
            when {
                work.ending != null -> review(work)
                work.engineToMove -> move(work)
                else -> thinkAhead(work)
            }
        } catch (e: EngineException) {
            emit(Thinking.Failed(e.failure, e.detail))
        }
    }

    private suspend fun FlowCollector<Thinking>.move(work: Work) {
        emit(Thinking.Moving(0f))
        val found = coroutineScope {
            // The learner sees their own stone for a moment before the answer, however fast the engine is.
            val pause = launch { delay(SHORTEST_REPLY_MS) }
            var newest: AnalysisResult? = null
            engine.analyze(requestFor(work, work.record)).collect { result ->
                newest = result
                emit(Thinking.Moving((result.visits.toFloat() / work.visits).coerceIn(0f, 1f)))
            }
            pause.join()
            newest
        }
        if (found == null) {
            emit(Thinking.Failed(failure = null))
            return
        }
        val decision = EngineTurn.decide(found, work.setup.opponent, movesPlayed = work.record.moves.size)
        val thought = Judgement.of(found, alsoKeep = (decision as? EngineDecision.Move)?.point, complete = true)
        store.update { game -> if (game.id == work.id) game.engineDid(work.record, decision, thought) else game }
    }

    private suspend fun FlowCollector<Thinking>.thinkAhead(work: Work) {
        emit(Thinking.Quiet)
        if (current(work)?.judgements?.get(work.record.moves.size)?.complete == true) return
        try {
            judge(work, work.record)
        } catch (e: EngineException) {
            // The learner's move does not wait for this search; the review asks again if it needs the position.
        }
    }

    private suspend fun FlowCollector<Thinking>.review(work: Work) {
        settle(work)
        emit(Thinking.Reviewing())
        val counted = current(work)?.let { game -> game.countedAt?.let(game::recordAt) }
        // The count is searched even if it is known: the picture of the territory is not kept between visits.
        val territory = counted?.let { judge(work, it, withTerritory = true)?.ownership }
        emit(Thinking.Reviewing(territory))
        while (true) {
            val game = current(work) ?: return
            val next = GameReview.next(game) ?: break
            when (next) {
                is ReviewSearch.Played -> judge(work, game.recordAt(next.index))
                is ReviewSearch.Instead -> check(work, game, next)
            }
            // A search that ended without an answer would be asked for again and again.
            if (current(work)?.let(GameReview::next) == next) break
        }
        settle(work)
        val made = current(work)?.let(GameReview::isDone) == true
        emit(if (made) Thinking.Reviewed(territory) else Thinking.Failed(failure = null))
    }

    /** Once the review is made, its mistakes go into the book. (Writing them twice changes nothing.) */
    private suspend fun settle(work: Work) {
        val game = current(work)?.takeIf(GameReview::isDone) ?: return
        book.add(GameReview.mistakes(game))
    }

    /**
     * Searches the position at the end of [at] and remembers what the engine thinks of it - also
     * when the search is stopped early (the learner has moved): a rough judgement is better than none.
     */
    private suspend fun judge(work: Work, at: GameRecord, withTerritory: Boolean = false): AnalysisResult? {
        var newest: AnalysisResult? = null
        var finished = false
        try {
            engine.analyze(requestFor(work, at, withTerritory)).collect { newest = it }
            finished = true
        } finally {
            newest?.let { found ->
                store.update { game -> if (game.id == work.id) game.judged(at, Judgement.of(found, complete = finished)) else game }
            }
        }
        return newest
    }

    /**
     * Plays the engine's own move instead of the learner's and searches the board after it, just
     * as the board after the learner's move was searched: the review compares the two numbers.
     */
    private suspend fun check(work: Work, game: TeachingGame, wanted: ReviewSearch.Instead) {
        val instead = game.recordAt(wanted.index).play(wanted.move) ?: return
        var newest: AnalysisResult? = null
        engine.analyze(requestFor(work, instead)).collect { newest = it }
        val found = newest ?: return
        val check = Check(wanted.move, Judgement.of(found).blackLead)
        store.update { now -> if (now.id == work.id) now.checked(wanted.index, check) else now }
    }

    /** The game the work is about; `null` if the game has moved on since. */
    private fun current(work: Work): TeachingGame? = store.saved.value?.game?.takeIf(work::fits)

    private fun requestFor(work: Work, at: GameRecord, withTerritory: Boolean = false) = AnalysisRequest(
        position = at.current,
        settings = work.setup.settings,
        maxVisits = work.visits,
        includeOwnership = withTerritory,
        maxVariationLength = LINE_LENGTH,
        // With the moves the engine knows the ko, and the stones each side has captured.
        history = at.history(),
    )

    private companion object {
        const val SHORTEST_REPLY_MS = 600L

        /** The game uses the engine's moves, not the lines of play that follow them. */
        const val LINE_LENGTH = 2
    }
}

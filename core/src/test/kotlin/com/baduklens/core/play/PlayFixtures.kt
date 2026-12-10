package com.baduklens.core.play

import com.baduklens.core.analysis.AnalysisResult
import com.baduklens.core.analysis.MoveSuggestion
import com.baduklens.core.model.GameSettings
import com.baduklens.core.model.Point
import com.baduklens.core.model.RuleSet
import com.baduklens.core.model.Stone
import com.baduklens.core.notation.GtpCoordinates

/** Games, searches and judgements for the tests of the teaching game. Points are named as players name them: "C3". */
internal object PlayFixtures {

    /** The user's settings for an even game. */
    val EVEN = GameSettings(RuleSet.KOREAN, 6.5)

    fun at(name: String, size: Int = 9): Point = GtpCoordinates.parse(name, size)!!

    fun setup(size: Int = 9, handicap: Int = 0, learner: Stone = Stone.BLACK, opponent: Opponent = Opponent.TEACHER): GameSetup =
        GameSetup.of(size, handicap, learner, opponent, EVEN)

    /** A new game on a small board; the learner is Black unless the test says otherwise. */
    fun game(size: Int = 9, handicap: Int = 0, learner: Stone = Stone.BLACK, opponent: Opponent = Opponent.TEACHER): TeachingGame =
        TeachingGame.start(setup(size, handicap, learner, opponent), now = 1_000L)

    /** One move a search looked at; `null` as its name is a pass. Its place in [result] is its rank. */
    fun move(name: String?, blackLead: Double, visits: Int = 10, prior: Double = 0.2, size: Int = 9): MoveSuggestion =
        MoveSuggestion(name?.let { at(it, size) }, order = 0, visits, blackWinrate = 0.5, blackLead, prior, variation = emptyList())

    /** What a search found: its moves, the first choice first. */
    fun result(toPlay: Stone, vararg moves: MoveSuggestion, size: Int = 9, blackWinrate: Double = 0.5, isFinal: Boolean = true): AnalysisResult =
        AnalysisResult(
            boardSize = size,
            toPlay = toPlay,
            suggestions = moves.mapIndexed { place, move -> move.copy(order = place) },
            blackWinrate = blackWinrate,
            blackScoreLead = moves.firstOrNull()?.blackScoreLead ?: 0.0,
            visits = moves.sumOf { it.visits },
            ownership = null,
            isFinal = isFinal,
        )

    fun choice(name: String?, blackLead: Double, visits: Int = 10, prior: Double = 0.2, size: Int = 9): Choice =
        Choice(name?.let { at(it, size) }, visits, blackLead, prior)

    /** What the engine thinks of a position: Black's lead, and its moves. */
    fun judgement(blackLead: Double, vararg choices: Choice, complete: Boolean = true, visits: Int = 30): Judgement =
        Judgement(visits, blackLead, blackWinrate = 0.5, choices.toList(), complete)

    /** Plays [moves] one after the other ("pass" is a pass), whoever is to move. */
    fun TeachingGame.played(vararg moves: String): TeachingGame =
        moves.fold(this) { game, move -> if (move == "pass") game.pass() else checkNotNull(game.play(at(move, game.setup.size))) { "$move is not allowed" } }

    /** Remembers [judgement] for position number [index] of this game. */
    fun TeachingGame.judgedAt(index: Int, judgement: Judgement): TeachingGame = judged(recordAt(index), judgement)

    /** No stone of these stands next to another: nothing is captured, and A1 stays free. */
    private val QUIET = listOf("C3", "G7", "C7", "G3", "E5", "E7", "D4", "F6", "B2", "H8", "B8", "H2", "D6", "F4", "D2", "F8")

    /**
     * A finished game in which the learner (Black) made every other move, beginning with the
     * first, and lost [lost] points with each of them - by the numbers the game collected. The
     * engine has searched every position, and its first choice was always A1. If [checked], the
     * review has tried A1 everywhere, and found what the game's numbers say.
     */
    fun gameLosing(vararg lost: Double, checked: Boolean = true): TeachingGame {
        val moves = QUIET.take(2 * lost.size)
        var game = game().played(*moves.toTypedArray()).resign(Stone.BLACK)
        var lead = 20.0
        for (index in 0..moves.size) {
            game = game.judgedAt(index, judgement(lead, choice("A1", lead)))
            if (index % 2 == 0 && index < moves.size) {
                if (checked) game = game.checked(index, Check(at("A1"), lead))
                lead -= lost[index / 2]
            }
        }
        return game
    }

    /** The game with only a rough judgement of position [index]. */
    fun TeachingGame.roughAt(index: Int): TeachingGame =
        copy(judgements = judgements + (index to judgements.getValue(index).copy(complete = false)))
}

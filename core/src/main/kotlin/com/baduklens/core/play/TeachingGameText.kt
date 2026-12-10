package com.baduklens.core.play

import com.baduklens.core.game.GameRecord
import com.baduklens.core.model.Point
import com.baduklens.core.model.RuleSet
import com.baduklens.core.notation.stoneFromLetter
import com.baduklens.core.notation.stoneLetter

/**
 * A [TeachingGame] as text, the way the phone keeps the game between two visits:
 *
 *     BadukLens teaching game 1
 *     id 1765432100000
 *     size 9
 *     handicap 0
 *     learner B
 *     opponent TEACHER
 *     rules korean
 *     komi 6.5
 *     ending counted            ("resigned B" after a resignation; no such line while the game is played)
 *     moves cc gg pass          (points as in [PlayText])
 *     at 0 33 1 1.5 0.52 cc/20/1.6/0.31 gg/3/0.9/0.12
 *     check 0 cc 1.25
 *
 * An "at" line is the engine's judgement of one position: its number, the playouts, 1 if the
 * search ran to its end, Black's lead and chance of winning, then the moves it looked at as
 * move/playouts/lead/prior. A "check" line is what the review found when it tried the engine's
 * move in a position: the position's number, the move, and Black's lead after it (see [Check]).
 * Lines this code does not know are skipped.
 */
object TeachingGameText {

    private const val HEAD = "BadukLens teaching game 1"
    private const val COUNTED = "counted"
    private const val RESIGNED = "resigned"

    fun write(game: TeachingGame): String = buildString {
        val setup = game.setup
        appendLine(HEAD)
        appendLine("id ${game.id}")
        appendLine("size ${setup.size}")
        appendLine("handicap ${setup.handicap}")
        appendLine("learner ${stoneLetter(setup.learner)}")
        appendLine("opponent ${setup.opponent.name}")
        appendLine("rules ${setup.rules.kataGoName}")
        appendLine("komi ${setup.komi}")
        when (val ending = game.ending) {
            null -> Unit
            GameEnding.Counted -> appendLine("ending $COUNTED")
            is GameEnding.Resigned -> appendLine("ending $RESIGNED ${stoneLetter(ending.by)}")
        }
        appendLine("moves " + game.record.moves.joinToString(" ", transform = PlayText::move))
        game.judgements.toSortedMap().forEach { (index, judgement) -> appendLine("at $index " + judgementText(judgement)) }
        game.checks.toSortedMap().forEach { (index, check) -> appendLine("check $index ${PlayText.move(check.move)} ${check.blackLead}") }
    }

    private fun judgementText(judgement: Judgement): String {
        val numbers = listOf(judgement.visits, if (judgement.complete) 1 else 0, judgement.blackLead, judgement.blackWinrate)
        val choices = judgement.choices.map { "${PlayText.move(it.move)}/${it.visits}/${it.blackLead}/${it.prior}" }
        return (numbers + choices).joinToString(" ")
    }

    /** `null` if the text is not a game this app can go on with. */
    fun read(text: String): TeachingGame? {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.firstOrNull() != HEAD) return null
        val values = lines.drop(1).associate { it.substringBefore(' ') to it.substringAfter(' ', "") }
        return try {
            val setup = GameSetup(
                size = values["size"]?.toIntOrNull() ?: return null,
                handicap = values["handicap"]?.toIntOrNull() ?: return null,
                learner = values["learner"]?.let(::stoneFromLetter) ?: return null,
                opponent = Opponent.entries.firstOrNull { it.name == values["opponent"] } ?: return null,
                rules = RuleSet.entries.firstOrNull { it.kataGoName == values["rules"] } ?: return null,
                komi = values["komi"]?.toDoubleOrNull()?.takeIf { it.isFinite() } ?: return null,
            )
            val moves = values["moves"].orEmpty().split(' ').filter { it.isNotEmpty() }.map { moveOf(it, setup.size) }
            val ending = endingOf(values["ending"], moves)
            val judgements = lines.filter { it.startsWith("at ") }.mapNotNull { judgementOf(it, setup.size, moves.size) }.toMap()
            // Only a finished game is reviewed.
            val checks = if (ending == null) emptyMap() else lines.filter { it.startsWith("check ") }.mapNotNull { checkOf(it, setup.size, moves.size) }.toMap()
            TeachingGame(values["id"]?.toLongOrNull() ?: return null, setup, GameRecord.replay(setup.start(), moves), ending, judgements, checks)
        } catch (e: IllegalArgumentException) {
            // A setup out of its range, a move the rules do not allow, an ending the moves do not fit.
            null
        }
    }

    private fun moveOf(text: String, size: Int): Point? =
        if (text == PlayText.PASS) null else requireNotNull(PlayText.point(text, size)) { "\"$text\" is not a move" }

    private fun endingOf(text: String?, moves: List<Point?>): GameEnding? {
        val words = text?.split(' ') ?: return null
        return when (words.first()) {
            COUNTED -> GameEnding.Counted.also { require(moves.size >= 2 && moves.takeLast(2).all { it == null }) { "a counted game ends with two passes" } }
            RESIGNED -> GameEnding.Resigned(requireNotNull(words.getOrNull(1)?.let(::stoneFromLetter)) { "who resigned?" })
            else -> throw IllegalArgumentException("an ending this app does not know: $text")
        }
    }

    /** One "at" line; `null` for a line that cannot be read - the game is still good without it. */
    private fun judgementOf(line: String, size: Int, moves: Int): Pair<Int, Judgement>? {
        val parts = line.split(' ').drop(1)
        val index = parts.getOrNull(0)?.toIntOrNull()?.takeIf { it in 0..moves } ?: return null
        val choices = parts.drop(5).map { choiceOf(it, size) ?: return null }
        val judgement = Judgement(
            visits = parts.getOrNull(1)?.toIntOrNull() ?: return null,
            complete = parts.getOrNull(2) == "1",
            blackLead = parts.getOrNull(3)?.toDoubleOrNull() ?: return null,
            blackWinrate = parts.getOrNull(4)?.toDoubleOrNull() ?: return null,
            choices = choices,
        )
        return index to judgement
    }

    /** One "check" line; `null` for a line that cannot be read - the review asks the engine again. */
    private fun checkOf(line: String, size: Int, moves: Int): Pair<Int, Check>? {
        val parts = line.split(' ').drop(1)
        val index = parts.getOrNull(0)?.toIntOrNull()?.takeIf { it in 0 until moves } ?: return null
        val move = parts.getOrNull(1)?.let { PlayText.point(it, size) } ?: return null
        val lead = parts.getOrNull(2)?.toDoubleOrNull()?.takeIf { it.isFinite() } ?: return null
        return index to Check(move, lead)
    }

    private fun choiceOf(text: String, size: Int): Choice? {
        val parts = text.split('/')
        if (parts.size != 4) return null
        val move = if (parts[0] == PlayText.PASS) null else PlayText.point(parts[0], size) ?: return null
        return Choice(move, parts[1].toIntOrNull() ?: return null, parts[2].toDoubleOrNull() ?: return null, parts[3].toDoubleOrNull() ?: return null)
    }
}

package com.baduklens.core.course

import com.baduklens.core.model.Board
import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone
import com.baduklens.core.notation.GtpCoordinates

/**
 * One step of a lesson or an exam while its file is being read: [add] takes its lines one by one,
 * [build] makes the step. The words a step can have are listed in docs/COURSE.md.
 *
 * @param owner the file the step is in, for the messages: "lesson liberties", "exam beginner-exam".
 */
internal class StepDraft(private val kind: String, private val id: String, private val owner: String, private val line: Int) {
    private var boardSize = 0
    private var shown: ShownPart? = null
    private val rows = ArrayList<String>()
    private var toPlay = Stone.BLACK
    private var goal: ProblemGoal? = null
    private val lines = ArrayList<WrittenLine>()
    private val rightPoints = ArrayList<String>()
    private val ringed = ArrayList<String>()
    private var options = 0
    private var answer = 0

    /** In an exam: the lesson that teaches what the question asks ("from liberties"). */
    var origin: String? = null
        private set

    /** How many rows of the board picture are still to come. */
    val rowsMissing: Int
        get() = if (boardSize == 0) 0 else (shown?.lines ?: boardSize) - rows.size

    fun addRow(row: String) {
        rows.add(row)
    }

    /** Takes one line of the step: its first [word] and the [rest] of its words. */
    fun add(word: String, rest: List<String>, lineNumber: Int) {
        fun fail(why: String): Nothing = throw CourseFormatException("$owner, line $lineNumber: $why")
        fun only(vararg kinds: String) {
            if (kind !in kinds) fail("\"$word\" belongs to a ${kinds.joinToString(" or ")} step, not to a $kind step")
        }
        fun number(): Int = rest.singleOrNull()?.toIntOrNull() ?: fail("\"$word\" needs one number")
        when (word) {
            "board" -> readBoard(rest, ::fail)
            "to-play" -> toPlay = when (rest.singleOrNull()) {
                "black" -> Stone.BLACK
                "white" -> Stone.WHITE
                else -> fail("write \"to-play black\" or \"to-play white\"")
            }
            "ring" -> ringed += rest
            "from" -> origin = rest.singleOrNull() ?: fail("\"from\" needs the name of one lesson")
            "goal" -> {
                only("play")
                goal = rest.singleOrNull()?.let(ProblemGoal::withId)
                    ?: fail("the goal must be one of: ${ProblemGoal.entries.joinToString { it.id }}")
            }
            "right" -> {
                only("play", "tap")
                // In a problem every point is a right first move of its own; in a tap step they are the right points.
                if (kind == "tap") rightPoints += rest else rest.forEach { lines += WrittenLine(listOf(it), isRight = true) }
            }
            "line" -> {
                only("play")
                lines += WrittenLine(rest, isRight = true)
            }
            "wrong" -> {
                only("play")
                // "wrong D4 E5 =too-early" gives the mistake a name of its own; without one it is called "d4".
                val name = rest.lastOrNull()?.takeIf { it.startsWith("=") }
                lines += WrittenLine(if (name == null) rest else rest.dropLast(1), isRight = false, name = name?.drop(1))
            }
            "options" -> {
                only("quiz")
                options = number()
            }
            "answer" -> {
                only("quiz")
                answer = number()
            }
            else -> fail("unknown word \"$word\"")
        }
    }

    private fun readBoard(words: List<String>, fail: (String) -> Nothing) {
        if (boardSize != 0) fail("the step already has a board")
        val size = words.firstOrNull()?.toIntOrNull()?.takeIf { it in Board.MIN_SIZE..Board.MAX_SIZE }
            ?: fail("write the size of the board, such as \"board 9\"")
        if (words.size != 1 && words.size != 3) fail("write \"board 9\", or \"board 19 bottom-left 9\" to show a corner")
        boardSize = size
        if (words.size == 1) return
        val shownLines = words[2].toIntOrNull()?.takeIf { it in 2..size } ?: fail("\"${words[2]}\" lines cannot be shown of a board of $size")
        shown = when (words[1]) {
            "top-left" -> ShownPart(0, 0, shownLines)
            "top-right" -> ShownPart(size - shownLines, 0, shownLines)
            "bottom-left" -> ShownPart(0, size - shownLines, shownLines)
            "bottom-right" -> ShownPart(size - shownLines, size - shownLines, shownLines)
            else -> fail("the corner must be top-left, top-right, bottom-left or bottom-right")
        }
    }

    fun build(): LessonStep {
        val diagram = diagramOrNull()
        return when (kind) {
            "page" -> PageStep(id, diagram)
            "play" -> (diagram ?: fail("a problem needs a board")).let { PlayStep(id, it, solutionOf(it), goal) }
            "quiz" -> {
                if (options < 2) fail("a quiz needs \"options\" with at least 2 answers")
                if (answer !in 1..options) fail("\"answer\" must be a number from 1 to $options")
                QuizStep(id, diagram, options, answer)
            }
            else -> {
                val board = diagram ?: fail("a tap step needs a board")
                if (rightPoints.isEmpty()) fail("a tap step needs \"right\" with the points that are right")
                TapStep(id, board, rightPoints.map { pointOf(it, board) }.toSet())
            }
        }
    }

    /** The step's board; `null` for a step that is written without one. */
    private fun diagramOrNull(): Diagram? {
        if (boardSize == 0) {
            if (ringed.isNotEmpty()) fail("\"ring\" needs a board")
            return null
        }
        if (rowsMissing != 0) fail("$rowsMissing rows of the board are missing")
        val read = DiagramParser.read(rows, boardSize, shown, toPlay, ::fail)
        return read.copy(ringed = read.ringed + ringed.map { pointOf(it, read) })
    }

    private fun solutionOf(diagram: Diagram): SolutionTree {
        val all = ArrayList<SolutionLine>()
        if (diagram.numbered.isNotEmpty()) all += SolutionLine(diagram.numbered, isRight = true)
        for (written in lines) {
            if (written.points.isEmpty()) fail("a line of play needs at least one point")
            val line = SolutionLine(written.points.map { pointOf(it, diagram) }, written.isRight)
            val name = written.name ?: written.points[line.mistakeAt].lowercase()
            all += if (written.isRight) line else SolutionLine(line.moves, isRight = false, name = name)
        }
        if (all.none { it.isRight } && goal == null) fail("the problem has no right move: number it on the board, or write \"right\", \"line\" or \"goal\"")
        return SolutionTrees.of(all)
    }

    /** The point a lesson file means by [written]: a number or a letter of the board picture, or a point such as "E5". */
    private fun pointOf(written: String, diagram: Diagram): Point {
        val symbol = written.singleOrNull()
        return when (symbol) {
            in '1'..'9' -> diagram.numbered.getOrNull(symbol!! - '1') ?: fail("there is no move $written on the board")
            in 'a'..'z' -> diagram.letters.entries.firstOrNull { it.value == symbol }?.key ?: fail("there is no letter \"$written\" on the board")
            else -> runCatching { GtpCoordinates.parse(written, boardSize) }.getOrNull()
                ?: fail("\"$written\" is not a point: write a number or a letter of the board picture, or a point such as E5")
        }
    }

    private fun fail(why: String): Nothing = throw CourseFormatException("$owner, step \"$id\" (line $line): $why")

    /** A line of play as the file has it: the points as written, whether the line is right, and the name of its mistake. */
    private class WrittenLine(val points: List<String>, val isRight: Boolean, val name: String? = null)

    companion object {
        val KINDS = setOf("page", "play", "quiz", "tap")
    }
}

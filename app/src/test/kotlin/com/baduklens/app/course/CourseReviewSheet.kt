package com.baduklens.app.course

import com.baduklens.core.course.CourseLibrary
import com.baduklens.core.course.Diagram
import com.baduklens.core.course.LessonStep
import com.baduklens.core.course.PageStep
import com.baduklens.core.course.PlayStep
import com.baduklens.core.course.QuizStep
import com.baduklens.core.course.SolutionNode
import com.baduklens.core.course.TapStep
import com.baduklens.core.course.played
import com.baduklens.core.model.Board
import com.baduklens.core.model.Point
import com.baduklens.core.model.Position
import com.baduklens.core.notation.GtpCoordinates
import com.baduklens.core.rules.GoRules
import com.baduklens.core.rules.MoveOutcome

/**
 * The whole course as plain text, for proofreading: every board of every lesson and exam, and every
 * line of every problem played out to its last position. A person can see here what the rules cannot check - whether the
 * "right" move really is right.
 */
internal object CourseReviewSheet {

    fun of(library: CourseLibrary): String = buildString {
        for (id in library.outline().lessonIds) {
            val lesson = library.lesson(id) ?: continue
            appendLine("=".repeat(60))
            appendLine("LESSON $id")
            lesson.steps.forEach { append(describe(it)) }
        }
        for (id in library.outline().examIds) {
            val exam = library.exam(id) ?: continue
            appendLine("=".repeat(60))
            appendLine("EXAM $id   (a sitting asks ${exam.asked} of ${exam.questions.size}; ${exam.neededOf(exam.asked)} right answers pass)")
            exam.questions.forEach { question ->
                append(describe(question.step))
                appendLine("from lesson: ${question.lessonId}")
            }
        }
    }

    private fun describe(step: LessonStep): String = buildString {
        appendLine()
        val diagram = step.diagram
        if (diagram == null) {
            appendLine("--- ${step::class.simpleName} \"${step.id}\"   (no board)")
            if (step is QuizStep) appendLine("answer ${step.answer} of ${step.options}")
            return@buildString
        }
        appendLine("--- ${step::class.simpleName} \"${step.id}\"   ${diagram.position.toPlay} to play")
        append(picture(diagram.position.board, diagram))
        when (step) {
            is PageStep -> diagram.played()?.takeIf { diagram.numbered.isNotEmpty() }?.let { line ->
                appendLine("after moves ${names(diagram.numbered, diagram.size)}; captured ${names(line.captured, diagram.size)}")
                append(picture(line.board, null))
            }
            is QuizStep -> appendLine("answer ${step.answer} of ${step.options}")
            is TapStep -> appendLine("right: ${names(step.rightPoints, diagram.size)}")
            is PlayStep -> {
                step.goal?.let { appendLine("goal: ${it.id}") }
                lines(step.solution.firstMoves).forEach { append(playedOut(diagram.position, it)) }
            }
        }
    }

    /** Every line of the tree, from its first move to a move nothing follows. */
    private fun lines(nodes: List<SolutionNode>, before: List<SolutionNode> = emptyList()): List<List<SolutionNode>> =
        nodes.flatMap { node -> if (node.next.isEmpty()) listOf(before + node) else lines(node.next, before + node) }

    private fun playedOut(start: Position, line: List<SolutionNode>): String = buildString {
        var position = start
        val words = ArrayList<String>()
        for (node in line) {
            val outcome = GoRules.play(position, node.move) as? MoveOutcome.Played
            val name = GtpCoordinates.format(node.move, start.size)
            if (outcome == null) {
                words += "$name(NOT ALLOWED)"
                break
            }
            words += name + (if (!node.isRight) "?" else "") + (if (outcome.captured.isNotEmpty()) "x${outcome.captured.size}" else "")
            position = outcome.position
        }
        val verdict = if (line.any { !it.isRight }) "WRONG (${line.first { !it.isRight }.name})" else "RIGHT"
        appendLine("$verdict: ${words.joinToString(" ")}")
        append(picture(position.board, null))
    }

    /** The board with letters along the top and numbers at the side; marks of [diagram] in brackets below it. */
    private fun picture(board: Board, diagram: Diagram?): String = buildString {
        val size = board.size
        appendLine("    " + (0 until size).joinToString(" ") { GtpCoordinates.columnLabel(it) })
        board.toRows().forEachIndexed { row, stones ->
            val cells = stones.mapIndexed { column, symbol ->
                val point = Point(column, row)
                when {
                    diagram == null -> symbol
                    point in diagram.numbered -> '0' + (diagram.numbered.indexOf(point) + 1)
                    point in diagram.letters -> diagram.letters.getValue(point)
                    point in diagram.ringed -> '*'
                    point in diagram.marked -> symbol.lowercaseChar()
                    else -> symbol
                }
            }
            appendLine(GtpCoordinates.rowLabel(row, size).padStart(3) + " " + cells.joinToString(" "))
        }
        diagram?.shown?.let { appendLine("shown: ${it.lines} lines from column ${it.left + 1}, row ${it.top + 1}") }
    }

    private fun names(points: Collection<Point>, size: Int): String = points.joinToString(" ") { GtpCoordinates.format(it, size) }
}

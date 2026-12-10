package com.baduklens.core.course

import com.baduklens.core.model.Position
import com.baduklens.core.rules.GoRules
import com.baduklens.core.rules.MoveOutcome

/**
 * Finds mistakes in a lesson that its author would only notice in the app: moves the rules do not
 * allow, a problem nobody can solve, a text that is missing. The tests run these checks on every
 * lesson of the course, in every language, so a broken lesson cannot be shipped.
 */
object LessonChecks {

    /** Everything that is wrong with the steps of [lesson]; empty if it is fine. */
    fun problemsOf(lesson: Lesson): List<String> {
        val found = ArrayList<String>()
        lesson.steps.groupBy { it.id }.filter { it.value.size > 1 }.keys.forEach { found += "step \"$it\" is there twice" }
        for (step in lesson.steps) {
            val at = "step \"${step.id}\""
            when (step) {
                is PageStep -> if (step.diagram != null && step.diagram.played() == null) found += "$at: the numbered moves cannot be played by the rules"
                is PlayStep -> found += playProblemsOf(step).map { "$at: $it" }
                is QuizStep -> Unit // the parser has checked the numbers
                is TapStep -> if (step.rightPoints.any { !step.diagram.position.board.isOnBoard(it) }) found += "$at: a right point is outside the board"
            }
        }
        return found
    }

    private fun playProblemsOf(step: PlayStep): List<String> {
        val found = ArrayList<String>()
        val start = step.diagram.position
        val firstMoves = step.solution.firstMoves
        if (firstMoves.none { it.isRight } && step.goal == null) found += "there is no right move"
        walk(start, firstMoves, path = emptyList(), found)
        step.goal?.let { goal ->
            firstMoves.filter { !it.isRight && goal.isMetBy(start, it.move) }
                .forEach { found += "the move called wrong (\"${it.name}\") reaches the goal \"${goal.id}\"" }
        }
        return found
    }

    /** Plays every line of the tree by the rules and notes the moves that are not allowed. */
    private fun walk(position: Position, nodes: List<SolutionNode>, path: List<Int>, found: MutableList<String>) {
        nodes.forEachIndexed { index, node ->
            val here = path + (index + 1)
            val played = GoRules.play(position, node.move)
            if (played is MoveOutcome.Played) {
                walk(played.position, node.next, here, found)
            } else {
                found += "move ${here.size} of line ${here.joinToString(".")} is not allowed: ${(played as MoveOutcome.Rejected).reason}"
            }
        }
    }

    /** Everything that is wrong with the [texts] of [lesson] in one language; empty if they are complete. */
    fun textProblemsOf(lesson: Lesson, texts: LessonTexts): List<String> {
        val found = ArrayList<String>()
        if (texts.title.isBlank()) found += "the title is missing"
        if (texts.about.isBlank()) found += "\"about\" is missing"
        (texts.stepIds - lesson.steps.map { it.id }.toSet()).forEach { found += "[$it] is not a step of the lesson" }
        for (step in lesson.steps) {
            val needed = neededTexts(step)
            val allowed = needed + allowedTexts(step)
            val written = texts.namesOf(step.id)
            needed.filter { texts.of(step.id, it) == null }.forEach { found += "[${step.id}] \"$it\" is missing" }
            (written - allowed).forEach { found += "[${step.id}] \"$it\" is not a text this step uses" }
        }
        return found
    }

    /** The texts a step cannot do without. */
    private fun neededTexts(step: LessonStep): Set<String> = when (step) {
        is PageStep -> setOf("text")
        is PlayStep, is TapStep -> setOf("ask", "right", "wrong")
        is QuizStep -> setOf("ask", "right", "wrong") + (1..step.options).map { it.toString() }
    }

    /** The texts a step may have besides. */
    private fun allowedTexts(step: LessonStep): Set<String> = when (step) {
        is PageStep -> setOf("title")
        is PlayStep -> setOf("hint") + wrongNames(step.solution.firstMoves).map { "wrong.$it" }
        is QuizStep, is TapStep -> setOf("hint")
    }

    private fun wrongNames(nodes: List<SolutionNode>): List<String> =
        nodes.flatMap { node -> listOfNotNull(node.name.takeIf { !node.isRight }) + wrongNames(node.next) }
}

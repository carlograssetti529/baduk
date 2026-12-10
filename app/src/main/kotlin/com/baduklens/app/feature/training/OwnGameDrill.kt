package com.baduklens.app.feature.training

import com.baduklens.app.data.training.DrillKeys
import com.baduklens.app.feature.lesson.StepUi
import com.baduklens.app.feature.play.MistakePictures
import com.baduklens.core.course.CourseLevel
import com.baduklens.core.course.Diagram
import com.baduklens.core.course.PlayStep
import com.baduklens.core.course.SolutionNode
import com.baduklens.core.course.SolutionTree
import com.baduklens.core.play.Mistake

/** What the page of an exercise from the learner's own game says about it. The words themselves are made on the screen. */
data class OwnGameNote(
    /** The number of the learner's move in the game, counted from 1. */
    val moveNumber: Int,
    /** About how many points it lost. */
    val lost: Double,
    /** The learner passed there. */
    val passed: Boolean,
)

/**
 * An exercise made of a mistake from one of the learner's own teaching games: the position
 * before the mistake, in which the learner is to find the engine's move.
 */
internal object OwnGameDrill {

    /**
     * The exercise for [mistake]. It is asked like a question of an exam: one try, then the
     * answer. Every move the engine found as good as its first choice is a right answer.
     */
    fun of(mistake: Mistake): DrillItem = DrillItem(
        key = DrillKeys.ofOwnGame(mistake.id),
        step = PlayStep(
            id = mistake.id,
            diagram = Diagram(mistake.position),
            solution = SolutionTree(mistake.better.map { SolutionNode(it, isRight = true, name = null, next = emptyList()) }),
        ),
        source = SOURCE,
        fromExam = false,
        // A mistake has no level; the training does not ask for one.
        level = CourseLevel.entries.first(),
        own = mistake,
    )

    fun note(mistake: Mistake) = OwnGameNote(mistake.moveNumber, mistake.lost, passed = mistake.played == null)

    /**
     * The exercise as the screen shows it, made from how a question of an exam is shown ([asked]):
     * the learner's move in the game is crossed, and until the learner answers, the opponent's
     * last stone is marked - as it was in the game.
     */
    fun shown(asked: StepUi, mistake: Mistake): StepUi {
        val board = asked.board ?: return asked
        val decorations = board.decorations.copy(
            lastMove = board.decorations.lastMove ?: mistake.lastMove,
            letters = MistakePictures.cross(mistake),
        )
        return asked.copy(board = board.copy(decorations = decorations))
    }

    /** What stands in [DrillItem.source]: these exercises are from no lesson and no exam, and have no words in the course. */
    const val SOURCE = "own-game"
}

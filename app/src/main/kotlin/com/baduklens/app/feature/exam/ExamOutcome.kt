package com.baduklens.app.feature.exam

import com.baduklens.core.course.CourseLevel

/** How a sitting went. */
data class ExamOutcome(
    val right: Int,
    /** The number of questions that were asked. */
    val of: Int,
    /** Right answers needed to pass; 0 in a level test, which nobody passes or fails. */
    val needed: Int = 0,
    /** `null` in a level test. */
    val passed: Boolean? = null,
    /** The lessons of the questions answered wrong, each once, in the order of the questions. */
    val repeat: List<String> = emptyList(),
    /** In a level test: the level that fits the learner, and the right answers of every level that was asked. */
    val level: CourseLevel? = null,
    val perLevel: List<LevelRights> = emptyList(),
)

data class LevelRights(val level: CourseLevel, val right: Int, val of: Int)

internal object ExamOutcomes {

    /** The outcome of [session], which is over, as a sitting of [paper]. */
    fun of(paper: ExamPaper, session: ExamSession): ExamOutcome {
        val answers = session.answers
        val right = answers.count { it }
        val repeat = session.asked.take(answers.size).filterIndexed { place, _ -> !answers[place] }.mapNotNull { it.question.lessonId }.distinct()
        if (!paper.isLevelTest) {
            return ExamOutcome(right, answers.size, paper.needed, passed = right >= paper.needed, repeat = repeat)
        }
        // One row per level whose questions were asked. The first level that went badly is the learner's level.
        val perLevel = answers.chunked(paper.perPool).mapIndexed { place, block ->
            LevelRights(paper.pools[place].level, block.count { it }, block.size)
        }
        val level = perLevel.firstOrNull { it.right < paper.needed }?.level ?: paper.pools.last().level
        return ExamOutcome(right, answers.size, repeat = repeat, level = level, perLevel = perLevel)
    }
}

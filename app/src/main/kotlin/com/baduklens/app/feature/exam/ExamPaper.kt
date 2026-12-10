package com.baduklens.app.feature.exam

import com.baduklens.app.data.course.CourseRepository
import com.baduklens.core.course.CourseLevel
import com.baduklens.core.course.ExamQuestion
import kotlin.random.Random

/** The questions of one level's exam, to pick from. */
data class Pool(val level: CourseLevel, val examId: String, val questions: List<ExamQuestion>)

/**
 * What can be sat: the exam of a level, or the level test, which is put together from the exams
 * of all levels - a few questions of each, easiest level first.
 */
data class ExamPaper(
    val id: String,
    /** The questions to pick from, level by level in the order of the course. An exam has one pool. */
    val pools: List<Pool>,
    /** How many questions of each pool one sitting asks. */
    val perPool: Int,
    /** Right answers needed: of the whole sitting to pass an exam, of each level's questions to go on in a level test. */
    val needed: Int,
    val isLevelTest: Boolean,
) {
    /** The most questions one sitting asks. */
    val questionCount: Int
        get() = pools.size * perPool

    /** A new sitting. The same [seed] picks the same questions in the same order. */
    fun start(seed: Long): ExamSession {
        val asked = pools.flatMapIndexed { place, pool ->
            pool.questions.shuffled(Random(seed + place)).take(perPool).map { Asked(it, pool.examId, pool.level) }
        }
        return ExamSession(asked, blockSize = if (isLevelTest) perPool else 0, blockNeeded = if (isLevelTest) needed else 0)
    }

    /**
     * The sitting of [seed] once more, with the [answers] given so far - for when the system closed
     * the app in the middle of an exam. It goes on with the first question that has no answer; if
     * nothing follows the last answer, that question is shown again. `null` if the answers are not
     * those of a sitting of this paper.
     */
    fun resume(seed: Long, answers: List<Boolean>): ExamSession? {
        val fresh = start(seed)
        if (answers.size > fresh.asked.size) return null
        val atLast = fresh.withAnswers(answers)
        return if (answers.isEmpty() || atLast.isOver) atLast else atLast.next()
    }
}

/** Reads what an exam's id means from the course. */
internal object ExamPapers {

    /** The id of the level test. It has no file of its own. */
    const val LEVEL_TEST = "level-test"

    /** The level test asks this many questions of every level, and goes on to the next level with this many right. */
    private const val TEST_QUESTIONS = 5
    private const val TEST_NEEDED = 4

    /** `null` if the course has no such exam - or, for the level test, no exams at all. */
    suspend fun of(course: CourseRepository, id: String): ExamPaper? {
        val outline = course.outline()
        if (id != LEVEL_TEST) {
            val level = outline.levelOfExam(id) ?: return null
            val exam = course.exam(id) ?: return null
            return ExamPaper(id, listOf(Pool(level, id, exam.questions)), exam.asked, exam.neededOf(exam.asked), isLevelTest = false)
        }
        val pools = outline.levels.mapNotNull { level ->
            val examId = level.exam ?: return@mapNotNull null
            course.exam(examId)?.let { Pool(level.level, examId, it.questions) }
        }
        if (pools.isEmpty()) return null
        val perPool = minOf(TEST_QUESTIONS, pools.minOf { it.questions.size })
        return ExamPaper(id, pools, perPool, needed = minOf(TEST_NEEDED, perPool), isLevelTest = true)
    }
}

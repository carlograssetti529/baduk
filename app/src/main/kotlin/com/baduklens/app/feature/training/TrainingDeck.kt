package com.baduklens.app.feature.training

import com.baduklens.app.data.course.CourseRepository
import com.baduklens.app.data.training.DrillKeys
import com.baduklens.core.course.CourseLevel
import com.baduklens.core.course.ExamQuestion
import com.baduklens.core.course.LessonStep
import com.baduklens.core.course.PageStep

/** One exercise the training can ask: an exercise of a lesson, or a question of an exam. */
data class DrillItem(
    /** The name it is remembered under (see [DrillKeys]). */
    val key: String,
    val step: LessonStep,
    /** The lesson or the exam it is from. Its words are in that one's text file. */
    val source: String,
    val fromExam: Boolean,
    val level: CourseLevel,
) {
    /** Tells the words of a lesson from those of an exam with the same name. */
    val wordsKey: String
        get() = (if (fromExam) "exam:" else "lesson:") + source
}

/** Collects what the training can ask a learner. */
internal object TrainingDeck {

    /**
     * Every exercise of the lessons the learner has finished ([done]), in the order of the
     * course: the exercises of a lesson, then the exam questions about that lesson.
     *
     * A lesson that is not finished gives nothing: the training repeats, the lessons teach.
     */
    suspend fun of(course: CourseRepository, done: Set<String>): List<DrillItem> {
        val outline = course.outline()
        // Nothing finished: nothing is read. (The home screen asks this for every learner.)
        if (outline.lessonIds.none { it in done }) return emptyList()
        val questions = outline.levels.flatMap { level ->
            val examId = level.exam ?: return@flatMap emptyList()
            course.exam(examId)?.questions.orEmpty().map { AskedIn(examId, level.level, it) }
        }.groupBy { it.question.lessonId }

        val deck = ArrayList<DrillItem>()
        for (level in outline.levels) for (lessonId in level.lessonIds) {
            if (lessonId !in done) continue
            course.lesson(lessonId)?.steps.orEmpty().filter { it !is PageStep }.forEach { step ->
                deck += DrillItem(DrillKeys.ofLesson(lessonId, step.id), step, lessonId, fromExam = false, level.level)
            }
            questions[lessonId].orEmpty().forEach { (examId, examLevel, question) ->
                deck += DrillItem(DrillKeys.ofExam(examId, question.id), question.step, examId, fromExam = true, examLevel)
            }
        }
        return deck
    }

    private data class AskedIn(val examId: String, val level: CourseLevel, val question: ExamQuestion)
}

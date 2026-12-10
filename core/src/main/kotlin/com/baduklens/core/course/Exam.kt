package com.baduklens.core.course

/**
 * A test of what a level of the course teaches (`assets/course/exams/<exam>.exam`). It is written
 * like a lesson, but it has only questions, and the learner has one try at each. Its words are in
 * one text file per language, like a lesson's; see docs/COURSE.md.
 */
data class Exam(
    val id: String,
    /** Every question of the exam. One sitting asks [asked] of them, picked by chance. */
    val questions: List<ExamQuestion>,
    val asked: Int,
    /** The share of right answers that passes the exam, in per cent. */
    val passPercent: Int,
) {
    /** How many right answers pass a sitting of [count] questions. */
    fun neededOf(count: Int): Int = (count * passPercent + 99) / 100
}

/** One question of an exam: an exercise, and the lesson that teaches what it asks. */
data class ExamQuestion(val step: LessonStep, val lessonId: String? = null) {
    val id: String
        get() = step.id
}

/**
 * Reads an exam file:
 *
 *     exam beginner-exam
 *     ask 15                   one sitting asks 15 of the questions (all of them, if this line is missing)
 *     pass 80                  per cent of right answers needed to pass (80, if this line is missing)
 *
 *     quiz liberties-1         a question: "play", "quiz" or "tap", written like a step of a lesson
 *     from liberties           the lesson to repeat if the answer was wrong
 *     board 9
 *       (nine rows)
 *     options 3
 *     answer 2
 */
object ExamParser {

    const val DEFAULT_PASS = 80

    /** @throws CourseFormatException if the text is not an exam; the message names the line. */
    fun parse(text: String): Exam {
        val file = StepFileReader.read(text, kind = "exam", numbers = setOf("ask", "pass"))
        fun fail(why: String): Nothing = throw CourseFormatException("exam ${file.id}: $why")

        file.steps.firstOrNull { it is PageStep }?.let { fail("\"${it.id}\" is a page; an exam has only questions") }
        val asked = file.numbers["ask"] ?: file.steps.size
        if (asked !in 1..file.steps.size) fail("\"ask $asked\" does not fit: the exam has ${file.steps.size} questions")
        val pass = file.numbers["pass"] ?: DEFAULT_PASS
        if (pass !in 1..100) fail("\"pass\" is a share in per cent, from 1 to 100")
        return Exam(file.id, file.steps.map { ExamQuestion(it, file.origins[it.id]) }, asked, pass)
    }
}

package com.baduklens.core.course

/**
 * Finds mistakes in an exam before it is shipped: moves the rules do not allow, a question about
 * a lesson that does not exist, a text that is missing. The tests run these checks on every exam
 * of the course, in every language.
 */
object ExamChecks {

    /** Everything that is wrong with [exam]; empty if it is fine. [lessonIds] are the lessons of the course. */
    fun problemsOf(exam: Exam, lessonIds: Set<String>): List<String> {
        // The questions are steps like a lesson's, so the rules are checked the same way.
        val found = ArrayList(LessonChecks.problemsOf(Lesson(exam.id, exam.questions.map { it.step })))
        exam.questions.filter { it.lessonId != null && it.lessonId !in lessonIds }
            .forEach { found += "question \"${it.id}\": there is no lesson \"${it.lessonId}\"" }
        return found
    }

    /** Everything that is wrong with the [texts] of [exam] in one language; empty if they are complete. */
    fun textProblemsOf(exam: Exam, texts: LessonTexts): List<String> {
        val found = ArrayList<String>()
        if (texts.title.isBlank()) found += "the title is missing"
        if (texts.about.isBlank()) found += "\"about\" is missing"
        (texts.stepIds - exam.questions.map { it.id }.toSet()).forEach { found += "[$it] is not a question of the exam" }
        for (question in exam.questions) {
            val needed = neededTexts(question.step)
            needed.filter { texts.of(question.id, it) == null }.forEach { found += "[${question.id}] \"$it\" is missing" }
            (texts.namesOf(question.id) - needed).forEach { found += "[${question.id}] \"$it\" is not a text a question uses" }
        }
        return found
    }

    /** A question has what it asks, the answers to choose from, and one explanation shown after the answer. */
    private fun neededTexts(step: LessonStep): Set<String> =
        setOf(ASK, EXPLAIN) + if (step is QuizStep) (1..step.options).map { it.toString() } else emptyList()

    const val ASK = "ask"
    const val EXPLAIN = "explain"
}

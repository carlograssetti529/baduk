package com.baduklens.app.feature.exam

import com.baduklens.app.data.course.CourseRepository
import com.baduklens.app.data.course.ExamScore
import com.baduklens.core.course.LessonTexts

/** An exam as the screen needs it: what can be asked, and its words in the language of the screen. */
internal class LoadedExam(
    val paper: ExamPaper,
    /** The words of every exam the questions are from, by the exam's id. */
    val texts: Map<String, LessonTexts>,
    /** "en", "es" or "ko". */
    val language: String,
) {
    /** The exam's own title and description. The level test has none here: the screen has words for it. */
    val title: String
        get() = texts[paper.id]?.title.orEmpty()

    val about: String
        get() = texts[paper.id]?.about.orEmpty()
}

/** Decides which of its pages the exam screen shows: the introduction, a question, or the result. */
internal object ExamStates {

    /**
     * @param session the sitting; `null` before the learner has started one.
     * @param outcome how the sitting went; `null` until it is over.
     * @param best the learner's best sitting so far.
     */
    suspend fun of(course: CourseRepository, exam: LoadedExam, session: ExamSession?, outcome: ExamOutcome?, best: ExamScore?): ExamUiState {
        val paper = exam.paper
        val shell = ExamUiState(title = exam.title, isLevelTest = paper.isLevelTest, questionCount = paper.questionCount)
        return when {
            session == null -> shell.copy(
                status = ExamStatus.INTRO,
                intro = ExamIntro(exam.about, paper.questionCount, if (paper.isLevelTest) 0 else paper.needed, paper.isLevelTest, best),
            )
            outcome != null -> shell.copy(status = ExamStatus.RESULT, result = ExamUi.result(course, exam.language, paper, outcome))
            else -> shell.copy(
                status = ExamStatus.QUESTIONS,
                questionNumber = session.index + 1,
                question = ExamUi.question(session, exam.texts[session.current.examId]),
            )
        }
    }
}

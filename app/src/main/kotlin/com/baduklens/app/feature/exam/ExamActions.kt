package com.baduklens.app.feature.exam

import com.baduklens.app.feature.lesson.LessonActions

/** Everything the learner can do on the exam screen. The screen's parts call these; nothing else. */
class ExamActions(
    /** Leaves the exam. */
    val onBack: () -> Unit = {},
    /** Starts a sitting: the first one, or another one after a result. */
    val onStart: () -> Unit = {},
    /** What the learner does with a question. A question is drawn like a step of a lesson, so these are a lesson's actions. */
    val question: LessonActions = LessonActions(),
    /** Opens a lesson, by its id. */
    val onOpenLesson: (String) -> Unit = {},
    val onAllLessons: () -> Unit = {},
    /** After a level test: the learner takes the level the test found. */
    val onAcceptLevel: () -> Unit = {},
)

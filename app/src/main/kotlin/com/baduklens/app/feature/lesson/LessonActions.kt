package com.baduklens.app.feature.lesson

import com.baduklens.core.model.Point

/** Everything the learner can do on the lesson screen. The screen's parts call these; nothing else. */
class LessonActions(
    /** Leaves the lesson. */
    val onBack: () -> Unit = {},
    val onBoardTap: (Point) -> Unit = {},
    /** The number is the answer of a quiz, counted from 1. */
    val onChoose: (Int) -> Unit = {},
    val onHint: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onShowAnswer: () -> Unit = {},
    /** In an exam: "I don't know". */
    val onSkip: () -> Unit = {},
    /** One step back. */
    val onPrevious: () -> Unit = {},
    /** One step on; after the last step it finishes the lesson. */
    val onNext: () -> Unit = {},
    /** Opens another lesson, by its id. */
    val onOpenLesson: (String) -> Unit = {},
    val onAllLessons: () -> Unit = {},
)

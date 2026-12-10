package com.baduklens.app.navigation

import com.baduklens.app.feature.exam.ExamViewModel
import com.baduklens.app.feature.lesson.LessonViewModel

/** The names of the app's screens inside the navigation graph. */
internal object Routes {
    /** The first screen: the learner's course, and the way to the analysis. */
    const val HOME = "home"

    /** The list of lessons, level by level. */
    const val LEARN = "learn"

    /** One lesson. Open it with [lesson]. */
    const val LESSON = "lesson/{${LessonViewModel.LESSON_ID}}"

    /** An exam: the test at the end of a level, or the level test. Open it with [exam]. */
    const val EXAM = "exam/{${ExamViewModel.EXAM_ID}}"

    /** The daily training: exercises of the finished lessons, asked again. */
    const val TRAINING = "training"

    /** The teaching game: a whole game against the engine, and its review. */
    const val PLAY = "play"

    /** The board and the engine's advice. */
    const val ANALYSIS = "analysis"

    /** Camera, gallery, and checking what was read from the photo. */
    const val SCAN = "scan"

    const val SETTINGS = "settings"

    /** Version, licences, engine details. */
    const val ABOUT = "about"

    /** The route of the lesson with this id (the ids are those of `assets/course/index.txt`). */
    fun lesson(id: String): String = "lesson/$id"

    /** The route of the exam with this id (see `assets/course/index.txt`), or of the level test. */
    fun exam(id: String): String = "exam/$id"
}

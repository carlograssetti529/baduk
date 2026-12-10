package com.baduklens.app.feature.home

import com.baduklens.core.course.CourseLevel

/** What the home screen shows about the course. [HomeUi] builds it from the course and the learner's progress. */
data class HomeUiState(
    val status: HomeStatus = HomeStatus.LOADING,
    /** The levels a new learner can start from, easiest first. */
    val levels: List<LevelOffer> = emptyList(),
    /** Where the learner stands; `null` until they have chosen a level. */
    val place: LearnerPlace? = null,
    /** The course has exams, so the learner can have their level tested. */
    val hasLevelTest: Boolean = false,
)

enum class HomeStatus {
    LOADING,

    /** A new learner: "where do you want to start?" */
    CHOOSE_LEVEL,

    /** The learner has a level: their progress and the next lesson. */
    LEARNING,

    /** The course's files cannot be read. The rest of the app works without them. */
    NO_COURSE,
}

/** A level to start from, with one sentence about whom it is for. */
data class LevelOffer(val level: CourseLevel, val name: String, val about: String)

/** The learner's place in the course. */
data class LearnerPlace(
    val levelName: String,
    /** How many lessons of the level are finished, and how many it has. */
    val done: Int,
    val total: Int,
    /** The lesson to take next; `null` when every lesson of the course is done. */
    val next: NextLesson?,
)

data class NextLesson(val id: String, val title: String, val about: String)

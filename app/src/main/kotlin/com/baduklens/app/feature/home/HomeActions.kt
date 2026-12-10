package com.baduklens.app.feature.home

import com.baduklens.core.course.CourseLevel

/** Everything the user can do on the home screen. The screen's parts call these; nothing else. */
class HomeActions(
    /** A new learner picks the level to start from. */
    val onLevel: (CourseLevel) -> Unit = {},
    /** Opens a lesson, by its id. */
    val onOpenLesson: (String) -> Unit = {},
    /** Opens the list of all lessons. */
    val onLearn: () -> Unit = {},
    /** Opens the level test. */
    val onLevelTest: () -> Unit = {},
    /** Opens the daily training. */
    val onTrain: () -> Unit = {},
    /** The learner chooses their daily goal: this many exercises a day. */
    val onGoal: (Int) -> Unit = {},
    /** Opens the teaching game against the engine. */
    val onPlay: () -> Unit = {},
    /** Opens the camera, to read a board from a photo. */
    val onScan: () -> Unit = {},
    /** Opens the board with the engine's advice. */
    val onBoard: () -> Unit = {},
    val onSettings: () -> Unit = {},
)

package com.baduklens.app.feature.home

import com.baduklens.app.data.course.CourseFakes
import com.baduklens.app.data.course.CourseProgress
import com.baduklens.app.data.play.Mistakes
import com.baduklens.app.data.play.SavedGame
import com.baduklens.app.data.training.TrainingProgress
import com.baduklens.app.feature.training.TrainingFixtures
import com.baduklens.app.feature.training.TrainingFixtures.TODAY
import com.baduklens.core.course.CourseLevel
import com.baduklens.core.model.Stone
import com.baduklens.core.play.GameSetup
import com.baduklens.core.play.TeachingGame
import com.baduklens.core.training.Review
import com.baduklens.core.training.TrainingStats
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeUiTest {

    private fun state(progress: CourseProgress, language: String = "en") = runBlocking {
        HomeUi.of(CourseFakes.repository(), language, progress)
    }

    @Test
    fun `a new learner is asked where to start`() {
        val state = state(CourseProgress())
        assertEquals(HomeStatus.CHOOSE_LEVEL, state.status)
        assertEquals(
            listOf(
                LevelOffer(CourseLevel.BEGINNER, "Beginner", "Start here."),
                LevelOffer(CourseLevel.INTERMEDIATE, "Intermediate", "For those who know the rules."),
            ),
            state.levels,
        )
        assertNull(state.place)
    }

    @Test
    fun `a new learner has no day yet`() {
        assertNull(state(CourseProgress()).today)
    }

    @Test
    fun `before the first finished lesson there is nothing to train`() {
        val today = state(CourseProgress(level = CourseLevel.BEGINNER)).today
        assertEquals(TodayUi(solved = 0, goal = TrainingStats.DEFAULT_GOAL, streak = 0, waiting = 0, canTrain = false), today)
    }

    @Test
    fun `the day shows the goal, the days in a row and what the training has ready`() {
        val progress = CourseProgress(done = setOf("numbers", "stones"), level = CourseLevel.BEGINNER)
        val training = TrainingProgress(
            reviews = mapOf("numbers/sum" to Review(2, TODAY + 3), "first-exam#count" to Review(1, TODAY)),
            stats = TrainingStats(solved = 30, day = TODAY, solvedOfDay = 4, goal = 5, streakDay = TODAY - 1, streak = 6, bestStreak = 6),
        )
        val state = runBlocking { HomeUi.of(TrainingFixtures.repository(), "en", progress, training, TODAY) }
        // Of the eight exercises of the two lessons one comes back only in three days.
        assertEquals(TodayUi(solved = 4, goal = 5, streak = 6, waiting = 7, canTrain = true), state.today)
        assertEquals(TrainingStats.GOALS, state.today!!.goals)
    }

    @Test
    fun `yesterday's count is not today's, and a missed day ends the days in a row`() {
        val progress = CourseProgress(done = setOf("numbers"), level = CourseLevel.BEGINNER)
        val training = TrainingProgress(stats = TrainingStats(solved = 30, day = TODAY - 2, solvedOfDay = 12, streakDay = TODAY - 2, streak = 6, bestStreak = 6))
        val today = runBlocking { HomeUi.of(TrainingFixtures.repository(), "en", progress, training, TODAY) }.today!!
        assertEquals(0, today.solved)
        assertEquals(0, today.streak)
    }

    @Test
    fun `a mistake from a game of their own gives the learner something to train`() {
        val progress = CourseProgress(level = CourseLevel.BEGINNER)
        val today = runBlocking {
            HomeUi.of(TrainingFixtures.repository(), "en", progress, TrainingProgress(), TODAY, own = listOf(Mistakes.capture()))
        }.today!!

        assertTrue("no lesson is finished, but the game left an exercise", today.canTrain)
        assertEquals(1, today.waiting)
    }

    @Test
    fun `the card of the teaching game offers what is saved on the phone`() {
        val game = TeachingGame.start(GameSetup(), now = 1_000L)

        assertNull("nothing is offered until the phone has answered", HomeUi.playOffer(null))
        assertEquals(PlayOffer.NEW, HomeUi.playOffer(SavedGame(null)))
        assertEquals(PlayOffer.CONTINUE, HomeUi.playOffer(SavedGame(game)))
        assertEquals(PlayOffer.REVIEW, HomeUi.playOffer(SavedGame(game.resign(Stone.BLACK))))
    }

    @Test
    fun `a learner with a level sees their progress and the next lesson`() {
        val state = state(CourseProgress(done = setOf("stones"), level = CourseLevel.BEGINNER))
        assertEquals(HomeStatus.LEARNING, state.status)
        assertEquals(LearnerPlace("Beginner", done = 1, total = 2, next = NextLesson("capture", "Capturing", "How stones are taken.")), state.place)
    }

    @Test
    fun `starting higher up skips the easier lessons`() {
        val state = state(CourseProgress(level = CourseLevel.INTERMEDIATE))
        assertEquals(LearnerPlace("Intermediate", done = 0, total = 1, next = NextLesson("races", "Races", "Who is faster.")), state.place)
    }

    @Test
    fun `a finished level leads on to the next one`() {
        val state = state(CourseProgress(done = setOf("stones", "capture"), level = CourseLevel.BEGINNER))
        assertEquals("Intermediate", state.place?.levelName)
        assertEquals("races", state.place?.next?.id)
    }

    @Test
    fun `when every lesson is done there is no next lesson`() {
        val state = state(CourseProgress(done = setOf("stones", "capture", "races"), level = CourseLevel.INTERMEDIATE))
        assertEquals(LearnerPlace("Intermediate", done = 1, total = 1, next = null), state.place)
    }

    @Test
    fun `the words follow the language, and English fills the gaps`() {
        val start = state(CourseProgress(level = CourseLevel.BEGINNER), language = "es")
        assertEquals(LearnerPlace("Principiante", 0, 2, NextLesson("stones", "Piedras", "Qué es una piedra.")), start.place)

        val second = state(CourseProgress(setOf("stones"), CourseLevel.BEGINNER), language = "es")
        assertEquals("Capturing", second.place?.next?.title)
    }

    @Test
    fun `without the course's files the home screen has no course to show`() {
        val state = runBlocking { HomeUi.of(CourseFakes.repository(emptyMap()), "en", CourseProgress(level = CourseLevel.BEGINNER)) }
        assertEquals(HomeStatus.NO_COURSE, state.status)
    }
}

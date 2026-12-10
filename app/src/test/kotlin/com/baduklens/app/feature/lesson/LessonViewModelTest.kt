package com.baduklens.app.feature.lesson

import androidx.lifecycle.SavedStateHandle
import com.baduklens.app.data.course.FakeCourseProgress
import com.baduklens.app.data.training.FakeTraining
import com.baduklens.app.feature.training.TrainingFixtures
import com.baduklens.app.feature.training.TrainingFixtures.TODAY
import com.baduklens.app.feature.training.TrainingFixtures.at
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** What finishing a lesson leaves behind, without a device: the view model is driven as the screen drives it. */
@OptIn(ExperimentalCoroutinesApi::class)
class LessonViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val progress = FakeCourseProgress.beginner()
    private val training = FakeTraining()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** The view model of lesson [lessonId], with the screen watching it in English. */
    private fun TestScope.open(lessonId: String): LessonViewModel {
        val saved = SavedStateHandle(mapOf(LessonViewModel.LESSON_ID to lessonId))
        val model = LessonViewModel(TrainingFixtures.repository(), progress, training, { TODAY }, saved)
        backgroundScope.launch(dispatcher) { model.state.collect {} }
        model.onLanguage("en")
        return model
    }

    /** Goes through the lesson "stones" up to its last step, solved: a page, a quiz, a tap step and a problem. */
    private fun TestScope.solveStones(model: LessonViewModel) {
        model.onNext()
        model.onChoose(2)
        model.onNext()
        model.onBoardTap(at("E4"))
        model.onNext()
        model.onBoardTap(at("E3"))
        advanceTimeBy(1_000)
    }

    @Test
    fun `finishing a lesson marks it done and counts its exercises for the day`() = runTest(dispatcher) {
        val model = open("stones")
        solveStones(model)
        assertNull("the last step is solved, but \"Finish\" was not tapped", model.state.value.end)
        assertTrue(progress.now.value.done.isEmpty())

        model.onNext()

        assertNotNull(model.state.value.end)
        assertEquals(setOf("stones"), progress.now.value.done)
        assertEquals("three exercises; the page is none", 3, training.now.value.stats.solvedOn(TODAY))
        assertTrue("the daily training asks them as new exercises", training.now.value.reviews.isEmpty())
    }

    @Test
    fun `a second tap on finish counts nothing twice`() = runTest(dispatcher) {
        val model = open("stones")
        solveStones(model)
        model.onNext()
        model.onNext()
        assertEquals(3, training.now.value.stats.solvedOn(TODAY))
    }

    @Test
    fun `a lesson that is left before its end counts nothing`() = runTest(dispatcher) {
        val model = open("stones")
        model.onNext()
        model.onChoose(2)
        model.onNext()
        assertEquals(0, training.now.value.stats.solvedOn(TODAY))
        assertTrue(progress.now.value.done.isEmpty())
    }
}

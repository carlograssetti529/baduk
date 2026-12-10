package com.baduklens.app.feature.exam

import androidx.lifecycle.SavedStateHandle
import com.baduklens.app.data.course.CourseProgress
import com.baduklens.app.data.course.ExamScore
import com.baduklens.app.data.course.ProgressRepository
import com.baduklens.app.feature.exam.ExamFixtures.at
import com.baduklens.core.course.CourseLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** The exam screen from the first page to the result, without a device: the view model is driven as the screen drives it. */
@OptIn(ExperimentalCoroutinesApi::class)
class ExamViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val progress = FakeProgress()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** The view model of exam [examId], with the screen watching it in English. */
    private fun TestScope.open(examId: String, saved: SavedStateHandle = SavedStateHandle(mapOf(ExamViewModel.EXAM_ID to examId))): ExamViewModel {
        val model = ExamViewModel(ExamFixtures.repository(), progress, saved)
        backgroundScope.launch(dispatcher) { model.state.collect {} }
        model.onLanguage("en")
        return model
    }

    /** Answers the question on the screen - rightly or not - the way a learner does: by its words. */
    private fun TestScope.answer(model: ExamViewModel, rightly: Boolean) {
        when (val ask = model.state.value.question!!.text) {
            "How many?" -> model.onChoose(if (rightly) 2 else 1)
            "Deep?" -> model.onChoose(if (rightly) 1 else 2)
            "Deeper?" -> model.onChoose(if (rightly) 2 else 1)
            "Tap it." -> model.onBoardTap(at(if (rightly) "E4" else "A9"))
            "Take the stone." -> model.onBoardTap(at(if (rightly) "E3" else "A9"))
            "Take two stones." -> {
                model.onBoardTap(at(if (rightly) "C2" else "D1"))
                advanceTimeBy(1_000) // the exam's reply appears after a moment
                if (rightly) model.onBoardTap(at("E1"))
            }
            else -> error("a question the test does not know: $ask")
        }
        advanceTimeBy(1_000)
    }

    /** Sits the whole exam. [rightly] says for every question, by its number from 1, how it is answered. */
    private fun TestScope.sit(model: ExamViewModel, rightly: (Int) -> Boolean) {
        model.onStart()
        while (model.state.value.status == ExamStatus.QUESTIONS) {
            answer(model, rightly(model.state.value.questionNumber))
            assertTrue("an answered question lets the learner go on", model.state.value.question!!.canGoOn)
            model.onNext()
        }
    }

    @Test
    fun `an exam opens with what it asks`() = runTest(dispatcher) {
        val state = open("first-exam").state.value
        assertEquals(ExamStatus.INTRO, state.status)
        assertEquals("First exam", state.title)
        assertEquals(ExamIntro("Four questions.", questions = 3, needed = 2, isLevelTest = false, best = null), state.intro)
    }

    @Test
    fun `an exam the course does not have is reported`() = runTest(dispatcher) {
        assertEquals(ExamStatus.MISSING, open("no-such-exam").state.value.status)
    }

    @Test
    fun `right answers pass the exam, and the result is remembered`() = runTest(dispatcher) {
        val model = open("first-exam")
        sit(model) { true }
        val state = model.state.value
        assertEquals(ExamStatus.RESULT, state.status)
        assertEquals(ExamResultUi(right = 3, of = 3, needed = 2, passed = true), state.result)
        assertEquals(mapOf("first-exam" to ExamScore(3, 3, passed = true)), progress.now.value.exams)
    }

    @Test
    fun `wrong answers fail it and name the lessons to look at again`() = runTest(dispatcher) {
        val model = open("first-exam")
        sit(model) { number -> number == 1 }
        val result = model.state.value.result!!
        assertEquals(1, result.right)
        assertEquals(false, result.passed)
        assertTrue(result.repeat.isNotEmpty())
        assertTrue(result.repeat.all { it.title in setOf("Numbers", "Stones") })
        assertEquals(ExamScore(1, 3, passed = false), progress.now.value.exams["first-exam"])
    }

    @Test
    fun `a worse sitting does not replace the best one, and the first page shows the best`() = runTest(dispatcher) {
        val model = open("first-exam")
        sit(model) { true }
        sit(model) { false }
        assertEquals(0, model.state.value.result!!.right)
        assertEquals(ExamScore(3, 3, passed = true), progress.now.value.exams["first-exam"])
        assertEquals(ExamScore(3, 3, passed = true), open("first-exam").state.value.intro!!.best)
    }

    @Test
    fun `not knowing is a wrong answer`() = runTest(dispatcher) {
        val model = open("first-exam")
        model.onStart()
        repeat(3) {
            model.onSkip()
            assertEquals(false, model.state.value.question!!.feedback?.isRight)
            model.onNext()
        }
        assertEquals(0, model.state.value.result!!.right)
    }

    @Test
    fun `a sitting the system interrupted goes on where it was`() = runTest(dispatcher) {
        val saved = SavedStateHandle(mapOf(ExamViewModel.EXAM_ID to "first-exam"))
        val before = open("first-exam", saved)
        before.onStart()
        answer(before, rightly = true)
        before.onNext()
        val second = before.state.value.question!!.text

        val after = open("first-exam", saved)
        assertEquals(ExamStatus.QUESTIONS, after.state.value.status)
        assertEquals(2, after.state.value.questionNumber)
        assertEquals(second, after.state.value.question!!.text)

        answer(after, rightly = true)
        after.onNext()
        answer(after, rightly = true)
        after.onNext()
        assertEquals("the answer given before the interruption counts", 3, after.state.value.result!!.right)

        val later = open("first-exam", saved)
        assertEquals("the result is still there", ExamStatus.RESULT, later.state.value.status)
        assertEquals(3, later.state.value.result!!.right)
    }

    @Test
    fun `the level test names a level, and the learner can take it`() = runTest(dispatcher) {
        val model = open(ExamPapers.LEVEL_TEST)
        assertEquals(ExamIntro("", questions = 4, needed = 0, isLevelTest = true), model.state.value.intro)
        sit(model) { true }
        val result = model.state.value.result!!
        assertNull("nobody passes or fails a level test", result.passed)
        assertEquals("Intermediate", result.level!!.name)
        assertTrue(result.level!!.topOfCourse)
        assertTrue("a level test leaves no score", progress.now.value.exams.isEmpty())

        model.onAcceptLevel()
        assertEquals(CourseLevel.INTERMEDIATE, progress.now.value.level)
    }

    @Test
    fun `the level test stops at the first level that goes badly`() = runTest(dispatcher) {
        val model = open(ExamPapers.LEVEL_TEST)
        sit(model) { number -> number == 1 }
        val result = model.state.value.result!!
        assertEquals("Beginner", result.level!!.name)
        assertEquals(listOf(LevelRow("Beginner", 1, 2, enough = false)), result.level!!.rows)
        assertEquals(2, result.of)
    }

    /** Remembers the progress as long as the test runs. */
    private class FakeProgress : ProgressRepository {
        val now = MutableStateFlow(CourseProgress())
        override val progress: Flow<CourseProgress> = now

        override suspend fun markDone(lessonId: String) = now.update { it.copy(done = it.done + lessonId) }

        override suspend fun chooseLevel(level: CourseLevel) = now.update { it.copy(level = level) }

        override suspend fun saveExam(examId: String, score: ExamScore) = now.update {
            if (score.isBetterThan(it.exams[examId])) it.copy(exams = it.exams + (examId to score)) else it
        }
    }
}

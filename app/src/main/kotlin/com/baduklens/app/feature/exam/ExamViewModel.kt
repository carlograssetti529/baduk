package com.baduklens.app.feature.exam

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.baduklens.app.appContainer
import com.baduklens.app.data.course.CourseRepository
import com.baduklens.app.data.course.ExamScore
import com.baduklens.app.data.course.ProgressRepository
import com.baduklens.app.data.training.DrillKeys
import com.baduklens.app.data.training.TrainingRepository
import com.baduklens.app.feature.lesson.StepProgress
import com.baduklens.core.course.LessonTexts
import com.baduklens.core.model.Point
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Runs one exam: loads it, passes the learner's answers to [ExamSession], and remembers the
 * result. What an answer means is decided in [ExamSession]; what is shown, in [ExamUi] and [ExamStates].
 *
 * @param today the day, as `LocalDate.toEpochDay()` counts it.
 */
class ExamViewModel(
    private val course: CourseRepository,
    private val progress: ProgressRepository,
    private val training: TrainingRepository,
    private val today: () -> Long,
    private val saved: SavedStateHandle,
) : ViewModel() {

    private val examId: String = saved.get<String>(EXAM_ID).orEmpty()

    private val loaded = MutableStateFlow<LoadedExam?>(null)
    private val session = MutableStateFlow<ExamSession?>(null)
    private val outcome = MutableStateFlow<ExamOutcome?>(null)
    private val missing = MutableStateFlow(false)

    private var language: String? = null
    private var reply: Job? = null

    val state: StateFlow<ExamUiState> = combine(loaded, session, outcome, missing, progress.progress) { loaded, session, outcome, missing, progress ->
        when {
            missing -> ExamUiState(ExamStatus.MISSING)
            loaded == null -> ExamUiState()
            else -> ExamStates.of(course, loaded, session, outcome, best = progress.exams[examId])
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExamUiState())

    /** The screen says in which language it shows its texts ("en", "es", "ko"); the exam's words follow. */
    fun onLanguage(language: String) {
        if (language == this.language) return
        this.language = language
        viewModelScope.launch {
            val paper = loaded.value?.paper ?: ExamPapers.of(course, examId)
            if (paper == null) {
                missing.value = true
                return@launch
            }
            val texts = HashMap<String, LessonTexts>()
            paper.pools.forEach { pool -> course.examTexts(pool.examId, language)?.let { texts[pool.examId] = it } }
            val first = loaded.value == null
            loaded.value = LoadedExam(paper, texts, language)
            if (first) restore(paper)
        }
    }

    /** Starts a sitting: the first one, or another one after a result. */
    fun onStart() {
        val paper = loaded.value?.paper ?: return
        val seed = System.nanoTime()
        saved[SEED] = seed
        saved[ANSWERS] = BooleanArray(0)
        saved[FINISHED] = false
        outcome.value = null
        session.value = paper.start(seed)
    }

    fun onBoardTap(point: Point) = change { it.tap(point) }

    fun onChoose(option: Int) = change { it.choose(option) }

    fun onSkip() = change { it.skip() }

    /** "Next" - and after the last question "Finish": the result is worked out and remembered. */
    fun onNext() {
        val now = session.value ?: return
        if (!now.isOver) return change { it.next() }
        if (outcome.value != null) return // a second tap on "Finish": the sitting is counted once
        val paper = loaded.value?.paper ?: return
        val result = ExamOutcomes.of(paper, now)
        saved[FINISHED] = true
        outcome.value = result
        viewModelScope.launch {
            // Every answer goes into the daily training: a question that went wrong comes back there soon.
            val answers = now.asked.zip(now.answers) { asked, right -> DrillKeys.ofExam(asked.examId, asked.question.id) to right }.toMap()
            training.record(answers, solved = result.right, today())
            result.passed?.let { passed -> progress.saveExam(examId, ExamScore(result.right, result.of, passed)) }
        }
    }

    /** After a level test: the learner takes the level the test found. */
    fun onAcceptLevel() {
        val level = outcome.value?.level ?: return
        viewModelScope.launch { progress.chooseLevel(level) }
    }

    private fun change(action: (ExamSession) -> ExamSession) {
        val before = session.value ?: return
        val after = action(before)
        if (after === before) return
        session.value = after
        saved[ANSWERS] = after.answers.toBooleanArray()
        reply?.cancel()
        if ((after.progress as? StepProgress.Play)?.awaitingReply == true) {
            // The learner's stone is shown alone for a moment, so that they see what the exam answers.
            reply = viewModelScope.launch {
                delay(REPLY_DELAY_MS)
                session.update { it?.replied() }
            }
        }
    }

    /** After the app was closed by the system in the middle of a sitting: the same questions, and the answers so far. */
    private fun restore(paper: ExamPaper) {
        val seed = saved.get<Long>(SEED) ?: return
        val restored = paper.resume(seed, saved.get<BooleanArray>(ANSWERS)?.toList().orEmpty()) ?: return
        session.value = restored
        if (saved.get<Boolean>(FINISHED) == true && restored.isOver) outcome.value = ExamOutcomes.of(paper, restored)
    }

    companion object {
        /** The name of the screen's argument: the id of the exam to sit, or [ExamPapers.LEVEL_TEST]. */
        const val EXAM_ID = "examId"

        private const val SEED = "seed"
        private const val ANSWERS = "answers"
        private const val FINISHED = "finished"
        private const val REPLY_DELAY_MS = 450L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                ExamViewModel(container.course, container.courseProgress, container.training, container.today, createSavedStateHandle())
            }
        }
    }
}

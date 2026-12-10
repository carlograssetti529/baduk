package com.baduklens.app.feature.lesson

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.baduklens.app.appContainer
import com.baduklens.app.data.course.CourseRepository
import com.baduklens.app.data.course.ProgressRepository
import com.baduklens.app.data.training.TrainingRepository
import com.baduklens.core.course.LessonTexts
import com.baduklens.core.course.PageStep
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
 * Runs one lesson: loads it, passes the learner's taps to [LessonSession], and remembers that the
 * lesson is done. What a tap means is decided in [LessonSession]; what is shown, in [LessonUi].
 *
 * @param today the day, as `LocalDate.toEpochDay()` counts it.
 */
class LessonViewModel(
    private val course: CourseRepository,
    private val progress: ProgressRepository,
    private val training: TrainingRepository,
    private val today: () -> Long,
    private val saved: SavedStateHandle,
) : ViewModel() {

    private val lessonId: String = saved.get<String>(LESSON_ID).orEmpty()

    private val session = MutableStateFlow<LessonSession?>(null)
    private val words = MutableStateFlow<Words?>(null)
    private val finished = MutableStateFlow(saved.get<Boolean>(FINISHED) ?: false)
    private val missing = MutableStateFlow(false)

    private var language: String? = null
    private var reply: Job? = null

    val state: StateFlow<LessonUiState> = combine(session, words, finished, missing) { session, words, finished, missing ->
        when {
            missing -> LessonUiState(status = LessonStatus.MISSING)
            session == null || words == null -> LessonUiState()
            else -> LessonUi.of(session, words.texts, words.end.takeIf { finished })
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LessonUiState())

    /**
     * The screen says in which language it shows its texts ("en", "es", "ko"); the lesson's words
     * follow. Called again when the user changes the language - the learner stays on their step.
     */
    fun onLanguage(language: String) {
        if (language == this.language) return
        this.language = language
        viewModelScope.launch {
            val lesson = session.value?.lesson ?: course.lesson(lessonId)
            val texts = course.texts(lessonId, language)
            if (lesson == null || texts == null) {
                missing.value = true
                return@launch
            }
            // The step that was open is kept; a lesson that has become shorter since then starts at its last step.
            val step = (saved.get<Int>(STEP) ?: 0).coerceIn(0, lesson.steps.lastIndex)
            if (session.value == null) session.value = LessonSession.start(lesson, step)
            words.value = Words(texts, LessonEnds.of(course, lessonId, texts.title, language))
        }
    }

    fun onBoardTap(point: Point) = change { it.tap(point) }

    fun onChoose(option: Int) = change { it.choose(option) }

    fun onRetry() = change { it.retry() }

    fun onShowAnswer() = change { it.showAnswer() }

    fun onHint() = change { it.showHint() }

    fun onPrevious() = change { it.previous() }

    /** "Next" - and on the last step "Finish": the lesson is done, and the learner sees what comes next. */
    fun onNext() {
        val now = session.value ?: return
        if (!now.isComplete) return change { it.next() }
        if (finished.value) return // a second tap on "Finish": the lesson is counted once
        finished.value = true
        saved[FINISHED] = true
        viewModelScope.launch {
            progress.markDone(lessonId)
            // The lesson's exercises count for the learner's daily goal. From now on the daily training asks them again.
            training.record(emptyMap(), solved = now.lesson.steps.count { it !is PageStep }, today())
        }
    }

    private fun change(action: (LessonSession) -> LessonSession) {
        val before = session.value ?: return
        val after = action(before)
        if (after === before) return
        session.value = after
        saved[STEP] = after.index
        reply?.cancel()
        if ((after.progress as? StepProgress.Play)?.awaitingReply == true) {
            // The learner's stone is shown alone for a moment, so that they see what the lesson answers.
            reply = viewModelScope.launch {
                delay(REPLY_DELAY_MS)
                session.update { it?.replied() }
            }
        }
    }

    /** What depends on the language: the lesson's words, and the titles on the page after the last step. */
    private class Words(val texts: LessonTexts, val end: LessonEnd)

    companion object {
        /** The name of the screen's argument: the id of the lesson to show. */
        const val LESSON_ID = "lessonId"

        private const val STEP = "step"
        private const val FINISHED = "finished"
        private const val REPLY_DELAY_MS = 450L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                LessonViewModel(container.course, container.courseProgress, container.training, container.today, createSavedStateHandle())
            }
        }
    }
}

package com.baduklens.app.feature.training

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.baduklens.app.appContainer
import com.baduklens.app.data.course.CourseRepository
import com.baduklens.app.data.course.ProgressRepository
import com.baduklens.app.data.play.MistakeBook
import com.baduklens.app.data.training.TrainingRepository
import com.baduklens.core.course.LessonTexts
import com.baduklens.core.model.Point
import com.baduklens.core.training.DrillPicker
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Runs a session of the daily training: picks the exercises, passes the learner's answers to
 * [TrainingSession], and remembers how every exercise went - at once, so that nothing is lost
 * when the learner leaves in the middle. What is shown is decided in [TrainingUi].
 *
 * @param today the day, as `LocalDate.toEpochDay()` counts it.
 * @param seed mixes the exercises of a session.
 */
class TrainingViewModel(
    private val course: CourseRepository,
    private val courseProgress: ProgressRepository,
    private val training: TrainingRepository,
    /** The learner's mistakes from their own games: they are asked before anything else that is new. */
    private val mistakes: MistakeBook,
    private val today: () -> Long,
    private val seed: () -> Long = System::nanoTime,
) : ViewModel() {

    /** A session, and whether the learner has gone on from its last exercise to the result. */
    private data class Stage(val session: TrainingSession, val finished: Boolean = false)

    private val stage = MutableStateFlow<Stage?>(null)
    private val words = MutableStateFlow<Map<String, LessonTexts>>(emptyMap())
    private val empty = MutableStateFlow(false)

    private var language: String? = null
    private var deck: List<String> = emptyList()
    private var reply: Job? = null

    val state: StateFlow<TrainingUiState> = combine(stage, words, empty, training.progress) { stage, words, empty, progress ->
        when {
            empty -> TrainingUiState(TrainingStatus.EMPTY)
            stage == null -> TrainingUiState()
            stage.finished -> TrainingUi.end(stage.session, deck, progress, today())
            else -> TrainingUi.exercises(stage.session, words)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TrainingUiState())

    /** The screen says in which language it shows its texts ("en", "es", "ko"); the exercises' words follow. */
    fun onLanguage(language: String) {
        if (language == this.language) return
        this.language = language
        viewModelScope.launch {
            val running = stage.value
            if (running == null) start(language) else words.value = wordsOf(running.session.queue, language)
        }
    }

    /** "Train more": another session. */
    fun onAgain() {
        val language = language ?: return
        viewModelScope.launch { start(language) }
    }

    /** Picks the exercises of a session and shows the first one - with its words, so that no exercise appears without its question. */
    private suspend fun start(language: String) {
        val items = TrainingDeck.of(course, courseProgress.progress.first().done, mistakes.mistakes.first())
        deck = items.map { it.key }
        val byKey = items.associateBy { it.key }
        val queue = DrillPicker.pick(deck, training.progress.first().reviews, today(), SESSION_SIZE, seed()).mapNotNull(byKey::get)
        empty.value = queue.isEmpty()
        if (queue.isEmpty()) return
        words.value = wordsOf(queue, language)
        reply?.cancel()
        stage.value = Stage(TrainingSession(queue))
    }

    /**
     * The words of the lessons and exams the exercises of [queue] are from, by [DrillItem.wordsKey].
     * A position from the learner's own game has none: the screen makes its words.
     */
    private suspend fun wordsOf(queue: List<DrillItem>, language: String): Map<String, LessonTexts> =
        queue.filter { it.own == null }.distinctBy { it.wordsKey }.mapNotNull { item ->
            val texts = if (item.fromExam) course.examTexts(item.source, language) else course.texts(item.source, language)
            texts?.let { item.wordsKey to it }
        }.toMap()

    fun onBoardTap(point: Point) = change { it.tap(point) }

    fun onChoose(option: Int) = change { it.choose(option) }

    fun onRetry() = change { it.retry() }

    fun onShowAnswer() = change { it.showAnswer() }

    fun onHint() = change { it.showHint() }

    fun onSkip() = change { it.skip() }

    /** "Next" - and after the last exercise "Finish": the page with the result. */
    fun onNext() {
        val now = stage.value ?: return
        stage.value = if (now.session.isComplete) now.copy(finished = true) else now.copy(session = now.session.next())
    }

    private fun change(action: (DrillRun) -> DrillRun) {
        val before = stage.value?.takeIf { !it.finished }?.session ?: return
        val after = before.act(action)
        if (after === before) return
        settle(before, after)
        reply?.cancel()
        if (after.run.awaitingReply) {
            // The learner's stone is shown alone for a moment, so that they see what is answered.
            reply = viewModelScope.launch {
                delay(REPLY_DELAY_MS)
                val waiting = stage.value?.session ?: return@launch
                settle(waiting, waiting.act { it.replied() })
            }
        }
    }

    /** Shows [after], and stores what the step from [before] has settled: an exercise's result, a right answer. */
    private fun settle(before: TrainingSession, after: TrainingSession) {
        stage.value = Stage(after)
        val results = after.results - before.results.keys
        val solved = after.solved - before.solved
        if (results.isNotEmpty() || solved > 0) viewModelScope.launch { training.record(results, solved, today()) }
    }

    companion object {
        /** A session asks this many exercises: about five minutes. */
        const val SESSION_SIZE = 10

        private const val REPLY_DELAY_MS = 450L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                TrainingViewModel(container.course, container.courseProgress, container.training, container.mistakes, container.today)
            }
        }
    }
}

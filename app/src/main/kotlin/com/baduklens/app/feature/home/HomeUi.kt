package com.baduklens.app.feature.home

import com.baduklens.app.data.course.CoursePath
import com.baduklens.app.data.course.CourseProgress
import com.baduklens.app.data.course.CourseRepository
import com.baduklens.app.data.play.SavedGame
import com.baduklens.app.data.training.TrainingProgress
import com.baduklens.app.feature.training.TrainingDeck
import com.baduklens.core.play.Mistake
import com.baduklens.core.training.DrillPicker

/** Puts the course, its words, the learner's progress and their training together into what the home screen shows. */
internal object HomeUi {

    /**
     * @param language the language of the words: "en", "es" or "ko".
     * @param today the day, as `LocalDate.toEpochDay()` counts it.
     * @param own the learner's mistakes from their own games: the training asks them too.
     */
    suspend fun of(
        course: CourseRepository,
        language: String,
        progress: CourseProgress,
        training: TrainingProgress = TrainingProgress(),
        today: Long = 0,
        own: List<Mistake> = emptyList(),
    ): HomeUiState {
        val outline = course.outline()
        if (outline.levels.isEmpty()) return HomeUiState(HomeStatus.NO_COURSE)
        val names = course.names(language)
        val hasLevelTest = outline.examIds.isNotEmpty()

        if (progress.level == null) {
            val offers = outline.levels.map { LevelOffer(it.level, names.level(it.level) ?: it.level.id, names.levelAbout(it.level).orEmpty()) }
            return HomeUiState(HomeStatus.CHOOSE_LEVEL, levels = offers, hasLevelTest = hasLevelTest)
        }

        val nextId = CoursePath.nextLesson(outline, progress)
        val level = CoursePath.currentLevel(outline, progress)?.let(outline::level) ?: outline.levels.first()
        val next = nextId?.let { id ->
            val texts = course.texts(id, language)
            NextLesson(id, texts?.title ?: id, texts?.about.orEmpty())
        }
        val place = LearnerPlace(
            levelName = names.level(level.level) ?: level.level.id,
            done = CoursePath.doneIn(level, progress),
            total = level.lessonIds.size,
            next = next,
        )
        return HomeUiState(HomeStatus.LEARNING, place = place, hasLevelTest = hasLevelTest, today = todayOf(course, progress, training, today, own))
    }

    /** What the card of the teaching game offers for the [saved] game; `null` while the phone has not been asked. */
    fun playOffer(saved: SavedGame?): PlayOffer? {
        val game = (saved ?: return null).game
        return when {
            game == null -> PlayOffer.NEW
            game.isOver -> PlayOffer.REVIEW
            else -> PlayOffer.CONTINUE
        }
    }

    private suspend fun todayOf(
        course: CourseRepository,
        progress: CourseProgress,
        training: TrainingProgress,
        today: Long,
        own: List<Mistake>,
    ): TodayUi {
        val deck = TrainingDeck.of(course, progress.done, own).map { it.key }
        val stats = training.stats
        return TodayUi(
            solved = stats.solvedOn(today),
            goal = stats.goal,
            streak = stats.streakOn(today),
            waiting = DrillPicker.waiting(deck, training.reviews, today),
            canTrain = deck.isNotEmpty(),
        )
    }
}

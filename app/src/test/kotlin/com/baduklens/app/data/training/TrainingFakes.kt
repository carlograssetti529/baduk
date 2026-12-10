package com.baduklens.app.data.training

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** The training's memory for tests: it changes as the real one does, but lives as long as the test. */
internal class FakeTraining(start: TrainingProgress = TrainingProgress()) : TrainingRepository {
    val now = MutableStateFlow(start)
    override val progress: Flow<TrainingProgress> = now

    override suspend fun record(results: Map<String, Boolean>, solved: Int, today: Long) =
        now.update { TrainingChanges.record(it, results, solved, today) }

    override suspend fun setGoal(goal: Int, today: Long) = now.update { it.copy(stats = it.stats.withGoal(goal, today)) }
}

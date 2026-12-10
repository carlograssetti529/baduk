package com.baduklens.app.feature.training

/**
 * A session of the daily training while the learner goes through it: a handful of exercises, one
 * after another. An exercise that went wrong is asked once more at the end of the session.
 * Immutable - every action returns the next state.
 *
 * There is no Android in here, so the rules of a session are tested on their own (TrainingSessionTest).
 */
data class TrainingSession(
    /** The exercises in the order they are asked. It grows by the ones that are asked once more. */
    val queue: List<DrillItem>,
    val index: Int = 0,
    val run: DrillRun = DrillRun.start(queue[index]),
    /** How every exercise went when it was first asked, by its key: `true` = right at the first try. */
    val results: Map<String, Boolean> = emptyMap(),
    /** How many times the learner gave a right answer in this session, the repeats included. */
    val solved: Int = 0,
) {
    val isLastItem: Boolean
        get() = index == queue.lastIndex

    /** The learner is through with the last exercise. */
    val isComplete: Boolean
        get() = isLastItem && run.isOver

    /** The learner does something with the exercise on the screen. */
    fun act(action: (DrillRun) -> DrillRun): TrainingSession {
        val next = action(run)
        if (next === run) return this
        val moved = copy(run = next)
        return if (next.isOver && !run.isOver) moved.settled() else moved
    }

    /** The exercise on the screen has just come to its end: its result is noted. */
    private fun settled(): TrainingSession {
        val clean = run.clean ?: return this
        val key = run.item.key
        val first = key !in results
        return copy(
            results = if (first) results + (key to clean) else results,
            solved = solved + if (run.solved) 1 else 0,
            queue = if (first && !clean) queue + run.item else queue,
        )
    }

    /** The next exercise. Nothing changes while this one is not over, and after the last one. */
    fun next(): TrainingSession =
        if (!run.isOver || isLastItem) this else copy(index = index + 1, run = DrillRun.start(queue[index + 1]))

    /** Of the exercises the session set out with: how many were right at the first try. */
    val rightAtFirstTry: Int
        get() = results.count { it.value }
}

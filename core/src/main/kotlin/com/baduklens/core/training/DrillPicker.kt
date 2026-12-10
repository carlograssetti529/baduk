package com.baduklens.core.training

import kotlin.random.Random

/** Chooses the exercises of one session of the daily training. */
object DrillPicker {

    /** A session keeps this many places for exercises the learner was never asked, if there are any. */
    private const val NEW_PLACES = 3

    /**
     * @param deck the keys of every exercise the learner may be asked, in the order of the course.
     * @param reviews what is remembered about them; an exercise without an entry was never asked.
     * @return at most [size] keys, mixed by [seed]: first the exercises that are due (the longest
     *   overdue first), then exercises never asked (in the order of the course), and - if places
     *   are left - the ones that will be due soonest.
     */
    fun pick(deck: List<String>, reviews: Map<String, Review>, today: Long, size: Int, seed: Long): List<String> {
        val fresh = deck.filter { it !in reviews }
        val asked = deck.filter { it in reviews }.sortedWith(compareBy({ reviews.getValue(it).due }, { reviews.getValue(it).box }))
        val due = asked.filter { reviews.getValue(it).due <= today }
        val later = asked.drop(due.size)

        val picked = ArrayList<String>(size)
        picked += due.take(size - minOf(NEW_PLACES, fresh.size, size))
        val dueFirst = picked.size
        picked += fresh.take(size - picked.size)
        picked += due.drop(dueFirst).take(size - picked.size)
        picked += later.take(size - picked.size)
        return picked.shuffled(Random(seed))
    }

    /** How many exercises of [deck] wait for the learner on [today]: the ones that are due, and the ones never asked. */
    fun waiting(deck: List<String>, reviews: Map<String, Review>, today: Long): Int =
        deck.count { ReviewSchedule.isDue(reviews[it], today) }
}

package com.baduklens.core.training

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DrillPickerTest {

    private val today = 20_000L
    private val deck = (1..20).map { "e$it" }

    private fun pick(reviews: Map<String, Review>, size: Int = 10, seed: Long = 1) = DrillPicker.pick(deck, reviews, today, size, seed)

    @Test
    fun `a learner who was never asked gets the first exercises of the course`() {
        assertEquals(deck.take(10).toSet(), pick(emptyMap()).toSet())
    }

    @Test
    fun `exercises that are due come before new ones, but three places stay for new ones`() {
        val reviews = deck.take(12).associateWith { Review(2, today - 1) }
        val picked = pick(reviews)
        assertEquals(10, picked.size)
        assertEquals(7, picked.count { it in reviews })
        assertEquals(setOf("e13", "e14", "e15"), picked.filter { it !in reviews }.toSet())
    }

    @Test
    fun `the longest overdue exercises are asked first`() {
        val reviews = deck.associateWith { key -> Review(2, today - key.drop(1).toLong()) }
        assertEquals((11..20).map { "e$it" }.toSet(), pick(reviews).toSet())
    }

    @Test
    fun `when little is due the session is filled with what is due soonest`() {
        val reviews = deck.associateWith { key -> Review(3, today + key.drop(1).toLong()) } + ("e20" to Review(1, today))
        val picked = pick(reviews, size = 4)
        assertEquals(setOf("e20", "e1", "e2", "e3"), picked.toSet())
    }

    @Test
    fun `a session never asks the same exercise twice and never more than it should`() {
        val reviews = deck.take(5).associateWith { Review(1, today) }
        val picked = pick(reviews, size = 30)
        assertEquals(deck.size, picked.size)
        assertEquals(deck.toSet(), picked.toSet())
    }

    @Test
    fun `the same seed gives the same session, another seed another order`() {
        assertEquals(pick(emptyMap(), seed = 7), pick(emptyMap(), seed = 7))
        assertTrue((1L..20L).any { pick(emptyMap(), seed = it) != pick(emptyMap(), seed = 7) })
    }

    @Test
    fun `waiting counts what is due and what was never asked`() {
        val reviews = mapOf("e1" to Review(1, today), "e2" to Review(1, today + 1), "e3" to Review(4, today - 3))
        assertEquals(19, DrillPicker.waiting(deck, reviews, today))
        assertEquals(0, DrillPicker.waiting(emptyList(), reviews, today))
    }
}

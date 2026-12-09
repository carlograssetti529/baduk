package com.baduklens.vision.internal

import org.junit.Assert.assertSame
import org.junit.Test

class BestReadingTest {

    private val balanced = bigBoard(black = 40, white = 40)
    private val whitesMissing = bigBoard(black = 40, white = 0)

    @Test
    fun `without repaired readings the original stays`() {
        val original = reading(balanced, unsure = firstPoints(5))

        assertSame(original, BestReading.choose(original, emptyList()))
    }

    @Test
    fun `a repaired reading must leave clearly fewer doubtful points`() {
        val original = reading(balanced, unsure = firstPoints(5))
        val oneFewer = reading(balanced, unsure = firstPoints(4))
        val twoFewer = reading(balanced, unsure = firstPoints(3))

        assertSame(original, BestReading.choose(original, listOf(oneFewer)))
        assertSame(twoFewer, BestReading.choose(original, listOf(oneFewer, twoFewer)))
    }

    @Test
    fun `a reading that brings the missing colour back wins even with a few doubtful points`() {
        val original = reading(whitesMissing, confidence = 0.5)
        val repaired = reading(balanced, confidence = 0.03, unsure = firstPoints(3))

        assertSame(repaired, BestReading.choose(original, listOf(repaired)))
    }

    @Test
    fun `a balanced original is not given up for a lopsided reading`() {
        val original = reading(balanced, unsure = firstPoints(8))
        val lopsided = reading(whitesMissing)

        assertSame(original, BestReading.choose(original, listOf(lopsided)))
    }

    @Test
    fun `a repair that leaves many doubtful points is ignored`() {
        val original = reading(whitesMissing)
        val messy = reading(balanced, unsure = firstPoints(11))   // more than 3 % of 361 points

        assertSame(original, BestReading.choose(original, listOf(messy)))
    }

    @Test
    fun `among equally doubtful repaired readings the more confident one is taken`() {
        val original = reading(whitesMissing)
        val weak = reading(balanced, confidence = 0.2)
        val strong = reading(balanced, confidence = 0.8)

        assertSame(strong, BestReading.choose(original, listOf(weak, strong)))
    }

    @Test
    fun `when every reading is lopsided the original stays`() {
        val original = reading(whitesMissing, confidence = 0.5)
        val alsoLopsided = reading(bigBoard(black = 40, white = 1), confidence = 0.9)

        assertSame(original, BestReading.choose(original, listOf(alsoLopsided)))
    }
}

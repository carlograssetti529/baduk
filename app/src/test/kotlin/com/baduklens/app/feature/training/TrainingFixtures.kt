package com.baduklens.app.feature.training

import com.baduklens.app.data.course.CourseFakes
import com.baduklens.app.data.course.CourseRepository
import com.baduklens.app.feature.exam.ExamFixtures
import com.baduklens.core.model.Point
import com.baduklens.core.notation.GtpCoordinates
import kotlinx.coroutines.runBlocking

/**
 * The course of the exam tests (see [ExamFixtures]) with two of its lessons written out, for the
 * tests of the daily training. With both lessons finished the training can ask, in this order:
 *
 *     numbers/sum, first-exam#count,
 *     stones/count, stones/weakest, stones/capture, first-exam#weakest, first-exam#capture, first-exam#chase
 */
internal object TrainingFixtures {

    /** A day, as the training counts days. */
    const val TODAY = 20_000L

    /** The point players call [name] on a 9 x 9 board, such as "E5". */
    fun at(name: String): Point = GtpCoordinates.parse(name, 9)!!

    private val NUMBERS = """
        lesson numbers

        page intro

        quiz sum
        options 2
        answer 1
    """.trimIndent()

    private val NUMBERS_TEXTS = """
        title: Numbers
        about: Counting.

        [intro]
        text: Only words.

        [sum]
        ask: One and one?
        1: Two
        2: Three
        right: Two it is.
        wrong: Count again.
        hint: Use your fingers.
    """.trimIndent()

    private val STONES = """
        lesson stones

        page intro

        quiz count
        options 3
        answer 2

        tap weakest
        board 9
          . . . . . . . . .
          . . . . . . . . .
          . . . . . . . . .
          . . . . . . . . .
          . . . . X . . . .
          . . . X O X . . .
          . . . . . . . . .
          . . . . . . . . .
          . . . . . . . . .
        right E4

        # One move: Black takes the stone at E4.
        play capture
        board 9
          . . . . . . . . .
          . . . . . . . . .
          . . . . . . . . .
          . . . . . . . . .
          . . . . X . . . .
          . . . X O X . . .
          . . . . 1 . . . .
          . . . . . . . . .
          . . . . . . . . .
    """.trimIndent()

    private val STONES_TEXTS = """
        title: Stones
        about: What a stone is.

        [intro]
        text: Only words.

        [count]
        ask: How many liberties?
        1: One
        2: Two
        3: Three
        right: Two of them.
        wrong: Look again.

        [weakest]
        ask: Tap the weak stone.
        right: It has one liberty.
        wrong: Not that one.

        [capture]
        ask: Take the white stone.
        right: Taken.
        wrong: Not this one.
        hint: Look for its last liberty.
    """.trimIndent()

    val FILES: Map<String, String> = ExamFixtures.FILES + mapOf(
        "lessons/beginner/numbers.lesson" to NUMBERS,
        "lessons/beginner/stones.lesson" to STONES,
        "en/beginner/numbers.txt" to NUMBERS_TEXTS,
        "en/beginner/stones.txt" to STONES_TEXTS,
    )

    /** Every exercise of the two lessons, in the order the training keeps them. */
    val ALL_KEYS: List<String> = listOf(
        "numbers/sum", "first-exam#count",
        "stones/count", "stones/weakest", "stones/capture", "first-exam#weakest", "first-exam#capture", "first-exam#chase",
    )

    fun repository(): CourseRepository = CourseFakes.repository(FILES)

    /** What the training can ask a learner who has finished the lessons [done]. */
    fun deck(vararg done: String): List<DrillItem> = runBlocking { TrainingDeck.of(repository(), done.toSet()) }

    /** The exercise filed under [key], such as "stones/count" or "first-exam#chase". */
    fun item(key: String): DrillItem = deck("numbers", "stones").first { it.key == key }

    /** Answers the exercise of [run] the way a learner does who knows it - or, with [rightly] false, does not. */
    fun answered(run: DrillRun, rightly: Boolean = true): DrillRun {
        val after = when (run.item.key) {
            "numbers/sum" -> run.choose(if (rightly) 1 else 2)
            "stones/count", "first-exam#count" -> run.choose(if (rightly) 2 else 1)
            "stones/weakest", "first-exam#weakest" -> run.tap(at(if (rightly) "E4" else "A9"))
            "stones/capture", "first-exam#capture" -> run.tap(at(if (rightly) "E3" else "A9"))
            "first-exam#chase" -> if (rightly) run.tap(at("C2")).replied().tap(at("E1")) else run.tap(at("D1"))
            else -> error("an exercise the test does not know: ${run.item.key}")
        }
        return after.replied()
    }
}

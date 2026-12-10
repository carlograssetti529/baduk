package com.baduklens.core.course

import com.baduklens.core.model.Point
import com.baduklens.core.notation.GtpCoordinates

/** Lessons for the tests of the course, written the way real lesson files are. */
internal object CourseFixtures {

    /** The point players call [name] on a 9 x 9 board, such as "E5". */
    fun at(name: String): Point = GtpCoordinates.parse(name, 9)!!

    /** A page, a quiz, a tap step and three problems. */
    val LESSON = """
        # A lesson for the tests.
        lesson sample

        page intro
        board 9
          . . . . . . . . .
          . . . . . . . . .
          . . . . a . * . .
          . . . . X . . . .
          . . . B O X . . .
          . . . . 1 . . . .
          . . . . . 2 . . .
          . . . . . . . . .
          . . . . . . . . .
        ring A1

        quiz count
        board 9
          . . . . . . . . .
          . . . . . . . . .
          . . . . . . . . .
          . . . . . . . . .
          . . . . B . . . .
          . . . . . . . . .
          . . . . . . . . .
          . . . . . . . . .
          . . . . . . . . .
        options 3
        answer 2

        tap weakest
        board 9
          . . . . . . . . .
          . . . . . . . . .
          . . . . . . . . .
          . . . . X . . . .
          . . . X O X . . .
          . . . . . . . . .
          . . . . . . . . .
          . . . . . . . . .
          . . . . . . . . .
        right E5

        # One move: Black takes the stone at E5.
        play capture
        board 9
          . . . . . . . . .
          . . . . . . . . .
          . . . . . . . . .
          . . . . X . . . .
          . . . X O X . . .
          . . . . 1 . . . .
          . . . . . . . . .
          . . . . . . . . .
          . . . . . . . . .

        # Three moves: atari, White runs along the edge, Black takes two stones.
        play chase
        board 9
          . . . . . . . . .
          . . . . . . . . .
          . . . . . . . . .
          . . . . . . . . .
          . . . . . . . . .
          . . . . . . . . .
          . . . . . . . . .
          . a 1 X . . . . .
          . X O 2 3 . . . .
        wrong D1 C2
        wrong a
        wrong 1 2 a =late

        # Any capture is right: two white stones can be taken.
        play either
        board 9
          . . . . . . . . .
          . X . . . . . X .
          X O . . . . X O .
          . X . . . . . X .
          . . . . . . . . .
          . . . . . . . . .
          . . . . . . . . .
          . . . . . . . . .
          . . . . . . . . .
        goal capture
    """.trimIndent()

    /** The texts of [LESSON], complete. */
    val TEXTS = """
        title: A sample
        about: One step of every kind.

        [intro]
        title: Look
        text: First paragraph,
          which goes on here.

          Second paragraph.

        [count]
        ask: How many?
        1: One
        2: Two
        3: Three
        right: Yes.
        wrong: No.

        [weakest]
        ask: Tap it.
        right: Yes.
        wrong: No.

        [capture]
        ask: Take the stone.
        right: Taken.
        wrong: Not this one.
        hint: Look for its last liberty.

        [chase]
        ask: Take two stones.
        right: Both are gone.
        wrong: That lets White go.
        wrong.d1: From this side White gets out at C2.
        wrong.late: Too slow: White is out.

        [either]
        ask: Take a stone.
        right: Taken.
        wrong: That takes nothing.
    """.trimIndent()

    fun lesson(): Lesson = LessonParser.parse(LESSON)

    fun texts(): LessonTexts = LessonTexts.parse(TEXTS, "sample.txt")

    fun playStep(id: String): PlayStep = lesson().steps.first { it.id == id } as PlayStep
}

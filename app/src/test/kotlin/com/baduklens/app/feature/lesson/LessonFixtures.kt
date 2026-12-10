package com.baduklens.app.feature.lesson

import com.baduklens.core.course.Lesson
import com.baduklens.core.course.LessonParser
import com.baduklens.core.course.LessonTexts
import com.baduklens.core.model.Point
import com.baduklens.core.notation.GtpCoordinates

/** A lesson for the tests of the lesson screen, written the way real lesson files are. */
internal object LessonFixtures {

    /** The point players call [name] on a 9 x 9 board, such as "E5". */
    fun at(name: String): Point = GtpCoordinates.parse(name, 9)!!

    /** The place of a step in [LESSON], counted from 0. */
    const val INTRO = 0
    const val WORDS = 1
    const val COUNT = 2
    const val WEAKEST = 3
    const val CAPTURE = 4
    const val CHASE = 5
    const val CORNER = 6

    /** Two pages, a quiz and a tap step, two problems, and a page that shows a corner of the large board. */
    val LESSON: Lesson = LessonParser.parse(
        """
        lesson sample

        page intro
        board 9
          . . . . . . . . .
          . . . . . . . . .
          . . . . a . * . .
          . . . . . . . . .
          . . . . X . . . .
          . . . B O X . . .
          . . . . 1 . . . .
          . . . . . . . . .
          . . . . . . . . .

        page words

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

        page corner
        board 19 top-right 9
          . . . . . . . . .
          . . . . . . . . .
          . . . . . . . . .
          . . . . . . X . .
          . . . . . . . . .
          . . . . . . . . .
          . . . . . . . . .
          . . . . . . . . .
          . . . . . . . . .
        """.trimIndent(),
    )

    val TEXTS: LessonTexts = LessonTexts.parse(
        """
        title: A sample
        about: One step of every kind.

        [intro]
        title: Look
        text: First paragraph.

          Second paragraph.

        [words]
        text: Only words.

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

        [corner]
        text: A corner.
        """.trimIndent(),
        "sample.txt",
    )

    /** The lesson with step number [index] on the screen. */
    fun sessionAt(index: Int): LessonSession = LessonSession.start(LESSON, index)
}

package com.baduklens.app.feature.exam

import com.baduklens.app.data.course.CourseRepository
import com.baduklens.core.course.CourseFiles
import com.baduklens.core.course.CourseLevel
import com.baduklens.core.course.Exam
import com.baduklens.core.course.ExamParser
import com.baduklens.core.course.LessonTexts
import com.baduklens.core.model.Point
import com.baduklens.core.notation.GtpCoordinates
import kotlinx.coroutines.Dispatchers

/** A small course with two exams for the tests of the exam screen, written the way real course files are. */
internal object ExamFixtures {

    /** The point players call [name] on a 9 x 9 board, such as "E5". */
    fun at(name: String): Point = GtpCoordinates.parse(name, 9)!!

    /** The place of a question in [EXAM], counted from 0. */
    const val COUNT = 0
    const val WEAKEST = 1
    const val CAPTURE = 2
    const val CHASE = 3

    private val EXAM_FILE = """
        exam first-exam
        ask 3
        pass 60

        quiz count
        from numbers
        options 3
        answer 2

        tap weakest
        from stones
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
        from stones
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
        from stones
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
    """.trimIndent()

    private val EXAM_TEXTS = """
        title: First exam
        about: Four questions.

        [count]
        ask: How many?
        1: One
        2: Two
        3: Three
        explain: Two, because of this.

        [weakest]
        ask: Tap it.
        explain: It has one liberty.

        [capture]
        ask: Take the stone.
        explain: Its last liberty was below it.

        [chase]
        ask: Take two stones.
        explain: Atari first, then the edge does the rest.
    """.trimIndent()

    /** A second, harder exam with two questions, so that the course has enough for a level test. */
    private val SECOND_FILE = """
        exam second-exam
        ask 1

        quiz deep
        from races
        options 2
        answer 1

        quiz deeper
        from races
        options 2
        answer 2
    """.trimIndent()

    private val SECOND_TEXTS = """
        title: Second exam
        about: Two questions.

        [deep]
        ask: Deep?
        1: Yes
        2: No
        explain: Yes.

        [deeper]
        ask: Deeper?
        1: Yes
        2: No
        explain: No.
    """.trimIndent()

    val EXAM: Exam = ExamParser.parse(EXAM_FILE)
    val TEXTS: LessonTexts = LessonTexts.parse(EXAM_TEXTS, "first-exam.txt")

    val FILES: Map<String, String> = mapOf(
        "index.txt" to """
            level beginner
            chapter basics
            lesson numbers
            lesson stones
            exam first-exam
            level intermediate
            chapter fighting
            lesson races
            exam second-exam
        """.trimIndent(),
        "en/names.txt" to "level.beginner: Beginner\nlevel.intermediate: Intermediate\nchapter.basics: Basics\nchapter.fighting: Fighting\n",
        "en/beginner/numbers.txt" to "title: Numbers\nabout: Counting.\n",
        "en/beginner/stones.txt" to "title: Stones\nabout: What a stone is.\n",
        "en/intermediate/races.txt" to "title: Races\nabout: Who is faster.\n",
        "exams/first-exam.exam" to EXAM_FILE,
        "exams/second-exam.exam" to SECOND_FILE,
        "en/exams/first-exam.txt" to EXAM_TEXTS,
        "en/exams/second-exam.txt" to SECOND_TEXTS,
    )

    /** The course read from [FILES], without leaving the test's thread. */
    fun repository(): CourseRepository = CourseRepository(CourseFiles { path -> FILES[path] }, Dispatchers.Unconfined)

    /** A sitting that asks the questions at [places] of [EXAM], in that order. */
    fun sitting(vararg places: Int): ExamSession =
        ExamSession(places.map { Asked(EXAM.questions[it], EXAM.id, CourseLevel.BEGINNER) })
}
